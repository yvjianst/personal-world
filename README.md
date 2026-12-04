# PersonalWorld

建筑服用的个人超平坦世界插件。玩家自己 `/pw create` 开一个世界，地形从模板复制，MyWorlds 管配置，WorldGuard 上锁，建筑插件只在自己世界和被信任的世界里能用。

## 为什么自己写

MyWorlds 在 Paper 26.3 上运行期创建世界一直失败。`/mw create` 换着花样试过，日志里 chunkGenerator 那栏永远是冒号后面空着，`WorldConfig.loadWorld()` 也走不通。

后来才搞明白：Paper 26 把世界挪到了 `world/dimensions/minecraft/<名字>`，MW 还按老路径 `世界容器/名字` 去找，自然找不到。

所以这插件干的事很简单——自己把模板目录复制一份，用 Paper 原生的 `WorldCreator` 把世界拉起来，然后让 MW 接管配置。绕开 MW 的创建路径，只用它的管理能力。

## 环境

- Paper 26.3（API `26.3.build.257`）
- JDK 21 以上
- MyWorlds 2.0.2（2.0.1 也行）
- WorldGuard 7.0.21
- LuckPerms 5.x（信任关系走权限节点）

## 编译

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

脚本会读 `G:\mc\jianzhu` 下的 `libraries` 拼 classpath，把 MyWorlds 的 jar 解到 `build\mwapi` 当 API 用。换服务器路径改脚本开头三行。

产出的 class 和配置在 `build\out`，压成 jar 就能扔进 plugins。

## 命令

玩家：

| 命令 | 干什么 |
|---|---|
| `/pw create` | 建世界，建完直接传送进去 |
| `/pw enter` | 一键入口，给菜单按钮用：没世界就建，有世界直接进，没权限只提示 |
| `/pw home` | 回自己世界，没加载会自己拉起来 |
| `/pw menu` | 打开公开世界菜单，点头颅直接进去 |
| `/pw visit <玩家>` | 进别人的世界，公开的直接进，没公开的要授权 |
| `/pw list` | 看自己能进哪些世界 |
| `/pw public [on|off]` | 公开自己的世界，不带参数就是切换 |
| `/pw trust <玩家>` | 让对方能进、能建 |
| `/pw untrust <玩家>` | 撤权，人还在世界里就当场送回出生点 |
| `/pw kick <玩家>` | 把人请出你的世界，不撤权限 |
| `/pw who` | 看自己世界里现在有谁 |
| `/pw setspawn` | 脚下设为世界出生点 |
| `/pw log [条数]` | 看自己世界的进出记录，默认 10 条，最多 50 |
| `/pw delete` | 删掉自己的世界 |

## 公开世界

默认谁也进不来，只有 `/pw trust` 过的人能串门。想开放参观就 `/pw public on`：

- 公开后任何人 `/pw visit 你` 都能进，不用你在场
- `/pw menu` 里会给你的世界放一个玩家头颅，点一下就传送
- 关掉公开会从菜单消失，同时把里面没被 trust 的人送回主世界出生点；被 trust 的照常留着
- 公开只放行"进去"，建造权还在 WorldGuard 手里，没被 trust 的人照样是 deny

菜单一页 45 个世界，超过就自动多一页，底行出现箭头翻页；第一页没有"上一页"，最后一页没有"下一页"。也可以直接用 `/pw visit` 找人。

管理：

| 命令 | 干什么 |
|---|---|
| `/pwadmin create <玩家>` | 代建，玩家离线也行 |
| `/pwadmin delete <世界名>` | 删世界 |
| `/pwadmin protect <世界名> <主人>` | 补保护 |
| `/pwadmin list` | 所有个人世界总览，带大小和在线人数 |
| `/pwadmin unload <世界名>` | 手动卸载省内存 |
| `/pwadmin border <边长|off>` | 给所有个人世界开/关建造边界，立即生效并写回配置 |
| `/pwadmin setspawn <世界名> [x y z]` | 给任意世界设出生点，不带坐标就用自己脚下，存进 data.yml |
| `/pwadmin assign <世界名> <玩家>` | 把世界指给某个玩家，顺便解掉他原来绑的旧世界 |
| `/pwadmin goto <世界名>` | 直接传送进任意世界，不用记坐标 |
| `/pwadmin log <世界名> [条数]` | 看任意世界的进出记录，最多 100 |
| `/pwadmin info <世界名>` | 看世界的档案：管理者、home 归属、信任者、公开、出生点、大小 |
| `/pwadmin reload` | 重读 config.yml 与 data.yml，改完即生效，不用重启 |

