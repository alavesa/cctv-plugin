package fi.alavesa.cctv.monitor;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jspecify.annotations.Nullable;

/** Typed snapshot of the monitors section of config.yml. */
public final class MonitorConfig {

    public enum Mount { WALL, DESK }

    /**
     * A monitor type: its tile grid, how it mounts, and its models. {@code flat}: flat-panel (LCD) picture instead of
     * the CRT look. {@code edges}: the bezel model is a prefix and each tile gets {@code <bezel>_<mask>} with only
     * the screen's outer edges (mask bits 1 top, 2 bottom, 4 left, 8 right), so a wall reads as one panel.
     */
    public record Type(String key, Component name, int width, int height, Mount mount, NamespacedKey bezelModel,
                       NamespacedKey placerModel, int style, boolean flat, boolean edges) {

        /** The bezel model of tile (i, j); i counts right and j up, as seen from the front. */
        public NamespacedKey bezelModel(int i, int j) {
            if (!edges) return bezelModel;
            int mask = (j == height - 1 ? 1 : 0) | (j == 0 ? 2 : 0) | (i == 0 ? 4 : 0) | (i == width - 1 ? 8 : 0);
            return new NamespacedKey(bezelModel.getNamespace(), bezelModel.getKey() + "_" + mask);
        }
    }

    public final Map<String, Type> types;

    public final int renderScale;
    public final double fps;
    public final double maxDistance;
    public final double watchRadius;
    public final boolean watchNeedsLineOfSight;
    public final double msBudgetPerTick;
    public final int threads;
    public final int cacheTtlTicks;
    public final boolean pushFrames;
    public final double snapshotIntervalSeconds;
    public final boolean drawMobs, drawDisplays, osd;
    public final int maxDisplays;
    public final int bootTicks;
    public final int switchStaticTicks;
    public final double governorHighMspt;
    public final double governorLowMspt;
    public final int defaultCycleSeconds;
    public final String humSound;
    public final int humIntervalTicks;

    private MonitorConfig(FileConfiguration c, Logger log) {
        String p = "monitors.";
        renderScale = Math.clamp(c.getInt(p + "render.scale", 1), 1, 4);
        fps = Math.clamp(c.getDouble(p + "render.fps", 2.0), 0.1, 10.0);
        maxDistance = Math.clamp(c.getDouble(p + "render.max-distance", 48), 8, 128);
        watchRadius = c.getDouble(p + "render.watch-radius", 16);
        watchNeedsLineOfSight = c.getBoolean(p + "render.watch-needs-line-of-sight", true);
        msBudgetPerTick = Math.max(0.2, c.getDouble(p + "render.ms-budget-per-tick", 2.0));
        threads = Math.clamp(c.getInt(p + "render.threads", 2), 1, 8);
        cacheTtlTicks = Math.max(20, c.getInt(p + "render.chunk-cache-seconds", 8) * 20);
        pushFrames = c.getBoolean(p + "render.push-frames", true);
        drawMobs = c.getBoolean(p + "render.draw-mobs", true);
        drawDisplays = c.getBoolean(p + "render.draw-displays", true);
        maxDisplays = Math.clamp(c.getInt(p + "render.max-displays", 300), 0, 5000);
        osd = c.getBoolean(p + "osd", true);
        snapshotIntervalSeconds = Math.clamp(c.getDouble(p + "snapshot-interval-seconds", 2.0), 1.0, 10.0);
        bootTicks = Math.max(0, (int) (c.getDouble(p + "boot-seconds", 2.0) * 20));
        switchStaticTicks = Math.max(0, c.getInt(p + "switch-static-ticks", 10));
        governorHighMspt = c.getDouble(p + "governor.high-mspt", 45);
        governorLowMspt = c.getDouble(p + "governor.low-mspt", 35);
        defaultCycleSeconds = Math.max(2, c.getInt(p + "default-cycle-seconds", 8));
        humSound = c.getString(p + "hum-sound", "cctv:monitor.hum");
        humIntervalTicks = Math.max(0, c.getInt(p + "hum-interval-ticks", 60));

        Map<String, Type> t = new LinkedHashMap<>();
        ConfigurationSection ts = c.getConfigurationSection(p + "types");
        // built-in types added in later versions (e.g. the 0.3.0 TVs) come from the jar's defaults until the server's
        // config.yml defines a type of the same name
        ConfigurationSection defs = c.getDefaults() == null ? null
                : c.getDefaults().getConfigurationSection(p + "types");
        Map<String, ConfigurationSection> sections = new LinkedHashMap<>();
        if (ts != null) for (String k : ts.getKeys(false)) sections.put(k, ts.getConfigurationSection(k));
        if (defs != null) for (String k : defs.getKeys(false)) sections.putIfAbsent(k, defs.getConfigurationSection(k));
        {
            for (Map.Entry<String, ConfigurationSection> en : sections.entrySet()) {
                String k = en.getKey();
                ConfigurationSection s = en.getValue();
                if (s == null) continue;
                String key = k.toLowerCase(Locale.ROOT);
                Mount mount;
                try {
                    mount = Mount.valueOf(s.getString("mount", "WALL").toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    log.warning("monitor type " + key + ": mount must be WALL or DESK");
                    continue;
                }
                int w = Math.clamp(s.getInt("width", 1), 1, 8), h = Math.clamp(s.getInt("height", 1), 1, 8);
                if (mount == Mount.DESK && (w != 1 || h != 1)) {
                    log.warning("monitor type " + key + ": DESK monitors are 1x1; size ignored");
                    w = h = 1;
                }
                int style = style(s.getString("style", "color"));
                // contains(path, true): only what the server's file says, not the jar's default config
                boolean flat = s.contains("screen", true) && s.getString("screen", "crt").equalsIgnoreCase("flat");
                String bezelName = s.getString("model.bezel", flat ? (mount == Mount.DESK ? "cctv:tv_desk"
                        : "cctv:tv_tile") : mount == Mount.DESK ? "cctv:monitor_desk" : "cctv:monitor_tile");
                boolean edges = s.contains("model.edges", true) ? s.getBoolean("model.edges")
                        : bezelName.equals("cctv:tv_tile");
                String placerName = s.getString("model.placer", "");
                if (placerName.isBlank()) placerName = edges ? "cctv:tv_wall_item" : bezelName;
                NamespacedKey bezel = key(bezelName);
                NamespacedKey placer = key(placerName);
                t.put(key, new Type(key, MiniMessage.miniMessage().deserialize(s.getString("name", key)), w, h, mount,
                        bezel, placer == null ? bezel : placer, style, flat, edges));
            }
        }
        types = Collections.unmodifiableMap(t);
    }

    public static MonitorConfig load(FileConfiguration c, Logger log) {
        return new MonitorConfig(c, log);
    }

    /** color | green | amber | thermal, as the style code the CRT shader reads. */
    static int style(String s) {
        return switch (s.toLowerCase(Locale.ROOT)) {
            case "green" -> 1;
            case "amber" -> 2;
            case "thermal" -> 3;
            default -> 0;
        };
    }

    private static @Nullable NamespacedKey key(@Nullable String s) {
        return s == null || s.isBlank() ? null : NamespacedKey.fromString(s.toLowerCase(Locale.ROOT));
    }
}
