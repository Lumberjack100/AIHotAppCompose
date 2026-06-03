---
name: release
description: AI HOT Android App 版本发布技能。用于发布版本，更新 CHANGELOG.md 与 app/version.properties，生成简体中文 changelog，创建 Git 提交、Tag 并按需推送。当用户说"发布"、"release"、"新版本"、"bump version"、"打 tag"、"准备发布"时触发。
---

# AI HOT Android App Release Skill

## TL;DR

```bash
# 在 main 分支上
git tag -l "Tag_R_V*" --sort=-v:refname | head -5        # 查最近 tag
git log --no-merges --pretty="%H%x09%s" <last_tag>..HEAD  # 查变更
# → 确认版本号 → 更新 app/version.properties + CHANGELOG.md
git add app/version.properties CHANGELOG.md
git commit -m "chore(release): 发布 <new_version>"
git tag -a Tag_R_V<new_version> -m "Release <new_version>"
git push && git push origin Tag_R_V<new_version>
```

---

## 决策表

| 项 | 正式版 |
| --- | --- |
| 目标分支 | `main` |
| Changelog 文件 | `CHANGELOG.md` |
| 版本文件 | `app/version.properties` |
| Tag 前缀 | `Tag_R_V` |
| Commit 模板 | `chore(release): 发布 <ver>` |

---

## 使用原则

- 发布流程涉及分支切换、合并、提交、打 Tag、推送等高影响操作，**执行前必须明确确认**。
- 只用 `git add <白名单文件>` 提交，绝不用 `git add -A` / `git commit -a`，避免无关改动混入 release commit。
- 文件更新用最小且可审查的 Edit 操作完成；不依赖"不跟踪变更"的黑盒写法。
- 充分利用 Claude Code 能力（`AskUserQuestion` 用于结构化提问，`TaskCreate` 用于跟踪多步进度）。

---

## 阶段一：准备

### 1. 发布前检查

```bash
git branch --show-current
git status --short
```

- **工作区脏**：如果存在与发布无关的未提交改动，告知用户并等待确认（建议先 stash 或另行 commit）。
- **目标文件存在性**：确认以下四个文件都在：
  - `CHANGELOG.md`
  - `CHANGELOG.md`
  - `app/version.properties`
  - `app/preview_version.properties`
- **OpenSpec 未归档检查**：若 `openspec/changes/` 下存在已完成但未归档的 change，提示用户先运行 `/opsx:archive` 再发版（可跳过，但需用户确认）。

### 2. 分支处理

- 当前分支应为 `main`。如不在，询问是否切换，不要静默切换。
- 合并冲突未解决前，立即停止，不得继续生成版本或 Tag。

### 3. 读取当前版本号

版本号以版本文件为准。读取 `MAJOR_VERSION`、`MINOR_VERSION`、`PATCH_VERSION` 拼成当前版本。

例：

```properties
MAJOR_VERSION=5
MINOR_VERSION=9
PATCH_VERSION=0
```

得到当前版本 `5.9.0`。

**一致性检查**：读取 changelog 顶部最新版本，若与版本文件不一致，必须明确提示用户，未确认前不得打 Tag。

---

## 阶段二：生成

### 4. 推荐新版本号

先根据变更内容给出推荐，再让用户确认。推荐规则按优先级执行：

1. 存在破坏性变更 → `major`
2. 存在面向用户的新功能、新设备支持、新页面、新协议支持 → `minor`
3. 其他情况 → `patch`

**确认新版本号后，立即做两项前置校验再写文件**：

```bash
# 1. Tag 重复检测
git rev-parse "${TAG_PREFIX}<new_version>" >/dev/null 2>&1
# 如果命令成功（返回 0），说明 Tag 已存在，必须停止并报错

# 2. 版本倒退检测
# 新版本号必须 ≥ 旧版本号（按 SemVer 大小比较），否则停止并报错
```

只有两项都通过，才可以进入第 6 步。

允许用户选择：推荐版本号 / 其他标准语义化版本号（如 `5.9.1`、`6.0.0-rc.1`）。自定义版本号须符合 SemVer。

### 5. 更新版本文件

#### 5.1 更新 `MAJOR_VERSION` / `MINOR_VERSION` / `PATCH_VERSION`

从新版本号中提取前三段。若带预发布标识，只取 `major.minor.patch`。

例：`5.9.1-rc.1` → `5 / 9 / 1`

#### 5.2 更新 `VERSION_CODE`

规则：`yymmdd + 1 位递增序号`（共 7 位）

示例：

- 当天第一次发布：`2604301`
- 当天第二次发布：`2604302`

生成规则：

1. 取今天日期：`date "+%y%m%d"`（6 位）
2. 读取对应版本文件的旧 `VERSION_CODE`
3. 如果旧值前 6 位 == 今天，则最后 1 位 +1
4. 如果不是今天，则重置为 `1`
5. **如果同一天已经是第 9 次**（序号 = 9），发布第 10 次时必须停止并报错，不允许 8 位溢出（会踩到日期位）

更新时保留原文件的注释和字段顺序。

