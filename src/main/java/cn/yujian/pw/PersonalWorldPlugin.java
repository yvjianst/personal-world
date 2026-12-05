package cn.yujian.pw;

import com.bergerkiller.bukkit.mw.WorldConfig;
import com.bergerkiller.bukkit.mw.WorldConfigStore;
import com.bergerkiller.bukkit.mw.WorldManager;
import com.bergerkiller.bukkit.mw.WorldStartupLoadMode;
import io.github.lumine1909.customworldheight.CustomWorldHeight;
import org.bukkit.configuration.ConfigurationSection;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldedit.math.BlockVector3;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public class PersonalWorldPlugin extends JavaPlugin implements Listener, TabCompleter {

    private static final Set<String> RESERVED = Set.of("world", "overworld", "nether", "the_end",
            "plot51", "plot201", "plot501", "muban", "pw_tmpl");
    private static final Set<String> BUILD_COMMANDS = Set.of(
            "fawe", "we", "worldedit", "arceon", "ez", "ezedits", "curve", "curvebuilding",
            "vs", "voxelsniper", "brush", "mask", "pattern", "mat", "paste", "copy", "cut",
            "schem", "schematic", "up", "cyl", "hcyl", "sphere", "hsphere", "pyramid",
            "walls", "faces", "move", "stack", "regen", "naturalize", "overlay", "flora");
    private static final String MENU_TITLE = "§6公开的个人世界";
    /** 正在生成世界中的玩家，防止菜单连点重复创建 */
    private final java.util.Set<String> creating = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** 个人世界里临时挂上的建筑工具权限，离开世界就撤掉，不写进 LuckPerms */
    private final Map<java.util.UUID, PermissionAttachment> buildAttachments = new HashMap<>();
    /** 个人世界内开放的建筑工具权限，和地皮包同一套节点 */
    private static final List<String> BUILD_NODES = List.of(
            "fawe.permpack.basic", "fawe.worldguard", "fawe.voxelbrush",
            "axiom.use", "axiom.build.*", "axiom.editor.*", "axiom.tool.*",
            "axiom.builder_tool.*", "axiom.capability.*", "axiom.chunk.*",
            "axiom.player.*", "axiom.entity.*",
            "arceon.basic", "arceon.intermediate", "arceon.advanced",
            "ezedits.permpack.basic", "ezedits.permpack.intermediate", "ezedits.permpack.advanced",
            "CurveBuilding.bc", "CurveBuilding.pos",
            "bettergopaint.use", "headdb.basic", "debugstickpro.basic", "gobrush.use");
    private static final String READY_MARK = ".pw-ready";
    private static final String IMPORT_MARK = ".pw-imported";
    /** VoxelSniper 开放的刷子：只放建筑常用；刷怪、放火、雷击、整区块重生、克隆与移动不给 */
    private static final List<String> VS_BRUSHES = List.of(
            "voxel", "ball", "disc", "voxeldisc", "voxeldiscface", "cylinder",
            "ellipse", "ellipsoid", "blob", "splatterball", "splatterdisc",
            "splatteroverlay", "splattervoxel", "splattervoxeldisc", "overlay", "underlay",
            "filldown", "flat", "clean", "snow", "snowcone", "drain",
            "set", "erode", "erodeblend", "extrude", "line", "ring", "comet",
            "canyon", "canyonselection", "dome", "ocean", "flatocean",
            "generatetree", "tree", "rot2d", "rot2dvert", "rot3d", "rotation",
            "ruler", "scanner", "stencil", "stencillist", "sign", "signoverwrite",
            "blend", "blendball", "blenddisc", "blendvoxel", "blendvoxeldisc",
            "painting", "jaggedline", "pull", "spline", "spiral", "spiralstaircase",
            "threepointcircle", "triangle", "warp", "voltmeter", "checkervoxeldisc",
            "blockreset", "blockresetsurface");

    /** 建筑权限组：节点全在这里，挂到玩家身上时带 world 上下文，只在该世界生效 */
    private static final String BUILD_GROUP = "pw_build";
    private static final int BUILD_GROUP_VERSION = 1;

    private String template = "muban";
    private String prefix = "";
    private int idleMinutes = 5;
    private int borderSize = 0;
    private final Map<String, Long> emptySince = new HashMap<>();
    private final Set<String> publicWorlds = new HashSet<>();
    private File dataFile;
    private YamlConfiguration data;
    private boolean logTransfers = true;
    private File transferFile;
    private YamlConfiguration transferData;
    private int spawnX = 0;
    private int spawnY = -60;
    private int spawnZ = 0;
    private boolean spawnAuto = false;
    private final Map<String, String> worldSpawns = new HashMap<>();
    private final Map<String, String> worldOwners = new HashMap<>();
    /** 共同管理者：项目世界可以有多个 owner，权限跟主 owner 一样 */
    private final Map<String, List<String>> worldCoOwners = new HashMap<>();
    private final Map<String, List<String>> worldTrusted = new HashMap<>();
    /** 玩家名小写 -> 世界名，保证一个人只有一个 pw home */
    private final Map<String, String> playerHome = new HashMap<>();
    private BukkitTask reconcileTask;
    private BukkitTask autoUnloadTask;

    @Override
    public void onEnable() {
        loadSettings();
        importWorlds();
        recoverImportedWorlds();
        getLogger().info("个人世界已启用 | 模板=" + template + " | 前缀=" + (prefix.isEmpty() ? "(无，用玩家名)" : prefix)
                + " | 空闲卸载=" + (idleMinutes > 0 ? idleMinutes + "分钟" : "关闭")
                + " | 边界=" + (borderSize > 0 ? borderSize + "格" : "不设")
                + " | 公开世界=" + publicWorlds.size()
                + " | 传送记录=" + (logTransfers ? "开" : "关"));
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskLater(this, this::protectExisting, 80L);
        Bukkit.getScheduler().runTaskLater(this, this::reconcileWorldEntries, 100L);
        Bukkit.getScheduler().runTaskLater(this, this::ensureBuildGroup, 20L);
        if (getCommand("pw") != null) getCommand("pw").setTabCompleter(this);
        if (getCommand("pwadmin") != null) getCommand("pwadmin").setTabCompleter(this);
        startTasks();
    }

    /** 读 config.yml 和 data.yml，插件启动和 /pwadmin reload 都走这里 */
    private void loadSettings() {
        saveDefaultConfig();
        reloadConfig();
        template = getConfig().getString("template", "muban");
        prefix = getConfig().getString("prefix", "");
        idleMinutes = getConfig().getInt("idle-unload-minutes", 5);
        borderSize = getConfig().getInt("border-size", 0);
        logTransfers = getConfig().getBoolean("log-transfers", true);

        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        dataFile = new File(getDataFolder(), "data.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);

        publicWorlds.clear();
        worldSpawns.clear();
        worldOwners.clear();
        worldCoOwners.clear();
        worldTrusted.clear();
        playerHome.clear();
        emptySince.clear();

        publicWorlds.addAll(data.getStringList("public-worlds"));
        if (data.isConfigurationSection("spawns")) {
            for (String k : data.getConfigurationSection("spawns").getKeys(false)) {
                worldSpawns.put(k.toLowerCase(Locale.ROOT), data.getString("spawns." + k));
            }
        }
        if (data.isConfigurationSection("owners")) {
            for (String k : data.getConfigurationSection("owners").getKeys(false)) {
                String v = data.getString("owners." + k);
                if (v == null || v.isEmpty()) {
                    List<String> list = data.getStringList("owners." + k);
                    if (!list.isEmpty()) v = list.get(0);
                }
                if (v != null && !v.isEmpty()) worldOwners.put(k.toLowerCase(Locale.ROOT), v);
            }
        }
        if (data.isConfigurationSection("worlds")) {
            for (String k : data.getConfigurationSection("worlds").getKeys(false)) {
                String key = k.toLowerCase(Locale.ROOT);
                String wOwner = data.getString("worlds." + k + ".owner");
                if (wOwner != null && !wOwner.isEmpty()) worldOwners.put(key, wOwner);
                List<String> co = data.getStringList("worlds." + k + ".co-owners");
                if (!co.isEmpty()) worldCoOwners.put(key, new ArrayList<>(co));
                String home = data.getString("worlds." + k + ".home-of");
                if (home != null && !home.isEmpty()) {
                    playerHome.put(home.toLowerCase(Locale.ROOT), key);
                }
                List<String> tr = data.getStringList("worlds." + k + ".trusted");
                if (!tr.isEmpty()) worldTrusted.put(key, new ArrayList<>(tr));
            }
        }

        transferFile = new File(getDataFolder(), "transfers.yml");
        transferData = YamlConfiguration.loadConfiguration(transferFile);

        spawnAuto = false;
        spawnX = 0;
        spawnY = -60;
        spawnZ = 0;
        String sp = getConfig().getString("spawn", "auto");
        if (sp != null && sp.trim().equalsIgnoreCase("auto")) {
            spawnAuto = true;
        } else {
            String[] sps = sp == null ? new String[0] : sp.split(",");
            if (sps.length >= 3) {
                try {
                    spawnX = Integer.parseInt(sps[0].trim());
                    spawnY = Integer.parseInt(sps[1].trim());
                    spawnZ = Integer.parseInt(sps[2].trim());
                } catch (NumberFormatException ex) {
                    getLogger().warning("spawn 配置格式不对，改成自动取地表");
                    spawnAuto = true;
                }
            } else {
                spawnAuto = true;
            }
        }

        if (getConfig().getBoolean("world-rules.enabled", true)) {
            for (World w : Bukkit.getWorlds()) applyWorldRules(w);
        }
    }

    /**
     * 给世界套统一的运行规则。难度、PVP、刷怪、幻翼、巡逻队、流浪商人、火蔓延都在这里，
     * 每次世界加载都会重新套一遍，导入的存档原本是普通难度也压成配置里的值。
     */
    private void applyWorldRules(World w) {
        if (w == null) return;
        if (!getConfig().getBoolean("world-rules.enabled", true)) return;
        Difficulty diff = Difficulty.PEACEFUL;
        String ds = getConfig().getString("world-rules.difficulty", "PEACEFUL");
        try {
            if (ds != null) diff = Difficulty.valueOf(ds.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            getLogger().warning("world-rules.difficulty 填的不是 PEACEFUL/EASY/NORMAL/HARD，按 PEACEFUL 处理");
        }
        try {
            w.setDifficulty(diff);
            w.setPVP(getConfig().getBoolean("world-rules.pvp", false));
            setBoolRule(w, GameRule.DO_MOB_SPAWNING, getConfig().getBoolean("world-rules.mob-spawning", false));
            setBoolRule(w, GameRule.DO_MOB_LOOT, getConfig().getBoolean("world-rules.mob-loot", false));
            setBoolRule(w, GameRule.DO_FIRE_TICK, getConfig().getBoolean("world-rules.fire-tick", false));
            setBoolRule(w, GameRule.DO_INSOMNIA, getConfig().getBoolean("world-rules.phantom", false));
            setBoolRule(w, GameRule.DO_PATROL_SPAWNING, getConfig().getBoolean("world-rules.patrol", false));
            setBoolRule(w, GameRule.DO_TRADER_SPAWNING, getConfig().getBoolean("world-rules.trader", false));
            setBoolRule(w, GameRule.DISABLE_RAIDS, true);
            getLogger().info("已套用世界规则 " + w.getName() + "：难度 " + w.getDifficulty()
                    + "，刷怪 " + w.getGameRuleValue(GameRule.DO_MOB_SPAWNING));
        } catch (Throwable t) {
            getLogger().warning("套用世界规则失败 " + w.getName() + ": " + t);
        }
    }

    private void setBoolRule(World w, GameRule<Boolean> rule, boolean v) {
        try {
            w.setGameRule(rule, v);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 进入个人世界时给主人或被信任者挂上建筑工具权限，离开世界立刻收回。
     * 权限只存在于 Bukkit 的附件里，不写进 LuckPerms，所以不会漏到其他世界，
     * 世界数量多了也不会在权限库里堆一堆动态节点。
     */
    private void applyBuildAccess(Player p) {
        removeBuildAccess(p);
        if (p == null || !p.isOnline()) return;
        World w = p.getWorld();
        String n = w.getName().toLowerCase(Locale.ROOT);
        if (isSystemWorld(n)) return;
        if (dirByName(n) == null) return;
        if (!canBuildIn(p, n)) return;
        try {
            PermissionAttachment att = p.addAttachment(this);
            for (String node : BUILD_NODES) att.setPermission(node, true);
            att.setPermission("voxelsniper.sniper", true);
            for (String b : VS_BRUSHES) att.setPermission("voxelsniper.brush." + b, true);
            p.recalculatePermissions();
            buildAttachments.put(p.getUniqueId(), att);
            getLogger().info("建筑权限已挂载 " + p.getName() + " @" + n
                    + "，自检 fawe=" + p.hasPermission("fawe.permpack.basic")
                    + " axiom=" + p.hasPermission("axiom.use")
                    + " arceon=" + p.hasPermission("arceon.basic")
                    + " vs=" + p.hasPermission("voxelsniper.sniper"));
            p.sendMessage("§a本世界建筑工具已启用");
        } catch (Throwable t) {
            getLogger().warning("挂建筑权限失败 " + p.getName() + ": " + t);
        }
    }

    /** 一个世界的全部管理者：主 owner 在前，共同管理者在后 */
    private List<String> ownersOf(String worldName) {
        String key = worldName == null ? "" : worldName.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        String primary = worldOwners.get(key);
        if (primary != null && !primary.isEmpty()) out.add(primary);
        List<String> co = worldCoOwners.get(key);
        if (co != null) {
            for (String c : co) {
                if (c == null || c.isEmpty()) continue;
                boolean dup = false;
                for (String o : out) {
                    if (o.equalsIgnoreCase(c)) {
                        dup = true;
                        break;
                    }
                }
                if (!dup) out.add(c);
            }
        }
        if (out.isEmpty()) {
            File d = dirByName(key);
            if (d != null) out.add(ownerOf(d));
        }
        return out;
    }

    private boolean isOwner(String worldName, String playerName) {
        if (worldName == null || playerName == null) return false;
        for (String o : ownersOf(worldName)) {
            if (o.equalsIgnoreCase(playerName)) return true;
        }
        return false;
    }

    /**
     * 世界类型：世界名就是某位玩家、且只有他一个管理者，算个人世界；
     * 名字不对应玩家又有多个管理者，算项目世界，设置由全体管理者共管。
     */
    private String worldKind(String worldName) {
        List<String> os = ownersOf(worldName);
        String key = worldName == null ? "" : worldName.toLowerCase(Locale.ROOT);
        String bare = key;
        if (!prefix.isEmpty() && bare.startsWith(prefix.toLowerCase(Locale.ROOT))) {
            bare = bare.substring(prefix.length());
        }
        boolean namedPlayer = !bare.isEmpty()
                && (Bukkit.getPlayerExact(bare) != null || Bukkit.getOfflinePlayer(bare).hasPlayedBefore());
        if (os.size() > 1) return "project";
        if (os.size() == 1 && namedPlayer && bare.equalsIgnoreCase(os.get(0))) return "personal";
        return namedPlayer ? "personal" : "project";
    }

    private String kindText(String worldName) {
        return "project".equals(worldKind(worldName)) ? "项目世界" : "个人世界";
    }

    /** 玩家要操作的世界：人在自己管理的世界里就先认这个，否则认 home，再不然认他管理的第一个 */
    private String managedWorldOf(Player p) {
        if (p != null && isOwner(p.getWorld().getName(), p.getName())) {
            return p.getWorld().getName().toLowerCase(Locale.ROOT);
        }
        String home = homeWorldOf(p.getName());
        if (isOwner(home, p.getName())) return home;
        for (String w : worldOwners.keySet()) {
            if (isOwner(w, p.getName())) return w;
        }
        return home;
    }

    /** 主人、信任名单里的人，或者手上已经有这个世界的 bypass 权限 */
    private boolean canBuildIn(Player p, String worldName) {
        if (isOwner(worldName, p.getName())) return true;
        List<String> tr = worldTrusted.get(worldName);
        if (tr != null) {
            for (String t : tr) {
                if (t.equalsIgnoreCase(p.getName())) return true;
            }
        }
        return p.hasPermission("worldguard.region.bypass." + worldName);
    }

    private void removeBuildAccess(Player p) {
        if (p == null) return;
        PermissionAttachment att = buildAttachments.remove(p.getUniqueId());
        if (att == null) return;
        try {
            p.removeAttachment(att);
            p.recalculatePermissions();
        } catch (Throwable ignored) {
        }
    }

    /** 按当前配置起后台任务，reload 时先把旧的停掉再起 */
    private void startTasks() {
        if (reconcileTask != null) reconcileTask.cancel();
        reconcileTask = Bukkit.getScheduler().runTaskTimer(this, this::reconcileWorldEntries, 20L * 60, 20L * 60);
        if (autoUnloadTask != null) {
            autoUnloadTask.cancel();
            autoUnloadTask = null;
        }
        if (idleMinutes > 0) {
            autoUnloadTask = Bukkit.getScheduler().runTaskTimer(this, this::autoUnload, 20L * 60, 20L * 60);
        }
    }

    @Override
    public void onDisable() {
        if (transferData != null && transferFile != null) {
            try {
                transferData.save(transferFile);
            } catch (IOException e) {
                getLogger().warning("保存传送记录失败: " + e);
            }
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            removeBuildAccess(p);
        }
        buildAttachments.clear();
    }

    private void autoUnload() {
        long now = System.currentTimeMillis();
        long idleMs = idleMinutes * 60_000L;
        for (World w : new ArrayList<>(Bukkit.getWorlds())) {
            String n = w.getName().toLowerCase(Locale.ROOT);
            if (isSystemWorld(n)) continue;
            if (!w.getPlayers().isEmpty()) {
                emptySince.remove(n);
                continue;
            }
            long since = emptySince.computeIfAbsent(n, k -> now);
            if (now - since >= idleMs) {
                emptySince.remove(n);
                if (Bukkit.unloadWorld(w, true)) {
                    getLogger().info("空闲超时，已卸载世界 " + n + "（/pw home 或 /pw visit 时自动加载）");
                } else {
                    getLogger().warning("空闲卸载失败 " + n);
                }
            }
        }
    }

    private void applyBorder(World w) {
        try {
            WorldBorder b = w.getWorldBorder();
            if (borderSize <= 0) {
                b.reset();
                return;
            }
            b.setCenter(0, 0);
            b.setSize(borderSize);
            b.setWarningDistance(0);
            b.setDamageAmount(0);
            b.setDamageBuffer(0);
        } catch (Throwable t) {
            getLogger().warning("设置建造边界失败 " + w.getName() + ": " + t);
        }
    }

    private void protectExisting() {
        for (World w : Bukkit.getWorlds()) {
            String n = w.getName().toLowerCase(Locale.ROOT);
            if (isSystemWorld(n)) continue;
            protectWorld(w, worldOwners.getOrDefault(n, n));
            applyBorder(w);
        }
    }

    private boolean isSystemWorld(String n) {
        return RESERVED.contains(n) || n.startsWith("plot");
    }

    private File worldsDir() {
        World t = Bukkit.getWorld(template);
        if (t != null && t.getWorldFolder().getParentFile() != null) {
            return t.getWorldFolder().getParentFile();
        }
        File container = Bukkit.getWorldContainer();
        File a = new File(container, "world" + File.separator + "dimensions" + File.separator + "minecraft");
        if (a.isDirectory()) return a;
        File b = new File(container, "dimensions" + File.separator + "minecraft");
        if (b.isDirectory()) return b;
        File c = new File(container, "world" + File.separator + "world" + File.separator + "dimensions" + File.separator + "minecraft");
        if (c.isDirectory()) return c;
        return a;
    }

    private String worldNameOf(String playerName) {
        return (prefix + playerName).toLowerCase(Locale.ROOT);
    }

    private File worldDirOf(String playerName) {
        return new File(worldsDir(), prefix + playerName);
    }

    private void importWorlds() {
        Path inbox = getDataFolder().toPath().resolve("imports");
        try {
            Files.createDirectories(inbox);
            if (!getConfig().getBoolean("imports.enabled", true)) return;
            try (Stream<Path> entries = Files.list(inbox)) {
                for (Path entry : entries.filter(Files::isDirectory).toList()) {
                    try {
                        importWorld(entry);
                    } catch (IOException | RuntimeException ex) {
                        getLogger().warning("跳过导入 " + entry.getFileName() + "： " + ex.getMessage());
                    }
                }
            }
        } catch (IOException ex) {
            getLogger().warning("读取个人世界导入目录失败： " + ex.getMessage());
        }
    }

    private void importWorld(Path source) throws IOException {
        String owner = source.getFileName().toString();
        String name = owner.toLowerCase(Locale.ROOT);
        if (!owner.matches("[A-Za-z0-9_]{1,16}") || isSystemWorld(name) || name.startsWith("pw_")) {
            throw new IOException("目录名必须是玩家名，且不能使用系统世界名称");
        }
        String existingHome = playerHome.get(name);
        if (existingHome != null && !name.equals(existingHome)) {
            throw new IOException("玩家已有其他 home 绑定");
        }
        if (dirByName(name) != null || Bukkit.getWorld(name) != null || worldOwners.containsKey(name)) {
            throw new IOException("同名世界已存在，保留当前世界和原档");
        }
        Path root = source;
        if (!Files.isRegularFile(root.resolve("level.dat"))) {
            try (Stream<Path> children = Files.list(source)) {
                List<Path> roots = children.filter(Files::isDirectory)
                        .filter(path -> Files.isRegularFile(path.resolve("level.dat"))).toList();
                if (roots.size() == 1) root = roots.getFirst();
            }
        }
        validateImport(root);
        Path stage = Files.createTempDirectory(getDataFolder().toPath(), "import-stage-");
        try {
            for (String file : List.of("level.dat", "region", "entities", "poi", "data", "DIM-1", "DIM1", "datapacks")) {
                Path src = root.resolve(file);
                if (!Files.exists(src)) continue;
                if (Files.isDirectory(src)) copyDir(src, stage.resolve(file));
                else Files.copy(src, stage.resolve(file));
            }
            Files.deleteIfExists(stage.resolve("data/paper/metadata.dat"));
            Files.writeString(stage.resolve(IMPORT_MARK), owner);
            Files.move(stage, worldsDir().toPath().resolve(owner));
            getLogger().info("导入完成 " + owner + "，玩家可使用 /pw home");
            Path archive = getDataFolder().toPath().resolve("imported");
            Files.createDirectories(archive);
            Files.move(source, archive.resolve(owner + "-" + java.util.UUID.randomUUID()));
        } finally {
            deleteQuietly(stage.toFile());
        }
    }

    private void validateImport(Path root) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            if (files.anyMatch(Files::isSymbolicLink)) throw new IOException("存档包含符号链接");
        }
        try (var level = new GZIPInputStream(Files.newInputStream(root.resolve("level.dat")))) {
            if (level.read() != 10 || level.readAllBytes().length < 3) {
                throw new IOException("level.dat 不是有效的 Java 世界数据");
            }
        }
        try (Stream<Path> regions = Files.list(root.resolve("region"))) {
            if (regions.noneMatch(path -> Files.isRegularFile(path)
                    && path.getFileName().toString().matches("r\\.-?\\d+\\.-?\\d+\\.mca")
                    && path.toFile().length() > 8192)) {
                throw new IOException("找不到有效的主世界区块文件");
            }
        }
    }

    private boolean isImported(File dir) {
        return dir != null && new File(dir, IMPORT_MARK).isFile();
    }

    private void recoverImportedWorlds() {
        File[] worlds = worldsDir().listFiles(File::isDirectory);
        if (worlds == null) return;
        for (File dir : worlds) {
            if (!isImported(dir)) continue;
            String owner = dir.getName();
            String name = owner.toLowerCase(Locale.ROOT);
            if (!worldOwners.containsKey(name)) {
                worldOwners.put(name, owner);
                playerHome.putIfAbsent(name, name);
                syncWorldEntry(name);
            }
            WorldConfig cfg = WorldConfig.get(name);
            cfg.setStartupLoadMode(WorldStartupLoadMode.IGNORE);
            cfg.setChunkGeneratorName("");
        }
        WorldConfigStore.saveAll();
    }

    private void preserveImportHeight(String name) {
        if (!getConfig().getBoolean("imports.preserve-height", true)
                || !Bukkit.getPluginManager().isPluginEnabled("CustomWorldHeight")) return;
        var heightPlugin = CustomWorldHeight.plugin;
        YamlConfiguration effective = new YamlConfiguration();
        for (String key : heightPlugin.getConfig().getKeys(false)) {
            ConfigurationSection rule = heightPlugin.getConfig().getConfigurationSection(key);
            if (rule == null || name.equalsIgnoreCase(rule.getString("world"))
                    || ("minecraft:" + name).equalsIgnoreCase(rule.getString("world"))) continue;
            ConfigurationSection copy = effective.createSection(key, rule.getValues(false));
            String regex = copy.getString("regex");
            if (regex != null) {
                copy.set("regex", "^(?!(?i:(?:minecraft:)?" + Pattern.quote(name) + ")$)(?:" + regex + ")");
            }
        }
        CustomWorldHeight.levelConfig.readData(effective);
    }

    private World createLoadedWorld(File dir, String name) {
        boolean preserveHeight = isImported(dir) && getConfig().getBoolean("imports.preserve-height", true)
                && Bukkit.getPluginManager().isPluginEnabled("CustomWorldHeight");
        try {
            if (preserveHeight) preserveImportHeight(name);
            return new WorldCreator(name).createWorld();
        } finally {
            if (preserveHeight) CustomWorldHeight.levelConfig.readData(CustomWorldHeight.plugin.getConfig());
        }
    }

    // ===== 万用加载器：把各种结构的存档整理成 Paper 能直接读的根目录 =====

    private boolean prepareWorldDir(File dir) {
        if (dir == null || !dir.isDirectory()) return false;
        if (isImported(dir)) return new File(dir, "level.dat").isFile()
                && regionBytes(new File(dir, "region")) > 8192;
        normalizeDirEntries(dir);
        long rootBytes = regionBytes(new File(dir, "region"));
        File src = findDataDir(dir, 0);
        long srcBytes = src == null ? 0 : regionBytes(new File(src, "region"));

        if (src != null && !src.equals(dir) && srcBytes > rootBytes) {
            String rel = dir.toPath().relativize(src.toPath()).toString();
            getLogger().info("适配世界目录 " + dir.getName() + "：取数据源 " + rel
                    + "（" + (srcBytes / 1048576) + "MB，根目录仅 " + (rootBytes / 1048576) + "MB）");
            try {
                for (String sub : new String[]{"region", "entities", "poi"}) {
                    File s = new File(src, sub);
                    if (s.isDirectory()) copyDir(s.toPath(), new File(dir, sub).toPath());
                }
                File srcLevel = new File(src, "level.dat");
                File rootLevel = new File(dir, "level.dat");
                if (srcLevel.isFile() && (!rootLevel.isFile() || rootLevel.length() < 1024)) {
                    Files.copy(srcLevel.toPath(), rootLevel.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                Files.deleteIfExists(dir.toPath().resolve("data").resolve("paper").resolve("metadata.dat"));
                touchReady(dir);
                return true;
            } catch (Exception ex) {
                getLogger().severe("适配世界目录失败 " + dir.getName() + ": " + ex);
                return false;
            }
        }
        if (rootBytes > 0) {
            if (src != null && !src.equals(dir)) fillAux(src, dir);
            touchReady(dir);
            return true;
        }
        return false;
    }

    /** region/entities/poi/data 被同名文件占位时先改名，否则 Paper 写区块会报 FileAlreadyExists */
    private void normalizeDirEntries(File dir) {
        for (String sub : new String[]{"region", "entities", "poi", "data"}) {
            File t = new File(dir, sub);
            if (!t.exists() || t.isDirectory()) continue;
            File junk = new File(dir, sub + ".bak");
            if (junk.exists()) junk = new File(dir, sub + ".bak" + System.currentTimeMillis());
            if (t.renameTo(junk)) {
                getLogger().warning("世界 " + dir.getName() + " 里的 " + sub + " 是文件，已改名为 " + junk.getName());
            }
        }
    }

    /** region 已经就位时，只补缺失的 entities/poi */
    private void fillAux(File src, File dst) {
        for (String sub : new String[]{"entities", "poi"}) {
            File s = new File(src, sub);
            if (!s.isDirectory()) continue;
            File d = new File(dst, sub);
            if (regionBytes(d) > 0) continue;
            try {
                copyDir(s.toPath(), d.toPath());
                getLogger().info("补齐世界 " + dst.getName() + " 的 " + sub + " 数据");
            } catch (Exception ex) {
                getLogger().warning("补齐 " + sub + " 失败 " + dst.getName() + ": " + ex);
            }
        }
    }

    private File findDataDir(File dir, int depth) {
        File best = null;
        long bestBytes = 0;
        long here = regionBytes(new File(dir, "region"));
        if (here > 0) {
            best = dir;
            bestBytes = here;
        }
        if (depth >= 5) return best;
        File[] subs = dir.listFiles(File::isDirectory);
        if (subs == null) return best;
        for (File s : subs) {
            String sn = s.getName();
            if (sn.equals("region") || sn.equals("entities") || sn.equals("poi")
                    || sn.equals("data") || sn.equals("playerdata") || sn.equals("datapacks")) continue;
            File r = findDataDir(s, depth + 1);
            if (r == null) continue;
            long rb = regionBytes(new File(r, "region"));
            if (rb > bestBytes) {
                bestBytes = rb;
                best = r;
            }
        }
        return best;
    }

    private long regionBytes(File regionDir) {
        if (regionDir == null || !regionDir.isDirectory()) return 0;
        File[] files = regionDir.listFiles((d, n) -> n.endsWith(".mca"));
        if (files == null) return 0;
        long total = 0;
        for (File f : files) total += f.length();
        return total;
    }

    private void touchReady(File dir) {
        try {
            Files.write(dir.toPath().resolve(READY_MARK),
                    java.util.Collections.singletonList("prepared"));
        } catch (IOException ignored) {
        }
    }

    private void loadAndRun(File dir, String worldName, Runnable after) {
        if (!dir.isDirectory()) {
            after.run();
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            boolean ready = prepareWorldDir(dir);
            Bukkit.getScheduler().runTask(this, () -> {
                if (Bukkit.getWorld(worldName) == null) {
                    try {
                        if (!ready) {
                            getLogger().warning("存档不完整，取消加载 " + worldName);
                        } else if (createLoadedWorld(dir, worldName) != null) {
                            getLogger().info("已加载世界 " + worldName);
                        }
                    } catch (Throwable t) {
                        getLogger().severe("加载世界失败 " + worldName + ": " + t);
                    }
                }
                after.run();
            });
        });
    }

    private String ownerOf(File dir) {
        String n = dir.getName();
        return n.length() > prefix.length() ? n.substring(prefix.length()) : n;
    }

    private File dirByName(String worldName) {
        File exact = new File(worldsDir(), worldName);
        if (exact.isDirectory()) return exact;
        File[] all = worldsDir().listFiles(File::isDirectory);
        if (all != null) {
            for (File f : all) {
                if (f.getName().equalsIgnoreCase(worldName)) return f;
            }
        }
        return null;
    }

    private boolean isPublic(String worldName) {
        return publicWorlds.contains(worldName.toLowerCase(Locale.ROOT));
    }

    private void setPublic(String worldName, boolean value) {
        String k = worldName.toLowerCase(Locale.ROOT);
        if (value) {
            publicWorlds.add(k);
        } else {
            publicWorlds.remove(k);
        }
        savePublicData();
    }

    private void saveWorldSpawn(String world, int x, int y, int z) {
        String key = world.toLowerCase(Locale.ROOT);
        String v = x + "," + y + "," + z;
        worldSpawns.put(key, v);
        data.set("spawns." + key, v);
        savePublicData();
    }

    /** 玩家自己的世界：先看显式绑定的 home，再看同名目录 */
    private String homeWorldOf(String playerName) {
        String bound = playerHome.get(playerName.toLowerCase(Locale.ROOT));
        if (bound != null && dirByName(bound) != null) return bound.toLowerCase(Locale.ROOT);
        if (worldDirOf(playerName).isDirectory()) return worldNameOf(playerName);
        return worldNameOf(playerName);
    }

    /** 把单个世界的档案写回 data.yml 的 worlds 段 */
    private void syncWorldEntry(String worldName) {
        String key = worldName.toLowerCase(Locale.ROOT);
        String owner = worldOwners.get(key);
        if (owner == null) {
            File d = dirByName(key);
            if (d != null) owner = ownerOf(d);
        }
        if (owner != null) {
            data.set("worlds." + key + ".owner", owner);
            data.set("owners." + key, owner);
        }
        List<String> co = worldCoOwners.get(key);
        data.set("worlds." + key + ".co-owners", co == null ? List.of() : new ArrayList<>(co));
        String home = null;
        for (Map.Entry<String, String> e : playerHome.entrySet()) {
            if (e.getValue().equalsIgnoreCase(key)) {
                home = e.getKey();
                break;
            }
        }
        if (home != null) data.set("worlds." + key + ".home-of", home);
        else data.set("worlds." + key + ".home-of", null);
        data.set("worlds." + key + ".trusted", worldTrusted.getOrDefault(key, List.of()));
        savePublicData();
    }

    /** 世界被删掉时同步清掉档案，别留悬空记录 */
    private void clearWorldMeta(String worldName) {
        String key = worldName.toLowerCase(Locale.ROOT);
        worldOwners.remove(key);
        worldCoOwners.remove(key);
        worldTrusted.remove(key);
        worldSpawns.remove(key);
        publicWorlds.remove(key);
        playerHome.values().removeIf(v -> v.equalsIgnoreCase(key));
        data.set("worlds." + key, null);
        data.set("owners." + key, null);
        data.set("spawns." + key, null);
        data.set("public-worlds", new ArrayList<>(publicWorlds));
        savePublicData();
    }

    /** 对账：目录新增就登记，目录没了就删档案，每分钟跑一次 */
    private void reconcileWorldEntries() {
        File base = worldsDir();
        File[] dirs = base.listFiles(File::isDirectory);
        Map<String, File> onDisk = new HashMap<>();
        if (dirs != null) {
            for (File d : dirs) {
                String w = d.getName().toLowerCase(Locale.ROOT);
                if (RESERVED.contains(w) || w.startsWith("plot") || w.startsWith("pw_")) continue;
                onDisk.put(w, d);
            }
        }
        boolean removed = false;
        for (String w : new ArrayList<>(worldOwners.keySet())) {
            if (!onDisk.containsKey(w)) {
                clearWorldMeta(w);
                getLogger().info("世界目录已不存在，档案已清理 " + w);
                removed = true;
            }
        }
        boolean added = false;
        for (String w : onDisk.keySet()) {
            if (!worldOwners.containsKey(w)) {
                added = true;
                break;
            }
        }
        if (added || removed) {
            syncAllWorldEntries();
        }
    }

    /** 启动时把 worlds 目录下每个个人世界都登记进 data.yml */
    private void syncAllWorldEntries() {
        if (!data.isConfigurationSection("worlds")) data.createSection("worlds");
        File base = worldsDir();
        File[] dirs = base.listFiles(File::isDirectory);
        getLogger().info("登记世界档案：目录 " + base.getAbsolutePath()
                + "，找到 " + (dirs == null ? 0 : dirs.length) + " 个");
        if (dirs == null) return;
        int count = 0;
        for (File d : dirs) {
            String w = d.getName().toLowerCase(Locale.ROOT);
            if (RESERVED.contains(w) || w.startsWith("plot") || w.startsWith("pw_")) continue;
            if (!worldOwners.containsKey(w)) worldOwners.put(w, ownerOf(d));
            String owner = worldOwners.get(w);
            data.set("worlds." + w + ".owner", owner);
            String home = null;
            for (Map.Entry<String, String> e : playerHome.entrySet()) {
                if (e.getValue().equalsIgnoreCase(w)) {
                    home = e.getKey();
                    break;
                }
            }
            if (home != null) data.set("worlds." + w + ".home-of", home);
            data.set("worlds." + w + ".trusted", worldTrusted.getOrDefault(w, List.of()));
            count++;
        }
        savePublicData();
        getLogger().info("登记世界档案完成，写入 " + count + " 个");
    }

    private void savePublicData() {
        try {
            data.set("public-worlds", new ArrayList<>(publicWorlds));
            data.save(dataFile);
        } catch (IOException e) {
            getLogger().warning("保存公开世界列表失败: " + e);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("pw")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("§c该命令只能由玩家执行");
                return true;
            }
            if (args.length == 0) {
                p.sendMessage("§6===== 个人世界 =====");
                p.sendMessage("§f/pw create §7- 创建你的个人世界");
                p.sendMessage("§f/pw enter §7- 一键进入：没世界就建，有世界就进");
                p.sendMessage("§f/pw home §7- 回到自己的世界");
                p.sendMessage("§f/pw menu §7- 打开公开世界菜单");
                p.sendMessage("§f/pw visit <玩家> §7- 进入别人的世界（公开直接进，未公开要授权）");
                p.sendMessage("§f/pw list §7- 查看你能进的世界");
                p.sendMessage("§f/pw public [世界名] [on|off] §7- 公开或关闭世界，省略世界名默认自己的家世界");
                p.sendMessage("§f/pw trust <玩家> §7- 授权对方进入并建造");
                p.sendMessage("§f/pw untrust <玩家> §7- 撤销授权并送出世界");
                p.sendMessage("§f/pw kick <玩家> §7- 把自己世界里的人请出去");
                p.sendMessage("§f/pw who §7- 看自己世界里现在有谁");
                p.sendMessage("§f/pw setspawn §7- 把当前位置设为世界出生点");
                p.sendMessage("§f/pw owner §7- 看世界管理者与类型（个人世界 / 项目世界）");
                p.sendMessage("§f/pw owner add <玩家> [世界名] §7- 拉人一起管理，设置共用");
                p.sendMessage("§f/pw owner remove <玩家> [世界名] §7- 取消某人的管理权限");
                p.sendMessage("§f/pw log [条数] §7- 看自己世界最近的进出记录");
                p.sendMessage("§f/pw delete §7- 删除自己的世界");
                return true;
            }
            String sub = args[0].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "create" -> {
                    if (!p.hasPermission("pw.create")) { p.sendMessage("§c你没有创建个人世界的权限"); return true; }
                    create(sender, p.getName(), p);
                }
                case "enter" -> enterPersonalWorld(p);
                case "home" -> teleportHome(p);
                case "log" -> {
                    String myWorld = homeWorldOf(p.getName());
                    File ld = dirByName(myWorld);
                    if (ld == null) {
                        p.sendMessage("§c你还没有个人世界");
                        return true;
                    }
                    int n = 10;
                    if (args.length >= 2) {
                        try {
                            n = Integer.parseInt(args[1]);
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    showWorldLog(p, myWorld, Math.max(1, Math.min(n, 50)));
                }
                case "menu" -> openPublicMenu(p);
                case "visit" -> {
                    if (args.length < 2) { p.sendMessage("§e用法: /pw visit <玩家名>"); return true; }
                    visit(p, args[1]);
                }
                case "list" -> listAccessible(p);
                case "public" -> {
                    String my = managedWorldOf(p);
                    if (dirByName(my) == null || !isOwner(my, p.getName())) {
                        p.sendMessage("§c你还没有管理中的世界，先 /pw create");
                        return true;
                    }
                    String worldArg = null;
                    Boolean stateArg = null;
                    boolean bad = false;
                    for (int i = 1; i < args.length; i++) {
                        String a = args[i].toLowerCase(Locale.ROOT);
                        if (a.equals("on") || a.equals("open")) {
                            if (stateArg != null) { bad = true; break; }
                            stateArg = true;
                        } else if (a.equals("off") || a.equals("close")) {
                            if (stateArg != null) { bad = true; break; }
                            stateArg = false;
                        } else if (worldArg == null) {
                            worldArg = args[i];
                        } else {
                            bad = true;
                            break;
                        }
                    }
                    if (bad) {
                        p.sendMessage("§e用法: /pw public [世界名] [on|off]");
                        return true;
                    }
                    String targetWorld;
                    if (worldArg == null) {
                        targetWorld = my;
                    } else {
                        File d = dirByName(worldArg);
                        if (d == null) {
                            p.sendMessage("§c没有找到这个世界: " + worldArg);
                            return true;
                        }
                        targetWorld = d.getName().toLowerCase(Locale.ROOT);
                        if (!isOwner(targetWorld, p.getName()) && !p.hasPermission("pw.admin")) {
                            p.sendMessage("§c这个世界不属于你");
                            return true;
                        }
                    }
                    boolean target = stateArg != null ? stateArg : !isPublic(targetWorld);
                    setPublic(targetWorld, target);
                    if (target) {
                        p.sendMessage("§a已公开 §f" + targetWorld + "§a，所有人可用 §f/pw visit " + p.getName() + " §a或从 §f/pw menu §a进入");
                    } else {
                        int kicked = 0;
                        for (Player pl : new ArrayList<>(Bukkit.getOnlinePlayers())) {
                            if (!pl.getWorld().getName().equalsIgnoreCase(targetWorld)) continue;
                            if (pl.getName().equalsIgnoreCase(p.getName())) continue;
                            if (pl.hasPermission("pw.admin")) continue;
                            if (pl.hasPermission("pw.visit." + targetWorld) || pl.hasPermission("worldguard.region.bypass." + targetWorld)) continue;
                            pl.teleport(mainSpawn());
                            pl.sendMessage("§e" + p.getName() + " 关闭了个人世界公开，已送你回主世界");
                            kicked++;
                        }
                        p.sendMessage("§7已取消公开 §f" + targetWorld + "§7，只有被你授权的人能进入"
                                + (kicked > 0 ? "§7，已送出 §f" + kicked + " §7人" : ""));
                    }
                }
                case "delete" -> deleteSelf(p);
                case "trust" -> {
                    String my = managedWorldOf(p);
                    if (dirByName(my) == null || !isOwner(my, p.getName())) {
                        p.sendMessage("§c你没有正在管理的世界，先 /pw create");
                        return true;
                    }
                    if (args.length < 2) {
                        List<String> tr = worldTrusted.getOrDefault(my, List.of());
                        p.sendMessage("§6===== " + my + " 信任名单 =====");
                        if (tr.isEmpty()) {
                            p.sendMessage("§7还没有信任任何人");
                        } else {
                            for (String t : tr) {
                                p.sendMessage("§f- " + t + (isOwner(my, t) ? " §7(管理者)" : ""));
                            }
                        }
                        p.sendMessage("§7用法: /pw trust <玩家> §8给某人建造与进入权限");
                        return true;
                    }
                    String target = args[1];
                    if (!target.matches("[A-Za-z0-9_]{1,16}")) { p.sendMessage("§c玩家名不合法"); return true; }
                    if (target.equalsIgnoreCase(p.getName())) { p.sendMessage("§c不用信任自己，你本来就是主人"); return true; }
                    if (isOwner(my, target)) { p.sendMessage("§f" + target + " §7已经是管理者，权限比信任更高"); return true; }
                    grantAccess(my, target);
                    p.sendMessage("§a已授权 §f" + target + " §a在 §f" + my + " §a建造，对方可用 §f/pw visit " + p.getName() + " §a进入");
                }
                case "untrust" -> {
                    String my = managedWorldOf(p);
                    if (!isOwner(my, p.getName())) { p.sendMessage("§c你没有正在管理的世界"); return true; }
                    if (args.length < 2) {
                        List<String> tr = worldTrusted.getOrDefault(my, List.of());
                        p.sendMessage("§6===== " + my + " 信任名单 =====");
                        if (tr.isEmpty()) p.sendMessage("§7还没有信任任何人");
                        else for (String t : tr) p.sendMessage("§f- " + t + (isOwner(my, t) ? " §7(管理者)" : ""));
                        p.sendMessage("§7用法: /pw untrust <玩家> §8撤销建造与进入权限");
                        return true;
                    }
                    String target = args[1];
                    if (isOwner(my, target)) { p.sendMessage("§c" + target + " 是管理者，请用 /pw owner remove 处理"); return true; }
                    List<String> tr = worldTrusted.getOrDefault(my, List.of());
                    boolean inList = tr.stream().anyMatch(n -> n.equalsIgnoreCase(target));
                    if (!inList) { p.sendMessage("§c" + target + " 不在信任名单里"); return true; }
                    revokeAccess(my, target);
                    Player tp = Bukkit.getPlayerExact(target);
                    if (tp != null && tp.getWorld().getName().equalsIgnoreCase(my)) {
                        tp.teleport(mainSpawn());
                        tp.sendMessage("§e" + p.getName() + " 撤销了你在其个人世界的权限，已送回主世界");
                    }
                    p.sendMessage("§a已撤销 §f" + target + " §a对 §f" + my + " §a的建造与进入权限");
                }
                case "kick" -> {
                    if (args.length < 2) { p.sendMessage("§e用法: /pw kick <玩家>"); return true; }
                    String my = managedWorldOf(p);
                    if (!isOwner(my, p.getName())) { p.sendMessage("§c你没有正在管理的世界"); return true; }
                    Player target = Bukkit.getPlayerExact(args[1]);
                    if (target == null) { p.sendMessage("§c玩家不在线"); return true; }
                    if (target.getName().equalsIgnoreCase(p.getName())) { p.sendMessage("§c不能请出自己"); return true; }
                    if (!target.getWorld().getName().equalsIgnoreCase(my)) {
                        p.sendMessage("§c" + target.getName() + " 不在你的世界里");
                        return true;
                    }
                    target.teleport(mainSpawn());
                    target.sendMessage("§e你被 " + p.getName() + " 请出了其个人世界");
                    p.sendMessage("§a已将 §f" + target.getName() + " §a移出你的世界");
                }
                case "who" -> {
                    String my = managedWorldOf(p);
                    java.util.List<String> names = new java.util.ArrayList<>();
                    for (Player pl : Bukkit.getOnlinePlayers()) {
                        if (pl.getWorld().getName().equalsIgnoreCase(my)) names.add(pl.getName());
                    }
                    if (names.isEmpty()) {
                        p.sendMessage("§6你的世界里现在没有人");
                    } else {
                        p.sendMessage("§6你世界里在线 §f" + names.size() + " §6人: §f" + String.join("§7, §f", names));
                    }
                }
                case "setspawn" -> {
                    String my = managedWorldOf(p);
                    if (!p.getWorld().getName().equalsIgnoreCase(my) || !isOwner(my, p.getName())) {
                        p.sendMessage("§c只能在自己管理的世界里设置出生点");
                        return true;
                    }
                    Location loc = p.getLocation();
                    p.getWorld().setSpawnLocation(loc);
                    saveWorldSpawn(my, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                    p.sendMessage(String.format("§a出生点已设为 §f%d %d %d", loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()));
                }
                case "owner" -> {
                    String subOwner = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "list";
                    String wn;
                    if (subOwner.equals("add") || subOwner.equals("remove") || subOwner.equals("del") || subOwner.equals("rm")) {
                        if (args.length < 3) { p.sendMessage("§e用法: /pw owner add|remove <玩家> [世界名]"); return true; }
                        String target = args[2];
                        if (!target.matches("[A-Za-z0-9_]{1,16}")) { p.sendMessage("§c玩家名不合法"); return true; }
                        if (args.length >= 4) {
                            File od = dirByName(args[3]);
                            if (od == null) { p.sendMessage("§c没有找到这个世界: " + args[3]); return true; }
                            wn = od.getName().toLowerCase(Locale.ROOT);
                        } else {
                            wn = managedWorldOf(p);
                        }
                        if (dirByName(wn) == null) { p.sendMessage("§c你没有正在管理的世界"); return true; }
                        if (!isOwner(wn, p.getName()) && !p.hasPermission("pw.admin")) {
                            p.sendMessage("§c这个世界不归你管");
                            return true;
                        }
                        if (subOwner.equals("add")) {
                            if (isOwner(wn, target)) { p.sendMessage("§7" + target + " 已经是 §f" + wn + " §7的管理者了"); return true; }
                            worldCoOwners.computeIfAbsent(wn, k -> new ArrayList<>()).add(target);
                            syncWorldEntry(wn);
                            grantAccess(wn, target);
                            p.sendMessage("§a已把 §f" + target + " §a加为 §f" + wn + " §a的管理者，"
                                    + "现共 §f" + ownersOf(wn).size() + " §a人（" + kindText(wn) + "）");
                        } else {
                            List<String> co = worldCoOwners.get(wn);
                            String primary = worldOwners.get(wn);
                            if (primary != null && primary.equalsIgnoreCase(target)) {
                                if (co == null || co.isEmpty()) {
                                    p.sendMessage("§c至少要留一个管理者，不能把人删空");
                                    return true;
                                }
                                String next = co.remove(0);
                                worldOwners.put(wn, next);
                                playerHome.put(next.toLowerCase(Locale.ROOT), wn);
                                p.sendMessage("§7主管理者移交给 §f" + next);
                            } else if (co != null) {
                                co.removeIf(n -> n.equalsIgnoreCase(target));
                                if (co.isEmpty()) worldCoOwners.remove(wn);
                            } else {
                                p.sendMessage("§c" + target + " 不是这个世界的管理者");
                                return true;
                            }
                            syncWorldEntry(wn);
                            revokeAccess(wn, target);
                            Player off = Bukkit.getPlayerExact(target);
                            if (off != null && off.getWorld().getName().equalsIgnoreCase(wn)) {
                                off.teleport(mainSpawn());
                                off.sendMessage("§e" + p.getName() + " 取消了你在 " + wn + " 的管理权限，已送回主世界");
                            }
                            p.sendMessage("§a已取消 §f" + target + " §a对 §f" + wn + " §a的管理权限");
                        }
                        return true;
                    }
                    wn = args.length >= 2 && !subOwner.equals("list")
                            ? (dirByName(args[1]) != null ? dirByName(args[1]).getName().toLowerCase(Locale.ROOT) : null)
                            : managedWorldOf(p);
                    if (wn == null || dirByName(wn) == null) { p.sendMessage("§c没有找到这个世界"); return true; }
                    List<String> os = ownersOf(wn);
                    p.sendMessage("§6===== " + wn + "（" + kindText(wn) + "）=====");
                    p.sendMessage("§7管理者 §f" + os.size() + " §7人: §f" + String.join("§7, §f", os));
                    if ("project".equals(worldKind(wn))) {
                        p.sendMessage("§7项目世界：以上管理者都能改世界设置");
                    } else {
                        p.sendMessage("§7个人世界：设置只有本人能改，可 /pw owner add <玩家> 拉人共管");
                    }
                }
                default -> p.sendMessage("§e输入 §f/pw §e查看全部用法");
            }
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("pwadmin")) {
            if (!sender.hasPermission("pw.admin")) { sender.sendMessage("§c没有权限"); return true; }
            if (args.length == 0) {
                sender.sendMessage("§e/pwadmin create <玩家> §7代建");
                sender.sendMessage("§e/pwadmin delete <世界名> §7删除");
                sender.sendMessage("§e/pwadmin protect <世界名> <主人> §7补保护");
                sender.sendMessage("§e/pwadmin list §7列出所有个人世界");
                sender.sendMessage("§e/pwadmin unload <世界名> §7卸载省内存");
                sender.sendMessage("§e/pwadmin border <边长|off> §7设置或关闭所有个人世界边界");
                sender.sendMessage("§e/pwadmin setspawn <世界名> [x y z] §7给任意世界设出生点");
                sender.sendMessage("§e/pwadmin assign <世界名> <玩家> §7把世界绑给某个玩家，他 /pw home 直接进");
                sender.sendMessage("§e/pwadmin goto <世界名> §7进任意世界，不会触发重新生成");
                sender.sendMessage("§e/pwadmin log <世界名> [条数] §7看某个世界的进出记录");
                return true;
            }
            String sub = args[0].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "create" -> {
                    if (args.length < 2) { sender.sendMessage("§e用法: /pwadmin create <玩家>"); return true; }
                    create(sender, args[1], Bukkit.getPlayerExact(args[1]));
                }
                case "delete" -> {
                    if (args.length < 2) { sender.sendMessage("§e用法: /pwadmin delete <世界名>"); return true; }
                    deleteWorld(sender, args[1].toLowerCase(Locale.ROOT));
                }
                case "unload" -> {
                    if (args.length < 2) { sender.sendMessage("§e用法: /pwadmin unload <世界名>"); return true; }
                    String n = args[1].toLowerCase(Locale.ROOT);
                    World uw = Bukkit.getWorld(n);
                    if (uw == null) { sender.sendMessage("§c世界未加载: " + n); return true; }
                    if (!uw.getPlayers().isEmpty()) { sender.sendMessage("§c还有人在这世界里，无法卸载"); return true; }
                    if (WorldManager.unload(uw)) sender.sendMessage("§a已卸载 " + n + "，玩家 /pw visit 时会自动加载");
                    else sender.sendMessage("§c卸载失败: " + n);
                }
                case "list" -> listAllWorlds(sender);
                case "setspawn" -> {
                    if (args.length < 2) { sender.sendMessage("§e用法: /pwadmin setspawn <世界名> [x y z]"); return true; }
                    String wn = args[1].toLowerCase(Locale.ROOT);
                    World tw = Bukkit.getWorld(wn);
                    if (tw == null) {
                        File td = dirByName(wn);
                        if (td == null) { sender.sendMessage("§c没有这个世界: " + wn); return true; }
                        try {
                            if (prepareWorldDir(td)) tw = createLoadedWorld(td, wn);
                        } catch (Throwable t) {
                            getLogger().severe("加载世界失败 " + wn + ": " + t);
                        }
                    }
                    if (tw == null) { sender.sendMessage("§c世界加载失败: " + wn); return true; }
                    int x;
                    int y;
                    int z;
                    if (args.length >= 5) {
                        try {
                            x = Integer.parseInt(args[2]);
                            y = Integer.parseInt(args[3]);
                            z = Integer.parseInt(args[4]);
                        } catch (NumberFormatException ex) {
                            sender.sendMessage("§e坐标要整数: /pwadmin setspawn <世界名> <x> <y> <z>");
                            return true;
                        }
                    } else if (sender instanceof Player ap && ap.getWorld().equals(tw)) {
                        x = ap.getLocation().getBlockX();
                        y = ap.getLocation().getBlockY();
                        z = ap.getLocation().getBlockZ();
                    } else {
                        sender.sendMessage("§e不在这个世界里，请给坐标: /pwadmin setspawn <世界名> <x> <y> <z>");
                        return true;
                    }
                    tw.setSpawnLocation(x, y, z);
                    saveWorldSpawn(wn, x, y, z);
                    sender.sendMessage("§a已把 " + wn + " 的出生点设为 " + x + " " + y + " " + z);
                }
                case "reload" -> {
                    loadSettings();
                    startTasks();
                    sender.sendMessage("§a配置与数据已重载：世界档案 " + worldOwners.size()
                            + " 个（管理者），公开世界 " + publicWorlds.size()
                            + " 个，出生点记录 " + worldSpawns.size()
                            + " 条，信任名单 " + worldTrusted.size() + " 份");
                    getLogger().info("已热重载 config.yml 与 data.yml，世界档案 " + worldOwners.size() + " 个");
                }
                case "assign" -> {
                    if (args.length < 3) { sender.sendMessage("§e用法: /pwadmin assign <世界名> <玩家>"); return true; }
                    String an = args[1].toLowerCase(Locale.ROOT);
                    File wd = dirByName(an);
                    if (wd == null) { sender.sendMessage("§c没有这个世界: " + an); return true; }
                    String owner = args[2];
                    String oldWorld = playerHome.get(owner.toLowerCase(Locale.ROOT));
                    if (oldWorld != null && !oldWorld.equalsIgnoreCase(an)) {
                        playerHome.remove(owner.toLowerCase(Locale.ROOT));
                        syncWorldEntry(oldWorld);
                        sender.sendMessage("§7已解除 " + owner + " 原来绑定的 " + oldWorld);
                    }
                    worldOwners.put(an, owner);
                    worldCoOwners.remove(an);
                    playerHome.put(owner.toLowerCase(Locale.ROOT), an);
                    syncWorldEntry(an);
                    World aw = Bukkit.getWorld(an);
                    if (aw != null) protectWorld(aw, owner);
                    sender.sendMessage("§a已把 " + an + " 绑定给 " + owner + "，对方 /pw home 直接进这个世界");
                }
                case "info" -> {
                    if (args.length < 2) { sender.sendMessage("§e用法: /pwadmin info <世界名>"); return true; }
                    String iw = args[1].toLowerCase(Locale.ROOT);
                    File iDir = dirByName(iw);
                    if (iDir == null) { sender.sendMessage("§c没有这个世界: " + iw); return true; }
                    List<String> iOwners = ownersOf(iw);
                    String iOwner = String.join("、", iOwners);
                    String iHome = null;
                    for (Map.Entry<String, String> e : playerHome.entrySet()) {
                        if (e.getValue().equalsIgnoreCase(iw)) { iHome = e.getKey(); break; }
                    }
                    List<String> iTr = worldTrusted.getOrDefault(iw, List.of());
                    sender.sendMessage("§6===== " + iDir.getName() + " =====");
                    sender.sendMessage("§7目录名: §f" + iDir.getName());
                    sender.sendMessage("§7管理者: §f" + iOwner + " §7(" + kindText(iw) + ")");
                    sender.sendMessage("§7home 归属: §f" + (iHome == null ? "未绑定" : iHome));
                    sender.sendMessage("§7信任者: §f" + (iTr.isEmpty() ? "无" : String.join("、", iTr)));
                    sender.sendMessage("§7公开: §f" + (isPublic(iw) ? "是" : "否"));
                    sender.sendMessage("§7出生点: §f" + worldSpawns.getOrDefault(iw, "auto"));
                    sender.sendMessage("§7大小: §f" + (dirSize(iDir) / 1048576) + " MB");
                }
                case "goto" -> {
                    if (args.length < 2) { sender.sendMessage("§e用法: /pwadmin goto <世界名>"); return true; }
                    if (!(sender instanceof Player gp)) { sender.sendMessage("§c该命令只能由玩家执行"); return true; }
                    String gn = args[1].toLowerCase(Locale.ROOT);
                    File gd = dirByName(gn);
                    if (gd == null) { sender.sendMessage("§c没有这个世界: " + gn); return true; }
                    World gw = Bukkit.getWorld(gn);
                    if (gw != null) {
                        applyBorder(gw);
                        gp.teleport(gw.getSpawnLocation());
                        sender.sendMessage("§a已进入 " + gw.getName());
                        return true;
                    }
                    sender.sendMessage("§7正在加载 " + gn + " ...");
                    loadAndRun(gd, gn, () -> {
                        World lw = Bukkit.getWorld(gn);
                        if (lw == null) { sender.sendMessage("§c加载失败: " + gn); return; }
                        applyBorder(lw);
                        gp.teleport(lw.getSpawnLocation());
                        sender.sendMessage("§a已进入 " + lw.getName());
                    });
                }
                case "log" -> {
                    if (args.length < 2) { sender.sendMessage("§e用法: /pwadmin log <世界名> [条数]"); return true; }
                    int n = 10;
                    if (args.length >= 3) {
                        try {
                            n = Integer.parseInt(args[2]);
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    showWorldLog(sender, args[1].toLowerCase(Locale.ROOT), Math.max(1, Math.min(n, 100)));
                }
                case "border" -> {
                    if (args.length < 2) { sender.sendMessage("§e用法: /pwadmin border <边长|off>"); return true; }
                    String v = args[1].toLowerCase(Locale.ROOT);
                    int size = 0;
                    if (!v.equals("off") && !v.equals("关") && !v.equals("关闭")) {
                        try {
                            size = Integer.parseInt(v);
                        } catch (NumberFormatException ex) {
                            sender.sendMessage("§e用法: /pwadmin border <边长|off>");
                            return true;
                        }
                        if (size < 0) size = 0;
                    }
                    borderSize = size;
                    getConfig().set("border-size", size);
                    saveConfig();
                    int count = 0;
                    for (World w : Bukkit.getWorlds()) {
                        if (isSystemWorld(w.getName().toLowerCase(Locale.ROOT))) continue;
                        applyBorder(w);
                        count++;
                    }
                    sender.sendMessage(size > 0
                            ? "§a已开启个人世界边界 " + size + " 格，应用到 " + count + " 个已加载世界"
                            : "§a已关闭个人世界边界，应用到 " + count + " 个已加载世界");
                }
                case "protect" -> {
                    if (args.length < 3) { sender.sendMessage("§e用法: /pwadmin protect <世界名> <主人>"); return true; }
                    World w = Bukkit.getWorld(args[1].toLowerCase(Locale.ROOT));
                    if (w == null) { sender.sendMessage("§c世界未加载: " + args[1]); return true; }
                    protectWorld(w, args[2]);
                    applyBorder(w);
                    sender.sendMessage("§a已保护 " + w.getName() + "，主人 " + args[2]);
                }
                default -> sender.sendMessage("§e输入 §f/pwadmin §e查看用法");
            }
            return true;
        }
        return false;
    }

    /**
     * 一键入口：给菜单按钮用。
     * 已有世界就直接进，没有世界且有 pw.create 就建一个，没权限只提示，不动任何数据、不占任何次数。
     */
    private void enterPersonalWorld(Player p) {
        String bound = homeWorldOf(p.getName());
        File dir = dirByName(bound);
        if (dir == null) dir = dirByName(worldNameOf(p.getName()));
        if (dir != null) {
            teleportHome(p);
            return;
        }
        String wn = worldNameOf(p.getName());
        if (RESERVED.contains(wn)) {
            p.sendMessage("§c这个世界名与系统世界冲突，无法创建，请联系管理员");
            return;
        }
        if (!p.hasPermission("pw.create")) {
            p.sendMessage("§c你还没有个人世界，当前也没有创建权限，请联系管理员开通");
            return;
        }
        if (creating.contains(wn)) {
            p.sendMessage("§e你的个人世界正在生成，请稍等一下");
            return;
        }
        p.sendMessage("§7你还没有个人世界，正在为你创建...");
        create(p, p.getName(), p);
    }

    private void teleportHome(Player p) {
        String name = homeWorldOf(p.getName());
        World w = Bukkit.getWorld(name);
        if (w != null) {
            applyBorder(w);
            p.teleport(w.getSpawnLocation());
            p.sendMessage("§a已回到个人世界");
            return;
        }
        File dir = dirByName(name);
        if (dir == null) {
            p.sendMessage("§c你还没有个人世界，使用 /pw create 创建");
            return;
        }
        p.sendMessage("§7正在加载你的世界...");
        loadAndRun(dir, name, () -> {
            World lw = Bukkit.getWorld(name);
            if (lw == null) {
                p.sendMessage("§c世界加载失败，请找管理员看控制台");
                return;
            }
            applyBorder(lw);
            p.teleport(lw.getSpawnLocation());
            p.sendMessage("§a已回到个人世界");
        });
    }

    private File findWorldDir(String name) {
        File exact = new File(worldsDir(), prefix + name);
        if (exact.exists()) return exact;
        File[] all = worldsDir().listFiles(File::isDirectory);
        if (all != null) {
            for (File f : all) {
                if (f.getName().equalsIgnoreCase(prefix + name)) return f;
            }
        }
        return null;
    }

    private void visit(Player p, String ownerArg) {
        File dir = findWorldDir(ownerArg);
        if (dir == null) {
            p.sendMessage("§c" + ownerArg + " 还没有个人世界");
            return;
        }
        String ownerName = ownerOf(dir);
        String wname = dir.getName().toLowerCase(Locale.ROOT);
        boolean allowed = p.hasPermission("pw.admin")
                || isPublic(wname)
                || p.hasPermission("pw.visit." + wname)
                || p.hasPermission("worldguard.region.bypass." + wname);
        if (!allowed) {
            p.sendMessage("§c" + ownerName + " 的个人世界未公开");
            p.sendMessage("§7让 TA 输入 §f/pw public on §7公开，或者 §f/pw trust " + p.getName());
            return;
        }
        World w = Bukkit.getWorld(wname);
        if (w != null) {
            applyBorder(w);
            p.teleport(w.getSpawnLocation());
            p.sendMessage("§a已进入 §f" + ownerName + " §a的个人世界" + (isPublic(wname) ? " §7(公开)" : ""));
            return;
        }
        p.sendMessage("§7正在加载 " + ownerName + " 的世界...");
        loadAndRun(dir, wname, () -> {
            World lw = Bukkit.getWorld(wname);
            if (lw == null) {
                p.sendMessage("§c世界加载失败，请联系管理员");
                return;
            }
            applyBorder(lw);
            p.teleport(lw.getSpawnLocation());
            p.sendMessage("§a已进入 §f" + ownerName + " §a的个人世界" + (isPublic(wname) ? " §7(公开)" : ""));
        });
    }

    private void openPublicMenu(Player p) {
        openPublicMenu(p, 0);
    }

    private void openPublicMenu(Player p, int page) {
        List<File> list = new ArrayList<>();
        File[] dirs = worldsDir().listFiles(File::isDirectory);
        if (dirs != null) {
            for (File d : dirs) {
                String w = d.getName().toLowerCase(Locale.ROOT);
                if (RESERVED.contains(w) || w.startsWith("plot") || w.startsWith("pw_")) continue;
                if (isPublic(w)) list.add(d);
            }
        }
        list.sort(Comparator.comparing((File d) -> d.getName().toLowerCase(Locale.ROOT)));

        final int perPage = 45;
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        int cur = Math.max(0, Math.min(page, pages - 1));

        String title = MENU_TITLE + (pages > 1 ? " §7(" + (cur + 1) + "/" + pages + ")" : "");
        Inventory inv = Bukkit.createInventory(null, 54, title);

        if (list.isEmpty()) {
            ItemStack info = new ItemStack(Material.BOOK);
            ItemMeta m = info.getItemMeta();
            if (m != null) {
                m.setDisplayName("§7暂时还没有人公开个人世界");
                m.setLore(List.of("§8在自己世界里输入 /pw public on", "§8世界就会出现在这里"));
                info.setItemMeta(m);
            }
            inv.setItem(22, info);
        } else {
            int start = cur * perPage;
            int end = Math.min(start + perPage, list.size());
            int slot = 0;
            for (int i = start; i < end; i++) {
                File d = list.get(i);
                String wname = d.getName().toLowerCase(Locale.ROOT);
                String owner = ownerOf(d);
                ItemStack head = new ItemStack(Material.PLAYER_HEAD);
                ItemMeta meta = head.getItemMeta();
                if (meta instanceof SkullMeta sm) {
                    try {
                        OfflinePlayer op = Bukkit.getOfflinePlayer(owner);
                        sm.setOwningPlayer(op);
                    } catch (Throwable ignored) {
                    }
                    sm.setDisplayName("§f" + owner + " §7的" + kindText(wname));
                    sm.setLore(List.of("§7状态: §a公开", "§7管理者: §f" + String.join("、", ownersOf(wname)),
                            "§7点击传送到这里", wname));
                    head.setItemMeta(sm);
                }
                inv.setItem(slot++, head);
            }
            if (cur > 0) {
                inv.setItem(45, navItem(Material.ARROW, "§e上一页", "第 " + cur + " / " + pages + " 页"));
            }
            if (end < list.size()) {
                inv.setItem(53, navItem(Material.ARROW, "§e下一页", "第 " + (cur + 2) + " / " + pages + " 页"));
            }
            if (pages > 1) {
                inv.setItem(49, navItem(Material.PAPER, "§7第 §f" + (cur + 1) + " §7/ §f" + pages + " §7页", null));
            }
        }
        p.openInventory(inv);
    }

    private ItemStack navItem(Material mat, String name, String sub) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        if (m != null) {
            m.setDisplayName(name);
            if (sub != null) m.setLore(List.of("§7" + sub, "§7点击翻页"));
            it.setItemMeta(m);
        }
        return it;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommandPre(PlayerCommandPreprocessEvent e) {
        String msg = e.getMessage().trim();
        String lower = msg.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("/mw load") && !lower.startsWith("/myworlds load")) return;
        String[] parts = msg.split("\\s+");
        if (parts.length < 3) return;
        String target = parts[2].toLowerCase(Locale.ROOT);
        if (dirByName(target) == null) return;
        e.setCancelled(true);
        e.getPlayer().sendMessage("§c这是个人世界，别用 /mw load。MyWorlds 会按默认生成器把存档重建掉。");
        e.getPlayer().sendMessage("§7用 §f/pw home §7进去，管理员用 §f/pwadmin goto " + target);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangeWorld(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        removeBuildAccess(p);
        Bukkit.getScheduler().runTaskLater(this, () -> applyBuildAccess(p), 5L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(this, () -> applyBuildAccess(p), 40L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        removeBuildAccess(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldLoad(WorldLoadEvent e) {
        World w = e.getWorld();
        String n = w.getName().toLowerCase(Locale.ROOT);
        if (isSystemWorld(n)) {
            Bukkit.getScheduler().runTask(this, () -> applyWorldRules(w));
            return;
        }
        File dir = dirByName(n);
        if (dir == null) return;
        Bukkit.getScheduler().runTask(this, () -> {
            if (Bukkit.getWorld(w.getName()) == null) return;
            if (!worldOwners.containsKey(n)) worldOwners.put(n, ownerOf(dir));
            syncWorldEntry(n);
            finishLoad(w, dir);
        });
    }

    private void finishLoad(World world, File dir) {
        String n = world.getName().toLowerCase(Locale.ROOT);
        try {
            Path meta = dir.toPath().resolve("data").resolve("paper").resolve("metadata.dat");
            if (Files.deleteIfExists(meta)) {
                getLogger().info("世界加载后已清理元数据 " + n);
            }
        } catch (IOException ex) {
            getLogger().warning("清理元数据失败 " + n + ": " + ex.getMessage());
        }
        applyWorldRules(world);
        for (Player inside : world.getPlayers()) {
            applyBuildAccess(inside);
        }
        protectWorld(world, worldOwners.getOrDefault(n, ownerOf(dir)));
        applyBorder(world);
        try {
            String custom = worldSpawns.get(n);
            if (custom == null && isImported(dir) && getConfig().getBoolean("imports.preserve-spawn", true)) return;
            int sx = spawnX;
            int sy = spawnY;
            int sz = spawnZ;
            boolean auto = spawnAuto;
            if (custom != null) {
                String[] a = custom.split(",");
                if (a.length >= 3) {
                    try {
                        sx = Integer.parseInt(a[0].trim());
                        sy = Integer.parseInt(a[1].trim());
                        sz = Integer.parseInt(a[2].trim());
                        auto = false;
                    } catch (NumberFormatException ignored) {
                        getLogger().warning("世界 " + n + " 存的出生点格式不对，用默认");
                    }
                }
            }
            int y = auto ? world.getHighestBlockYAt(sx, sz) + 1 : sy;
            world.setSpawnLocation(sx, y, sz);
            getLogger().info("世界加载收尾完成 " + n + "，出生点 " + sx + " " + y + " " + sz
                    + (auto ? "（自动取地表）" : (custom != null ? "（世界自定义）" : "")));
        } catch (Throwable t) {
            getLogger().warning("设置出生点失败 " + n + ": " + t);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        if (!logTransfers) return;
        String from = e.getFrom().getWorld().getName().toLowerCase(Locale.ROOT);
        String to = e.getTo() == null ? from : e.getTo().getWorld().getName().toLowerCase(Locale.ROOT);
        if (!isPersonalWorld(from) && !isPersonalWorld(to)) return;
        logTransfer(e.getPlayer(), from, to);
    }

    private boolean isPersonalWorld(String n) {
        if (RESERVED.contains(n) || n.startsWith("plot")) return false;
        return dirByName(n) != null;
    }

    private void logTransfer(Player p, String from, String to) {
        String base = new SimpleDateFormat("yyyy-MM-dd/HH:mm:ss").format(new Date());
        String msg = " " + p.getName() + " 玩家从[ " + from + " ]传送至[ " + to + " ]世界.";
        String key = base;
        int i = 2;
        while (transferData.contains(key)) {
            key = base + "#" + i++;
        }
        transferData.set(key, msg);
        try {
            transferData.save(transferFile);
        } catch (IOException ex) {
            getLogger().warning("写传送记录失败: " + ex);
        }
        if (isPersonalWorld(to)) {
            appendWorldLog(to, base, " " + p.getName() + " 进入 来自[ " + from + " ]");
        }
        if (isPersonalWorld(from)) {
            appendWorldLog(from, base, " " + p.getName() + " 离开 前往[ " + to + " ]");
        }
    }

    /** 把进出记录写进该世界自己的存档目录 pw-transfers.yml */
    private void appendWorldLog(String worldName, String time, String line) {
        File dir = dirByName(worldName);
        if (dir == null) return;
        File f = new File(dir, "pw-transfers.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        String key = time;
        int i = 2;
        while (y.contains(key)) {
            key = time + "#" + i++;
        }
        y.set(key, line);
        try {
            y.save(f);
        } catch (IOException ex) {
            getLogger().warning("写世界内部传送记录失败 " + worldName + ": " + ex);
        }
    }

    private void showWorldLog(CommandSender sender, String worldName, int limit) {
        File dir = dirByName(worldName);
        if (dir == null) {
            sender.sendMessage("§c没有这个世界: " + worldName);
            return;
        }
        File f = new File(dir, "pw-transfers.yml");
        if (!f.isFile()) {
            sender.sendMessage("§7" + dir.getName() + " 还没有进出记录");
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        List<String> keys = new ArrayList<>(y.getKeys(false));
        if (keys.isEmpty()) {
            sender.sendMessage("§7" + dir.getName() + " 还没有进出记录");
            return;
        }
        keys.sort(Comparator.naturalOrder());
        int n = Math.max(1, Math.min(limit, keys.size()));
        sender.sendMessage("§6===== " + dir.getName() + " 最近 " + n + " 条进出 =====");
        for (int i = keys.size() - 1; i >= keys.size() - n; i--) {
            sender.sendMessage("§7" + keys.get(i) + " §f" + y.getString(keys.get(i), ""));
        }
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = e.getView().getTitle();
        if (!title.startsWith(MENU_TITLE)) return;
        e.setCancelled(true);
        ItemStack item = e.getCurrentItem();
        if (item == null) return;

        if (item.getType() == Material.ARROW) {
            int cur = 0;
            int a = title.indexOf('(');
            int b = title.indexOf('/');
            if (a >= 0 && b > a) {
                try {
                    cur = Integer.parseInt(title.substring(a + 1, b).trim()) - 1;
                } catch (Exception ignored) {
                }
            }
            if (e.getRawSlot() == 45) {
                openPublicMenu(p, cur - 1);
            } else if (e.getRawSlot() == 53) {
                openPublicMenu(p, cur + 1);
            }
            return;
        }

        if (item.getType() != Material.PLAYER_HEAD) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || meta.getLore() == null || meta.getLore().isEmpty()) return;
        List<String> lore = meta.getLore();
        String wname = lore.get(lore.size() - 1).replaceAll("§.", "").trim().toLowerCase(Locale.ROOT);
        p.closeInventory();
        if (!isPublic(wname)) {
            p.sendMessage("§c这个世界已经取消公开了");
            return;
        }
        World w = Bukkit.getWorld(wname);
        if (w == null) {
            try {
                w = new WorldCreator(wname).createWorld();
            } catch (Throwable t) {
                getLogger().severe("加载世界失败 " + wname + ": " + t);
            }
        }
        if (w == null) {
            p.sendMessage("§c世界加载失败，请联系管理员");
            return;
        }
        applyBorder(w);
        File dir = dirByName(wname);
        String owner = dir != null ? ownerOf(dir) : wname;
        p.teleport(w.getSpawnLocation());
        p.sendMessage("§a已进入 §f" + owner + " §a的个人世界 §7(公开)");
    }

    private void listAccessible(Player p) {
        List<String> mine = new ArrayList<>();
        List<String> others = new ArrayList<>();
        File[] all = worldsDir().listFiles(File::isDirectory);
        if (all != null) {
            for (File d : all) {
                String dirName = d.getName();
                String wname = dirName.toLowerCase(Locale.ROOT);
                if (RESERVED.contains(wname) || wname.startsWith("plot") || wname.startsWith("pw_")) continue;
                String owner = ownerOf(d);
                if (isOwner(wname, p.getName())) {
                    mine.add(dirName);
                } else if (isPublic(wname) || p.hasPermission("worldguard.region.bypass." + wname)) {
                    others.add(dirName);
                }
            }
        }
        p.sendMessage("§6===== 个人世界 =====");
        for (String n : mine) {
            boolean pub = isPublic(n.toLowerCase(Locale.ROOT));
            p.sendMessage("§a[我的] §f" + n + " §7→ /pw home" + (pub ? " §a[已公开]" : " §8[未公开]"));
        }
        for (String n : others) {
            boolean pub = isPublic(n.toLowerCase(Locale.ROOT));
            p.sendMessage("§e[可进入] §f" + n + " §7→ /pw visit " + n + (pub ? " §a[公开]" : ""));
        }
        if (mine.isEmpty() && others.isEmpty()) {
            p.sendMessage("§7你还没有个人世界，用 §f/pw create §7创建一个");
        }
        p.sendMessage("§8公开的世界也可以直接 /pw menu 打开菜单");
    }

    private void deleteSelf(Player p) {
        String name = managedWorldOf(p);
        File dir = dirByName(name);
        if (dir == null || !isOwner(name, p.getName())) {
            p.sendMessage("§c你没有正在管理的世界");
            return;
        }
        if (ownersOf(name).size() > 1) {
            p.sendMessage("§c" + name + " 有 " + ownersOf(name).size() + " 位管理者，"
                    + "要删除请先 /pw owner remove 把其他人移出，或找管理员处理");
            return;
        }
        World w = Bukkit.getWorld(name);
        if (w != null && !WorldManager.unload(w)) {
            p.sendMessage("§c世界仍在使用中，无法删除");
            return;
        }
        if (!WorldManager.deleteWorld(name)) {
            deleteQuietly(dir);
            getLogger().warning("MyWorlds 删除失败，已手动删除目录: " + dir.getName());
        }
        revokeAccess(name, p.getName());
        setPublic(name, false);
        clearWorldMeta(name);
        WorldConfigStore.saveAll();
        p.sendMessage("§a已删除你的个人世界，可重新 §f/pw create");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (cmd.getName().equalsIgnoreCase("pw")) {
            if (args.length == 1) {
                for (String s : List.of("create", "enter", "home", "visit", "list", "trust", "untrust", "kick", "who",
                        "setspawn", "log", "delete", "public", "menu", "owner")) {
                    if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
                }
            } else if (args.length == 2 && args[0].equalsIgnoreCase("owner")) {
                String pre = args[1].toLowerCase(Locale.ROOT);
                for (String s : List.of("list", "add", "remove")) {
                    if (s.startsWith(pre)) out.add(s);
                }
            } else if (args.length == 3 && args[0].equalsIgnoreCase("owner")) {
                String pre = args[2].toLowerCase(Locale.ROOT);
                for (Player pl : Bukkit.getOnlinePlayers()) {
                    if (pl.getName().toLowerCase(Locale.ROOT).startsWith(pre)) out.add(pl.getName());
                }
            } else if (args.length == 4 && args[0].equalsIgnoreCase("owner")) {
                String pre = args[3].toLowerCase(Locale.ROOT);
                if (sender instanceof Player pp) {
                    for (String w : worldOwners.keySet()) {
                        if (isOwner(w, pp.getName()) && w.startsWith(pre)) out.add(w);
                    }
                }
            } else if (args.length == 2 && args[0].equalsIgnoreCase("public")) {
                String pre = args[1].toLowerCase(Locale.ROOT);
                for (String s : List.of("on", "off")) {
                    if (s.startsWith(pre)) out.add(s);
                }
                if (sender instanceof Player pp) {
                    for (String w : worldOwners.keySet()) {
                        if (isOwner(w, pp.getName()) && w.startsWith(pre)) out.add(w);
                    }
                }
            } else if (args.length == 3 && args[0].equalsIgnoreCase("public")) {
                String pre = args[2].toLowerCase(Locale.ROOT);
                for (String s : List.of("on", "off")) {
                    if (s.startsWith(pre)) out.add(s);
                }
            } else if (args.length == 2 && (args[0].equalsIgnoreCase("visit")
                    || args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust")
                    || args[0].equalsIgnoreCase("kick"))) {
                String pre = args[1].toLowerCase(Locale.ROOT);
                File[] all = worldsDir().listFiles(File::isDirectory);
                if (all != null) {
                    for (File d : all) {
                        String n = d.getName();
                        String w = n.toLowerCase(Locale.ROOT);
                        if (RESERVED.contains(w) || w.startsWith("plot") || w.startsWith("pw_")) continue;
                        String owner = ownerOf(d);
                        if (owner.toLowerCase(Locale.ROOT).startsWith(pre)) out.add(owner);
                    }
                }
                if (!args[0].equalsIgnoreCase("visit")) {
                    for (Player pl : Bukkit.getOnlinePlayers()) {
                        if (pl.getName().toLowerCase(Locale.ROOT).startsWith(pre)) out.add(pl.getName());
                    }
                }
            }
        } else if (cmd.getName().equalsIgnoreCase("pwadmin")) {
            if (args.length == 1) {
                for (String s : List.of("create", "delete", "protect", "list", "unload", "reload",
                        "border", "setspawn", "assign", "goto", "log", "info")) {
                    if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
                }
            }
        }
        return out;
    }

    private void create(CommandSender sender, String playerName, Player online) {
        String name = worldNameOf(playerName);
        if (RESERVED.contains(name)) {
            sender.sendMessage("§c该名字与系统世界冲突，无法用作个人世界");
            return;
        }
        File dir = worldDirOf(playerName);
        if (dir.exists()) {
            sender.sendMessage("§c世界已存在: " + dir.getName());
            return;
        }
        File src = new File(worldsDir(), template);
        if (!src.isDirectory()) {
            sender.sendMessage("§c模板世界不存在: " + template);
            return;
        }

        creating.add(name);
        sender.sendMessage("§7正在生成个人世界 " + name + " ...");
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            try {
                copyDir(src.toPath(), dir.toPath());
                Files.deleteIfExists(dir.toPath().resolve("data").resolve("paper").resolve("metadata.dat"));
            } catch (Exception ex) {
                getLogger().severe("复制世界失败 " + name + ": " + ex);
                deleteQuietly(dir);
                Bukkit.getScheduler().runTask(this, () -> {
                    creating.remove(name);
                    sender.sendMessage("§c创建失败，请查看控制台");
                });
                return;
            }
            Bukkit.getScheduler().runTask(this, () -> finishCreate(sender, name, online));
        });
    }

    private void finishCreate(CommandSender sender, String name, Player online) {
        World world = Bukkit.getWorld(name);
        if (world == null) {
            String flat = flatSettings();
            getLogger().info("[1/3] 开始创建世界 " + name + "，generator-settings=" + flat);
            try {
                WorldCreator wc = new WorldCreator(name);
                wc.environment(World.Environment.NORMAL);
                wc.type(WorldType.FLAT);
                if (flat != null && !flat.isEmpty()) {
                    wc.generatorSettings(flat);
                }
                world = wc.createWorld();
                getLogger().info("[2/3] createWorld 返回: " + (world == null ? "null"
                        : world.getName() + " | folder=" + world.getWorldFolder().getAbsolutePath()));
            } catch (Throwable t) {
                getLogger().severe("[2/3] createWorld 异常: " + t);
                t.printStackTrace();
            }
        } else {
            getLogger().info("[1/3] 世界已加载，直接使用: " + name);
        }

        if (world == null) {
            creating.remove(name);
            sender.sendMessage("§c世界创建失败，请查看控制台日志");
            return;
        }

        try {
            applyWorldRules(world);
            int y = world.getHighestBlockYAt(0, 0) + 1;
            world.setSpawnLocation(0, y, 0);
            getLogger().info("[3/3] 世界参数已设置，出生点 0 " + y + " 0");
        } catch (Throwable t) {
            getLogger().warning("设置世界参数失败: " + t);
        }

        try {
            WorldConfig cfg = WorldConfig.get(name);
            if (cfg != null) {
                cfg.alias = "";
                WorldConfigStore.saveAll();
                getLogger().info("[3/3] MyWorlds 配置已写入 worlds.yml");
            } else {
                getLogger().warning("[3/3] MyWorlds 未注册该世界，worlds.yml 可能没有条目");
            }
        } catch (Throwable t) {
            getLogger().warning("[3/3] 写 MyWorlds 配置失败: " + t);
        }

        String createdOwner = online != null ? online.getName() : name;
        worldOwners.put(name, createdOwner);
        playerHome.put(createdOwner.toLowerCase(Locale.ROOT), name);
        syncWorldEntry(name);
        protectWorld(world, createdOwner);
        applyBorder(world);
        sender.sendMessage("§a个人世界 " + name + " 创建成功，已开启区域保护");
        if (online != null && online.isOnline()) {
            online.setGameMode(GameMode.CREATIVE);
            online.teleport(world.getSpawnLocation());
        }
        creating.remove(name);
    }

    private String flatSettings() {
        try {
            File f = new File(Bukkit.getWorldContainer(), "server.properties");
            java.util.Properties p = new java.util.Properties();
            try (java.io.InputStream in = new java.io.FileInputStream(f)) {
                p.load(in);
            }
            String g = p.getProperty("generator-settings");
            return g == null ? "" : g.trim();
        } catch (Exception e) {
            getLogger().warning("读取 server.properties 失败: " + e);
            return "";
        }
    }

    private void protectWorld(World world, String ownerName) {
        if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null) return;
        try {
            RegionManager rm = WorldGuard.getInstance().getPlatform().getRegionContainer()
                    .get(BukkitAdapter.adapt(world));
            if (rm == null) {
                getLogger().warning("无法获取区域管理器: " + world.getName());
                return;
            }
            ProtectedRegion g = rm.getRegion("__global__");
            if (g == null) {
                g = rm.getRegion("personal");
                if (g == null) {
                    g = new ProtectedCuboidRegion("personal",
                            BlockVector3.at(-29999984, world.getMinHeight(), -29999984),
                            BlockVector3.at(29999984, world.getMaxHeight(), 29999984));
                    rm.addRegion(g);
                    getLogger().info("已创建全图保护区域 personal @ " + world.getName());
                }
            }
            g.setFlag(Flags.BUILD, StateFlag.State.DENY);
            g.setFlag(Flags.PVP, StateFlag.State.DENY);
            g.setFlag(Flags.CHEST_ACCESS, StateFlag.State.DENY);
            g.setFlag(Flags.USE, StateFlag.State.DENY);
            rm.save();
            List<String> os = ownersOf(world.getName());
            if (os.isEmpty()) os = List.of(ownerName);
            for (String o : os) grantAccess(world.getName(), o);
            getLogger().info("已保护个人世界 " + world.getName() + "，主人 " + String.join("、", os));
        } catch (Throwable t) {
            getLogger().warning("保护世界失败 " + world.getName() + ": " + t);
        }
    }

    private void grantAccess(String worldName, String playerName) {
        String key = worldName.toLowerCase(Locale.ROOT);
        runLp("lp user " + playerName + " permission set pw.visit." + worldName + " true");
        runLp("lp user " + playerName + " permission set worldguard.region.bypass." + worldName + " true");
        runLp("lp user " + playerName + " parent add " + BUILD_GROUP + " world=" + key);
        List<String> list = worldTrusted.computeIfAbsent(key, k -> new ArrayList<>());
        if (list.stream().noneMatch(n -> n.equalsIgnoreCase(playerName))) list.add(playerName);
        syncWorldEntry(key);
        Player online = Bukkit.getPlayerExact(playerName);
        if (online != null && online.getWorld().getName().equalsIgnoreCase(key)) {
            Bukkit.getScheduler().runTaskLater(this, () -> applyBuildAccess(online), 2L);
        }
    }

    private void revokeAccess(String worldName, String playerName) {
        String key = worldName.toLowerCase(Locale.ROOT);
        runLp("lp user " + playerName + " permission unset pw.visit." + worldName);
        runLp("lp user " + playerName + " permission unset worldguard.region.bypass." + worldName);
        runLp("lp user " + playerName + " parent remove " + BUILD_GROUP + " world=" + key);
        List<String> list = worldTrusted.get(key);
        if (list != null) {
            list.removeIf(n -> n.equalsIgnoreCase(playerName));
            if (list.isEmpty()) worldTrusted.remove(key);
        }
        syncWorldEntry(key);
        Player online = Bukkit.getPlayerExact(playerName);
        if (online != null && online.getWorld().getName().equalsIgnoreCase(key)) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                removeBuildAccess(online);
                applyBuildAccess(online);
            }, 2L);
        }
    }

    private void runLp(String cmd) {
        boolean ok = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        if (!ok) getLogger().warning("LuckPerms 命令未执行成功: " + cmd);
    }

    /** 建筑权限组只同步一次，节点改了把 BUILD_GROUP_VERSION 加一 */
    private void ensureBuildGroup() {
        File mark = new File(getDataFolder(), ".pw-buildgroup");
        try {
            if (mark.exists() && Files.readString(mark.toPath()).trim().equals(String.valueOf(BUILD_GROUP_VERSION))) {
                return;
            }
        } catch (IOException ignored) {
        }
        runLp("lp creategroup " + BUILD_GROUP);
        runLp("lp group " + BUILD_GROUP + " meta setdisplayname 世界建筑");
        int n = 0;
        for (String node : BUILD_NODES) {
            runLp("lp group " + BUILD_GROUP + " permission set " + node + " true");
            n++;
        }
        runLp("lp group " + BUILD_GROUP + " permission set voxelsniper.sniper true");
        n++;
        for (String b : VS_BRUSHES) {
            runLp("lp group " + BUILD_GROUP + " permission set voxelsniper.brush." + b + " true");
            n++;
        }
        try {
            Files.writeString(mark.toPath(), String.valueOf(BUILD_GROUP_VERSION));
        } catch (IOException ex) {
            getLogger().warning("写建筑组标记失败: " + ex.getMessage());
        }
        getLogger().info("建筑权限组 " + BUILD_GROUP + " 已同步 " + n + " 个节点");
    }

    private Location mainSpawn() {
        return Bukkit.getWorlds().get(0).getSpawnLocation();
    }

    private long dirSize(File dir) {
        try (Stream<Path> s = Files.walk(dir.toPath())) {
            return s.filter(Files::isRegularFile).mapToLong(p -> {
                try { return Files.size(p); } catch (IOException e) { return 0L; }
            }).sum();
        } catch (IOException e) {
            return 0L;
        }
    }

    private void listAllWorlds(CommandSender sender) {
        File[] all = worldsDir().listFiles(File::isDirectory);
        if (all == null) { sender.sendMessage("§c世界目录读取失败"); return; }
        List<String> lines = new ArrayList<>();
        for (File d : all) {
            String n = d.getName();
            String w = n.toLowerCase(Locale.ROOT);
            if (RESERVED.contains(w) || w.startsWith("plot") || w.startsWith("pw_")) continue;
            World wd = Bukkit.getWorld(w);
            String state = wd == null ? "§7未加载" : "§a已加载";
            int online = wd == null ? 0 : wd.getPlayers().size();
            String pub = isPublic(w) ? " §a[公开]" : "";
            lines.add(String.format("§f%-16s %s%s §7| %6.1f MB | §f在线 %d", n, state, pub, dirSize(d) / 1048576.0, online));
        }
        sender.sendMessage("§6===== 个人世界总览 (" + lines.size() + ") =====");
        if (lines.isEmpty()) sender.sendMessage("§7暂无个人世界");
        for (String l : lines) sender.sendMessage(l);
    }

    private void deleteWorld(CommandSender sender, String name) {
        World w = Bukkit.getWorld(name);
        if (w != null) {
            if (!WorldManager.unload(w)) {
                sender.sendMessage("§c世界正在使用中，无法卸载");
                return;
            }
        }
        if (!WorldManager.deleteWorld(name)) {
            sender.sendMessage("§c删除失败: " + name);
            return;
        }
        revokeAccess(name, name);
        setPublic(name, false);
        clearWorldMeta(name);
        WorldConfigStore.saveAll();
        sender.sendMessage("§a已删除世界 " + name);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("pw.admin")) return;
        World w = p.getWorld();
        String n = w.getName().toLowerCase(Locale.ROOT);
        if (isSystemWorld(n)) return;
        if (p.hasPermission("worldguard.region.bypass." + n)) return;

        String msg = e.getMessage().trim();
        if (msg.startsWith("//")) {
            e.setCancelled(true);
            p.sendMessage("§c这不是你的个人世界，建筑工具已停用");
            return;
        }
        String label = msg.startsWith("/") ? msg.substring(1) : msg;
        int sp = label.indexOf(' ');
        if (sp > 0) label = label.substring(0, sp);
        int colon = label.indexOf(':');
        if (colon > 0) label = label.substring(colon + 1);
        label = label.toLowerCase(Locale.ROOT);
        if (BUILD_COMMANDS.contains(label)) {
            e.setCancelled(true);
            p.sendMessage("§c这不是你的个人世界，建筑工具已停用");
        }
    }

    private void copyDir(Path src, Path dst) throws IOException {
        try (Stream<Path> stream = Files.walk(src)) {
            for (Path p : (Iterable<Path>) stream::iterator) {
                Path rel = src.relativize(p);
                Path target = dst.resolve(rel.toString());
                if (Files.isDirectory(p)) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private void deleteQuietly(File dir) {
        if (!dir.exists()) return;
        try (Stream<Path> s = Files.walk(dir.toPath())) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            });
        } catch (IOException ignored) {}
    }
}
