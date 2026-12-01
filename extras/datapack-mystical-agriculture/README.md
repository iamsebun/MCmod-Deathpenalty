# 神秘农业 · 活化水晶碎片转换配方

**效果**：工作台无序合成，`1 × 紫水晶碎片（minecraft:amethyst_shard）` → `9 × 活化水晶碎片（mysticalagriculture:prosperity_shard）`。

- 目标模组：Mystical Agriculture 7.0.23（`[神秘农业] MysticalAgriculture-1.20.1-7.0.23.jar`）
- 物品 id 由模组自带的 `assets/mysticalagriculture/lang/zh_cn.json` 反查确认：`item.mysticalagriculture.prosperity_shard = 活化水晶碎片`
- 配方 id：`mysticalagriculture:prosperity_shard_from_amethyst`（模组自带的是 `prosperity_shard_smelted`，不冲突、不覆盖任何原配方）

## 装到哪里

单人存档：
```
D:\Minecraft\GameVersion\种地休闲\.minecraft\versions\1.20.1种地休闲\saves\<你的世界>\datapacks\
```
把整个 `datapack-mystical-agriculture` 文件夹（或解压后的 zip）丢进去，进游戏 `/reload`，
再用 `/datapack list` 确认它在 enabled 列表里。

服务器：`<服务端目录>/world/datapacks/`。

## 校验

- `1 × 紫水晶碎片`：无序合成摆 1 格即可（不需要摆形状）。
- 想验证是否生效：`/recipe give @s mysticalagriculture:prosperity_shard_from_amethyst`，
  然后打开配方书（合成界面右侧的书本按钮）搜「活化水晶碎片」。

## 提醒：这是很强的加速

紫水晶在 1.20.1 里可以从紫水晶洞大量获取（也能用苔藓/紫水晶母岩刷），1:9 等于把活化水晶碎片的获取难度
从「Y≤50 挖矿/种精华」降到「农场化」。如果想温和一点，把这些数字任选其一改掉即可（改 `count` 或 `ingredients`）：

| 方案 | 写法 |
| --- | --- |
| 1 紫水晶碎片 → 1 活化水晶碎片 | `"count": 1` |
| 4 紫水晶碎片 → 4 活化水晶碎片 | ingredients 写 4 个 `minecraft:amethyst_shard`，`"count": 4` |
| 紫水晶块（9 个碎片）→ 9 活化水晶碎片 | `"item": "minecraft:amethyst_block"`，`"count": 9` |