### 6. 生成简体中文 Changelog

#### 6.1 禁止输出英文分类标题（硬约束，最高优先级）

**绝不输出以下英文标题，无论 commit 内容是什么：**

- `Features` / `Bug Fixes` / `Documentation` / `Refactoring` / `Other Changes`
- `Chore` / `Performance` / `Tests`

#### 6.2 输出格式

```markdown
## 5.9.1 - 2026-05-08

### 新功能
- 新增用户认证模块

### 修复
- 修复连接池内存泄漏问题
```

规则：

- 标题格式固定为 `## {VERSION} - {YYYY-MM-DD}`
- 日期取系统本地日期：`date "+%Y-%m-%d"`（团队统一 GMT+8）
- 只保留有内容的分类，空分类不输出

#### 6.3 中文分类标题映射

| 场景 | 中文分类标题 |
| --- | --- |
| 新功能、新设备支持、新页面、新协议支持 | `新功能` |
| 问题修复、崩溃修复、兼容性修复 | `修复` |
| 代码结构调整但无明显用户功能变化 | `重构` |
| 文档、说明、开发指南更新 | `文档` |
| 测试补充或测试框架调整 | `测试` |
| 依赖升级、构建脚本、打包流程、CI 调整 | `构建` 或 `依赖` |
| 性能优化 | `性能优化` |
| 重大不兼容变化 | `破坏性变更` |

#### 6.4 变更范围

```bash
git log --no-merges --pretty=format:"%H%x09%s" <tag>..HEAD
git diff --name-only <tag>..HEAD
```

如果 commit subject 过于抽象，必须读取关键 diff 再写文案，不能只凭 subject 猜。

#### 6.5 文案质量规则

不要把提交信息原样贴进 changelog。必须先整理再写成自然中文：

- 去掉 `feat:`、`fix:` 等前缀和 scope 噪音
- 将英文 subject 改写成简体中文
- 多个相近提交合并为 1-3 条有信息量的说明
- 站在用户 / 测试同学视角描述结果，不要只描述代码动作

优先写法：

- `支持 E50 Pro 系列设备接入`
- `修复设备断连状态下无法进入系统配置的问题`

避免写法：

- `feat(device): support E50 Pro`
- `modify code`

### 7. 更新 Changelog 文件

将新条目插入 changelog 文件顶部：

- 如果文件以 `# Changelog` 开头，插在标题下方的第一个版本块之前
- 如果文件没有总标题，直接插到文件开头
- 如果顶部已存在同版本条目，更新该条目，不要重复插入

**旧条目原样保留，不重写历史**。

---

## 阶段三：落地

### 8. 检查变更

提交前至少检查以下 diff：

```bash
git diff -- <version_file> <changelog_file>
```

确认点：

- 版本号是否正确
- `VERSION_CODE` 是否按当天递增
- changelog 是否为简体中文，分类标题是否为中文
- 是否错误混入了无关改动


### 9. 提交

```bash
git add <version_file> <changelog_file>
git commit -m "chore(release): 发布 <new_version>"
```

**禁止** `git add -A`、`git add .`、`git commit -a`——避免无关文件混入。

### 10. 打 Tag

```bash
git tag -a ${TAG_PREFIX}<new_version> -m "Release <new_version>"
```

### 11. 推送（选择结束态）

**结束态一：完整发布**（功能验证完毕，立即对外）

```bash
git push
git push origin ${TAG_PREFIX}<new_version>
```

**结束态二：准备发布**（等待 CI / 人工审核后再推送）

- 仅完成 commit，不打 Tag，不推送
- 后续就绪后再执行 `git tag -a ...` + `git push`

执行推送前必须确认用户意图，不得静默推送。

---

## 故障处理

### 找不到匹配 Tag

- 回退到同前缀下最新 Tag
- 仍然没有，则以全部历史提交作为发布范围
- changelog 文案中不要伪造"自上次发布以来"的表述

### Changelog 历史风格不同（英文分类 / 按设备分类）

- 旧内容保持原样，不重写
- 本次新增条目使用简体中文格式
- 不要顺手重写整个历史 changelog

### 版本文件与 changelog 顶部版本不一致

- 明确提示用户：哪边是版本文件、哪边是 changelog
- 未确认前不打 Tag

### 合并冲突或工作区脏

- 立即停止自动发布
- 不得在不确定状态下继续改版本号或创建 Tag

### Tag 重复 / 版本倒退

- Tag 已存在：停止并报错，让用户确认是否需要换版本号或删除旧 Tag
- 版本倒退：停止并报错，展示旧版本号与新版本号，要求用户明确确认

---

## 最小检查清单

- 发布类型正确（预览版 / 正式版）
- 分支正确
- OpenSpec 未归档 change 已处理（或用户已确认跳过）
- 版本号正确，无倒退
- `VERSION_CODE` 正确（当天递增，≤9 次/天）
- Tag 不重复
- Changelog 为简体中文，分类标题为中文
- Tag 前缀正确（`Tag_R_V`）
- git add 仅含白名单文件
- 推送前已确认用户意图
