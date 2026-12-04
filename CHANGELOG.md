# 改动记录

从 1.0 到 1.7 一共八版，都是 2026 年 12 月 3 日到 4 日这一晚上改出来的。记一下每版动了什么。

## 1.26

- 装的建筑工具里多了 goBrush，个人世界的权限包跟上，`gobrush.use` 一起挂

## 1.25

- 个人世界终于能用建筑工具了。主人和被信任的人进入世界时，插件临时挂上 FAWE、Axiom、Arceon、ezEdits、CurveBuilding、喷涂、头颅仓库、调试棒这八组权限，离开世界、下线、插件卸载都会收回
- 挂的是 Bukkit 权限附件，不往 LuckPerms 里写任何东西。个人世界名字是跟着玩家走的，每个世界铺一遍节点既占地方又难维护，这样处理省事得多
- 被信任的人不看权限组：`/pw trust` 之后是玩家组也能用全部工具，`/pw untrust` 当场收回
- 挂载时打一行日志，把 fawe、axiom、arceon 三个节点的实际取值写出来，方便确认附件真的生效
- `pw.create` 的插件默认值改成 false。建筑师及以上靠继承拿到，玩家组和默认组建不了世界，个别人要开就用 `lp user <名> permission set pw.create true`
- 换世界、进服、下线都接上了判定，进服延迟 40 tick 再判，避免世界还没就绪就查权限

## 1.24

- 世界规则收成一份，写在 `config.yml` 的 `world-rules` 段：难度、PVP、刷怪、生物掉落、火焰蔓延、幻翼、巡逻队、流浪商人、袭击
- 每次世界加载都重新套一遍，新建的、导入的、手动加载的都一样，不会因为存档里原本是普通难度、开着刷怪就漏掉
- 改完执行 `/pwadmin reload` 立刻对已经加载的世界生效，启动时也会把所有已加载世界过一遍
- 破限高统一口径：CustomWorldHeight 的兜底规则改成匹配全部世界，不再排除个别世界，所有世界统一 min-y -64、总高 1152、逻辑高度 1024
- 服务器全局难度改和平（`difficulty=peaceful`），配合 `generate-structures=false`，新区块不再生成村庄一类结构

## 1.23

- 新增 `/pw enter`，给菜单按钮用的一键入口：没有个人世界就建一个并传送进去，已经有世界就直接进
- 判断顺序先看 `home-of` 绑定、再看同名目录，世界改过名的也能进
- 没有 `pw.create` 权限的只发一句提示就返回，不建世界、不传送、不改任何数据，菜单那边不会因此扣掉点击次数
- 加了生成中的占位标记，菜单连点只会提示“正在生成”，不会重复复制出两个世界

## 1.22

- 停服投档：Java 版存档放进 `plugins/PersonalWorld/imports/<玩家名>`，开服自动导入成那个玩家的个人世界
- 导入时清掉存档自带的世界 UUID，避免和其他世界撞号
- `config.yml` 的 `imports.preserve-height`、`imports.preserve-spawn` 控制是否保留原世界高度与出生点
- 导入过的目录写标记，下次开服不重复导入

## 1.21

- `data.yml` 和 `config.yml` 支持热重载，改完不用重启。新增 `/pwadmin reload`，重读两个文件并立刻生效，返回重载后的条目数
- `/reload` 也管用：插件被重新启用时走同一套读取逻辑，内存里的旧数据先清空再按文件重建
- 后台任务改成可重建：改了 `idle-unload-minutes` 并重载，空闲卸载的计时也跟着换新的，不用留两个任务在跑
- 重读时 `spawn` 会先复位再解析，把 `auto` 改成坐标、或者反过来，都不会残留上一次的值

## 1.20

- 世界档案跟着世界目录走。之前只会在启动时登记一遍，之后手动丢进来一个世界、或者手动删掉一个世界，`data.yml` 里对不上
- 世界一加载就登记：监听加载事件，目录里冒出新世界马上写进 `worlds` 段，不用等重启
- 每分钟对一次账：目录还在的补登记，目录没了的连 `worlds`、`owners`、`spawns`、`public-worlds` 一起清掉，连带把 `home-of` 指向它的玩家解绑，不留悬空记录

