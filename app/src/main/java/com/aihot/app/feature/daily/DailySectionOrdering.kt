package com.aihot.app.feature.daily

import com.aihot.app.core.repository.DailySection

private val OrderedSections = listOf(
    SectionRule(label = "模型", aliases = setOf("模型", "AI 模型", "AI模型", "ai-models")),
    SectionRule(label = "产品", aliases = setOf("产品", "AI 产品", "AI产品", "ai-products")),
    SectionRule(label = "行业动态", aliases = setOf("行业动态", "行业", "industry")),
    SectionRule(label = "论文研究", aliases = setOf("论文研究", "论文", "paper")),
    SectionRule(label = "技巧与观点", aliases = setOf("技巧与观点", "技巧", "观点", "tip")),
)

internal fun List<DailySection>.toOrderedDailyUiSections(): List<DailyUiSection> {
    val nonEmptySections = filter { it.entries.isNotEmpty() }
    val knownSections = OrderedSections.mapNotNull { rule ->
        val entries = nonEmptySections
            .filter { section -> rule.matches(section.label) }
            .flatMap { section -> section.entries }
        entries.takeIf { it.isNotEmpty() }?.let {
            DailyUiSection(label = rule.label, entries = it)
        }
    }
    val unknownSections = nonEmptySections
        .filterNot { section -> OrderedSections.any { it.matches(section.label) } }
        .map { section ->
            DailyUiSection(
                label = section.label.ifBlank { "其他" },
                entries = section.entries,
            )
        }
    return knownSections + unknownSections
}

private data class SectionRule(
    val label: String,
    val aliases: Set<String>,
) {
    fun matches(value: String): Boolean = value.trim() in aliases
}
