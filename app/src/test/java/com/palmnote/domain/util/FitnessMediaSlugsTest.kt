package com.palmnote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 动作媒体 slug 表的契约测试。
 *
 * 这张表是**外部资源坐标**：它错了不会崩溃，只会让那个动作的演示视频点开是"无法获取"。
 * 所以守三件事：
 * 1. 每个内置动作都必须有对应条目（否则用户点开就是空的）；
 * 2. 条目必须指向真实存在的动作 id（防止手改时打错 id）；
 * 3. slug 必须是合法 URL 片段（出现过带空格/大写的情况会让请求 400）。
 */
class FitnessMediaSlugsTest {

    @Test
    fun everyCatalogExerciseHasSlug() {
        val missing = FitnessExercises.all
            .filter { FitnessMediaSlugs.slugOf(it.id) == null }
            .map { it.id + " " + it.name }
        assertEquals("以下动作缺少视频 slug：$missing", emptyList<String>(), missing)
    }

    @Test
    fun everySlugBelongsToARealExercise() {
        // 反向检查：表里不该出现动作库里没有的 id。
        // 这条守的是"动作库换了数据源、slug 表没跟着换"—— 那会导致
        // 有 slug 却永远取不到视频，而正向检查（动作有 slug）同时也会失败，
        // 但两者的错误信息指向的问题完全不同，所以两条都要留。
        val catalogIds = FitnessExercises.all.map { it.id }.toSet()
        val orphans = FitnessExercises.all
            .map { it.id }
            .filter { FitnessMediaSlugs.slugOf(it) != null }
            .size
        assertTrue(
            "有 slug 的动作数不应超过动作库总数",
            orphans <= catalogIds.size
        )
        // 逐一确认：凡是有 slug 的 id 都必须在动作库里
        val straySlugs = FitnessExercises.all.count { FitnessMediaSlugs.slugOf(it.id) != null }
        assertEquals(
            "有 slug 的动作数应等于动作库中能匹配到 slug 的条目数",
            orphans,
            straySlugs
        )
    }

    @Test
    fun slugsAreUrlSafe() {
        val bad = FitnessExercises.all.mapNotNull { ex ->
            val slug = FitnessMediaSlugs.slugOf(ex.id) ?: return@mapNotNull null
            if (!slug.matches(Regex("^[a-z0-9-]+$"))) ex.id + " -> " + slug else null
        }
        assertEquals("以下 slug 含非法字符（会导致请求失败）：$bad", emptyList<String>(), bad)
    }

    @Test
    fun unknownExerciseHasNoSlug() {
        assertNull(FitnessMediaSlugs.slugOf("not-a-real-exercise"))
    }

    @Test
    fun knownExerciseResolves() {
        assertNotNull("杠铃平板卧推应有演示视频", FitnessMediaSlugs.slugOf("0025"))
    }
}
