package com.palmnote.ui.fitness

import android.content.Context
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * 动作演示素材专用：给 Coil 的请求补上 **Referer**。
 *
 * 为什么需要：`fit-media.lightai.io` 对**不带 Referer 的请求返回 403**
 * （实测：无 Referer → 403；带 `Referer: https://servicewechat.com/` → 200，86KB 合法 JPEG）。
 * Coil 默认不发 Referer，于是真机上封面会全部加载失败 ——
 * 表现为"缩略图一片空白"，而且不会报错，很容易被误判成代码问题。
 *
 * 为什么用 `servicewechat.com`：原版是微信小程序，素材站按小程序域名放行。
 * 我们只是复刻它的取图方式，写死这一个来源而不是伪装成任意来源。
 *
 * **生命周期**：`OkHttpClient` 与 `ImageLoader` 都是进程级单例，只建一次。
 * 早期实现在 Composable 里直接调 `get()`，每次重组都会新建 OkHttpClient
 * （连接池 + 线程池），在主线程上是大开销 —— 实测会拖到接近 ANR。
 * 现在由 [com.palmnote.di.AppModule] 在启动时注入一次。
 *
 * 作用域：**只用于健身素材**，不动 App 全局的 Coil 单例 ——
 * 其它模块的图片请求不该被这个 Referer 影响。
 */
class FitnessImageLoader private constructor(val loader: ImageLoader) {

    companion object {
        /** 素材站要求的 Referer；换成别的域名会被拒。 */
        private const val REFERER = "https://servicewechat.com/"

        /**
         * 构建（**应在后台线程调用一次**）。
         *
         * 由 Hilt 的 `@Singleton @Provides` 在 Application 启动时调用，
         * 不在任何 Composable 里触发。
         */
        fun create(context: Context): FitnessImageLoader {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val original: Request = chain.request()
                    chain.proceed(
                        original.newBuilder().header("Referer", REFERER).build()
                    )
                }
                .build()

            val imageLoader = ImageLoader.Builder(context)
                .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
                .build()

            return FitnessImageLoader(imageLoader)
        }
    }
}