## 1.19

- `data.yml` 多一段 `worlds`，一个世界一条档案：世界名、管理者、`home-of`（这个世界的 home 属于谁）、信任者名单
- 内存里多一份玩家 → home 世界的绑定表，`/pw home` 先查绑定再查同名目录，玩家名和世界名对不上的也能用
- `/pwadmin assign` 绑新世界时自动解掉这个玩家原来绑的旧世界，一个玩家只有一个 home
- 新增 `/pwadmin info <世界名>`，一次看到目录名、管理者、home 归属、信任者、是否公开、出生点、占用大小
- 信任、解除信任、踢人、公开、删世界这些操作都会同步写回 `worlds` 段
- 删世界时清掉对应档案

## 1.18

- 传送记录按世界分开存。除了全局 `transfers.yml`，每次有人进出某个个人世界，再往那个世界的目录里写一条 `pw-transfers.yml`，跟世界一起走，换个存档也在
- `/pw log [条数]` 给主人看自己世界的进出记录，默认 10 条，最多 50
- `/pwadmin log <世界名> [条数]` 给管理员看任意世界，最多 100

## 1.17

- 新增 `/pwadmin assign <世界名> <玩家>`，把世界直接指给某个人，写进 `data.yml` 的 `owners`
- 新增 `/pwadmin goto <世界名>`，管理员直接传送进去，不用记坐标
- `/pw home`、`/pw setspawn` 改成先按绑定关系找世界。之前世界名必须是玩家名，`caper` 和 `CaperQwQ` 这种对不上的就找不到
- 拦截 `/mw load <个人世界>`。MyWorlds 加载会按它自己的生成器重建，把别人辛辛苦苦做的图盖掉

## 1.16

- 新增 `/pwadmin setspawn <世界名> [x y z]`，只有管理员能用，不带坐标就取自己脚下
- 出生点按世界存进 `data.yml` 的 `spawns`，重启和空闲重载后都还在
- `/pw setspawn` 同样改成持久化，不再是改完就丢
- 找数据源从三层加深到五层，服务端包里套了好几层的也能找到
- 根目录 region 比找到的数据源小时整份覆盖，不留下半新半旧的区块

## 1.15

- 修 `FileAlreadyExistsException`。有些存档里 `entities`、`poi` 是文件而不是目录，Paper 要往里写区块就报错
- 加载前把占位的同名文件改名成 `.bak`，让开位置
- region 已经就位、但 `entities`/`poi` 缺的时候，从数据源补过来

## 1.14

- 边界默认关闭。以前一加载就往别人存档上套 1024 格边界，导入的现成地图会被裁掉一圈，现在 `border-size` 默认 0，谁都不动
- 边界只有管理员能开：`/pwadmin border <边长>` 开启，`/pwadmin border off` 关闭，立即应用并写回 config，玩家端没有任何入口
- 加了万用加载器。`/pw home`、`/pw visit` 加载世界前先扫一遍目录，最多往下找三层，挑 region 文件体积最大的那个目录当真实数据源，把 `region`、`entities`、`poi` 和 `level.dat` 复制回世界根目录，再交给 Paper 加载。完整服务端包（数据在 `dimensions/minecraft/overworld`）、单人存档（数据在一层 `world` 子目录）、直接把 region 摊在根目录的，都能对付
- 整理过一遍的世界写一个 `.pw-ready` 标记，下次直接跳过，不重复复制几百 MB
- 整理在异步线程做，加载回主线程，玩家那边只多等一句"正在加载"

## 1.13

- 出生点改成 `spawn: "auto"`，加载时取该坐标的地表高度再加一格。超平坦世界还是 -60，普通地形落到地面，不会再把人埋进石头里
- 想固定坐标仍然可以写 `x,y,z`

## 1.12

- 监听世界加载事件，个人世界一被加载就自动收尾，不再需要手动补步骤
- 自动删 `data/paper/metadata.dat`，避免 UUID 冲突导致下次加载失败
- 自动补 WorldGuard 全图保护，并给主人设好 `pw.visit` 和 `region.bypass`
- 自动把出生点设成配置里的 `spawn`，默认 `0,-60,0`

