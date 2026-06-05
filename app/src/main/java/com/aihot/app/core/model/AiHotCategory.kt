package com.aihot.app.core.model

/**
 * AI HOT 公开 API 暴露的 5 个固定分类。
 *
 * 本客户端只消费公开 API 契约里列出的分类，不自行扩展隐藏分类；未知或空 slug
 * 会在 mapper 阶段降级为 `null`，避免服务端新增实验分类时击穿列表渲染。
 *
 * @property apiSlug 透传给 `/api/public/items` 的分类参数。
 */
enum class AiHotCategory(val apiSlug: String) {
    /** AI 模型发布与能力更新。 */
    AI_MODELS("ai-models"),

    /** AI 产品、应用和工具动态。 */
    AI_PRODUCTS("ai-products"),

    /** 产业、公司与投融资相关动态。 */
    INDUSTRY("industry"),

    /** 论文、研究与技术报告。 */
    PAPER("paper"),

    /** 实用技巧、教程和经验分享。 */
    TIP("tip"),
    ;

    /** 分类 slug 与领域枚举之间的转换入口。 */
    companion object {
        /**
         * 把公开 API 的分类 slug 转成领域枚举。
         *
         * @param slug API 返回或查询使用的分类字符串；空值和未知值返回 `null`。
         * @return 命中的公开分类，或 `null`。
         */
        fun fromSlug(slug: String?): AiHotCategory? =
            entries.firstOrNull { it.apiSlug == slug }
    }
}