## 权限

| 节点 | 默认 | 说明 |
|---|---|---|
| `pw.create` | false | 能不能建房。建筑师及以上在 LuckPerms 里授予，玩家组要单独开 |
| `pw.admin` | op | 管理命令，同时跳过建筑工具拦截 |
| `pw.visit.<世界名>` | 动态 | 能不能进某个世界 |
| `worldguard.region.bypass.<世界名>` | 动态 | 那个世界里的建造权 |

`/pw trust` 一次给后两个，`/pw untrust` 一起撤。

### 个人世界里的建筑工具

世界名跟着玩家走，没法预先在权限组里写 `world=<世界名>`。所以 1.25 起改成运行时挂载：人进到自己的或受信任的世界，插件给这个玩家挂一份权限附件，进去时开、出来时收。

挂的是一整套建筑权限，和地皮世界那套基本对齐：

```
fawe.permpack.basic  fawe.voxelbrush
axiom.use  axiom.build.*  axiom.editor.*  axiom.tool.*  axiom.builder_tool.*
axiom.capability.*  axiom.chunk.*  axiom.player.*  axiom.entity.*
arceon.basic  arceon.intermediate  arceon.advanced
ezedits.permpack.basic  ezedits.permpack.intermediate  ezedits.permpack.advanced
CurveBuilding.bc  CurveBuilding.pos  bettergopaint.use
headdb.basic  debugstickpro.basic  gobrush.use
```

三个地方会触发判定：换世界（5 tick 后）、进服（40 tick 后，等世界就绪）、下线（直接收）。插件关闭时统一清一遍。

附件不写 LuckPerms，世界删了也不会留垃圾节点。挂载时打一行日志，把 fawe、axiom、arceon 的实际取值写出来，方便排查附件是不是真生效。

## 配置

`plugins/PersonalWorld/config.yml`：

```yaml
template: muban           # 模板世界，必须常驻加载
prefix: ""                # 世界目录名前缀，留空就用玩家名
idle-unload-minutes: 5    # 没人多久后卸载，0 关掉
border-size: 0            # 建造边界边长，默认 0 不设；管理员用 /pwadmin border 开
log-transfers: true       # 记录进出个人世界的传送
spawn: "auto"             # 世界加载后的出生点；auto 取地表，也可写 x,y,z
world-rules:              # 所有世界统一的运行规则，加载时自动套用
  enabled: true
  difficulty: PEACEFUL    # PEACEFUL / EASY / NORMAL / HARD
  pvp: false
  mob-spawning: false     # 不自然生成生物，怪物和动物都算
  mob-loot: false
  fire-tick: false        # 火不蔓延、不烧方块
  phantom: false          # 幻翼
  patrol: false           # 灾厄巡逻队
  trader: false           # 流浪商人
```

这套规则不是只管新世界。世界每次加载都会重新套一遍，导入的存档原本是普通难度、开着刷怪，加载后也会被压成这里写的值。改完 `/pwadmin reload` 立刻对已经加载的世界生效。

`plugins/PersonalWorld/data.yml` 存每个世界的档案，跟世界目录自动对齐：

```yaml
owners:
  caper: CaperQwQ         # 世界管理者
spawns:
  caper: 135,63,56        # 单独设过的出生点
worlds:
  caper:
    owner: CaperQwQ
    home-of: caperqwq     # 这个世界的 home 属于谁，一个玩家只绑一个
    trusted: []           # 信任者，能进能建
```

世界一加载就会登记，之后每分钟对一次账：目录里新冒出来的世界自动补上，目录被删掉的世界连同管理者、出生点、公开状态、home 绑定一起清掉。所以手动往 `world/dimensions/minecraft` 里丢一个世界，或者手动删一个，配置都会自己跟过去，不用改 yml。

## 导入现成世界

