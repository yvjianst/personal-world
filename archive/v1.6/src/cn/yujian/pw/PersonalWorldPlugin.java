/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.bergerkiller.bukkit.mw.WorldConfig
 *  com.bergerkiller.bukkit.mw.WorldConfigStore
 *  com.bergerkiller.bukkit.mw.WorldManager
 *  com.sk89q.worldedit.bukkit.BukkitAdapter
 *  com.sk89q.worldedit.math.BlockVector3
 *  com.sk89q.worldguard.WorldGuard
 *  com.sk89q.worldguard.protection.flags.Flag
 *  com.sk89q.worldguard.protection.flags.Flags
 *  com.sk89q.worldguard.protection.flags.StateFlag$State
 *  com.sk89q.worldguard.protection.managers.RegionManager
 *  com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion
 *  com.sk89q.worldguard.protection.regions.ProtectedRegion
 *  org.bukkit.Bukkit
 *  org.bukkit.Difficulty
 *  org.bukkit.GameMode
 *  org.bukkit.GameRule
 *  org.bukkit.Location
 *  org.bukkit.World
 *  org.bukkit.World$Environment
 *  org.bukkit.WorldCreator
 *  org.bukkit.WorldType
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandSender
 *  org.bukkit.command.TabCompleter
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.EventPriority
 *  org.bukkit.event.Listener
 *  org.bukkit.event.player.PlayerCommandPreprocessEvent
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.java.JavaPlugin
 */
package cn.yujian.pw;

