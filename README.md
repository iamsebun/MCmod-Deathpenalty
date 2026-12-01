# 死亡祖咒

加强死亡惩罚的效果，提高死亡成本，平衡整合包体验的同时增加多模组情况下食物的消耗。

**版本 0.3.4** · Minecraft 1.20.1 · Forge 47.3.0 · Java 17

## 安装

下载 `deathpenalty-0.3.4.jar`，放进 Minecraft 实例的 `mods/` 目录。联机时，服务器和所有客户端都需要安装同一版本。[下载 JAR](https://github.com/iamsebun/MCmod-Deathpenalty/releases/download/v0.3.4/deathpenalty-0.3.4.jar)

0.3.4 更新了模组图标、圣灵祝福物品贴图和三个状态效果图标。圣灵祝福物品采用带 3 像素描边的下界之星造型，保留动态流光。[版本记录](CHANGELOG.md)

## 死亡祖咒

每位玩家在存档中的第一次死亡享有豁免，第二次死亡从 I 级开始。之后每次计入惩罚的死亡都会重新开始默认 60 分钟的累计窗口，并将惩罚提高一级，最高 III 级。距上次计入的死亡超过窗口后，再次死亡从 I 级开始。

| 等级 | 窗口内计入的死亡 | 诅咒时长 | 重生后锁血上限 | 负面效果 |
| --- | --- | --- | --- | --- |
| I | 第 1 次 | 3 分钟 | 10 点（5 颗心） | 饥饿 I 3 分钟，缓慢 I、虚弱 I 和挖掘疲劳 I 各 60 秒，反胃 8 秒 |
| II | 第 2 次 | 5 分钟 | 5 点（2.5 颗心） | 饥饿 III 5 分钟，缓慢 I、虚弱 I 和挖掘疲劳 I 各 90 秒，反胃 5 秒 |
| III | 第 3 次及以后 | 10 分钟 | 2 点（1 颗心） | 饥饿 IV 5 分钟，缓慢 II、虚弱 II 和挖掘疲劳 III 各 90 秒，反胃 15 秒，并附加意志薄弱 |

- **饱食度与锁血。** 三个等级重生时的饱食度均降至 4 点，可以通过进食恢复。锁血限制可恢复的生命值，受到伤害时仍会掉血。
- **提前解除锁血。** 本轮首次吃到 20 点饱食度时，开始一次 30 秒在线判定。期间受到玩家或生物造成的实际伤害（含归属于它们的投射物），判定失败，本轮机会用尽。摔落等环境伤害照常结算，判定继续。退出游戏会暂停判定，本轮诅咒仍有效时，重登可继续。通过后恢复正常回血，剩余诅咒效果照原时长生效。
- **信标减免。** 实际重生点在激活信标的原版作用范围内时，免除本轮诅咒施加的虚弱和挖掘疲劳。锁血、饱食度和其他效果照常结算。
- **牛奶。** 诅咒和意志薄弱被牛奶清除后会很快补回。可以等待到期，或投掷圣灵祝福净化。

### 意志薄弱

首次触发 III 级诅咒时获得意志薄弱 I，默认持续 60 分钟。期间每次计入惩罚的死亡都会提高一级并刷新时长。I 至 V 级的生命上限依次为原来的 **75%、50%、25%、15%、10%**。意志薄弱可在本轮诅咒到期后继续生效。

## 圣灵祝福

右键投掷圣灵祝福，命中方块或实体时，立即检查同一维度内水平半径 5 格的所有存活玩家，高度不限。随后在命中位置显示约 3 秒的粒子阵。

| 命中范围内的玩家 | 获得的效果 |
| --- | --- |
| 有死亡祖咒、意志薄弱或连续死亡记录 | 净化当前诅咒和意志薄弱，并默认清空连续死亡记录 |
| 无上述状态或记录 | 获得 1 小时圣灵庇护，可赦免一次应计入惩罚的死亡。赦免会消耗庇护，当次死亡跳过惩罚与累计 |

**获取方式**

- 远古城市宝箱默认有 15% 的概率提供 1–2 个圣灵祝福。
- 按下表在工作台有序合成，每次产出 1 个。

| 左 | 中 | 右 |
| --- | --- | --- |
| 金锭 | 下界之星 | 金锭 |
| 钻石 | 回响碎片 | 钻石 |
| 留空 | 金锭 | 留空 |

物品 ID 为 `deathpenalty:spirit_blessing`。可用 `/give @s deathpenalty:spirit_blessing 1` 获取。

## HUD 和状态效果

诅咒期间，快捷栏上方会显示红底的 `死亡祖咒 II · 4:37` 一类倒计时。获得庇护时会显示金底的 `圣灵庇护 · 57:49` 一类倒计时。

| 状态效果 | 注册 ID |
| --- | --- |
| 死亡祖咒 | `deathpenalty:death_penalty` |
| 意志薄弱 | `deathpenalty:fragile_will` |
| 圣灵祝福 | `deathpenalty:spirit_blessing` |

## 配置与命令

首次启动后可在实例或服务器的 `config/deathpenalty-common.toml` 中找到配置。调整自己看到的 HUD 时，修改客户端实例中的对应配置。

| 配置键 | 默认值 | 用途 |
| --- | --- | --- |
| `general.enabled` | `true` | 控制新死亡惩罚和祝福宝箱战利品 |
| `general.chain_window_minutes` | `60` | 连续死亡窗口和意志薄弱时长，单位为分钟 |
| `general.reset_chain_on_blessing` | `true` | 净化时重置连续死亡记录 |
| `blessing.radius` | `5` | 圣灵祝福的水平作用半径，单位为格 |
| `blessing.loot_chance_percent` | `15` | 圣灵祝福在远古城市宝箱中的出现概率，设为 `0` 可关闭 |
| `blessing.max_per_chest` | `2` | 单个宝箱的祝福数量上限 |
| `hud.enabled` | `true` | 显示诅咒和庇护倒计时 |
| `hud.x_offset` | `0` | HUD 水平偏移，正值向右 |
| `hud.y_offset` | `0` | HUD 垂直偏移，正值向下 |

`/deathpenalty` 命令需要 2 级权限。

| 命令 | 用途 |
| --- | --- |
| `/deathpenalty status` | 查看执行者的诅咒等级、倒计时、死亡累计和祝福状态 |
| `/deathpenalty apply <等级>` | 对执行者施加指定等级的诅咒，等级可填 `1`、`2` 或 `3` |
| `/deathpenalty reset` | 清除执行者的死亡祖咒、意志薄弱和死亡累计，并恢复首次死亡豁免 |
| `/deathpenalty firstdeath` | 恢复执行者的首次死亡豁免 |
| `/deathpenalty hud` | 查看当前配置中的 HUD 偏移 |
| `/deathpenalty hud <x> <y>` | 修改 HUD 偏移，单位为像素 |
| `/deathpenalty hud reset` | 将 HUD 偏移恢复为默认值 |

## 整合包与开发

可用数据包调整圣灵祝福的配方。仓库提供了两份供整合包参考的示例。[自定义配方](extras/datapack-example/) · [神秘农业配方](extras/datapack-mystical-agriculture/)

使用 JDK 17 和仓库内的 Gradle Wrapper。以下命令适用于 Windows。

```powershell
.\gradlew.bat build
.\gradlew.bat runGameTestServer
```

Linux 和 macOS 使用 `./gradlew` 执行相同的任务。构建产物位于 `build/libs/deathpenalty-0.3.4.jar`。0.3.4 的 21 项 Forge GameTest 已通过。

修改 Forge 模组名或简介时，`src/main/resources/META-INF/mods.toml` 中的中文沿用双反斜杠形式的 Unicode 转义，如 `\\u6b7b`。Gradle 处理资源后，TOML 解析器会负责解码。物品和效果的翻译使用 `src/main/resources/assets/deathpenalty/lang/` 下的 UTF-8 JSON 文件。

## 作者与许可证

作者为 Lokonana、SanhuaShinian、DSH、CodeX。本项目采用 GPL-3.0 许可证。[许可证全文](LICENSE)