把存档整个目录丢到 `world/dimensions/minecraft/<玩家名>`，然后让玩家 `/pw home`，或者管理员 `/pwadmin create <玩家>` 触发加载。

目录结构不用整理。插件在加载前会自己找数据：从世界根目录开始，往下最多三层，挑 region 文件（`.mca`）总体积最大的那个目录当真实数据源，把它下面的 `region`、`entities`、`poi` 和 `level.dat` 复制回世界根目录。所以下面这些形态都能直接吃：

- 完整服务端 world 包，地形在 `dimensions/minecraft/overworld/region`
- 单人存档带一层 `world` 子目录
- 直接把 region 摊在根目录的
- 套了两三层目录的压缩包解压产物

整理过的世界会在根目录留一个 `.pw-ready` 标记，下次加载直接跳过复制。整理在异步线程跑，几百 MB 也不会卡主线程。

整理完交给 Paper 加载，然后插件自动做三件事：

1. 删掉 `data/paper/metadata.dat`，免得世界 UUID 和别处重复
2. 补 WorldGuard 全图保护，给主人设好 `pw.visit` 和 `region.bypass`
3. 按 `spawn` 设出生点，`auto` 就取该坐标的地表再加一格

所以导入之后不用再手动 `/pwadmin protect` 和 `/pw setspawn`。**别用 `/mw load` 拉导入的世界**，MyWorlds 不认这套目录结构，会直接按服务器默认生成器重建一个空世界盖上去，这就是之前 Caper 进去只有虚空的原因。

## 传送记录

进出个人世界的传送会写进 `plugins/PersonalWorld/transfers.yml`：

```yaml
'2026-12-04/14:20:11': ' CaperQwQ 玩家从[ plot501 ]传送至[ caper ]世界.'
```

只在源世界或目标世界是个人世界时才记，主世界之间来回不记。同一秒多次会自动加 `#2`、`#3` 后缀。不想要就把 `log-transfers` 设成 false。

除了全局这份，每次有人进出某个个人世界，还会往那个世界自己的目录里写一份 `pw-transfers.yml`，跟存档一起走。主人用 `/pw log` 看自己世界的，管理员用 `/pwadmin log <世界名>` 看别人的。

## 踩过的坑

记下来免得以后再踩。

**1. 模板世界不能设 `loaded: false`**

MW 的 `WorldConfigStore` 里只存已加载世界的配置对象。模板一卸载，`WorldConfig.get("muban")` 直接返回 null，`/pw create` 第一步就退出，只甩一句"未找到世界"。所以模板必须常驻。

**2. `mw copy` 出来的世界加载不了**

副本会把模板的 `data/paper/metadata.dat` 一起继承，Paper 认为世界 UUID 重复，直接拒绝加载并标记 `Unloaded`。这个文件必须删。

**3. 目录名的大小写**

要求目录名等于玩家原始 ID（含大小写和下划线），但 Paper 内部维度名强制小写。Windows 路径不区分大小写，所以 `CaperQwQ` 这个目录能被 `caperqwq` 这个维度名找到，刚好两边都满足。

**4. Skript 会抢命令**

之前有脚本 `command /pw`，Skript 注册得比 Bukkit 插件晚，直接把插件的 `/pw` 顶掉了。表现是插件日志一条都不出、命令却"有反应"。排了很久。

**5. 撤销信任不能只撤 WorldGuard**

如果被信任的人是 admin 组，身上有 `worldguard.*`，只撤 `worldguard.region.bypass.xxx` 是撤不掉的。所以另外开了 `pw.visit.<世界>` 这个节点专门管"能不能进"。

**6. MW 的空 chunkGenerator 反而有用**

MW 写进 worlds.yml 的生成器是 `:{...}`（冒号前是空的）。Paper 读不懂就用 `server.properties` 的 `level-type=flat` 兜底，区块照样正常生成。所以这个空值不用修。

## 版本

历史版本在 `releases/`，每个版本的源码在 `archive/vX.Y/src/`。

1.0 到 1.6 的源码是从 jar 反编译还原的，注释没了，局部变量名变成了 var1、var2，逻辑是完整的。1.7 和 1.8 是原始源码。

改动记录见 [CHANGELOG.md](CHANGELOG.md)。
