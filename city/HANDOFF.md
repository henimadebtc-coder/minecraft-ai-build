# 安缦都市（amancity）交接说明

写给接手这个 mod 的新对话。更新于 2026-12-22，当前版本 **0.4.0**（1.20.1 Forge）。

## 用户是谁、要什么

- 用户说中文，基本不会编程，也不熟 GitHub。解释用大白话，成品放 GitHub Release，桌面连着时再放一份到 `C:\Users\86157\Desktop\安缦京都\1.20.1 Forge`。
- 朋友服玩 **1.20.1 Forge**。用户的审美要求高，参考过方块小镇作者的城镇、东京、北京、香港、咸阳的照片。
- 用户说过：城市设计放开手脚做，不用担心 token；做完上传 GitHub。
- 城里不要有怪物闹事；NPC 要有完整职业，并能自卫。

## 现在有什么

| 部分 | 位置 |
| --- | --- |
| 城市生成器（纯 Java，不依赖 Minecraft） | `city/core/src/main/java/com/henima/amancity/core/` |
| 检查和预览工具 | `city/core/test/`、`city/core/tools/` |
| Forge 1.20.1 外壳：世界生成、市民、电梯、指令、自检 | `forge-1.20.1/amancity/` |
| 自动编译、自检、发布 | `.github/workflows/build-forge.yml` |
| Mekanism 1.20.1 方块清单（给避难所用） | `docs/mekanism_1.20.1_blocks.txt` |

四种文化（jp、nordic、hk、cn）× 三种布局（RING、SQUARE、TERRAIN）。主要的类：

- `City`：路网、河、斜向大道、高架和匝道、分区、地标选址。`WorldPlan` 决定城市和乡村在世界哪里。
- `Fabric` 连续街墙；`Sky` 12 种异形塔楼；`HongKong`、`China`、`Houses`、`Modern`、`Civic`、`Landmarks`、`Temple`、`Rural` 各类建筑。
- `Interior`：楼梯间 + 电梯（`core`）和家具（`fit`）。`Metro`、`Street`、`Props`。
- `Registry`：每种建筑的名字，自检和预览都靠它。加新建筑要登记。

## 必须遵守的规则

1. **随机数不能取决于当前区块。** 每个区块都会把整栋楼重画一遍再裁剪，所以“不在本区块就跳过”之前，消耗的随机数必须一样。0.1 到 0.3 版就因为这个在区块边界错位。改完必须跑 `SeamTest`，输出 `no seams` 才算过。
2. 方块写成 `"yuushya:x[属性]|minecraft:备用"`，前一个不存在就用后一个。方块小镇的 `facing` 指向物体的**背面**。
3. 3 格高的楼层要用折返楼梯，否则头会撞到上一层；`Interior.core` 已处理。
4. 沙盒里下不到 Forge 的依赖，Forge 代码只能靠 CI 编译。
5. 同一仓库里，`battlerestore*` 和 `megastructure*` 分支由别的对话维护，不要改。

## 常用命令

```
city/core/tools/setup.sh                                   # 先编译（每次改代码后都要跑）
java -Xmx5g -cp /tmp/cc:/tmp/ct SeamTest                   # 区块接缝检查，约 35 秒
city/core/tools/walk.sh "jp SQUARE 400 1 5"                # 像玩家一样走一遍，看能到多少层楼、站台、高架
city/core/tools/show.sh out.png 2 7 "相机xyz 目标xyz 视角" 1500 900 0 apartment office
city/core/tools/cityview.sh jp SQUARE 400 1 5 /tmp/a "1700 950 -330 270 430 10 70 10 52 0"   # 末尾 0 白天，1 夜晚
```

推送到 main 后 CI 约 4 分钟：编译、接缝检查、在真实 1.20.1 服务器上自检，然后更新 Release（版本号在 `forge-1.20.1/amancity/gradle.properties`）。自检日志里搜 `[selftest]`。

## 检查过的和没检查过的

检查过：所有建筑和 12 种城市没有接缝；没有不存在的方块；几座样城里绝大多数电梯停靠点能走到（漏掉约 1% 到 4%，依山城偏多）；方形城内外环能开上去；电梯能找到上下层；箱子有东西；警察能打死尸壳。

**没检查过：**

- 没有真人进游戏玩过 0.4.0。
- 矿车从头开到尾是否顺畅。
- CI 没装方块小镇，家具朝向和属性没有在真实方块上核对过。
- 市民多时服务器的负担。

