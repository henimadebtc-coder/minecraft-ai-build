# 安缦都市（amancity）交接说明

写给接手这个 mod 的人。更新于 2026-12-28，当前版本 **0.8.0**（1.20.1 Forge）。整个仓库的总说明在 [`AGENTS.md`](../AGENTS.md)。

## 用户是谁、要什么

- 用户说中文，基本不会编程，也不熟 GitHub。解释用大白话。成品**只放 GitHub Release**，不用再往桌面放。
- 他常常不在电脑前：细节自己定，做完在回复里说清楚定了什么。
- 朋友服玩 **1.20.1 Forge**。用户的审美要求高，参考过方块小镇作者的城镇、东京、北京、香港、咸阳的照片。
- 用户说过：城市设计放开手脚做，不用担心 token；做完上传 GitHub。
- 城里不要有怪物闹事；NPC 要有完整职业，并能自卫。

## 现在有什么

| 部分 | 位置 |
| --- | --- |
| 城市生成器（纯 Java，不依赖 Minecraft） | `city/core/src/main/java/com/henima/amancity/core/` |
| 检查和预览工具 | `city/core/test/`、`city/core/tools/` |
| Forge 1.20.1 外壳：世界生成、市民、电梯、指令、自检 | `forge-1.20.1/amancity/` |
| 电梯 | `LiftBlocks`（井道、厅门、按钮）、`LiftCar`（轿厢实体）、`Net`、`client/LiftScreen`、`client/LiftRenderer`；贴图和模型由 `tools/gen_lift.py` 生成 |
| 食物银行、进城提示、告示牌文字 | `CityLife` |
| NPC 用枪（TaCZ 可选联动） | `Guns`（配枪表，不碰 TaCZ）、`TaczGuns`（唯一引用 TaCZ 的类）、`GunAttackGoal`（打法） |
| 自动编译、自检、发布 | `.github/workflows/build-forge.yml`、`forge-1.20.1/amancity/test-server.sh`、`test-client.sh` |
| Mekanism 1.20.1 方块清单（给避难所用） | `docs/mekanism_1.20.1_blocks.txt` |

四种文化（jp、nordic、hk、cn）× 三种布局（RING、SQUARE、TERRAIN）。主要的类：

- `City`：路网、河、斜向大道、高架和匝道、分区、地标选址。`WorldPlan` 决定城市和乡村在世界哪里。
- `Fabric` 连续街墙；`Sky` 12 种异形塔楼；`HongKong`、`China`、`Houses`、`Modern`、`Civic`、`Landmarks`、`Temple`、`Rural` 各类建筑。
- `Outline`：城市的不规则边界。`Rooms`：户型和家具（`flat`、`storey`、`house`），家具只放在不挡路的地方。
- `Food`：食物银行、菜市场、温室、菜地、垂直农场。
- `Site`：工业园的选址、总图、公路；`Industry`：每个厂；`Plant`：钢桥、筒体等零件，以及 Mekanism 多方块结构的摆法。
- `Interior`：楼梯间 + 电梯（`core`、`lift`）和公共建筑的家具（`fit`）。`Metro`、`Street`、`Props`。
- `Registry`：每种建筑的名字，自检和预览都靠它。加新建筑要登记。

## 超一线城市：主世界里的平铺大都市（0.8.0）

| 类 | 管什么 |
| --- | --- |
| `Metropolis` | 总图。`find` 选址；构造函数按顺序算地形、城市范围、河、城区、地标、农田、地块、桥和高架和地铁。128×128 个 56 格的块，全部存在数组里，约 0.3–0.6 秒算完，之后不变 |
| `MetroDraw` | 逐区块画：铺平、河岸、海边步道、接回自然地形、桥、隧道、高架和匝道 |
| `Tube` | 地铁，每隔 6 条街一条线 |
| `Grand` `Airport` | 只有大都市才有的大地方，和城郊农田 |
| `Ground` | 每个城区的建筑表，和立体城共用前 10 种；10 以后只给大都市用 |
| `WorldPlan` | `metroNear`、`metroAt`、`metroTown`；大都市的 7168 格方框里不放普通城市和工业园，村庄只放在城外 |
| `Megas`（Forge） | 站务员的路线、`/amancity mega`、进城提示 |
| `Plans`（Forge） | `depth`：快速估计地形高度，每个点约 2 微秒，和准确值平均差 3 格，比 `getBaseHeight` 快一千倍 |

