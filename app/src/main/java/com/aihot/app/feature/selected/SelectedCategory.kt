package com.aihot.app.feature.selected

import com.aihot.app.core.model.AiHotCategory

/**
 * 精选页分类筛选项。
 *
 * 同一份有序列表同时供顶部 chip 和卡片分类文案复用，避免 UI 上显示「论文」、
 * 查询却传其它 slug 这类映射漂移。
 *
 * @property label 页面展示文案。
 * @property category 对应公开 API 分类；`null` 表示全部精选。
 */
data class SelectedCategory(
    val label: String,
    val category: AiHotCategory?,
) {
    /** 精选页支持的固定分类顺序。 */
    companion object {
        /** 全部分类与公开 API 的 5 个分类。 */
        val all: List<SelectedCategory> = listOf(
            SelectedCategory(label = "全部", category = null),
            SelectedCategory(label = "模型", category = AiHotCategory.AI_MODELS),
            SelectedCategory(label = "产品", category = AiHotCategory.AI_PRODUCTS),
            SelectedCategory(label = "行业", category = AiHotCategory.INDUSTRY),
            SelectedCategory(label = "论文", category = AiHotCategory.PAPER),
            SelectedCategory(label = "技巧", category = AiHotCategory.TIP),
        )

        /**
         * 查找分类展示文案。
         *
         * @param category 领域分类；`null` 用于全部分类或未知分类降级。
         * @return 与 chip 一致的中文标签。
         */
        fun labelOf(category: AiHotCategory?): String =
            all.firstOrNull { it.category == category }?.label.orEmpty()
    }
}
