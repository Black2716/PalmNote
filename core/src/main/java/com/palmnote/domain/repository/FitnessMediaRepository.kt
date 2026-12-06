package com.palmnote.domain.repository

import java.io.File

/** 媒体下载结果。 */
sealed interface MediaResult {
    /** 命中本地缓存，无需联网。 */
    data class Cached(val file: File) : MediaResult
    /** 本次下载完成并落盘。 */
    data class Downloaded(val file: File) : MediaResult
    /** 失败：无网络、HTTP 错误、磁盘不可写等。 */
    data class Failed(val reason: String) : MediaResult
}

/**
 * 动作演示媒体的仓储。
 *
 * 媒体是**运行时按需下载 + 本地缓存**，不打进 APK：
 * 整包 662MB（592 个视频 585MB + 592 张海报 46MB），单视频平均 1MB。
 * 一次 60 分钟训练只会看 5–6 个动作，为这 6MB 让所有人的安装包涨到 700MB 不划算。
 *
 * 三条实现约束（对应原版做法但不照搬）：
 * 1. **先查缓存再联网**。缓存目录是 `filesDir`（非 cacheDir）：用户清缓存不该把
 *    已经下过的动作讲解一起清掉，下次还要重新下。
 * 2. **下载写临时文件再 rename**。直接写目标路径时中断会留下半截 mp4，
 *    下次播放会拿到损坏文件；rename 是原子的。
 * 3. **失败不抛异常**。调用端拿到 [MediaResult.Failed] 后应退化为"无视频"形态，
 *    这与原版「无 MEDIA_BASE_URL 时隐藏播放器」是同一降级思路。
 */
interface FitnessMediaRepository {

    /** 视频与海报的远端根地址（不带末尾斜杠）。 */
    val baseUrl: String

    /**
     * 取某个动作的演示视频。
     *
     * @param gender "male" / "female"，与原版 `modelGender` 对齐。
     * @param onProgress 已下载字节 / 总字节（总字节未知时为 -1）。
     */
    suspend fun video(
        exerciseId: String,
        gender: String = "male",
        onProgress: (downloaded: Long, total: Long) -> Unit = { _, _ -> }
    ): MediaResult

    /** 取海报（视频首帧不可用时的占位图）。 */
    suspend fun poster(exerciseId: String, gender: String = "male"): MediaResult

    /**
     * 该动作的**海报 URL**（不做任何 IO）。
     *
     * 与原版 `getMediaUrls` 一致：优先用该性别的 slug，缺失时回退到另一性别，
     * 两者都没有则返回 null（调用端整块不渲染，而不是留个空框）。
     *
     * 海报交给图片加载库（Coil）按 URL 直取并自行缓存 —— 它本来就是为这件事设计的，
     * 比"先手动下载到磁盘再读文件"少一整条状态机。
     */
    fun posterUrl(exerciseId: String, gender: String = "male"): String?

    /** 该动作的**视频 URL**（不做任何 IO），供播放器按需拉流。 */
    fun videoUrl(exerciseId: String, gender: String = "male"): String?

    /** 该动作的视频是否已在本地（用于 UI 判断"离线可看"）。 */
    fun cachedVideo(exerciseId: String, gender: String = "male"): File?

    /** 已缓存视频总占用，设置页展示用。 */
    fun cacheSizeBytes(): Long

    /** 清空媒体缓存。 */
    suspend fun clearCache()
}
