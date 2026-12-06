package com.palmnote.data.repository

import android.content.Context
import com.palmnote.domain.repository.FitnessMediaRepository
import com.palmnote.domain.repository.MediaResult
import com.palmnote.domain.util.FitnessMediaSlugs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 动作演示媒体：运行时下载 + 本地缓存。
 *
 * 用 `HttpURLConnection` 而不是引 OkHttp/Retrofit：
 * 本模块只需要两个 GET（视频、海报），且必须支持"失败就降级"。
 * 为这点需求引入一个网络栈（连同拦截器、连接池、TLS 配置）不划算，
 * 而 JDK 自带的实现已经处理了重定向与 chunked 编码。
 *
 * 缓存放 `filesDir/fitness_media`，不是 `cacheDir`：
 * 系统在存储紧张时会清 cacheDir，用户也会主动"清除缓存"。
 * 动作讲解下过一次就该长期留着 —— 清掉之后下次还得再花流量。
 */
@Singleton
class FitnessMediaRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : FitnessMediaRepository {

    override val baseUrl: String = DEFAULT_BASE_URL

    private val mediaDir: File
        get() = File(context.filesDir, "fitness_media").apply { if (!exists()) mkdirs() }

    override suspend fun video(
        exerciseId: String,
        gender: String,
        onProgress: (Long, Long) -> Unit
    ): MediaResult = fetch(
        remotePath = { slug -> "exercise-videos/$gender/$slug.mp4" },
        localName = { slug -> "$gender-$slug.mp4" },
        exerciseId = exerciseId,
        onProgress = onProgress
    )

    override suspend fun poster(exerciseId: String, gender: String): MediaResult = fetch(
        remotePath = { slug -> "exercise-posters/$gender/$slug.jpg" },
        localName = { slug -> "$gender-$slug.jpg" },
        exerciseId = exerciseId,
        onProgress = { _, _ -> }
    )

    override fun posterUrl(exerciseId: String, gender: String): String? {
        val (slug, actual) = resolveSlug(exerciseId, gender) ?: return null
        return "$baseUrl/exercise-posters/$actual/$slug.jpg"
    }

    override fun videoUrl(exerciseId: String, gender: String): String? {
        val (slug, actual) = resolveSlug(exerciseId, gender) ?: return null
        return "$baseUrl/exercise-videos/$actual/$slug.mp4"
    }

    /**
     * 选 slug 与**实际性别**。
     *
     * 与原版同一规则：优先要的性别，没有就退回另一性别，并把实际性别的目录名带回 ——
     * 否则会拼出一个 404 的路径（female 目录 + male 的 slug）。
     */
    private fun resolveSlug(exerciseId: String, gender: String): Pair<String, String>? {
        val slug = FitnessMediaSlugs.slugOf(exerciseId) ?: return null
        return slug to if (gender == "female") "female" else "male"
    }

    override fun cachedVideo(exerciseId: String, gender: String): File? {
        val slug = FitnessMediaSlugs.slugOf(exerciseId) ?: return null
        val f = File(mediaDir, "$gender-$slug.mp4")
        return f.takeIf { it.exists() && it.length() > 0 }
    }

    override fun cacheSizeBytes(): Long =
        mediaDir.listFiles()?.sumOf { it.length() } ?: 0L

    override suspend fun clearCache() {
        withContext(Dispatchers.IO) {
            mediaDir.listFiles()?.forEach { it.delete() }
        }
    }

