# minecraft-ai-build
many mods and buildings

## 下载 mod

打开本页右侧的 **Releases**（或直接访问 https://github.com/henimadebtc-coder/minecraft-ai-build/releases ），
找到想要的 mod 和版本，点开后在 **Assets** 里下载 `.jar`，放进 Minecraft 26.3 Fabric 的 `mods` 文件夹（需要 Fabric API）。

| Mod | 说明 |
| --- | --- |
| 安缦建材 Aman Build（`amanbuild-v…`） | 日式极简建筑方块 |
| 巨构 Megastructure（`megastructure-v…`） | 异星草原 + 程序化组合的巨型建筑，可作独立维度或世界类型 |
| 战场复原 Battle Restore（`battlerestore-v…`） | 圈起一片城区，打坏后停火一段时间自动长回原样；还有气象站，给一片区域单独定天气和季节（秋叶、下雪、浓雾、沙尘暴）；还有防刷怪装置，让一片区域不再自然刷怪。有 26.3 Fabric 和 1.20.1 Forge 两个文件，[说明](https://github.com/henimadebtc-coder/minecraft-ai-build/blob/battlerestore/battlerestore/README.md) |
| 安缦都市 Aman City（`amancity-forge-1.20.1-v…`，**1.20.1 Forge**） | 世界里自动生成能走进去的城市和乡村，见下 |

每次代码更新后，GitHub 会自动重新编译并更新对应版本的 Release。

## 安缦都市 0.5（1.20.1 Forge）

![新版城市](docs/previews/5_新版城市.jpg)
![河流、街道、地铁、夜景](docs/previews/6_河流街道地铁夜景.jpg)
![装了 TaCZ 的警察和士兵](docs/previews/8_警察士兵用枪.jpg)

- 四种文化（日式、北欧、港式、中式）× 三种布局（环形、方形、依山），路网每座城不一样，有弯曲的河、斜向林荫大道和副中心。
- 楼能上去：塔楼有楼梯和电梯，临街楼有电梯。踩在**电梯**方块上，**跳跃上楼，潜行下楼**。
- **地铁**：站台箱子里有矿车，放到停车的那节轨道上，坐进去，按黄线上的按钮发车。依山城没有地铁。
- 方形城的内外环**高架有匝道**，能从地面开上去。
- **警察和士兵用枪**：装了 [TaCZ 永恒枪械工坊：零](https://modrinth.com/mod/timeless-and-classics-zero) 就自动拿枪打怪，没装就还是剑和弓。不会伤到玩家、市民、村民和宠物，也不会打碎玻璃。旧存档读档后自动换装。
- `/amancity city` 列出最近的城市，`/amancity village` 列出最近的乡村。只在新生成的区块里出现。
- 装了方块小镇（yuushya）会用它的家具、招牌和汽车；没装会换成原版方块。
