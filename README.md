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

## 权限

| 节点 | 默认 | 说明 |
|---|---|---|
| `pw.create` | true | 能不能建房 |
| `pw.admin` | op | 管理命令，同时跳过建筑工具拦截 |
| `pw.visit.<世界名>` | 动态 | 能不能进某个世界 |
| `worldguard.region.bypass.<世界名>` | 动态 | 那个世界里的建造权 |

`/pw trust` 一次给后两个，`/pw untrust` 一起撤。

## 配置

`plugins/PersonalWorld/config.yml`：

```yaml
template: muban           # 模板世界，必须常驻加载
prefix: ""                # 世界目录名前缀，留空就用玩家名
idle-unload-minutes: 5    # 没人多久后卸载，0 关掉
border-size: 1024         # 建造边界边长，0 不设
log-transfers: true       # 记录进出个人世界的传送
spawn: "0,-60,0"          # 世界加载后的出生点
```

## 导入现成世界

单机存档直接复制成 `world/dimensions/minecraft/<玩家名>`，然后 `/mw load <名字>`，或者让玩家 `/pw home` 拉起来。世界一加载，插件会自动做三件事：

1. 删掉 `data/paper/metadata.dat`，免得世界 UUID 和别处重复
2. 补 WorldGuard 全图保护，给主人设好 `pw.visit` 和 `region.bypass`
3. 把出生点设成 `spawn` 配置的值，默认 `0,-60,0`

所以导入之后不用再手动 `/pwadmin protect` 和 `/pw setspawn`。

## 传送记录

进出个人世界的传送会写进 `plugins/PersonalWorld/transfers.yml`：

```yaml
'2026-12-04/14:20:11': ' CaperQwQ 玩家从[ plot501 ]传送至[ caper ]世界.'
```

只在源世界或目标世界是个人世界时才记，主世界之间来回不记。同一秒多次会自动加 `#2`、`#3` 后缀。不想要就把 `log-transfers` 设成 false。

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