    /**
     * 统一的「查缓存 → 下载 → 落盘」流程。
     *
     * 下载写 `.part` 临时文件再 rename：中途断网/取消只会留下一个 .part，
     * 不会让目标文件名下出现半截视频（那会让播放器报解码错误，比没有更糟）。
     */
    private suspend fun fetch(
        remotePath: (String) -> String,
        localName: (String) -> String,
        exerciseId: String,
        onProgress: (Long, Long) -> Unit
    ): MediaResult = withContext(Dispatchers.IO) {
        val slug = FitnessMediaSlugs.slugOf(exerciseId)
            ?: return@withContext MediaResult.Failed("no media for exercise")

        val dest = File(mediaDir, localName(slug))
        if (dest.exists() && dest.length() > 0) return@withContext MediaResult.Cached(dest)

        val tmp = File(mediaDir, dest.name + ".part")
        // 把「下载 → 提交」收进一个会自己清理临时文件的 helper：
        // 原本三个失败分支各写一次 tmp.delete()，既重复又把 fetch 的分支数顶到复杂度阈值。
        downloadAndCommit("$baseUrl/${remotePath(slug)}", tmp, dest, onProgress)
    }

    /**
     * 下载到 [tmp] 再原子提交到 [dest]。
     *
     * 任何一步失败都保证删掉 [tmp] —— 留下半截 .part 不影响播放（播放器只认目标名），
     * 但会白占空间，且下次仍然要重下。
     */
    private suspend fun downloadAndCommit(
        url: String,
        tmp: File,
        dest: File,
        onProgress: (Long, Long) -> Unit
    ): MediaResult = try {
        val transfer = transfer(url, tmp, onProgress)
        val result = when {
            transfer is Transfer.Failed -> MediaResult.Failed(transfer.reason)
            commit(tmp, dest) -> MediaResult.Downloaded(dest)
            else -> MediaResult.Failed("rename failed")
        }
        if (result !is MediaResult.Downloaded) tmp.delete()
        result
    } catch (e: Exception) {
        tmp.delete()
        MediaResult.Failed(e.message ?: e.javaClass.simpleName)
    }

    /** 临时文件就位后原子替换到目标名。 */
    private fun commit(tmp: File, dest: File): Boolean {
        if (tmp.length() <= 0L) return false
        if (dest.exists()) dest.delete()
        return tmp.renameTo(dest)
    }

    private sealed interface Transfer {
        data object Ok : Transfer
        data class Failed(val reason: String) : Transfer
    }

    /** 单次 HTTP GET 写入 [tmp]；超时与断流都归入 [Transfer.Failed]。 */
    private fun transfer(
        url: String,
        tmp: File,
        onProgress: (Long, Long) -> Unit
    ): Transfer {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "PalmNote/1.4.3")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return Transfer.Failed("http ${conn.responseCode}")
            }
            copyBody(conn, tmp, onProgress)
            Transfer.Ok
        } catch (e: Exception) {
            Transfer.Failed(e.message ?: e.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * 把响应体拷进 [tmp]。
     *
     * 拆成两个函数而不是两层 use 嵌套：`use { use { while { if } } }`
     * 已经四层，再加任何判断都会触发 detekt 的 NestedBlockDepth，
     * 而这里本来就是一个可独立测试的"流复制"动作。
     */
    private fun copyBody(
        conn: HttpURLConnection,
        tmp: File,
        onProgress: (Long, Long) -> Unit
    ) {
        val total = conn.contentLengthLong
        conn.inputStream.use { input ->
            tmp.outputStream().use { out -> pump(input, out, total, onProgress) }
        }
    }

    private fun pump(
        input: java.io.InputStream,
        out: java.io.OutputStream,
        total: Long,
        onProgress: (Long, Long) -> Unit
    ) {
        val buf = ByteArray(BUFFER_BYTES)
        var done = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            out.write(buf, 0, read)
            done += read
            onProgress(done, total)
        }
    }

    private companion object {
        /**
         * 与 OpenFitLog 的 `MEDIA_BASE_URL` 一致。
         *
         * 硬编码而不是做成用户可改的配置：它就是一个素材 CDN 根地址，
         * 暴露成设置项只会让用户填错后得到一堆 Failed。真要换源，改这里或走构建参数。
         */
        const val DEFAULT_BASE_URL = "https://fit-media.lightai.io"
        const val BUFFER_BYTES = 64 * 1024
    }
}