- **生成顺序**：大都市在区块的最后一步（`MetropolisFeature`，`top_layer_modification`）画，普通城市在长树之前画。大都市要是提前，野树会长到屋顶和跑道上。
- **块的状态** `st`：`SEA`、`WILD`、`HILL` 保持自然；`BUILT`、`FIELD`、`BANK` 铺平到 `G`。`column(x, z)` 返回地块编号或 `STREET`、`LANE`、`NATURE`、`OUT`。
- **新旧存档**：世界文件夹里的 `amancity_metropolis.txt` 写着 `near` 或 `far`。第一次加载时，如果世界还没初始化就写 `near`，否则写 `far`。不要改这个判断，否则旧存档会在玩家去过的地方冒出半座城。
- 改了 `Metropolis` 里任何随机数，已有存档里的城会在新旧区块之间错开。发布后要改总图，必须给旧世界留老算法，或者在发布说明里讲清楚。
- 动物用 `o.npc(x, y, z, "mob:panda")`。
- 离线工具：先把 `amancity-heights` 分支的 `heights-N.bin.gz` 解压成 `/tmp/ht/N.bin`（1280×1280 个点，每 16 格一个），然后 `java -cp /tmp/cc:/tmp/ct MetroRun plan 4 out.ppm` 出总图，`spots 4` 列地点，`seam 4 区块x 区块z 6` 查接缝，`time 4 x z n` 测速；`city/core/tools/metroview.sh` 出立体图；步行检查是 `MetroRun view 4 /tmp/mw x0 z0 x1 z1 28 320 1` 再 `Walk /tmp/mw x z 39`。
- 每种地块查一遍接缝：`java -cp /tmp/cc:/tmp/ct com.henima.amancity.core.MetroKinds 4 | grep "|" > /tmp/k.txt`，再 `java -Xmx5g -cp /tmp/cc:/tmp/ct MetroSeam 4 /tmp/k.txt`。
- 自检模式 `metro`、`metro-again`、`metro-old`（当成旧存档）、`metro-mek`；客户端巡游 `-Damancity.tour=metro`。

## 立体城：单独的维度（0.7.0）

指令是 `/amancity tower`。维度编号 `amancity:megacity` 不能改，否则已有存档会丢。Y -2032 到 2031，没有边界。也有同名的世界类型，可以把主世界整个变成它。

| 类 | 管什么 |
| --- | --- |
| `Mega` | 总图：56 格路网、336 格一“块”、672 格一个城区；各层高度 `PORT CLOUD SKY G UNDER WORKS FARMS ROOT`；`gate`（到达点，八层同一列）、`places`（站务员的目的地）、`stops`、`ward`、`stratum` |
| `Ground` `MegaStreet` | 地面城的楼（每个城区一张建筑表）、街道、港湾大桥、车流 |
| `Trunk` | 擎天柱：分段的高楼 + 4 台贯通的高速电梯；下城倒挂的楼 |
| `Heights` `Depths` | 天街、云上、天港的平台、连桥、轨道、金字塔城、天环；下城、工业、农水、根基、天坑 |
| `Services` | 公共设施的建筑，`room` 是按用途摆家具的通用函数 |
| `MegaGenerator`（Forge） | 区块生成器，直接写进区块分段；箱子、告示牌、市民写成 NBT |
| `Megas`（Forge） | 去和回、站务员、分层提示、出生点 |
| `client/MegaSky` 和 `assets/minecraft/shaders/include/fog.glsl` | 云高 960；雾在竖直方向只算四分之一，所以从塔底能看到塔顶。这个文件替换了原版的同名文件，对所有维度生效 |

