package com.palmnote.ui.fitness

import android.content.Context
import coil3.ImageLoader

/**
 * [FitnessImageLoader] 的进程级持有者。
 *
 * 为什么不用 CompositionLocal / hiltViewModel：Composable 里只需要拿到"已经建好的那一个"，
 * 不需要感知它是怎么来的。这里在 Application 启动时 [init] 一次，
 * 之后所有调用点都是**读一个已存在的字段**，零分配、零主线程开销。
 *
 * 之前直接在组合里调用 `FitnessImageLoader.get(context)`：每次重组都可能新建
 * OkHttpClient（连接池 + 线程池），实测把主线程拖到接近 ANR。
 */
object FitnessImageLoaderHolder {

    @Volatile
    private var instance: ImageLoader? = null

    /** 由 Application 在启动时调用一次（见 PalmNoteApp.imageLoaderInit）。 */
    fun init(context: Context) {
        if (instance == null) {
            synchronized(this) {
                if (instance == null) {
                    instance = FitnessImageLoader.create(context).loader
                }
            }
        }
    }

    /**
     * 取已建好的 loader。
     *
     * 调用前必须 [init]。为了不在 UI 层抛异常（那会让整页白屏），
     * 未初始化时返回 null，调用端回落到 Coil 默认单例 ——
     * 功能仍可用，只是不带 Referer。
     */
    val loaderOrNull: ImageLoader? get() = instance
}
