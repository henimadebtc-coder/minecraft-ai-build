# 交接说明：这个仓库里所有的 Minecraft 项目

写给接手的 AI（GPT Astra）。更新于 2026-12-28。先读完这一页，再读你要改的那个 mod 自己的说明。

## 先看这里

- **正在做的事**：安缦都市 0.8，在主世界自然生成一座东西南北几千格的大都市。用户的要求、做法建议和已知的坑在 [`city/PLAN-0.8.md`](city/PLAN-0.8.md)。**城市生成的代码还没开始写**，`amancity-0.8` 分支上只有工具。
- **已经发布、可以玩的**：四个 mod，见下表。没有做到一半会坏的东西，`main` 是干净的。
- 没有其他人在同时改这个仓库。

## 四个 mod

| mod | 最新版 | 游戏版本 | 代码在哪个分支 | 文件夹 | 说明 |
| --- | --- | --- | --- | --- | --- |
| 安缦都市 `amancity` | 0.7.0 | 1.20.1 Forge | `main`（新工作在 `amancity-0.8`） | `city/core`（生成器）、`forge-1.20.1/amancity`（游戏接入） | [`city/HANDOFF.md`](city/HANDOFF.md) |
| 安缦建材 `amanbuild` | 0.3.0 | 26.3 Fabric 和 1.20.1 Forge | `main` | `mod`（Fabric）、`forge-1.20.1/amanbuild`（Forge） | 本页下面 |
| 战场复原 `battlerestore` | 0.3.0 | 26.3 Fabric 和 1.20.1 Forge | **`battlerestore`，没有合进 main** | `battlerestore/` | [说明](https://github.com/henimadebtc-coder/minecraft-ai-build/blob/battlerestore/battlerestore/README.md) |
| 巨构 `megastructure` | 0.2.1 | 26.3 Fabric 和 1.20.1 Forge | **`megastructure`，没有合进 main** | `megastructure/` | [说明](https://github.com/henimadebtc-coder/minecraft-ai-build/blob/megastructure/megastructure/README.md) |

成品都在 [Releases](https://github.com/henimadebtc-coder/minecraft-ai-build/releases)。

## 怎么和用户合作

- 他说中文，基本不会编程，也不熟 GitHub。用大白话回复，不要贴代码和报错。
- 成品**只放 GitHub Release**。他自己去下载。
- 他常常不在电脑前。细节自己定，做完说清楚定了什么、没测过什么。
- 他要求高，喜欢宏大、真实、能走进去的东西，讨厌逼仄的空壳房子、圆滚滚的城市和出错的电梯。
- 他和朋友开服玩 1.20.1 Forge，装了 Mekanism 10.4.16、TaCZ 这类老牌 mod。自己开发时偏好 26.3 Fabric。他希望每个 mod 都有 1.20.1 版。

## 推送之前必须知道

**推送就可能直接发布给玩家。** 各分支的规则不一样：

| 推到哪里 | 改了什么 | 会发生什么 |
| --- | --- | --- |
| `main` | `forge-1.20.1/**`、`city/core/**` 或它的工作流 | 编译并测试约 25–40 分钟，通过后**发布** amancity 和 amanbuild 的 Forge 版 |
| `main` | `mod/**` 或它的工作流 | 编译后**发布** amanbuild 的 Fabric 版，没有游戏内测试 |
| `megastructure` | `megastructure/**` | 测试通过后**发布** |
| `battlerestore` | `battlerestore/**` | 只测试；提交说明里写 `[release]` 才发布 |
| 其他分支 | 同上 | 只编译和测试，不发布 |
| 任何分支 | 只改 `.md` 或 `docs/` | 什么都不触发（`battlerestore/`、`megastructure/`、`mod/` 里的除外） |

1. **先改版本号再发布。** 版本号没变时，会覆盖同版本 Release 里的 jar。版本号在各自的 `gradle.properties`；两个平台都有的 mod，两边要一起改。
2. 先推到新分支测试，通过后再压成一个提交合进 `main`。
3. amancity 的提交说明里写 `[screens]`，会用真实客户端截图，放到 `amancity-screens` 分支。看图能发现日志里看不出的问题。battlerestore 同理，图在 `battlerestore-screens-*`。
4. 发布后下载 Release 里的 jar 看一眼，确认版本号和内容。

**别把旧分支合进 main。** `megastructure`、`battlerestore` 是 12 月中旬从 `main` 分出去的，里面的 `mod/`、`city/`、`site/` 都不是最新的。要合并的话，只拿各自的文件夹和工作流文件。

其他分支：`dist`、`dist-forge`、`dist-megastructure` 是自动生成的成品，每次强制覆盖，别在上面写东西。`amancity-guns`、`amancity-0.6`、`amancity-0.7` 的内容已经全部发布；`battlerestore-probe`、`probe-out` 是早期试验。都不用再看。

## 安缦建材 amanbuild

日式极简建筑方块：竖纹黑混凝土、格栅玻璃、桧木板、两格高的门、挂轴、灯龛、灯槽，以及一组“后室”用的墙纸、地毯、天花板和灯板。

- 两个版本是**两份独立的代码**，加方块要两边都加。
- 加方块（Fabric）：在 `ModBlocks.java` 注册 → 在 `mod/tools/gen_assets.py` 加贴图、模型和名字 → 运行它 → 改版本号。Forge 版照着在 `AmanBuild.java` 里注册，再放好资源文件。
- 26.3 和 1.20.1 的原版接口差别很大，不要直接复制代码。方块名也有变：26.3 的 `short_grass`、`iron_chain`，在 1.20.1 是 `grass`、`chain`。

## 安缦京都园区（建筑，不是 mod）

- `site/aman_kyoto_site.json` 是总图，用户已经认可第 2 版。`site/gen_site.py` 照它生成整个园区的 `.schem`，`tools/to_1201.py` 把 `.schem` 转成 1.20.1 能用的。
- **`gen_site.py` 现在跑不起来**：缺“萤”这栋楼的方块数据 `hotaru3.pkl`，它从来没有上传过。成品 `.schem` 应该还在用户电脑桌面的「安缦京都」文件夹里，可以请他传一份，再从里面读出方块。
- 其他楼目前只是简单外壳，打算一栋一栋替换。
- `worldscan/` 是读存档、画俯视图的脚本，当时用来研究方块小镇作者的城镇布局。

## 通用经验

- 随机数不能取决于当前正在画的区块，否则楼会在区块边界错开。改完生成器一定要跑接缝检查。
- 朋友服的 mod 都是可选联动。没装对方的 mod 时不能崩：引用对方类的代码单独放一个文件，用到时才加载。TaCZ 是 GPL-3.0，只调用接口，不要复制它的代码和素材。
- 方块小镇（Yuushya）和原版的贴图不能放进这个公开仓库。
- 预览工具在 `amancity-0.8` 分支上已经改成不依赖外部文件；`main` 上的 `render.py`、`gallery.py` 还指向一个不存在的文件夹，以 `amancity-0.8` 的为准。想看到方块小镇的真实模型，要自己把它的 jar 解压到 `tools/preview/x/`；不解压也能用，会显示替代方块。
- 不要把手工测试当成已经做过。每个 mod 的说明里都分开写了测过和没测过的。
- 仓库是公开的，不要写入用户的私人信息、密码或服务器地址。
- 仓库还没有许可证文件，要不要加由用户决定。

## 之后排队的

用户都提过，但没有让现在做。开工前先跟他确认：

1. **世界奇观**：自由女神像可以做；其他候选见 `city/HANDOFF.md`。
2. **地下末日避难所**：圆形电梯井，每层是 Mekanism 工业设备，还有模拟森林、别墅、室内影院和看得见的空气系统。
3. **后室 mod**：26.3 Fabric，先做 Level 0 维度。仓库里只有 amanbuild 的那几种方块，没有 mod 代码。
4. **MMD Skin 移植到 26.3 Fabric**：仓库里没有代码。那是别人的 mod，动手前先看它的许可证。

## 接手后的第一步

1. 读 [`city/HANDOFF.md`](city/HANDOFF.md) 里的“必须遵守的规则”，再读 [`city/PLAN-0.8.md`](city/PLAN-0.8.md)。
2. 切到 `amancity-0.8`，运行 `city/core/tools/setup.sh`（需要 Java 17 以上、gcc、Python 的 numpy 和 Pillow），再用 `show.sh` 出一张图，确认工具能用。
3. 确认你有这个仓库的写入权限。没有的话请用户授权，不要让他手动搬文件。
