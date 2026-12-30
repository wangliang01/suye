# 素页（SuYe）— Agent 工作约定

免费、无广告的开源 Android 电子书阅读器。范围与决策见 `交接文件.md`，依据见 `2026-12-30-讨论记录.md`。

## 当前状态（2026-12-30）

- 已就绪：git + GitHub 公开仓库（wangliang01/suye）、Android Compose 骨架（书架空态页 + 导入 FAB 占位）、验证环境（AVD `suye_api33` + `.agent/skills/verify-suye`）。
- 下一步：按 `交接文件.md` 的「下一步」推进（Rust core + UniFFI → 排版分页 → v1 功能闭环 → 基准测试）。

## 技术基线

- 包名 `top.wlv587.suye`；Kotlin + Jetpack Compose；Rust core 走 UniFFI（待接入）
- AGP 9.5.3（内置 Kotlin，不再应用 kotlin-android 插件）/ Kotlin 2.2.10 / Compose BOM 2026.12.00 / Gradle 9.9.4
- compileSdk 37.2（`compileSdk { version = release(37) { minorApiLevel = 2 } }`）、minSdk 24、JDK 17
- 构建：`./gradlew :app:assembleDebug`
- 协议：AGPL-3.0

## 验证（改代码前后必看）

- 验证技能：`.agent/skills/verify-suye/SKILL.md`；功能地图：`.agent/skills/verify-suye/features/README.md`
- 一键驱动：`.agent/skills/verify-suye/scripts/suye-verify.sh <doctor|emulator-start|build|install|launch|wait-ui|dump-ui|screenshot|tap-id|tap-text|toast-text|evidence|cleanup>`
- 证据：`verification/evidence/<feature>/<run-id>/`；清理不删证据；未实现的功能不要写成已验证
- 验收硬指标（Q12）：冷启动 < 1s、阅读页 PSS < 150MB、翻页 60fps、APK < 20MB、打开 10MB TXT < 1s（release 构建、中端真机为准）
- UI 的稳定句柄用 Compose `testTag`（根节点已设 `testTagsAsResourceId = true`）

## UI 与设计

- UI 参考番茄小说（用户 2026-12-30 指示：做得不错）。
- 用设计/审美类 skill（如 frontend-design）对逻辑与 UI 做审核、验收，保证确实达到目标。

## 协作

- 用户不在时，需要确认的事项按推荐方案自主推进，并在汇报中写明所选方案（用户 2026-12-30 授权）。

## Agent skills

### Issue tracker

Issues and specs live in GitHub Issues (gh CLI). See `docs/agents/issue-tracker.md`.

### Triage labels

Default five canonical labels: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: `GLOSSARY.md` + `docs/adr/` at repo root. See `docs/agents/domain.md`.
