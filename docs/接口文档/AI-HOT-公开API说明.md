# AI HOT 公开 API 说明文档

> 本文档由 `openapi.yaml` 转写而来，面向**不熟悉后端的同学**（含客户端 / 前端开发）。
> 内容与 `openapi.yaml` 完全对应，只是把机器格式翻译成了人话，并补充了背景解释。
> 如果两者有出入，**以 `openapi.yaml` 为准**。

---

## 目录

- [一、这套 API 是干什么的](#一这套-api-是干什么的)
- [二、零基础扫盲（看懂后面内容需要的几个概念）](#二零基础扫盲看懂后面内容需要的几个概念)
- [三、通用规则（所有接口都适用，务必先读）](#三通用规则所有接口都适用务必先读)
- [四、接口速查表](#四接口速查表)
- [五、接口详解](#五接口详解)
  - [1. 获取条目列表 `GET /api/public/items`](#1-获取条目列表-get-apipublicitems)
  - [2. 最新一天日报 `GET /api/public/daily`](#2-最新一天日报-get-apipublicdaily)
  - [3. 指定日期日报 `GET /api/public/daily/{date}`](#3-指定日期日报-get-apipublicdailydate)
  - [4. 日报索引 `GET /api/public/dailies`](#4-日报索引-get-apipublicdailies)
- [六、数据结构（响应里每个字段的含义）](#六数据结构响应里每个字段的含义)
- [七、分类对照表](#七分类对照表)
- [八、常见疑问 FAQ](#八常见疑问-faq)

---

## 一、这套 API 是干什么的

**AI HOT（热点）** 是一个中文 AI 资讯精选服务，网站是 <https://aihot.virxact.com>。
它每天会把全网的 AI 动态（模型发布、产品更新、行业新闻、论文、技巧观点）抓回来、
筛选、翻译成中文、再编成一份"日报"。

这套 **公开 API** 就是让程序（比如我们的 Android 客户端）能直接读到这些数据，
而不用去爬网页。它有两类数据：

| 数据 | 通俗理解 | 对应接口 |
|---|---|---|
| **条目（items）** | 一条一条的 AI 资讯，类似信息流里的一条卡片 | `/api/public/items` |
| **日报（daily）** | 把当天的条目分门别类编排好的"今日总结"，有导语、有分栏 | `/api/public/daily` 等 3 个 |

> **关键词**：匿名、只读。
> - **匿名**：不需要登录、不需要 API Key / token，直接请求就能拿数据。
> - **只读**：只能"看"（GET 请求），不能增删改。客户端无法往里写东西。

---

## 二、零基础扫盲（看懂后面内容需要的几个概念）

如果你已经熟悉 HTTP / REST，可以跳过本节。

### 2.1 什么是 REST API

可以把它想象成一个"自动售货机"：你按一个**网址（URL）**，机器吐给你一段**数据**。
你不需要知道机器内部怎么运作，只要知道"按哪个按钮、会出什么"。

### 2.2 GET 请求

HTTP 请求有很多"动作"（GET / POST / DELETE …）。本 API 全部是 **GET**，
意思是"我只想读取数据"。用浏览器直接打开一个网址，本质上就是发了一个 GET 请求。

### 2.3 两种参数：query 参数 和 path 参数

请求时可以带"附加条件"，分两种写法：

- **query 参数**：跟在网址 `?` 后面，用 `&` 分隔。形如：
  `https://aihot.virxact.com/api/public/items?mode=all&take=20`
  这里 `mode=all` 和 `take=20` 就是两个 query 参数（"要全部、要 20 条"）。
- **path 参数**：直接嵌在网址路径里。形如 `/api/public/daily/2026-05-07`，
  其中 `2026-05-07` 就是 path 参数（在文档里写成 `{date}` 这种占位符）。

### 2.4 响应是 JSON

接口返回的数据格式是 **JSON**——一种用 `{}` 和 `[]` 表示的结构化文本，
人和程序都能读。例如：

```json
{ "count": 2, "items": [ { "title": "..." }, { "title": "..." } ] }
```

### 2.5 HTTP 状态码

每次请求，服务器都会回一个**三位数字**告诉你结果如何。本 API 会用到这几个：

| 状态码 | 含义 | 你该怎么办 |
|---|---|---|
| `200` | 成功，数据在响应体里 | 正常解析使用 |
| `304` | "自上次以来没变化"，没有响应体 | 用你本地缓存的旧数据即可（详见 [3.4](#34-etag--304缓存省流量神器)） |
| `400` | 你传的参数不对 | 检查参数，修正后重试 |
| `404` | 找的东西不存在 | 比如某天根本没有日报 |
| `429` / `503` | 请求太频繁，被限流了 | 等 1~2 秒再重试（详见 [3.3](#33-限流别把服务器打挂)） |

---

## 三、通用规则（所有接口都适用，务必先读）

### 3.1 服务器地址

```
https://aihot.virxact.com
```

文档里写的 `/api/public/items` 这种是"路径"，要拼在服务器地址后面，完整就是
`https://aihot.virxact.com/api/public/items`。

### 3.2 不需要任何鉴权

不用 token、不用 API Key、不用登录。直接请求即可。

### 3.3 限流（别把服务器打挂）

- 同一个 IP 每分钟最多 **600 次**请求（允许短时突发 burst 40 次）。
- 超了之后服务器会拒绝请求：**文档上写的是 `429`，但目前实际返回的是 `503`**，
  响应体是 `{ "error": "rate_limited" }`。将来会改成标准的 `429`。
- **客户端建议**：把 `429` 和 `503` 都当成"被限流"处理，遇到就**退避 1~2 秒再重试**。
  如果要连续翻页，每页之间加个 **200ms 间隔**，串行（一个一个来、不要并发轰炸）即可。

> 文档里管承载这个 API 的机器叫"土豆服务器"——意思是配置不高，请温柔一点。

### 3.4 ETag / 304缓存（省流量神器）

这是定时拉取场景（比如客户端每隔几分钟刷新一次）最值得用的优化，强烈推荐：

1. 你第一次请求 `/api/public/items`，服务器在响应头里给你一个 **`ETag`**，
   比如 `W/"items-d0112022d1961325"`。可以把它理解成"这批数据的版本号/指纹"。
2. 你把这个 ETag 存下来。
3. 下次请求时，在请求头里带上 `If-None-Match: W/"items-d0112022d1961325"`。
4. 如果数据没变，服务器直接回 **`304`**（无响应体，不到 1KB），你就知道"没新东西，
   用旧数据就行"，连 JSON 都不用解析。命中率高达 99%，几乎不耗服务器资源。

⚠️ **重要细节**：ETag 是跟"具体的 query 参数组合"绑定的。也就是说
`mode=selected` 和 `mode=all` 各自有各自的 ETag。所以你应该
**为每一种参数组合分别存一份自己的 ETag**（常见做法：把 query 字符串做个 hash 当 key）。

> 此外响应头还有 `Cache-Control: public, s-maxage=300, stale-while-revalidate=300`，
> 表示这数据在 CDN/nginx 层缓存 5 分钟。所以你即便频繁刷，拿到的也可能是 5 分钟内的缓存。

### 3.5 cursor 翻页（怎么"加载更多"）

`/api/public/items` 数据可能很多，一次拿不完，用 **cursor（游标）** 翻页：

1. 第一次请求，响应里有 `nextCursor` 字段（和 `hasNext: true`）。
2. 想看下一页，就把这个 `nextCursor` 的值，**原样**作为下次请求的 `cursor` 参数传回去。
3. 重复，直到 `hasNext` 为 `false`（或 `nextCursor` 为 `null`），表示到底了。

🚫 **cursor 使用红线**（务必遵守）：

- 把 cursor 当成**黑盒字符串**：不要尝试解析它、不要给它 +1、不要自己拼造。
- 不要跨接口复用（`/items` 的 cursor 不能拿给别的接口用）。
- 它的内部编码不是公开契约，**可能随时悄悄改变**，别依赖其格式。
- 如果 cursor 失效 / 损坏 / 过期，服务器**不会报错**，而是静默地把你带回第一页。

---

## 四、接口速查表

| 接口 | 方法 | 作用 | 典型场景 |
|---|---|---|---|
| `/api/public/items` | GET | 获取一条条的 AI 资讯，支持筛选/搜索/翻页 | 信息流主列表、关键词搜索 |
| `/api/public/daily` | GET | 获取**最新一天**的精编日报 | 首页"今日日报" |
| `/api/public/daily/{date}` | GET | 获取**指定某天**的日报 | 翻看历史某天 |
| `/api/public/dailies` | GET | 获取最近 N 天日报的**目录索引**（不含正文） | 日报历史列表页 |

---

## 五、接口详解

### 1. 获取条目列表 `GET /api/public/items`

> 全部 AI 动态。可以按"精选/全部"、按分类、按时间筛选，也能关键词搜索。

这是最核心、参数最多的接口。返回结构是 [`ItemList`](#itemlist下面是一列条目)。

#### 排序约定（重要）

本接口按 **`publishedAt`（真实发布时间）倒序**返回——也就是最新发布的在最前面。

> 给老手的提醒：站内还有个老接口 `/api/public/feed`（给网页翻页用），它是按另一个时间
> （timeline anchor）排序的，两者在慢速 RSS 源上可能出现"时间错位"。
> **二次开发请统一用本接口 `/items`，并以 `publishedAt` 为准做去重和时间窗口查询。**

#### query 参数一览

| 参数 | 类型 | 必填 | 默认值 | 取值范围 | 说明 |
|---|---|---|---|---|---|
| `mode` | string | 否 | `selected` | `selected` / `all` | 精选 还是 全部，见下方详解 |
| `category` | string | 否 | 无（不限） | 见[分类对照表](#七分类对照表) | 只看某个分类 |
| `since` | string(日期时间) | 否 | `now - 7天` | 仅限最近 7 天内 | 只看这个时间点之后的 |
| `take` | integer | 否 | `50` | `1 ~ 100` | 一页最多返回几条 |
| `cursor` | string | 否 | 无 | 上次响应的 `nextCursor` | 翻页用，见 [3.5](#35-cursor-翻页怎么加载更多) |
| `q` | string | 否 | 无 | 长度 `2 ~ 200` | 关键词搜索 |

##### `mode`：精选 还是 全部

- `selected`（**默认**）= AI HOT 精选，是每日精编的候选池，相当于"主菜单/今日精选"。
- `all` = 全部 AI 动态，含未被选中的次要条目。

**什么时候用哪个？**

- 用户问的是宽泛问题（"今天 AI 圈有什么"）→ 用默认的 `selected`。
- 用户明确说"全部 / 完整 / 所有 / 全量" → 显式传 `mode=all`。

**两个 mode 都会默默过滤掉这些条目**（你拿不到它们，属正常）：

- 已被合并的重复条目（内部 `duplicateOfId` 非空）。
- 来自"公众号爆文（mp_hot）"信源的条目（要看公众号内容请去网页 `/mp` 或 `/all` 页）。
- 信源已被禁用，或条目被标记为不展示的。

**`selected` 额外过滤**：

- 同一事件聚类里的次要/相关条目（只保留每个事件簇的主条目，避免同一事件刷屏）。
- 未被 AI 选中的条目。

**`all` 额外过滤**：

- 还没跑过评分的条目。
- 相关性评分过低（被判定为跟 AI 关系不大）的条目。

> 一句话：`selected` 给你"编辑精选过的干货"，`all` 给你"更全但更杂的池子"，
> 但两者都已经帮你滤掉了重复、公众号爆文和明显不相关的内容。

##### `category`：只看某个分类

可选英文 slug，取值见[第七节分类对照表](#七分类对照表)。不传则返回所有分类。

##### `since`：只看某时间之后

- 格式是 ISO 日期时间，例如 `2026-05-28T00:00:00Z`。
- **只支持最近 7 天**。这是服务端硬限制，为了保护服务器不被全表扫描拖垮。
  - 不传 = 默认 `now - 7天`。
  - 传了一个比 7 天前还早的时间 → 自动截断到"7 天前"。
  - 传了一个未来时间（超过当前时间 1 分钟以上）→ 返回 `400` 报错。
- **想看更久以前的历史？** 别用这个接口，去查日报存档：
  [`/api/public/dailies`](#4-日报索引-get-apipublicdailies) +
  [`/api/public/daily/{date}`](#3-指定日期日报-get-apipublicdailydate)。

##### `take`：一页几条

整数，`1 ~ 100`，默认 `50`。

##### `q`：关键词搜索

- 在「英文标题 / 中文标题 / 中文摘要」三个字段里做模糊匹配。
- **至少 2 个字符**才会真正搜索（只传 1 个字符等于不搜——单字符会拖垮数据库）。
- 超过 200 字会被自动截断。

#### 请求示例

```bash
# 1) 最简单：拿默认的精选列表（默认 selected，默认 50 条，默认最近 7 天）
curl "https://aihot.virxact.com/api/public/items"

# 2) 要"全部"，只看"模型发布"分类，要 20 条
curl "https://aihot.virxact.com/api/public/items?mode=all&category=ai-models&take=20"

# 3) 搜索关键词 "Claude"
curl "https://aihot.virxact.com/api/public/items?q=Claude"

# 4) 翻下一页（把上一页响应里的 nextCursor 原样传进来）
curl "https://aihot.virxact.com/api/public/items?cursor=上一页返回的nextCursor"

# 5) 带 ETag 做 304 缓存（把上次拿到的 ETag 原样回传）
curl "https://aihot.virxact.com/api/public/items" \
  -H 'If-None-Match: W/"items-d0112022d1961325"'
```

#### 响应示例（`200`）

> 下面是**演示数据**，仅展示结构，字段值非真实内容。

```json
{
  "count": 2,
  "hasNext": true,
  "nextCursor": "eyJwdWJsaXNoZWRBdCI6...",
  "items": [
    {
      "id": "itm_abc123",
      "title": "OpenAI 发布新一代推理模型",
      "title_en": "OpenAI releases next-gen reasoning model",
      "url": "https://openai.com/blog/...",
      "source": "OpenAI Blog",
      "publishedAt": "2026-06-01T08:30:00Z",
      "summary": "该模型在数学与代码任务上显著提升……",
      "category": "ai-models"
    },
    {
      "id": "itm_def456",
      "title": "某团队开源新版多模态框架",
      "title_en": null,
      "url": "https://example.com/...",
      "source": "X：Berry Xia (@berry_xia)",
      "publishedAt": "2026-06-01T07:10:00Z",
      "summary": "支持图文混合输入……",
      "category": "ai-products"
    }
  ]
}
```

响应头里还会有：

- `ETag: W/"items-..."` —— 见 [3.4](#34-etag--304缓存省流量神器)。
- `Cache-Control: public, s-maxage=300, stale-while-revalidate=300`。

#### 可能的状态码

| 状态码 | 含义 |
|---|---|
| `200` | 成功，数据在响应体（带 ETag、Cache-Control 头）。 |
| `304` | 你带的 `If-None-Match` 和当前 ETag 一致 → 无响应体，表示"没变化，用旧数据"。**定时拉取强烈推荐**。 |
| `400` | 参数不合法（如 `mode`/`category` 不在枚举内、`since` 是未来时间、`take` 越界、`cursor` 超长等），响应体 `{ "error": "<原因>" }`。 |
| `429` / `503` | 被限流。当前实际返回 `503` + `{ "error": "rate_limited" }`，建议退避重试。 |

---

### 2. 最新一天日报 `GET /api/public/daily`

> 返回**最新一天**的精编日报。

无参数，直接请求即可。返回结构是 [`DailyReport`](#dailyreport一份完整日报)。

#### 请求示例

```bash
curl "https://aihot.virxact.com/api/public/daily"
```

#### 响应示例（`200`）

> 演示数据。

```json
{
  "date": "2026-06-01",
  "generatedAt": "2026-06-01T23:00:00Z",
  "windowStart": "2026-06-01T00:00:00Z",
  "windowEnd": "2026-06-01T23:59:59Z",
  "lead": {
    "title": "今日要闻：推理模型集体上新",
    "leadParagraph": "今天最值得关注的是……"
  },
  "sections": [
    {
      "label": "模型发布/更新",
      "items": [
        {
          "title": "OpenAI 发布新一代推理模型",
          "summary": "在数学与代码任务上显著提升……",
          "sourceUrl": "https://openai.com/blog/...",
          "sourceName": "OpenAI Blog"
        }
      ]
    }
  ],
  "flashes": [
    {
      "title": "某公司宣布融资",
      "sourceName": "TechCrunch",
      "sourceUrl": "https://techcrunch.com/...",
      "publishedAt": "2026-06-01T15:00:00Z"
    }
  ]
}
```

#### 可能的状态码

| 状态码 | 含义 |
|---|---|
| `200` | 成功。 |
| `404` | 暂无可用日报。 |
| `429` / `503` | 被限流（实际 `503`），建议退避重试。 |

---

### 3. 指定日期日报 `GET /api/public/daily/{date}`

> 返回**某一天**的日报。和上一个接口结构相同，只是日期由你指定。

#### path 参数

| 参数 | 位置 | 必填 | 格式 | 示例 | 说明 |
|---|---|---|---|---|---|
| `date` | 路径 | 是 | `YYYY-MM-DD` | `2026-05-07` | 以 UTC 0 点为基准的日期 |

#### 请求示例

```bash
curl "https://aihot.virxact.com/api/public/daily/2026-05-07"
```

#### 响应

成功时结构与 [`/api/public/daily`](#2-最新一天日报-get-apipublicdaily) 完全相同
（[`DailyReport`](#dailyreport一份完整日报)）。

#### 可能的状态码

| 状态码 | 含义 |
|---|---|
| `200` | 成功。 |
| `400` | 日期格式不对（不是 `YYYY-MM-DD`）。 |
| `404` | 该日没有日报。 |
| `429` / `503` | 被限流（实际 `503`），建议退避重试。 |

---

### 4. 日报索引 `GET /api/public/dailies`

> 返回最近 N 天日报的**目录索引**——只给"封面信息"（日期、生成时间、导语），
> **不含正文**。适合用来渲染"历史日报列表"，用户点某一天再去调
> [`/api/public/daily/{date}`](#3-指定日期日报-get-apipublicdailydate) 拿正文。

返回结构是 [`DailyEntries`](#dailyentries日报索引列表)。

#### query 参数

| 参数 | 类型 | 必填 | 默认 | 范围 | 说明 |
|---|---|---|---|---|---|
| `take` | integer | 否 | `30` | `1 ~ 180` | 返回最近几天的索引。必须是严格整数；`1.5` / `1e2` / `abc` 等非整数或越界 → `400`。 |

#### 请求示例

```bash
# 最近 30 天（默认）
curl "https://aihot.virxact.com/api/public/dailies"

# 最近 7 天
curl "https://aihot.virxact.com/api/public/dailies?take=7"
```

#### 响应示例（`200`）

> 演示数据。

```json
{
  "count": 2,
  "items": [
    {
      "date": "2026-06-01",
      "generatedAt": "2026-06-01T23:00:00Z",
      "leadTitle": "今日要闻：推理模型集体上新",
      "leadParagraph": "今天最值得关注的是……"
    },
    {
      "date": "2026-05-31",
      "generatedAt": "2026-05-31T23:00:00Z",
      "leadTitle": null,
      "leadParagraph": null
    }
  ]
}
```

#### 可能的状态码

| 状态码 | 含义 |
|---|---|
| `200` | 成功。 |
| `400` | 参数不合法（`take` 非整数 / 越界）。 |
| `429` / `503` | 被限流（实际 `503`），建议退避重试。 |

---

## 六、数据结构（响应里每个字段的含义）

下面把响应 JSON 里每个对象拆开讲清楚。**"必填"列指的是该字段在响应里一定会出现**；
标 `可空` 表示这个字段可能是 `null`（空值）。

### `Item`（一条 AI 资讯）

一条内容条目，只暴露用户在浏览器能看到的字段，**不暴露**内部评分、AI 标签、分类编号等机制。

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `id` | string | ✅ | 条目稳定唯一 id，可用于追溯/去重。 |
| `title` | string | ✅ | 显示标题（以中文为主；没有中译时回落为原文标题）。 |
| `title_en` | string \| null | | 原文标题。**仅当它与 `title` 不同时才出现**，否则为 `null`。 |
| `url` | string(URL) | ✅ | 原文链接。 |
| `source` | string | ✅ | 来源名，如 `"OpenAI Blog"`、`"Anthropic 推特"`、`"X：Berry Xia (@berry_xia)"`。**始终是字符串**，当 string 渲染即可。 |
| `publishedAt` | string(日期时间) \| null | | 发布时间（ISO 格式）。可能为 `null`。 |
| `summary` | string \| null | | 中文摘要，可能为 `null`。 |
| `category` | string \| null | | 分类 slug，取值见[分类对照表](#七分类对照表)，可能为 `null`。 |

> ⚠️ **新老接口的坑**：本接口 `/items` 的 `source` 是**字符串**。
> 而老接口 `/api/public/feed`（给网页 SSR 翻页用）的 `source` 是**对象**
> （`{id, name, kind}`）——字段名一样但类型不同。**别把两个接口混用。**
> 二次开发请优先用 `/items`。

### `ItemList`（`/items` 的整体响应）

| 字段 | 类型 | 说明 |
|---|---|---|
| `count` | integer | 本次返回的条目数量。 |
| `hasNext` | boolean | 是否还有下一页。`true` 表示还能继续翻。 |
| `nextCursor` | string \| null | 下一页的游标。原样作为下次请求的 `cursor` 参数。到底了为 `null`。 |
| `items` | `Item[]` | 条目数组，每个元素是一个 [`Item`](#item一条-ai-资讯)。 |

### `DailyReport`（一份完整日报）

`/api/public/daily` 和 `/api/public/daily/{date}` 都返回这个结构。

| 字段 | 类型 | 说明 |
|---|---|---|
| `date` | string | 日报日期，如 `"2026-05-07"`。 |
| `generatedAt` | string(日期时间) | 这份日报是什么时候生成的。 |
| `windowStart` | string(日期时间) | 这份日报覆盖的时间窗起点。 |
| `windowEnd` | string(日期时间) | 这份日报覆盖的时间窗终点。 |
| `lead` | object \| null | 头条/导语，可能为 `null`。含 `title`（标题）和 `leadParagraph`（导语段落）。 |
| `sections` | `DailyReportSection[]` | 分栏内容（按分类编排），每个元素是一个 [`DailyReportSection`](#dailyreportsection日报里的一个分栏)。 |
| `flashes` | `DailyReportFlash[]` | 快讯列表，每个元素是一个 [`DailyReportFlash`](#dailyreportflash日报里的一条快讯)。 |

### `DailyReportSection`（日报里的一个分栏）

| 字段 | 类型 | 说明 |
|---|---|---|
| `label` | string | 分栏的中文标题，如 `"模型发布/更新"`。 |
| `items` | object[] | 该栏下的条目，每个含 `title`、`summary`、`sourceUrl`、`sourceName`。 |

> 注意：日报里 section 条目的字段（`sourceUrl` / `sourceName`）和 `/items` 接口里
> 单条 `Item` 的字段（`url` / `source`）命名不同，别搞混。

### `DailyReportFlash`（日报里的一条快讯）

| 字段 | 类型 | 说明 |
|---|---|---|
| `title` | string | 快讯标题。 |
| `sourceName` | string | 来源名。 |
| `sourceUrl` | string(URL) | 来源链接。 |
| `publishedAt` | string(日期时间) | 发布时间。 |

### `DailyEntries`（日报索引列表）

`/api/public/dailies` 返回这个结构。

| 字段 | 类型 | 说明 |
|---|---|---|
| `count` | integer | 索引条数。 |
| `items` | object[] | 索引数组，每个元素字段见下表。 |

每个索引项（注意：**不含正文**，正文要去 `/daily/{date}` 拿）：

| 字段 | 类型 | 说明 |
|---|---|---|
| `date` | string | 日期。 |
| `generatedAt` | string(日期时间) | 该期日报生成时间。 |
| `leadTitle` | string \| null | 当期导语标题（没有则 `null`）。 |
| `leadParagraph` | string \| null | 当期主编导语段落（若该期生成了 lead 才有；RSS `daily.xml` 也用它）。 |

---

## 七、分类对照表

`category` 字段在不同地方有两套叫法：`/items` 接口用**英文 slug**，
日报的 section `label` 用**中文**。对照如下：

| `/items` 的 `category`（英文 slug） | 日报 section 的 `label`（中文） |
|---|---|
| `ai-models` | 模型发布/更新 |
| `ai-products` | 产品发布/更新 |
| `industry` | 行业动态 |
| `paper` | 论文研究 |
| `tip` | 技巧与观点 |

---

## 八、常见疑问 FAQ

**Q：我想做一个"信息流"列表页，调哪个接口？**
A：`/api/public/items`。默认就是精选（`selected`），用 `nextCursor` 翻页加载更多。

**Q：我想做"今日日报"页？**
A：`/api/public/daily`。要看历史某天用 `/api/public/daily/{date}`；
要做"历史日报列表"用 `/api/public/dailies` 拿索引，点进去再拿正文。

**Q：为什么有些条目在 `selected` 里看不到？**
A：被精选规则过滤了（重复、公众号爆文、同事件次要条目、未被选中、相关性低等）。
想要更全的池子就传 `mode=all`。

**Q：`since` 为什么拿不到一个月前的数据？**
A：`/items` 只开放最近 7 天，这是服务器硬限制。要更早的历史去查日报存档接口。

**Q：客户端定时刷新怎么省电省流量？**
A：用 [ETag / 304](#34-etag--304缓存省流量神器)。存好每种参数组合的 ETag，
请求时带 `If-None-Match`，没变化就拿到 `304`，直接用本地缓存。

**Q：被限流（429/503）了怎么办？**
A：退避 1~2 秒再重试；连续翻页时每页之间留 200ms 间隔、串行调用，不要并发猛刷。

**Q：`source` 到底是字符串还是对象？**
A：本接口 `/items` 里**永远是字符串**。只有老接口 `/feed` 才是对象，别混用。

---

*本说明文档随 `openapi.yaml` 一同维护；如发现不一致，以 `openapi.yaml` 为准。*
