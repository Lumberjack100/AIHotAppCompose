# Spec: user-preferences

## Purpose

用户偏好层，基于 Preferences DataStore 持久化外观、字体、通知设置、订阅词与搜索历史，向上层暴露 Flow，不受清除缓存影响。

---

## Requirements

### Requirement: 偏好字段持久化读写

`user-preferences` SHALL 基于 Preferences DataStore 持久化外观（`appearance`：`system`/`light`/`dark`）、字体缩放（`fontScale`：`90`/`100`/`112`/`125`）、日报通知开关（`dailyNotificationEnabled`）与通知时间（`dailyNotificationHour`，默认 8）。读取 SHALL 以 `Flow` 暴露，未写入过的字段 SHALL 返回明确的默认值（而非崩溃或空指针）。

#### Scenario: 写入后读回偏好

- **WHEN** 写入 `appearance=dark` 与 `fontScale=125` 后读取偏好流
- **THEN** 偏好流发射的值中 `appearance` 为 `dark`、`fontScale` 为 `125`

#### Scenario: 未写入时返回默认值

- **WHEN** 在从未写入任何偏好的情况下读取偏好流
- **THEN** 返回各字段的默认值（如 `appearance=system`、`dailyNotificationHour=8`），不抛异常

### Requirement: 订阅词保序读写

`user-preferences` SHALL 持久化订阅词集合 `followKeywords`，并以保序的编码（JSON 列表）存储，使添加顺序在读回时保持稳定。

#### Scenario: 添加订阅词后保序读回

- **WHEN** 依次添加订阅词 `OpenAI`、`RAG`、`Sora` 后读取
- **THEN** 读回的订阅词列表按添加顺序为 `[OpenAI, RAG, Sora]`

### Requirement: 搜索历史去重、保序与上限

`user-preferences` SHALL 持久化最近搜索词 `searchHistory`：新词置于最前；重复词 SHALL 去重并移动到最前（而非新增一条）；总数 SHALL 不超过 10 条，超出时丢弃最旧的。SHALL 提供清除搜索历史的能力。

#### Scenario: 重复搜索词去重并提前

- **WHEN** 当前历史为 `[B, A]`，再次搜索 `A`
- **THEN** 历史变为 `[A, B]`，`A` 不重复出现

#### Scenario: 历史超过 10 条裁剪最旧

- **WHEN** 历史已有 10 条，再加入第 11 个新词
- **THEN** 历史仍为 10 条，最旧的一条被移除、新词在最前

### Requirement: 偏好不受清除缓存影响

清除缓存 SHALL NOT 删除任何 DataStore 偏好（外观、字体、通知设置、订阅词、搜索历史）。

#### Scenario: 清缓存后偏好仍在

- **WHEN** 在已写入外观、字体、订阅词的情况下执行清除缓存
- **THEN** 再次读取偏好流，外观、字体、订阅词均与清缓存前一致
