# 交接文档 · 死亡祖咒（deathpenalty）

> 以下为 0.3.1 的历史交接。0.3.3 的构建方式、当前玩法和变更见 [README](README.md) 与 [更新日志](CHANGELOG.md)。

> 最后更新：2026-12-01　当前版本 **0.3.1**　状态：**可构建、20/20 GameTest 通过、jar 已产出**
> 工程目录：`C:\Users\Lokonana\mcstudio\mod-202611241517`（工程 id `mod-202611241517`）

---

## 1. 一句话说明

Forge 1.20.1 的死亡惩罚模组：存档内**第一次死亡完全豁免**，之后 1 小时内连续死亡会触发逐级加重的**死亡诅咒**（锁血 + 扣饥饿 + 一串 debuff），牛奶解不掉，只能用投掷物「圣灵祝福」净化；诅咒期间吃满饱食度可换 30 秒免伤，重生点落在信标范围内则 debuff 全免但仍扣血扣饥饿。

## 2. 快速上手

```bash
# 构建（产物 build/libs/deathpenalty-0.3.1.jar）
./gradlew build

# 全部 GameTest（20 个用例，约 30–40 秒）
./gradlew runGameTestServer

# 起开发客户端
./gradlew runClient
```

- **JDK 17 是硬要求**：`gradle.properties` 里写死了 `org.gradle.java.home=C:/Users/Lokonana/AppData/Local/mcstudio-toolchain/jdk-17.0.21.1+2`（本机另有 JDK 21，Gradle 8.1.1 + ForgeGradle 6 用 17 最稳）。
- Gradle wrapper 已生成（8.1.1）。若换机器需要重新 `gradle wrapper`，别删 `gradlew`。
- 网络差时首次构建要拉几百 MB 依赖；`gradle.properties` 顶部那两个 `HttpURLConnection` 超时属性是防「ForgeGradle 探测 maven 无限阻塞」的，别删。

## 3. 元信息

| 项 | 值 |
| --- | --- |
| modId | `deathpenalty`（**故意不改**，保证旧存档/旧物品不失效） |
| 显示名 | 死亡祖咒 |
| 版本 | 0.3.1 |
| 作者 | Lokonana、SanhuaShinian、DSH、CodeX |
| 平台 | Minecraft 1.20.1 / Forge 47.3.0 / Java 17 |
| 包名 | `com.example.deathpenalty` |
| 前置依赖 | 无（只依赖 forge 与 minecraft，均 `side="BOTH"`） |
| 联机 | 必须**双端同版本**安装 |

### 注册 id
| 内容 | id |
| --- | --- |
| 物品「圣灵祝福」 | `deathpenalty:spirit_blessing` |
| 投掷实体（同名） | `deathpenalty:spirit_blessing` |
| 效果·死亡诅咒（HUD/物品栏可见） | `deathpenalty:death_penalty` |
| 效果·意志薄弱 | `deathpenalty:fragile_will` |
| 效果·圣灵祝福 | `deathpenalty:spirit_blessing` |
| 远古城市战利品池 | `deathpenalty_blessing`（注入 `minecraft:chests/ancient_city`，15%、1–2 个） |
| 配置文件 | `config/deathpenalty-common.toml` |

## 4. 代码地图

```
src/main/java/com/example/deathpenalty/
├── Deathpenalty.java            入口：注册三个 DeferredRegister + 配置
├── Config.java                  ForgeConfigSpec；setHudOffset() 会把值写回 toml
├── logic/
│   ├── DeathPenaltyHandler.java ★核心：死亡计数、惩罚施加、锁血、免伤、赦免、NBT 持久化
│   ├── BeaconMercy.java         信标范围判定（扫玩家周边 4 区块的 block entity）
│   └── HudLayout.java           纯计算：罗马数字 / 倒计时格式 / HUD 锚点（可单测）
├── effect/                      三个 MobEffect（本体不做事，只承载时长/等级给客户端看）
├── item/SpiritBlessingItem.java 投掷 + tooltip
├── entity/SpiritBlessingEntity.java  落地 → 半径 5 一次性结算 + 3 秒粒子阵
├── client/
│   ├── PenaltyHudOverlay.java   物品栏上方红底/金底两行
│   ├── EffectTooltipHandler.java 效果 tooltip 描述（对物品 stack 直接 return）
│   └── ClientSetup.java         投掷物渲染器
├── command/DeathPenaltyCommands.java  /deathpenalty status|reset|firstdeath|apply|hud
├── loot/LootEvents.java         改 ancient_city 战利品表
├── registry/                    ModItems / ModEffects / ModEntities
└── gametest/DeathPenaltyGameTests.java  20 个用例（**不进发布 jar**）
```

