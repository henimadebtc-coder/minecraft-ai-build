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

## 安缦都市 0.6（1.20.1 Forge）

![工业园航拍](docs/previews/10_工业园航拍.jpg)
![游戏里的电梯、核电站、移相器、食物银行](docs/previews/9_电梯_核电站_反物质研究所.jpg)

**城市**

- 四种文化（日式、北欧、港式、中式）× 三种布局（环形、方形、依山）。城市边界不再是圆的：沿着主路往外长，绕开海湾、湖和陡坡。
- **每套房都能住**：客厅、厨房、卧室、卫生间分开，有床、灶台、柜子、桌椅；每层都有楼梯。家具用原版方块，装了方块小镇（yuushya）会自动换成它的家具，不需要别的家具 mod。
- **电梯**：按门边的按钮，轿厢开过来，门滑开；走进去选楼层。中途会停下来接人。旧存档里的老电梯方块还能用（跳上楼、蹲下楼）。
- **食物银行**：每座城都有，右键里面的志愿者免费领饭，约 5 分钟一次，快饿死时 30 秒一次。蹲着拿食物右键可以捐。城里还有菜市场、温室、社区菜地、十层的垂直农场。
- 进城会提示食物银行和工业园在哪，`/amancity guide` 随时再看。
- **地铁**、方形城的**高架匝道**、**警察和士兵**（装了 [TaCZ](https://modrinth.com/mod/timeless-and-classics-zero) 就用枪）和以前一样。

**工业园**（每座城市郊外一个，460 × 400 格，有公路连到城里，`/amancity industry` 查坐标）

- **核电站**：蓝光水池反应堆大厅，三层回廊、跨水池的铁桥、水下玻璃长廊、控制室；安全壳、汽轮机厂房、三座冒汽的冷却塔、开关站。
- **反物质研究所**：地面是黑色立方体、机库和雷达；坐电梯到地下 44 格，是一圈能走的对撞机隧道，中间是探测器和超临界移相器。
- 聚变馆、化工厂、矿石处理厂、仓库、风机、光伏，和一个免费的职工食堂。
- 装了 Mekanism 和 Mekanism Generators，里面的裂变反应堆、聚变反应堆、工业涡轮、感应矩阵、热力蒸馏塔、超临界移相器都是**真的多方块结构**，自动成型；没有装燃料，不会爆也没有辐射，想用要自己接管道。没装 Mekanism 就是模型。

**指令**：`/amancity city`、`village`、`guide`、`industry`；管理员另有 `/amancity build <建筑>`、`/amancity npc <职业>`。

只在新生成的区块里出现。0.5 的存档可以直接升级，但已经生成过的地方不会变，新旧交界处会接不上。