- 高速电梯：井道总高超过 700 格时，`LiftCar` 用 80 格/秒，楼层名显示层名。
- 那边的市民 72 格内没有玩家就不动（`Citizen.tick`），不然八层的人会拖慢服务器。自然刷怪全部拦掉。
- 检查：`java -Xmx6g -cp /tmp/cc:/tmp/ct MegaRun seam 5 区块x 区块z 5`（接缝）、`MegaRun time 5 x z n`（速度）；`MegaRun view /tmp/mw 5 0 0 335 335 -2032 2032 1` 再 `Walk /tmp/mw 29 47 64`（从大厅门口走，看每层的床、箱子、电梯能到多少）。
- 自检模式 `mega`、`mega-again`（读盘）、`mega-world`（世界类型）、`mega-mek`；客户端巡游 `-Damancity.tour=mega`。

## 必须遵守的规则

1. **随机数不能取决于当前区块。** 每个区块都会把整栋楼重画一遍再裁剪，所以“不在本区块就跳过”之前，消耗的随机数必须一样。0.1 到 0.3 版就因为这个在区块边界错位。改完必须跑 `SeamTest`，输出 `no seams` 才算过。
2. 方块写成 `"yuushya:x[属性]|minecraft:备用"`，前一个不存在就用后一个。方块小镇的 `facing` 指向物体的**背面**。`"?mekanism?a|b"` 表示装了那个 mod 用 a，没装用 b。
3. 3 格高的楼层要用折返楼梯，否则头会撞到上一层；`Interior.core` 已处理。
4. 沙盒里下不到 Forge 的依赖，Forge 代码只能靠 CI 编译。
5. 新职业加在 `Role` 的**最后**，存档里记的是序号。
6. `battlerestore` 和 `megastructure` 是另外两个 mod 的分支，做 amancity 时不要动它们。

## 常用命令

```
city/core/tools/setup.sh                                   # 先编译（每次改代码后都要跑）
java -Xmx5g -cp /tmp/cc:/tmp/ct SeamTest                   # 区块接缝检查，约 3 分钟；加 cities、site 或建筑名只查一部分
java -Xmx6g -cp /tmp/cc:/tmp/ct Audit -v apartment         # 每层有多少地面能走到、家具多少
java -cp /tmp/cc:/tmp/ct Slice apartment 7 1 6             # 打印某高度的平面图
java -Xmx6g -cp /tmp/cc:/tmp/ct TestRun /tmp/s 3 site; python3 city/core/test/map.py /tmp/s out.png   # 工业园总图
city/core/tools/walk.sh "jp SQUARE 400 1 5"                # 像玩家一样走一遍，看能到多少层楼、站台、高架
city/core/tools/show.sh out.png 2 7 "相机xyz 目标xyz 视角" 1500 900 0 apartment office
city/core/tools/cityview.sh jp SQUARE 400 1 5 /tmp/a "1700 950 -330 270 430 10 70 10 52 0"   # 末尾 0 白天，1 夜晚
```

推送到 main 后 CI 约 25 分钟：编译、接缝检查、在真实 1.20.1 服务器上自检 14 轮（没装别的 → 同一存档装 TaCZ → 再拆掉 → 旧版 TaCZ → 装 Mekanism，生成整个工业园并检查多方块是否成型 → 大都市 4 轮 → 立体城 4 轮 → 装方块小镇），然后更新 Release（版本号在 `forge-1.20.1/amancity/gradle.properties`）。自检日志里搜 `[selftest]`。

先推到别的分支可以只测试不发布。提交说明里写 `[screens]` 会另外开一个真实客户端，巡游大都市（`TOUR=-Damancity.tour=mega` 是立体城并坐一趟高速电梯，`TOUR=-Damancity.tour=true` 是 0.6 的那套：食物银行、住宅、反应堆、对撞机），放到 `amancity-screens` 分支。

## 检查过的和没检查过的

检查过：建筑、城市、工业园没有接缝；没有不存在的方块；样城里电梯停靠点 99% 能走到，工业园 100%；电梯能载人到顶、中途停、门只在轿厢到时打开；志愿者发饭和冷却；Mekanism 多方块成型；警察能打死尸壳。