资源：
- `assets/deathpenalty/lang/{zh_cn,en_us}.json` — 所有中文文案都在这里（UTF-8，不受系统字符集影响）
- `assets/deathpenalty/textures/mob_effect/{death_penalty,fragile_will,spirit_blessing}.png` — 借原版：凋零骷髅头 / 下界之星（=模组图标同款）/ 信标
- `data/deathpenalty/recipes/spirit_blessing.json` — 有序合成 `金锭/下界之星/金锭`、`钻石/回响碎片/钻石`、`空/金锭/空`
- `src/gametest/gameteststructures/deathpenaltygametests.empty.snbt` — GameTest 结构（**必须在世界目录**，见第 7 节）

## 5. 玩法规格（改数值就改这里和 `DeathPenaltyHandler`）

| 等级 | 触发 | 时长 | 锁血 | 饥饿 | 药水效果 |
| --- | --- | --- | --- | --- | --- |
| I | 1h 内第 1 次死亡 | 3min | 10 | 4 | 饥饿 I 3min；缓慢/虚弱/挖掘疲劳 I 各 1min；反胃 8s |
| II | 1h 内第 2 次死亡 | 5min | 5 | 4 | 饥饿 III 5min；缓慢/虚弱/挖掘疲劳 I 各 90s；反胃 10s |
| III | 1h 内第 3 次及以后 | 10min | 2 | 1 | 饥饿 IV 5min；缓慢 II/虚弱 II/挖掘疲劳 III 各 90s；反胃 15s；+1h 意志薄弱 |

- 存档第一次死亡：不计数、不计时、无效果（`dp_everDied`）。
- 每次死亡重置 1h 窗口；超窗则下次回到 I（`dp_lastDeath` / `dp_chain`）。
- **硬锁血**：不改 `max_health`，每 tick 把血量压回 10/5/2，任何治疗都无效，到期解锁。
- **牛奶无效**：五个 debuff 每 10 tick 补回（`ensureEffect`），只有圣灵祝福能清。
- **意志薄弱**：`MULTIPLY_TOTAL` 属性修饰器（UUID `7b1e5a2c-3f4d-4a91-9c6e-2d8b0f5a73c1`），I–V = 75/50/25/15/10%；意志薄弱期间每死一次 +1 级并刷新 1h。
- **免伤窗口**：诅咒期间饥饿值 19→20 时开 `curse.mercy_seconds`（默认 30s）窗口，窗口内**第一次伤害被取消**，同轮诅咒只给一次；没挨打则到期后可再吃满重新获得。
- **信标减伤**：重生点（床/锚，无则当前位置）落在激活信标半径 `等级×10+10` 内 → 五个 debuff 不施加，但锁血/饥饿/意志薄弱照旧。
- **圣灵祝福**：落地半径 5（水平，垂直不限）一次性结算所有玩家 → 清诅咒 + 清意志薄弱 + 重置 1h 累计；身上本来没诅咒则给 1h 效果「期间赦免一次死亡」（赦免时该次死亡不计数不计时）。

## 6. 配置与命令

`config/deathpenalty-common.toml`
| 键 | 默认 | 说明 |
| --- | --- | --- |
| `general.enabled` | true | 总开关 |
| `general.chain_window_minutes` | 60 | 连死窗口 |
| `general.reset_chain_on_blessing` | true | 圣灵祝福是否重置累计 |
| `blessing.radius` | 5 | 圣灵祝福半径 |
| `blessing.loot_chance_percent` | 15 | 远古城市概率 |
| `blessing.max_per_chest` | 2 | 每箱最多几个 |
| `curse.mercy_on_full_hunger` | true | 吃满给免伤 |
| `curse.mercy_seconds` | 30 | 免伤窗口秒数 |
| `curse.beacon_mitigation` | true | 信标减伤 |
| `hud.enabled` / `hud.x_offset` / `hud.y_offset` | true / 0 / 0 | HUD 开关与偏移（**x 正右，y 正下、负上**） |

命令（权限 2）：`/deathpenalty status` · `reset` · `firstdeath` · `apply <1-3>` · `hud` / `hud <x> <y>` / `hud reset`

## 7. 踩过的坑（踩过就别再踩）

1. **中文 mods.toml 必须写成双反斜杠转义** `displayName="\\u6b7b\\u4ea1\\u7956\\u5492"`。
   Gradle 的 `expand` 会把**单**反斜杠 `\uXXXX` 提前展开成 UTF-8 中文，而 Forge 读 `mods.toml` 用 **JVM 默认字符集**（中文 Windows = GBK）→ Mod 列表显示一排方块。双反斜杠让产物保持纯 ASCII，由 TOML 解析器解码，任何字符集都对。验证日志：`[NAMEDUMP-SIDE] side=CLIENT len=4 cps=U+6B7B U+4EA1 U+7956 U+5492 charset=GBK`。
