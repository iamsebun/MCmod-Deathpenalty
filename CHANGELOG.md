# 更新日志

版本号遵循 `MAJOR.MINOR.PATCH`，`0.x` 为开发期。

## [0.3.4]

- 替换 Forge 模组列表图标，更新模组简介。
- 更新圣灵祝福物品贴图和意志薄弱、死亡祖咒、圣灵祝福的状态效果图标。圣灵祝福物品继续使用原版附魔流光。

## [0.3.3] - 2026-12-01

- 以 0.2.0 源码为基线落实 [NEXT.md](NEXT.md) 的需求，沿用 `deathpenalty` 的模组与注册 ID。
- 三个等级在饱食度首次恢复到 20 点后开始 30 秒在线判定。玩家或生物造成的实际伤害会使本轮失败，环境伤害照常结算。通过后解除锁血，剩余效果照常生效。
- 激活信标范围内重生时，只免除本轮诅咒施加的虚弱和挖掘疲劳。修改 I / III 级反胃时长及 II / III 级饥饿等级。
- 旧版 `curse.mercy_on_full_hunger`、`curse.mercy_seconds` 和 `curse.beacon_mitigation` 不再控制本版机制。
- 更新模组简介、中文效果名和 HUD。适用 Minecraft 1.20.1、Forge 47.3.0 和 Java 17，沿用 GPL-3.0。

## [0.3.1] - 2026-12-01

### 变更

- 许可证由 *All Rights Reserved* 改为 **GPL-3.0**（仓库新增 [LICENSE](LICENSE)，README 补充许可证章节）
- `mods.toml` 的 `authors` 字段补全为：Lokonana、SanhuaShinian、DSH、CodeX
- 仓库补齐 [NEXT.md](NEXT.md)（0.4.0 计划）与 [HANDOFF.md](HANDOFF.md)（交接文档）

### 兼容性

本版**无任何玩法改动**，仅元数据与仓库整理。存档、配置、物品 ID、配方全部兼容 0.3.0，可原地替换 jar。

## [0.3.0] - 2026-11-30

### 新增

- 饱食度回满后 30 秒内不受攻击，可获得免伤窗口
- 重生点位于激活信标范围内时，死亡惩罚减轻

> 0.1.0 / 0.2.0 未单独记录，详见 [README.md](README.md) 与 `build/libs/` 下的历史 jar。
