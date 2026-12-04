# 改动记录

从 1.0 到 1.7 一共八版，都是 2026 年 12 月 3 日到 4 日这一晚上改出来的。记一下每版动了什么。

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