import com.bergerkiller.bukkit.mw.WorldConfig;
import com.bergerkiller.bukkit.mw.WorldConfigStore;
import com.bergerkiller.bukkit.mw.WorldManager;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public class PersonalWorldPlugin
extends JavaPlugin
implements Listener,
TabCompleter {
    private static final Set<String> RESERVED = Set.of("world", "overworld", "nether", "the_end", "plot51", "plot201", "plot501", "muban", "pw_tmpl");
    private static final Set<String> BUILD_COMMANDS = Set.of("fawe", "we", "worldedit", "arceon", "ez", "ezedits", "curve", "curvebuilding", "vs", "voxelsniper", "brush", "mask", "pattern", "mat", "paste", "copy", "cut", "schem", "schematic", "up", "cyl", "hcyl", "sphere", "hsphere", "pyramid", "walls", "faces", "move", "stack", "regen", "naturalize", "overlay", "flora");
    private String template = "muban";
    private String prefix = "";

    public void onEnable() {
        this.saveDefaultConfig();
        this.template = this.getConfig().getString("template", "muban");
        this.prefix = this.getConfig().getString("prefix", "");
        this.getLogger().info("\u4e2a\u4eba\u4e16\u754c\u5df2\u542f\u7528 | \u6a21\u677f=" + this.template + " | \u524d\u7f00=" + (this.prefix.isEmpty() ? "(\u65e0\uff0c\u7528\u73a9\u5bb6\u540d)" : this.prefix));
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)this);
        Bukkit.getScheduler().runTaskLater((Plugin)this, this::protectExisting, 80L);
        if (this.getCommand("pw") != null) {
            this.getCommand("pw").setTabCompleter((TabCompleter)this);
        }
        if (this.getCommand("pwadmin") != null) {
            this.getCommand("pwadmin").setTabCompleter((TabCompleter)this);
        }
    }

    private void protectExisting() {
        for (World world : Bukkit.getWorlds()) {
            String string = world.getName().toLowerCase(Locale.ROOT);
            if (this.isSystemWorld(string)) continue;
            this.protectWorld(world, string);
        }
    }

    private boolean isSystemWorld(String string) {
        return RESERVED.contains(string) || string.startsWith("plot");
    }

    private File worldsDir() {
        World world = Bukkit.getWorld((String)this.template);
        if (world != null && world.getWorldFolder().getParentFile() != null) {
            return world.getWorldFolder().getParentFile();
        }
        return new File(Bukkit.getWorldContainer(), "world" + File.separator + "dimensions" + File.separator + "minecraft");
    }

    private String worldNameOf(String string) {
        return (this.prefix + string).toLowerCase(Locale.ROOT);
    }

    private File worldDirOf(String string) {
        return new File(this.worldsDir(), this.prefix + string);
    }

    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (command.getName().equalsIgnoreCase("pw")) {
            String string2;
            if (!(commandSender instanceof Player)) {
                commandSender.sendMessage("\u00a7c\u8be5\u547d\u4ee4\u53ea\u80fd\u7531\u73a9\u5bb6\u6267\u884c");
                return true;
            }
            Player player = (Player)commandSender;
            if (stringArray.length == 0) {
                player.sendMessage("\u00a76===== \u4e2a\u4eba\u4e16\u754c =====");
                player.sendMessage("\u00a7f/pw create \u00a77- \u521b\u5efa\u4f60\u7684\u4e2a\u4eba\u4e16\u754c");
                player.sendMessage("\u00a7f/pw home \u00a77- \u56de\u5230\u81ea\u5df1\u7684\u4e16\u754c");
                player.sendMessage("\u00a7f/pw visit <\u73a9\u5bb6> \u00a77- \u8fdb\u5165\u522b\u4eba\u4fe1\u4efb\u4f60\u7684\u4e16\u754c");
                player.sendMessage("\u00a7f/pw list \u00a77- \u67e5\u770b\u4f60\u80fd\u8fdb\u7684\u4e16\u754c");
                player.sendMessage("\u00a7f/pw trust <\u73a9\u5bb6> \u00a77- \u6388\u6743\u5bf9\u65b9\u8fdb\u5165\u5e76\u5efa\u9020");
                player.sendMessage("\u00a7f/pw untrust <\u73a9\u5bb6> \u00a77- \u64a4\u9500\u6388\u6743\u5e76\u9001\u51fa\u4e16\u754c");
                player.sendMessage("\u00a7f/pw kick <\u73a9\u5bb6> \u00a77- \u628a\u81ea\u5df1\u4e16\u754c\u91cc\u7684\u4eba\u8bf7\u51fa\u53bb");
                player.sendMessage("\u00a7f/pw who \u00a77- \u770b\u81ea\u5df1\u4e16\u754c\u91cc\u73b0\u5728\u6709\u8c01");
                player.sendMessage("\u00a7f/pw setspawn \u00a77- \u628a\u5f53\u524d\u4f4d\u7f6e\u8bbe\u4e3a\u4e16\u754c\u51fa\u751f\u70b9");
                player.sendMessage("\u00a7f/pw delete \u00a77- \u5220\u9664\u81ea\u5df1\u7684\u4e16\u754c");
                return true;
            }
            switch (string2 = stringArray[0].toLowerCase(Locale.ROOT)) {
                case "create": {
                    if (!player.hasPermission("pw.create")) {
                        player.sendMessage("\u00a7c\u4f60\u6ca1\u6709\u521b\u5efa\u4e2a\u4eba\u4e16\u754c\u7684\u6743\u9650");
                        return true;
                    }
                    this.create(commandSender, player.getName(), player);
                    break;
                }
                case "home": {
                    this.teleportHome(player);
                    break;
                }
                case "visit": {
                    if (stringArray.length < 2) {
                        player.sendMessage("\u00a7e\u7528\u6cd5: /pw visit <\u73a9\u5bb6\u540d>");
                        return true;
                    }
                    this.visit(player, stringArray[1]);
                    break;
                }
                case "list": {
                    this.listAccessible(player);
                    break;
                }
                case "delete": {
                    this.deleteSelf(player);
                    break;
                }
                case "trust": {
                    if (stringArray.length < 2) {
                        player.sendMessage("\u00a7e\u7528\u6cd5: /pw trust <\u73a9\u5bb6>");
                        return true;
                    }
                    if (!this.worldDirOf(player.getName()).exists()) {
                        player.sendMessage("\u00a7c\u4f60\u8fd8\u6ca1\u6709\u4e2a\u4eba\u4e16\u754c\uff0c\u5148 /pw create");
                        return true;
                    }
                    String string3 = this.worldNameOf(player.getName());
                    this.grantAccess(string3, stringArray[1]);
                    player.sendMessage("\u00a7a\u5df2\u6388\u6743 \u00a7f" + stringArray[1] + " \u00a7a\u5728\u4f60\u7684\u4e2a\u4eba\u4e16\u754c\u5efa\u9020\uff0c\u5bf9\u65b9\u53ef\u7528 \u00a7f/pw visit " + player.getName() + " \u00a7a\u8fdb\u5165");
                    break;
                }
                case "untrust": {
                    if (stringArray.length < 2) {
                        player.sendMessage("\u00a7e\u7528\u6cd5: /pw untrust <\u73a9\u5bb6>");
                        return true;
                    }
                    String string4 = this.worldNameOf(player.getName());
                    this.revokeAccess(string4, stringArray[1]);
                    Player player2 = Bukkit.getPlayerExact((String)stringArray[1]);
                    if (player2 != null && player2.getWorld().getName().equalsIgnoreCase(string4)) {
                        player2.teleport(this.mainSpawn());
                        player2.sendMessage("\u00a7e" + player.getName() + " \u64a4\u9500\u4e86\u4f60\u5728\u5176\u4e2a\u4eba\u4e16\u754c\u7684\u6743\u9650\uff0c\u5df2\u9001\u56de\u4e3b\u4e16\u754c");
                    }
                    player.sendMessage("\u00a7a\u5df2\u64a4\u9500 \u00a7f" + stringArray[1] + " \u00a7a\u7684\u5efa\u9020\u4e0e\u8fdb\u5165\u6743\u9650");
                    break;
                }
                case "kick": {
                    if (stringArray.length < 2) {
                        player.sendMessage("\u00a7e\u7528\u6cd5: /pw kick <\u73a9\u5bb6>");
                        return true;
                    }
                    String string5 = this.worldNameOf(player.getName());
                    Player player3 = Bukkit.getPlayerExact((String)stringArray[1]);
                    if (player3 == null) {
                        player.sendMessage("\u00a7c\u73a9\u5bb6\u4e0d\u5728\u7ebf");
                        return true;
                    }
                    if (player3.getName().equalsIgnoreCase(player.getName())) {
                        player.sendMessage("\u00a7c\u4e0d\u80fd\u8bf7\u51fa\u81ea\u5df1");
                        return true;
                    }
                    if (!player3.getWorld().getName().equalsIgnoreCase(string5)) {
                        player.sendMessage("\u00a7c" + player3.getName() + " \u4e0d\u5728\u4f60\u7684\u4e16\u754c\u91cc");
                        return true;
                    }
                    player3.teleport(this.mainSpawn());
                    player3.sendMessage("\u00a7e\u4f60\u88ab " + player.getName() + " \u8bf7\u51fa\u4e86\u5176\u4e2a\u4eba\u4e16\u754c");
                    player.sendMessage("\u00a7a\u5df2\u5c06 \u00a7f" + player3.getName() + " \u00a7a\u79fb\u51fa\u4f60\u7684\u4e16\u754c");
                    break;
                }
                case "who": {
                    String string6 = this.worldNameOf(player.getName());
                    ArrayList<String> arrayList = new ArrayList<String>();
                    for (Player player4 : Bukkit.getOnlinePlayers()) {
                        if (!player4.getWorld().getName().equalsIgnoreCase(string6)) continue;
                        arrayList.add(player4.getName());
                    }
                    if (arrayList.isEmpty()) {
                        player.sendMessage("\u00a76\u4f60\u7684\u4e16\u754c\u91cc\u73b0\u5728\u6ca1\u6709\u4eba");
                        break;
                    }
                    player.sendMessage("\u00a76\u4f60\u4e16\u754c\u91cc\u5728\u7ebf \u00a7f" + arrayList.size() + " \u00a76\u4eba: \u00a7f" + String.join((CharSequence)"\u00a77, \u00a7f", arrayList));
                    break;
                }
                case "setspawn": {
                    String string7 = this.worldNameOf(player.getName());
                    if (!player.getWorld().getName().equalsIgnoreCase(string7)) {
                        player.sendMessage("\u00a7c\u53ea\u80fd\u5728\u81ea\u5df1\u7684\u4e16\u754c\u91cc\u8bbe\u7f6e\u51fa\u751f\u70b9");
                        return true;
                    }
                    Location location = player.getLocation();
                    player.getWorld().setSpawnLocation(location);
                    player.sendMessage(String.format("\u00a7a\u51fa\u751f\u70b9\u5df2\u8bbe\u4e3a \u00a7f%d %d %d", location.getBlockX(), location.getBlockY(), location.getBlockZ()));
                    break;
                }
                default: {
                    player.sendMessage("\u00a7e\u8f93\u5165 \u00a7f/pw \u00a7e\u67e5\u770b\u5168\u90e8\u7528\u6cd5");
                }
            }
            return true;
        }
        if (command.getName().equalsIgnoreCase("pwadmin")) {
            String string8;
            if (!commandSender.hasPermission("pw.admin")) {
                commandSender.sendMessage("\u00a7c\u6ca1\u6709\u6743\u9650");
                return true;
            }
            if (stringArray.length == 0) {
                commandSender.sendMessage("\u00a7e/pwadmin create <\u73a9\u5bb6> \u00a77\u4ee3\u5efa");
                commandSender.sendMessage("\u00a7e/pwadmin delete <\u4e16\u754c\u540d> \u00a77\u5220\u9664");
                commandSender.sendMessage("\u00a7e/pwadmin protect <\u4e16\u754c\u540d> <\u4e3b\u4eba> \u00a77\u8865\u4fdd\u62a4");
                commandSender.sendMessage("\u00a7e/pwadmin list \u00a77\u5217\u51fa\u6240\u6709\u4e2a\u4eba\u4e16\u754c");
                commandSender.sendMessage("\u00a7e/pwadmin unload <\u4e16\u754c\u540d> \u00a77\u5378\u8f7d\u7701\u5185\u5b58");
                return true;
            }
            switch (string8 = stringArray[0].toLowerCase(Locale.ROOT)) {
                case "create": {
                    if (stringArray.length < 2) {
                        commandSender.sendMessage("\u00a7e\u7528\u6cd5: /pwadmin create <\u73a9\u5bb6>");
                        return true;
                    }
                    this.create(commandSender, stringArray[1], Bukkit.getPlayerExact((String)stringArray[1]));
                    break;
                }
                case "delete": {
                    if (stringArray.length < 2) {
                        commandSender.sendMessage("\u00a7e\u7528\u6cd5: /pwadmin delete <\u4e16\u754c\u540d>");
                        return true;
                    }
                    this.deleteWorld(commandSender, stringArray[1].toLowerCase(Locale.ROOT));
                    break;
                }
                case "unload": {
                    if (stringArray.length < 2) {
                        commandSender.sendMessage("\u00a7e\u7528\u6cd5: /pwadmin unload <\u4e16\u754c\u540d>");
                        return true;
                    }
                    String string9 = stringArray[1].toLowerCase(Locale.ROOT);
                    World world = Bukkit.getWorld((String)string9);
                    if (world == null) {
                        commandSender.sendMessage("\u00a7c\u4e16\u754c\u672a\u52a0\u8f7d: " + string9);
                        return true;
                    }
                    if (!world.getPlayers().isEmpty()) {
                        commandSender.sendMessage("\u00a7c\u8fd8\u6709\u4eba\u5728\u8fd9\u4e16\u754c\u91cc\uff0c\u65e0\u6cd5\u5378\u8f7d");
                        return true;
                    }
                    if (WorldManager.unload((World)world)) {
                        commandSender.sendMessage("\u00a7a\u5df2\u5378\u8f7d " + string9 + "\uff0c\u73a9\u5bb6 /pw visit \u65f6\u4f1a\u81ea\u52a8\u52a0\u8f7d");
                        break;
                    }
                    commandSender.sendMessage("\u00a7c\u5378\u8f7d\u5931\u8d25: " + string9);
                    break;
                }
                case "list": {
                    this.listAllWorlds(commandSender);
                    break;
                }
                case "protect": {
                    if (stringArray.length < 3) {
                        commandSender.sendMessage("\u00a7e\u7528\u6cd5: /pwadmin protect <\u4e16\u754c\u540d> <\u4e3b\u4eba>");
                        return true;
                    }
                    World world = Bukkit.getWorld((String)stringArray[1].toLowerCase(Locale.ROOT));
                    if (world == null) {
                        commandSender.sendMessage("\u00a7c\u4e16\u754c\u672a\u52a0\u8f7d: " + stringArray[1]);
                        return true;
                    }
                    this.protectWorld(world, stringArray[2]);
                    commandSender.sendMessage("\u00a7a\u5df2\u4fdd\u62a4 " + world.getName() + "\uff0c\u4e3b\u4eba " + stringArray[2]);
                    break;
                }
                default: {
                    commandSender.sendMessage("\u00a7e\u8f93\u5165 \u00a7f/pwadmin \u00a7e\u67e5\u770b\u7528\u6cd5");
                }
            }
            return true;
        }
        return false;
    }

    private void teleportHome(Player player) {
        String string = this.worldNameOf(player.getName());
        World world = Bukkit.getWorld((String)string);
        if (world == null && this.worldDirOf(player.getName()).exists()) {
            try {
                world = new WorldCreator(string).createWorld();
                this.getLogger().info("\u6309\u9700\u52a0\u8f7d\u81ea\u5df1\u7684\u4e16\u754c " + string);
            }
            catch (Throwable throwable) {
                this.getLogger().severe("\u52a0\u8f7d\u4e16\u754c\u5931\u8d25 " + string + ": " + String.valueOf(throwable));
            }
        }
        if (world == null) {
            player.sendMessage("\u00a7c\u4f60\u8fd8\u6ca1\u6709\u4e2a\u4eba\u4e16\u754c\uff0c\u4f7f\u7528 /pw create \u521b\u5efa");
            return;
        }
        player.teleport(world.getSpawnLocation());
        player.sendMessage("\u00a7a\u5df2\u56de\u5230\u4e2a\u4eba\u4e16\u754c");
    }

    private File findWorldDir(String string) {
        File file = new File(this.worldsDir(), this.prefix + string);
        if (file.exists()) {
            return file;
        }
        File[] fileArray = this.worldsDir().listFiles(File::isDirectory);
        if (fileArray != null) {
            for (File file2 : fileArray) {
                if (!file2.getName().equalsIgnoreCase(this.prefix + string)) continue;
                return file2;
            }
        }
        return null;
    }

    private void visit(Player player, String string) {
        boolean bl;
        File file = this.findWorldDir(string);
        if (file == null) {
            player.sendMessage("\u00a7c" + string + " \u8fd8\u6ca1\u6709\u4e2a\u4eba\u4e16\u754c");
            return;
        }
        String string2 = file.getName().substring(Math.min(this.prefix.length(), file.getName().length()));
        String string3 = this.worldNameOf(string2);
        boolean bl2 = bl = player.hasPermission("pw.admin") || player.hasPermission("pw.visit." + string3) || player.hasPermission("worldguard.region.bypass." + string3);
        if (!bl) {
            player.sendMessage("\u00a7c\u4f60\u6ca1\u6709\u8fdb\u5165 " + string2 + " \u4e2a\u4eba\u4e16\u754c\u7684\u6743\u9650");
            player.sendMessage("\u00a77\u9700\u8981\u5bf9\u65b9\u6267\u884c \u00a7f/pw trust " + player.getName());
            return;
        }
        World world = Bukkit.getWorld((String)string3);
        if (world == null) {
            this.getLogger().info("\u6309\u9700\u52a0\u8f7d\u4e16\u754c " + string3 + "\uff08" + player.getName() + " \u8bbf\u95ee\uff09");
            try {
                world = new WorldCreator(string3).createWorld();
            }
            catch (Throwable throwable) {
                this.getLogger().severe("\u52a0\u8f7d\u4e16\u754c\u5931\u8d25 " + string3 + ": " + String.valueOf(throwable));
            }
        }
        if (world == null) {
            player.sendMessage("\u00a7c\u4e16\u754c\u52a0\u8f7d\u5931\u8d25\uff0c\u8bf7\u8054\u7cfb\u7ba1\u7406\u5458");
            return;
        }
        player.teleport(world.getSpawnLocation());
        player.sendMessage("\u00a7a\u5df2\u8fdb\u5165 \u00a7f" + string2 + " \u00a7a\u7684\u4e2a\u4eba\u4e16\u754c");
    }

    private void listAccessible(Player player) {
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<String> arrayList2 = new ArrayList<String>();
        File[] fileArray = this.worldsDir().listFiles(File::isDirectory);
        if (fileArray != null) {
            for (File file : fileArray) {
                String string = file.getName();
                String string2 = string.toLowerCase(Locale.ROOT);
                if (RESERVED.contains(string2) || string2.startsWith("plot") || string2.startsWith("pw_")) continue;
                String string3 = string.substring(Math.min(this.prefix.length(), string.length()));
                if (string3.equalsIgnoreCase(player.getName())) {
                    arrayList.add(string);
                    continue;
                }
                if (!player.hasPermission("worldguard.region.bypass." + string2)) continue;
                arrayList2.add(string);
            }
        }
        player.sendMessage("\u00a76===== \u4e2a\u4eba\u4e16\u754c =====");
        for (String string : arrayList) {
            player.sendMessage("\u00a7a[\u6211\u7684] \u00a7f" + string + " \u00a77\u2192 /pw home");
        }
        for (String string : arrayList2) {
            player.sendMessage("\u00a7e[\u53ef\u8bbf\u95ee] \u00a7f" + string + " \u00a77\u2192 /pw visit " + string);
        }
        if (arrayList.isEmpty() && arrayList2.isEmpty()) {
            player.sendMessage("\u00a77\u4f60\u8fd8\u6ca1\u6709\u4e2a\u4eba\u4e16\u754c\uff0c\u7528 \u00a7f/pw create \u00a77\u521b\u5efa\u4e00\u4e2a");
        }
    }

    private void deleteSelf(Player player) {
        File file = this.worldDirOf(player.getName());
        if (!file.exists()) {
            player.sendMessage("\u00a7c\u4f60\u8fd8\u6ca1\u6709\u4e2a\u4eba\u4e16\u754c");
            return;
        }
        String string = this.worldNameOf(player.getName());
        World world = Bukkit.getWorld((String)string);
        if (world != null && !WorldManager.unload((World)world)) {
            player.sendMessage("\u00a7c\u4e16\u754c\u4ecd\u5728\u4f7f\u7528\u4e2d\uff0c\u65e0\u6cd5\u5220\u9664");
            return;
        }
        if (!WorldManager.deleteWorld((String)string)) {
            this.deleteQuietly(file);
            this.getLogger().warning("MyWorlds \u5220\u9664\u5931\u8d25\uff0c\u5df2\u624b\u52a8\u5220\u9664\u76ee\u5f55: " + file.getName());
        }
        this.revokeAccess(string, player.getName());
        WorldConfigStore.saveAll();
        player.sendMessage("\u00a7a\u5df2\u5220\u9664\u4f60\u7684\u4e2a\u4eba\u4e16\u754c\uff0c\u53ef\u91cd\u65b0 \u00a7f/pw create");
    }

    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        ArrayList<String> arrayList;
        block9: {
            block7: {
                block8: {
                    arrayList = new ArrayList<String>();
                    if (!command.getName().equalsIgnoreCase("pw")) break block7;
                    if (stringArray.length != 1) break block8;
                    for (String string2 : List.of("create", "home", "visit", "list", "trust", "untrust", "kick", "who", "setspawn", "delete")) {
                        if (!string2.startsWith(stringArray[0].toLowerCase(Locale.ROOT))) continue;
                        arrayList.add(string2);
                    }
                    break block9;
                }
                if (stringArray.length != 2 || !stringArray[0].equalsIgnoreCase("visit") && !stringArray[0].equalsIgnoreCase("trust") && !stringArray[0].equalsIgnoreCase("untrust") && !stringArray[0].equalsIgnoreCase("kick")) break block9;
                String string3 = stringArray[1].toLowerCase(Locale.ROOT);
                File[] fileArray = this.worldsDir().listFiles(File::isDirectory);
                if (fileArray != null) {
                    for (File file : fileArray) {
                        String string4;
                        String string5 = file.getName();
                        String string6 = string5.toLowerCase(Locale.ROOT);
                        if (RESERVED.contains(string6) || string6.startsWith("plot") || string6.startsWith("pw_") || !(string4 = string5.substring(Math.min(this.prefix.length(), string5.length()))).toLowerCase(Locale.ROOT).startsWith(string3)) continue;
                        arrayList.add(string4);
                    }
                }
                if (!stringArray[0].equalsIgnoreCase("visit")) {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (!player.getName().toLowerCase(Locale.ROOT).startsWith(string3)) continue;
                        arrayList.add(player.getName());
                    }
                }
                break block9;
            }
            if (command.getName().equalsIgnoreCase("pwadmin") && stringArray.length == 1) {
                for (String string7 : List.of("create", "delete", "protect", "list", "unload")) {
                    if (!string7.startsWith(stringArray[0].toLowerCase(Locale.ROOT))) continue;
                    arrayList.add(string7);
                }
            }
        }
        return arrayList;
    }

    private void create(CommandSender commandSender, String string, Player player) {
        String string2 = this.worldNameOf(string);
        if (RESERVED.contains(string2)) {
            commandSender.sendMessage("\u00a7c\u8be5\u540d\u5b57\u4e0e\u7cfb\u7edf\u4e16\u754c\u51b2\u7a81\uff0c\u65e0\u6cd5\u7528\u4f5c\u4e2a\u4eba\u4e16\u754c");
            return;
        }
        File file = this.worldDirOf(string);
        if (file.exists()) {
            commandSender.sendMessage("\u00a7c\u4e16\u754c\u5df2\u5b58\u5728: " + file.getName());
            return;
        }
        File file2 = new File(this.worldsDir(), this.template);
        if (!file2.isDirectory()) {
            commandSender.sendMessage("\u00a7c\u6a21\u677f\u4e16\u754c\u4e0d\u5b58\u5728: " + this.template);
            return;
        }
        commandSender.sendMessage("\u00a77\u6b63\u5728\u751f\u6210\u4e2a\u4eba\u4e16\u754c " + string2 + " ...");
        Bukkit.getScheduler().runTaskAsynchronously((Plugin)this, () -> {
            try {
                this.copyDir(file2.toPath(), file.toPath());
                Files.deleteIfExists(file.toPath().resolve("data").resolve("paper").resolve("metadata.dat"));
            }
            catch (Exception exception) {
                this.getLogger().severe("\u590d\u5236\u4e16\u754c\u5931\u8d25 " + string2 + ": " + String.valueOf(exception));
                this.deleteQuietly(file);
                Bukkit.getScheduler().runTask((Plugin)this, () -> commandSender.sendMessage("\u00a7c\u521b\u5efa\u5931\u8d25\uff0c\u8bf7\u67e5\u770b\u63a7\u5236\u53f0"));
                return;
            }
            Bukkit.getScheduler().runTask((Plugin)this, () -> this.finishCreate(commandSender, string2, player));
        });
    }

    private void finishCreate(CommandSender commandSender, String string, Player player) {
        World world = Bukkit.getWorld((String)string);
        if (world == null) {
            String string2 = this.flatSettings();
            this.getLogger().info("[1/3] \u5f00\u59cb\u521b\u5efa\u4e16\u754c " + string + "\uff0cgenerator-settings=" + string2);
            try {
                WorldCreator worldCreator = new WorldCreator(string);
                worldCreator.environment(World.Environment.NORMAL);
                worldCreator.type(WorldType.FLAT);
                if (string2 != null && !string2.isEmpty()) {
                    worldCreator.generatorSettings(string2);
                }
                world = worldCreator.createWorld();
                this.getLogger().info("[2/3] createWorld \u8fd4\u56de: " + (String)(world == null ? "null" : world.getName() + " | folder=" + world.getWorldFolder().getAbsolutePath()));
            }
            catch (Throwable throwable) {
                this.getLogger().severe("[2/3] createWorld \u5f02\u5e38: " + String.valueOf(throwable));
                throwable.printStackTrace();
            }
        } else {
            this.getLogger().info("[1/3] \u4e16\u754c\u5df2\u52a0\u8f7d\uff0c\u76f4\u63a5\u4f7f\u7528: " + string);
        }
        if (world == null) {
            commandSender.sendMessage("\u00a7c\u4e16\u754c\u521b\u5efa\u5931\u8d25\uff0c\u8bf7\u67e5\u770b\u63a7\u5236\u53f0\u65e5\u5fd7");
            return;
        }
        try {
            world.setDifficulty(Difficulty.PEACEFUL);
            world.setPVP(false);
            world.setGameRule(GameRule.DO_MOB_SPAWNING, (Object)false);
            world.setGameRule(GameRule.DO_MOB_LOOT, (Object)false);
            int n = world.getHighestBlockYAt(0, 0) + 1;
            world.setSpawnLocation(0, n, 0);
            this.getLogger().info("[3/3] \u4e16\u754c\u53c2\u6570\u5df2\u8bbe\u7f6e\uff0c\u51fa\u751f\u70b9 0 " + n + " 0");
        }
        catch (Throwable throwable) {
            this.getLogger().warning("\u8bbe\u7f6e\u4e16\u754c\u53c2\u6570\u5931\u8d25: " + String.valueOf(throwable));
        }
        try {
            WorldConfig worldConfig = WorldConfig.get((String)string);
            if (worldConfig != null) {
                worldConfig.alias = "";
                WorldConfigStore.saveAll();
                this.getLogger().info("[3/3] MyWorlds \u914d\u7f6e\u5df2\u5199\u5165 worlds.yml");
            } else {
                this.getLogger().warning("[3/3] MyWorlds \u672a\u6ce8\u518c\u8be5\u4e16\u754c\uff0cworlds.yml \u53ef\u80fd\u6ca1\u6709\u6761\u76ee");
            }
        }
        catch (Throwable throwable) {
            this.getLogger().warning("[3/3] \u5199 MyWorlds \u914d\u7f6e\u5931\u8d25: " + String.valueOf(throwable));
        }
        this.protectWorld(world, player != null ? player.getName() : string);
        commandSender.sendMessage("\u00a7a\u4e2a\u4eba\u4e16\u754c " + string + " \u521b\u5efa\u6210\u529f\uff0c\u5df2\u5f00\u542f\u533a\u57df\u4fdd\u62a4");
        if (player != null && player.isOnline()) {
            player.setGameMode(GameMode.CREATIVE);
            player.teleport(world.getSpawnLocation());
        }
    }

    private String flatSettings() {
        try {
            File file = new File(Bukkit.getWorldContainer(), "server.properties");
            Properties properties = new Properties();
            try (Object object = new FileInputStream(file);){
                properties.load((InputStream)object);
            }
            object = properties.getProperty("generator-settings");
            return object == null ? "" : ((String)object).trim();
        }
        catch (Exception exception) {
            this.getLogger().warning("\u8bfb\u53d6 server.properties \u5931\u8d25: " + String.valueOf(exception));
            return "";
        }
    }

    private void protectWorld(World world, String string) {
        if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null) {
            return;
        }
        try {
            RegionManager regionManager = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt((World)world));
            if (regionManager == null) {
                this.getLogger().warning("\u65e0\u6cd5\u83b7\u53d6\u533a\u57df\u7ba1\u7406\u5668: " + world.getName());
                return;
            }
            ProtectedRegion protectedRegion = regionManager.getRegion("__global__");
            if (protectedRegion == null && (protectedRegion = regionManager.getRegion("personal")) == null) {
                protectedRegion = new ProtectedCuboidRegion("personal", BlockVector3.at((int)-29999984, (int)world.getMinHeight(), (int)-29999984), BlockVector3.at((int)29999984, (int)world.getMaxHeight(), (int)29999984));
                regionManager.addRegion(protectedRegion);
                this.getLogger().info("\u5df2\u521b\u5efa\u5168\u56fe\u4fdd\u62a4\u533a\u57df personal @ " + world.getName());
            }
            protectedRegion.setFlag((Flag)Flags.BUILD, (Object)StateFlag.State.DENY);
            protectedRegion.setFlag((Flag)Flags.PVP, (Object)StateFlag.State.DENY);
            protectedRegion.setFlag((Flag)Flags.CHEST_ACCESS, (Object)StateFlag.State.DENY);
            protectedRegion.setFlag((Flag)Flags.USE, (Object)StateFlag.State.DENY);
            regionManager.save();
            this.grantAccess(world.getName(), string);
            this.getLogger().info("\u5df2\u4fdd\u62a4\u4e2a\u4eba\u4e16\u754c " + world.getName() + "\uff0c\u4e3b\u4eba " + string);
        }
        catch (Throwable throwable) {
            this.getLogger().warning("\u4fdd\u62a4\u4e16\u754c\u5931\u8d25 " + world.getName() + ": " + String.valueOf(throwable));
        }
    }

    private void grantAccess(String string, String string2) {
        this.runLp("lp user " + string2 + " permission set pw.visit." + string + " true");
        this.runLp("lp user " + string2 + " permission set worldguard.region.bypass." + string + " true");
    }

    private void revokeAccess(String string, String string2) {
        this.runLp("lp user " + string2 + " permission unset pw.visit." + string);
        this.runLp("lp user " + string2 + " permission unset worldguard.region.bypass." + string);
    }

    private void runLp(String string) {
        boolean bl = Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)string);
        if (!bl) {
            this.getLogger().warning("LuckPerms \u547d\u4ee4\u672a\u6267\u884c\u6210\u529f: " + string);
        }
    }

    private Location mainSpawn() {
        return ((World)Bukkit.getWorlds().get(0)).getSpawnLocation();
    }

    private long dirSize(File file) {
        long l;
        block8: {
            Stream<Path> stream = Files.walk(file.toPath(), new FileVisitOption[0]);
            try {
                l = stream.filter(path -> Files.isRegularFile(path, new LinkOption[0])).mapToLong(path -> {
                    try {
                        return Files.size(path);
                    }
                    catch (IOException iOException) {
                        return 0L;
                    }
                }).sum();
                if (stream == null) break block8;
            }
            catch (Throwable throwable) {
                try {
                    if (stream != null) {
                        try {
                            stream.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                catch (IOException iOException) {
                    return 0L;
                }
            }
            stream.close();
        }
        return l;
    }

    private void listAllWorlds(CommandSender commandSender) {
        File[] fileArray = this.worldsDir().listFiles(File::isDirectory);
        if (fileArray == null) {
            commandSender.sendMessage("\u00a7c\u4e16\u754c\u76ee\u5f55\u8bfb\u53d6\u5931\u8d25");
            return;
        }
        ArrayList<String> arrayList = new ArrayList<String>();
        for (File file : fileArray) {
            String string = file.getName();
            String string2 = string.toLowerCase(Locale.ROOT);
            if (RESERVED.contains(string2) || string2.startsWith("plot") || string2.startsWith("pw_")) continue;
            World world = Bukkit.getWorld((String)string2);
            String string3 = world == null ? "\u00a77\u672a\u52a0\u8f7d" : "\u00a7a\u5df2\u52a0\u8f7d";
            int n = world == null ? 0 : world.getPlayers().size();
            arrayList.add(String.format("\u00a7f%-16s %s \u00a77| %6.1f MB | \u00a7f\u5728\u7ebf %d", string, string3, (double)this.dirSize(file) / 1048576.0, n));
        }
        commandSender.sendMessage("\u00a76===== \u4e2a\u4eba\u4e16\u754c\u603b\u89c8 (" + arrayList.size() + ") =====");
        if (arrayList.isEmpty()) {
            commandSender.sendMessage("\u00a77\u6682\u65e0\u4e2a\u4eba\u4e16\u754c");
        }
        for (String string : arrayList) {
            commandSender.sendMessage(string);
        }
    }

    private void deleteWorld(CommandSender commandSender, String string) {
        World world = Bukkit.getWorld((String)string);
        if (world != null && !WorldManager.unload((World)world)) {
            commandSender.sendMessage("\u00a7c\u4e16\u754c\u6b63\u5728\u4f7f\u7528\u4e2d\uff0c\u65e0\u6cd5\u5378\u8f7d");
            return;
        }
        if (!WorldManager.deleteWorld((String)string)) {
            commandSender.sendMessage("\u00a7c\u5220\u9664\u5931\u8d25: " + string);
            return;
        }
        this.revokeAccess(string, string);
        WorldConfigStore.saveAll();
        commandSender.sendMessage("\u00a7a\u5df2\u5220\u9664\u4e16\u754c " + string);
    }

    @EventHandler(priority=EventPriority.LOWEST, ignoreCancelled=true)
    public void onCommand(PlayerCommandPreprocessEvent playerCommandPreprocessEvent) {
        int n;
        Player player = playerCommandPreprocessEvent.getPlayer();
        if (player.hasPermission("pw.admin")) {
            return;
        }
        World world = player.getWorld();
        String string = world.getName().toLowerCase(Locale.ROOT);
        if (this.isSystemWorld(string)) {
            return;
        }
        if (player.hasPermission("worldguard.region.bypass." + string)) {
            return;
        }
        String string2 = playerCommandPreprocessEvent.getMessage().trim();
        if (string2.startsWith("//")) {
            playerCommandPreprocessEvent.setCancelled(true);
            player.sendMessage("\u00a7c\u8fd9\u4e0d\u662f\u4f60\u7684\u4e2a\u4eba\u4e16\u754c\uff0c\u5efa\u7b51\u5de5\u5177\u5df2\u505c\u7528");
            return;
        }
        String string3 = string2.startsWith("/") ? string2.substring(1) : string2;
        int n2 = string3.indexOf(32);
        if (n2 > 0) {
            string3 = string3.substring(0, n2);
        }
        if ((n = string3.indexOf(58)) > 0) {
            string3 = string3.substring(n + 1);
        }
        if (BUILD_COMMANDS.contains(string3 = string3.toLowerCase(Locale.ROOT))) {
            playerCommandPreprocessEvent.setCancelled(true);
            player.sendMessage("\u00a7c\u8fd9\u4e0d\u662f\u4f60\u7684\u4e2a\u4eba\u4e16\u754c\uff0c\u5efa\u7b51\u5de5\u5177\u5df2\u505c\u7528");
        }
    }

    private void copyDir(Path path, Path path2) throws IOException {
        try (Stream<Path> stream = Files.walk(path, new FileVisitOption[0]);){
            for (Path path3 : stream::iterator) {
                Path path4 = path.relativize(path3);
                Path path5 = path2.resolve(path4.toString());
                if (Files.isDirectory(path3, new LinkOption[0])) {
                    Files.createDirectories(path5, new FileAttribute[0]);
                    continue;
                }
                Files.createDirectories(path5.getParent(), new FileAttribute[0]);
                Files.copy(path3, path5, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private void deleteQuietly(File file) {
        if (!file.exists()) {
            return;
        }
        try (Stream<Path> stream = Files.walk(file.toPath(), new FileVisitOption[0]);){
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                }
                catch (IOException iOException) {
                    // empty catch block
                }
            });
        }
        catch (IOException iOException) {
            // empty catch block
        }
    }
}