## 1.11

- 玩家进出个人世界的传送写进 `plugins/PersonalWorld/transfers.yml`
- 键是 `yyyy-MM-dd/HH:mm:ss`，值是 ` 玩家 玩家从[ 源 ]传送至[ 目标 ]世界.`
- 同一秒多次传送自动加 `#2`、`#3` 后缀，不会互相覆盖
- 只在涉及个人世界时记，主世界之间来回不记
- config.yml 里 `log-transfers: true` 可以关掉

## 1.10

- 关闭公开时，世界里的非信任玩家当场送回主世界出生点
- 主人自己、管理员、被 trust 的人不受影响
- 提示里带上这次送走了几个人

## 1.9

- `/pw menu` 加翻页，一页 45 个世界，底行留出导航位
- 只有后面真的还有世界才显示"下一页"，第一页不显示"上一页"
- 多页时标题带页码 `(1/3)`，中间放一张纸显示当前位置

## 1.8

- `/pw public [on|off]` 切换世界公开状态，不带参数就是取反
- `/pw menu` 打开公开世界菜单，一个世界一个玩家头颅，点一下直接传送
- 未公开的世界不出现在菜单里，`/pw visit` 也进不去，会提示对方未公开
- 公开列表存在 `plugins/PersonalWorld/data.yml`，重启不丢
- `/pw list` 和 `/pwadmin list` 标出哪些世界公开了

## 1.7

- 无人在线超过 5 分钟自动卸载世界，玩家 `/pw home` 或 `/pw visit` 时按需拉回来
- 每个个人世界以 0,0 为中心设 1024 格建造边界，防止玩家跑太远把地图文件撑大
- 这两项都进了 config.yml，可以关掉

## 1.6

- `/pw untrust` 撤权时如果对方正站在这个世界里，直接送回主世界出生点
- 新增 `/pw kick`，主人能把人请出去但保留权限
- 新增 `/pw who`，看自己世界里有哪些人
- 新增 `/pw setspawn`，设置世界出生点
- 新增 `/pwadmin list` 和 `/pwadmin unload`
- 信任拆成两个权限：`pw.visit.<世界>` 管进不进得去，`worldguard.region.bypass.<世界>` 管能不能建。之前只靠后者，遇到 admin 组的 `worldguard.*` 撤不干净

## 1.5

- 新增 `/pw visit`，被信任的人可以主动进别人的世界，主人离线也行
- 新增 `/pw list`，列出自己的和能进的世界
- 新增 `/pw delete`，自助删世界
- 全套 TAB 补全
- `/pw home` 改成按需加载，不再走 MW 的 loadWorld

## 1.4

- 创建世界改用 Paper 原生 `WorldCreator`，彻底绕开 MW 的 `WorldConfig.loadWorld()`
- 之前 1.0 到 1.3 都是调 MW 创建，运行期必然失败——MW 按旧路径找世界，Paper 26 已经换到 dimensions 目录下了
- 生成器参数直接从 server.properties 读，跟主世界保持一致
- 加了分步日志，创建失败能看出卡在哪一步

## 1.3

- 世界目录名改成玩家原始 ID，保留大小写和下划线
- 之前强制小写，导致 `CaperQwQ` 和 `caperqwq` 对不上

## 1.2

- 加了建筑命令拦截：不在自己世界、也没有信任权限时，`//` 开头的命令和 FAWE、Arceon、ezEdits、CurveBuilding、VoxelSniper 这些命令直接拦掉

## 1.1

- 接入 WorldGuard，每个个人世界建 `__global__` 区域，build、use、pvp、chest-access 四个 flag 全 deny
- 创建者自动获得 bypass 权限

## 1.0

- 第一版。`/pw create`、`/pw home`、`/pw trust`、`/pw untrust`
- 复制模板目录、删 metadata.dat、让 MW 加载、写 worlds.yml
- 那时候还没想到 MW 的 loadWorld 在 Paper 26 上根本走不通，后面几版都在填这个坑