已知小毛病：依山城没有地铁；临街楼只有电梯，没有楼梯。

## 和防刷怪装置的关系

防刷怪装置在 **战场复原 battlerestore 0.3.0** 里（Release 里有 1.20.1 Forge 的 jar）。

- 两边都是“拦住自然刷怪”，做法不同，从代码看不冲突；没有一起装着测过。
- 本 mod 在主世界的城市和乡村范围内已经自动拦截（`AmanCity.onFinalizeSpawn`），城里不必再放装置。装置适合自己盖的地方、刷怪笼，以及清掉从外面走进来的怪。
- 装置的“赶走闯进来的怪”每秒清怪。城里要是打开它，NPC 就没有怪可打。

## 下一个任务：NPC 用枪（0.5.0）

建议联动 **TaCZ（永恒枪械工坊：零）**，作为可选联动：装了就拿枪，没装就维持现在的剑和弓。TaCZ 是 GPL-3.0，只调用它的接口，不要复制代码和素材。

以下是在 TaCZ 1.20.1 分支源码（2026-12-06，提交 b971bad）里看到的：

- 每个 `LivingEntity` 都能开枪：`IGunOperator.fromLivingEntity(entity)`（`com.tacz.guns.api.entity`）。
- 顺序：主手放枪 → `initialData()` → `draw(entity::getMainHandItem)` → 等切枪冷却 → `aim(true)` → `shoot(() -> pitch, () -> yaw)`。按 `ShootResult` 处理：`NOT_DRAW` 再 draw，`NEED_BOLT` 调 `bolt()`，`NO_AMMO` 调 `reload()`，`COOL_DOWN` 等待，`IS_SPRINTING` 先停跑。
- 造枪：`GunItemBuilder.create().setId(...).setAmmoCount(...).setFireMode(...).build()`；枪不存在会返回空物品，要退回剑或弓。
- 弹药：非玩家一定检查弹药。用虚拟备弹最省事：`IGun.setMaxDummyAmmoAmount` 和 `setDummyAmmoAmount`，NPC 就能正常换弹又不用背包。
- 持枪姿势：TaCZ 已经改了 `HumanoidModel`，市民用的是 `PlayerModel`，应该会自动摆姿势；`CitizenRenderer` 里别再覆盖手臂。
- 防误伤：监听 `EntityHurtByGunEvent.Pre`（可取消），射手是 `Citizen` 且目标是玩家、市民、村民时取消。开枪前再查一次视线上有没有自己人。
- 不要给 NPC 会爆炸的枪（rpg7、m320），会炸城。

建议配枪（ID 都在默认枪包里，前缀 `tacz:`）：警察 `glock_17`、`hk_mp5a5`；士兵 `qbz_191`、`m4a1`、`hk416d`，少数 `m249`、`kar98`。按城市文化分配更好看，中式城用 `qbz_191`、`qbz_95`。

实现要点：

- 所有 TaCZ 引用放进单独的类，只在 `ModList.get().isLoaded("tacz")` 时加载，否则没装 TaCZ 会崩。
- 编译依赖：Modrinth maven 的 `timeless-and-classics-zero`，`compileOnly fg.deobf(...)`；`mods.toml` 里写成非必需依赖。
- 普通市民不拿枪。枪不掉落（`setDropChance` 现在就是 0）。
- 旧存档里的 NPC 读档时会走 `applyRole()`，那里换枪就能一起更新。
- 测试：照 `battlerestore` 分支的 `battlerestore/forge-1.20.1/test-weapons.sh`，它已经会在 CI 里下载 TaCZ 装进真实服务器。要测两种情况：装了 TaCZ（警察和士兵开枪打死尸壳、旁边的村民没掉血）和没装 TaCZ（正常启动）。
- 同一脚本也可以试着装方块小镇，把上面“没检查过”的那项补上。

别的枪械 mod（卓越前线等）先不做，等用户说服务器还装了哪些。

## 之后排队的

1. **世界奇观**：自由女神像可以做。总统山和橘子洲头像没有做，提过的替代是乐山大佛、狮身人面像和金字塔、复活节岛石像、埃菲尔铁塔，用户还没选。
2. **地下末日避难所**：圆形电梯井，每层是 Mekanism 工业设备，还要有模拟森林、别墅、室内影院和看得见的空气系统。用户的 Mekanism 是 1.20.1 Forge 10.4.16。
