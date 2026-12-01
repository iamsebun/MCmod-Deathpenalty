# 自定义配方数据包（示例）

这个文件夹本身就是一个 1.20.1 数据包（datapack）：`pack.mcmeta` 在根目录，配方放在
`data/<命名空间>/recipes/<配方id>.json`。

## 装到哪里

- 单人/客户端存档：`saves/<世界名>/datapacks/` 放**整个文件夹**（或打包成的 .zip）
  - 你的 PCL 存档一般在 `D:\Minecraft\GameVersion\1.20.1种地休闲\.minecraft\versions\1.20.1种地休闲\saves\<世界名>\datapacks\`
- 服务器：`<服务端目录>/world/datapacks/`

放好后进游戏执行 `/reload`（单人也可以 `Esc → 对局域网开放` 后执行，或重进世界）。
用 `/datapack list` 确认它出现在「enabled」里。

## 已经包含的示例

| 文件 | 类型 | 说明 |
| --- | --- | --- |
| `data/deathpenalty/recipes/spirit_blessing_cheap.json` | `crafting_shaped`（有序） | 用更便宜的摆法合成 `deathpenalty:spirit_blessing` |
| `data/deathpenalty/recipes/spirit_blessing_shapeless.json` | `crafting_shapeless`（无序） | 同样产物的另一种写法 |

这两个示例都是「宽限版」配方，方便你测通流程；不想要就删掉对应的 json。

## 要点

1. `data/` 下面那一层是**命名空间**：写 `deathpenalty` 表示给死亡惩罚补配方，写 `minecraft` 表示覆盖/新增原版命名空间的配方。配方 id 由「命名空间 + 文件名」组成，**和原模组自带配方同名就会覆盖它**（例如 `data/deathpenalty/recipes/spirit_blessing.json` 会替换掉模组内置的那条）。
2. 物品 id 用注册名：模组物品是 `deathpenalty:spirit_blessing`，原版物品带 `minecraft:` 前缀。
3. `pack_format` 在 1.20.1 是 **15**。
4. 数据包配方只对「原版配方系统」生效；少数模组用代码动态注册配方（不在 `recipes/` 里），那种改不了，得用 KubeJS / CraftTweaker。
5. 改完不需要重启客户端，`/reload` 即可；配方书里要解锁后才会自动填格子（也可以 `/recipe give @s <配方id>`）。