2. **GameTest 结构只认世界目录里的 `.snbt`**：放 `data/<ns>/structures/*.nbt` 会走 `NbtIo.readCompressed` 并报 `EOFException`。现方案：`src/gametest/gameteststructures/*.snbt`，由 `build.gradle` 在 `runGameTestServer` 前 `doFirst` 复制到 `run/world/gameteststructures/`。
3. **模板名会被加小写类名前缀**：`@GameTest` 写 `template = "empty"`，实际找 `deathpenaltygametests.empty.snbt`。所以临时探针测试方法要写在 `DeathPenaltyGameTests` 里，单独建类会找不到结构并崩服。
4. **`mcstudio_game` 探针不可用**（工作区缺 `probe-mod`，插件里硬编码了路径）。真机验收只能自己起 `runClient` + 截屏脚本。另外这个 dev 客户端**跑到一半键盘输入会整体失灵**（T/E/回车无反应，F1/F5/ESC 正常）→ 需要输入命令的验证尽量放 GameTest，或重启客户端。
5. **跑 GameTest 前先关客户端**：客户端占着 `run/logs/latest.log`，`runGameTestServer` 会失败。

## 8. 测试现状（唯一可信证据）

```
========= 20 GAME TESTS COMPLETE ======================
All 20 required tests passed :)
BUILD SUCCESSFUL
```

覆盖：三档数值（含饥饿 III/IV、反胃 8/10/15s）、硬锁血+牛奶无效、到期解锁、连死升级、窗口重置、意志薄弱叠加与倍率表、可见诅咒效果与牛奶后补回、圣灵祝福（消耗/赦免一次/无诅咒时给 1h）、HUD 布局计算、合成表注册、战利品池注入、**免伤窗口**、**信标减伤**、**信标范围几何**。

跑测试：`./gradlew runGameTestServer`，只读 `========= N GAME TESTS COMPLETE` 与 `failed!` 行。

## 9. 已知限制 / 未验证

1. **免伤窗口与信标减伤没有在真机里手动挨过刀**（那个客户端键盘失灵，没法 `/kill`），只有 GameTest。
2. 「圣灵祝福」的**效果图标在物品栏效果列不显示**（`showIcon()=true`、贴图在 atlas 里，仍不画）。功能正常，已用金底 HUD 行 `圣灵庇护 · mm:ss` 兜底，用户能看到状态。
3. 效果 tooltip 在那个 dev 客户端不渲染（连原版「饥饿」也不显示）→ 意志薄弱描述 `诅咒加深，灵魂虚弱。` 只做了文案写入 + 代码评审。
4. `docs/screenshots/` 四张截图是 **0.2.0 时期**的，界面文字还是「死亡惩罚」，数值也不同；0.3.0 没有重新截图。
5. 物品/效果图标全是原版素材（下界之星 / 凋零骷髅头 / 信标），美术待做。

## 10. 建议的下一步（按性价比排序）

1. 用真机跑一次完整流程：信标减伤（`/setblock` 摆信标）、免伤窗口（吃满再挨一刀）、赦免死亡 → 有截图后更新 `docs/screenshots/`。
2. 查「圣灵祝福效果图标不显示」：在 `PenaltyHudOverlay` 里能读到效果，说明数据层没问题，怀疑是 `MobEffect` 的 `getIcon()` 子类覆写或 `EffectRenderer` 缓存，值得单独开一条排查。
3. 若要做美术：替换 `textures/mob_effect/*.png` 与 `nether_star.png`（模组图标），文件名不变就不用改代码。
4. 想给整合包加配方：`extras/datapack-example/` 有现成模板（**必须放成 `saves/<存档>/datapacks/<包名>/` 子文件夹，且要重进世界才加载**，`/reload` 对新增包无效）。
5. 数值平衡：目前 I 级就有 3 分钟锁 10 血，偏重；若嫌过头，改 `DeathPenaltyHandler.lockHealth/effectTicks/amplifier` 即可，别忘同步 `DeathPenaltyGameTests` 的三档断言。

## 11. 产物位置

| 产物 | 路径 |
| --- | --- |
| 发布 jar | `build/libs/deathpenalty-0.3.1.jar`（50595 B，SHA256 `e243d857113e1f3f50184b8d992ba9fc1aec9c5897cbf26696af2721a2e2344f`） |
| 历史版本 | `build/libs/deathpenalty-0.1.0.jar`、`deathpenalty-0.2.0.jar`、`deathpenalty-0.3.0.jar` |
| 说明文档 | `README.md`（玩法/配置/维护注意） |
| 数据包模板 | `extras/datapack-example/`、`extras/datapack-mystical-agriculture/` |
| 截图 | `docs/screenshots/`（0.2.0 时期） |
