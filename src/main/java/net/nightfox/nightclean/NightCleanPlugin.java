package net.nightfox.nightclean;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * NightClean: borra los items tirados en el suelo cada cierto tiempo.
 * Todo corre en el hilo principal, una vez por segundo, y solo toca entidades tipo Item.
 */
public final class NightCleanPlugin extends JavaPlugin {

    private static final LegacyComponentSerializer COLORS = LegacyComponentSerializer.builder()
            .character('&')
            .hexCharacter('#')
            .hexColors()
            .build();

    private BukkitTask task;
    private int interval;
    private int secondsLeft;
    private int minAgeTicks;
    private boolean keepNamed;
    private boolean announceWhenEmpty;
    private final Set<Integer> warnings = new HashSet<>();
    private final Set<Material> ignored = new HashSet<>();
    private final Set<String> excludedWorlds = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        startTask();
        getLogger().info("NightClean activado. Limpieza cada " + interval + " segundos.");
    }

    @Override
    public void onDisable() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    // ---------- Configuración ----------

    private void loadSettings() {
        reloadConfig();
        FileConfiguration cfg = getConfig();

        interval = Math.max(10, cfg.getInt("interval-seconds", 300));
        minAgeTicks = Math.max(0, cfg.getInt("min-item-age-seconds", 5)) * 20;
        keepNamed = cfg.getBoolean("keep-named-items", true);
        announceWhenEmpty = cfg.getBoolean("announce-when-empty", false);

        warnings.clear();
        for (int s : cfg.getIntegerList("warnings")) {
            if (s > 0 && s < interval) {
                warnings.add(s);
            }
        }

        ignored.clear();
        for (String name : cfg.getStringList("ignored-materials")) {
            Material m = Material.matchMaterial(name.trim().toUpperCase(Locale.ROOT));
            if (m == null) {
                getLogger().warning("ignored-materials: '" + name + "' no es un item válido, se ignora.");
            } else {
                ignored.add(m);
            }
        }

        excludedWorlds.clear();
        for (String w : cfg.getStringList("excluded-worlds")) {
            excludedWorlds.add(w.trim().toLowerCase(Locale.ROOT));
        }
    }

    private String msg(String key) {
        return getConfig().getString("messages." + key, "");
    }

    private void broadcast(String key, String placeholder, String value) {
        String text = msg(key);
        if (text.isEmpty()) {
            return;
        }
        text = text.replace(placeholder, value);
        Component line = COLORS.deserialize(msg("prefix") + text);
        Bukkit.broadcast(line);
    }

    private void send(CommandSender to, String key, String placeholder, String value) {
        String text = msg(key);
        if (text.isEmpty()) {
            return;
        }
        if (placeholder != null) {
            text = text.replace(placeholder, value);
        }
        to.sendMessage(COLORS.deserialize(msg("prefix") + text));
    }

    // ---------- Temporizador ----------

    private void startTask() {
        if (task != null) {
            task.cancel();
        }
        secondsLeft = interval;
        task = Bukkit.getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
    }

    private void tick() {
        secondsLeft--;
        if (secondsLeft <= 0) {
            runClean();
            secondsLeft = interval;
        } else if (warnings.contains(secondsLeft)) {
            broadcast("warning", "{seconds}", String.valueOf(secondsLeft));
        }
    }

    private void runClean() {
        int removed = clean();
        if (removed > 0) {
            broadcast("cleaned", "{count}", String.valueOf(removed));
        } else if (announceWhenEmpty) {
            broadcast("empty", "{count}", "0");
        }
    }

    /** Borra los items del suelo que cumplan las reglas. Devuelve cuántos borró. */
    private int clean() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            if (excludedWorlds.contains(world.getName().toLowerCase(Locale.ROOT))) {
                continue;
            }
            for (Item item : world.getEntitiesByClass(Item.class)) {
                if (!item.isValid() || item.getTicksLived() < minAgeTicks) {
                    continue;
                }
                ItemStack stack = item.getItemStack();
                if (ignored.contains(stack.getType())) {
                    continue;
                }
                if (keepNamed && stack.hasItemMeta() && stack.getItemMeta().hasDisplayName()) {
                    continue;
                }
                removed += Math.max(1, stack.getAmount());
                item.remove();
            }
        }
        return removed;
    }

    // ---------- Comandos ----------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            send(sender, "usage", null, null);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "time" -> {
                if (!sender.hasPermission("nightclean.time")) {
                    send(sender, "no-permission", null, null);
                    return true;
                }
                send(sender, "time", "{seconds}", String.valueOf(secondsLeft));
            }
            case "now" -> {
                if (!sender.hasPermission("nightclean.admin")) {
                    send(sender, "no-permission", null, null);
                    return true;
                }
                int removed = clean();
                secondsLeft = interval;
                if (removed > 0) {
                    broadcast("cleaned", "{count}", String.valueOf(removed));
                } else {
                    send(sender, "empty", null, null);
                }
            }
            case "reload" -> {
                if (!sender.hasPermission("nightclean.admin")) {
                    send(sender, "no-permission", null, null);
                    return true;
                }
                loadSettings();
                startTask();
                send(sender, "reloaded", null, null);
            }
            default -> send(sender, "usage", null, null);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            String start = args[0].toLowerCase(Locale.ROOT);
            if ("time".startsWith(start) && sender.hasPermission("nightclean.time")) {
                out.add("time");
            }
            if (sender.hasPermission("nightclean.admin")) {
                if ("now".startsWith(start)) {
                    out.add("now");
                }
                if ("reload".startsWith(start)) {
                    out.add("reload");
                }
            }
        }
        return out;
    }
}
