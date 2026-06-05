package com.aihot.app.core.datastore

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val stringListSerializer = ListSerializer(String.serializer())

/**
 * 把字符串列表编码成 JSON。
 *
 * 订阅词和搜索历史都要求保序，不能使用 DataStore 的 `stringSetPreferencesKey`：
 * Set 天然不承诺顺序，读回后会破坏「最近搜索」和「添加顺序」语义。
 *
 * @param values 要持久化的有序字符串列表。
 * @return JSON 字符串。
 */
fun encodeStringList(values: List<String>): String =
    Json.encodeToString(stringListSerializer, values)

/**
 * 从 JSON 还原字符串列表。
 *
 * @param value DataStore 中保存的 JSON 字符串。
 * @return 解析成功的列表；缺失或脏数据返回空列表，避免设置页崩溃。
 */
fun decodeStringList(value: String?): List<String> =
    value?.let {
        runCatching { Json.decodeFromString(stringListSerializer, it) }.getOrDefault(emptyList())
    }.orEmpty()