**没检查过：**

- 没有真人进游戏玩过 0.6.0 到 0.8.0；大都市和立体城都没有多人同时玩过；电梯没有在多人同时乘坐或高延迟下测过。
- 矿车从头开到尾是否顺畅；枪声。
- 反应堆装上燃料后真正运行。
- TaCZ、Mekanism 其他版本。

已知小毛病：依山城没有地铁。电梯只有玩家会坐，市民不会。菜市场摊位里面玩家进不去（有意的）。

## 电梯怎么工作（0.6.0）

- 井道 2×2，由 `lift_shaft` 填满（没有碰撞，掉进去会慢慢落）；`facing` 是厅门那一侧。楼层就是井道门口有 `lift_door` 的高度，按钮在左门左边一格。
- 轿厢不存档：有人叫才出现，区块卸载就消失；没有轿厢的开着的门会自己关。
- 开动时玩家以“站着的乘客”身份骑在轿厢上，所以不会穿底、不会掉队；移动中按蹲不能下。生物和掉落物每刻被放到地板上，不骑乘。
- 旧的 `elevator` 方块保留给 0.5 以前生成的城市，别删。

## 和防刷怪装置的关系

防刷怪装置在 **战场复原 battlerestore 0.3.0** 里（Release 里有 1.20.1 Forge 的 jar）。

- 两边都是“拦住自然刷怪”，做法不同，从代码看不冲突；没有一起装着测过。
- 本 mod 在主世界的城市和乡村范围内已经自动拦截（`AmanCity.onFinalizeSpawn`），城里不必再放装置。装置适合自己盖的地方、刷怪笼，以及清掉从外面走进来的怪。
- 装置的“赶走闯进来的怪”每秒清怪。城里要是打开它，NPC 就没有怪可打。

## NPC 用枪（0.5.0，已完成）

装了 **TaCZ（永恒枪械工坊：零）** 警察和士兵就拿枪，没装就是剑和弓。TaCZ 是 GPL-3.0，只调用它的接口，不要复制代码和素材。

- **配枪**在 `Guns` 里：警察 glock_17、hk_mp5a5；士兵按最近城市的文化分（cn：qbz_191、qbz_95、type_81、svd、m249；jp：hk416d、m4a1、m249、m700；hk：m4a1、hk416d、m249、kar98；nordic：hk416d、g36k、m249、kar98）。同一个 NPC 每次读档拿同一把枪。枪包里没有的枪会换下一把。加枪改这张表，并加进 `ALL`，自检会自动给它开一条靶道。
- 不要给会爆炸或点火的枪（rpg7、m320），会炸城。
- **弹药**用虚拟备弹，换弹时补满，等于无限。
- **防误伤**：NPC 的子弹只能伤怪物和它正在还手的对象（`Guns.mayHurt`）；开枪前先看射击线上有没有自己人，有就停火并挪位置。
- **玻璃**：TaCZ 默认子弹打碎玻璃，NPC 的子弹碰到玻璃会直接消失，不然幕墙全碎。玩家自己开枪不受影响。
- **不要在 `TaczGuns` 以外引用 TaCZ 的类**，否则没装 TaCZ 会崩。TaCZ 版本不兼容时会记一条错误日志，退回剑和弓。
- `CitizenRenderer` 里不要在 `super.render` 之后动手臂，持枪姿势是 TaCZ 摆的。

别的枪械 mod（卓越前线等）先不做，等用户说服务器还装了哪些。

## 之后排队的

1. **世界奇观**：自由女神像可以做。总统山和橘子洲头像没有做，提过的替代是乐山大佛、狮身人面像和金字塔、复活节岛石像、埃菲尔铁塔，用户还没选。
2. **地下末日避难所**：圆形电梯井，每层是 Mekanism 工业设备，还要有模拟森林、别墅、室内影院和看得见的空气系统。用户的 Mekanism 是 1.20.1 Forge 10.4.16。
