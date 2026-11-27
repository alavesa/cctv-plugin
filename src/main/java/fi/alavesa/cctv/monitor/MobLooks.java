package fi.alavesa.cctv.monitor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * How mobs look on a monitor feed. Humanoid mobs (zombies, skeletons, villagers, illagers, piglins, endermen, golems,
 * armour stands) are {@link Figure}s with a procedurally painted skin, so they walk, turn their head and swing an arm
 * like players do. Four-legged animals, creepers, spiders and birds are {@link Solid}s of coloured boxes in the
 * mob's real proportions with walking legs. Everything else stays a shaded box in a colour for its kind. Colours are
 * approximations of the vanilla textures, not the textures.
 */
final class MobLooks {

    private MobLooks() {
    }

    /** head, torso, arms, legs, eyes (RGB), figure size (1 = player), rib stripes (skeletons) */
    record Humanoid(int head, int torso, int arms, int legs, int eyes, double size, boolean ribs) {
    }

    private static final Map<String, Humanoid> HUMANOIDS = new HashMap<>();
    private static final Map<Humanoid, int[]> SKINS = new HashMap<>();

    private static void h(String names, int head, int torso, int arms, int legs, int eyes, double size, boolean ribs) {
        Humanoid spec = new Humanoid(head, torso, arms, legs, eyes, size, ribs);
        for (String n : names.split(",")) HUMANOIDS.put(n.trim(), spec);
    }

    static {
        h("ZOMBIE", 0x5C9A48, 0x2F7E96, 0x5C9A48, 0x3A3A8A, 0x101010, 1, false);
        h("HUSK", 0xA89468, 0x8A7A58, 0xA89468, 0x6A5C46, 0x101010, 1, false);
        h("DROWNED", 0x6AA39A, 0x3F8A94, 0x6AA39A, 0x2F5F7A, 0x9AF0E8, 1, false);
        h("ZOMBIE_VILLAGER", 0x7A9A6A, 0x6B4F36, 0x7A9A6A, 0x5A432E, 0x101010, 1.04, false);
        h("SKELETON", 0xD0D0C8, 0xBEBEB6, 0xBEBEB6, 0xB0B0A8, 0x141414, 1.02, true);
        h("STRAY", 0xB8C8D0, 0xA8B8C0, 0xA8B8C0, 0x98A8B0, 0x141414, 1.02, true);
        h("BOGGED", 0xA0B090, 0x90A080, 0x90A080, 0x809070, 0x141414, 1.02, true);
        h("WITHER_SKELETON", 0x3A3A3A, 0x2E2E2E, 0x2E2E2E, 0x262626, 0x0A0A0A, 1.2, true);
        h("PIGLIN", 0xE0A090, 0x8A5A32, 0xE0A090, 0x6A4A2A, 0x101010, 1, false);
        h("PIGLIN_BRUTE", 0xD09080, 0x3A3A3A, 0xD09080, 0x2E2E2E, 0x101010, 1.1, false);
        h("ZOMBIFIED_PIGLIN", 0xD08A82, 0x8A6A3A, 0xD08A82, 0x6A5A3A, 0x101010, 1, false);
        h("PILLAGER", 0x8A8A82, 0x4A4A52, 0x8A8A82, 0x3A3A42, 0x101010, 1.05, false);
        h("VINDICATOR", 0x8A8A82, 0x4A6A5A, 0x8A8A82, 0x3A4A42, 0x101010, 1.05, false);
        h("EVOKER", 0x8A8A82, 0x6A6A6A, 0x8A8A82, 0x4A4A4A, 0x20F060, 1.05, false);
        h("ILLUSIONER", 0x8A8A82, 0x3A4A8A, 0x8A8A82, 0x2A3A6A, 0x101010, 1.05, false);
        h("VILLAGER", 0xB8886E, 0x6B4F36, 0xB8886E, 0x5A432E, 0x204020, 1.04, false);
        h("WANDERING_TRADER", 0xB8886E, 0x3A5A9A, 0xB8886E, 0x2A3A6A, 0x204020, 1.04, false);
        h("WITCH", 0x5A8A4A, 0x4B2A6B, 0x5A8A4A, 0x3A2054, 0x101010, 1.04, false);
        h("ENDERMAN", 0x181818, 0x121212, 0x121212, 0x101010, 0xE040FF, 1.55, false);
        h("IRON_GOLEM", 0xC8C4B8, 0xB8B4A8, 0xA8A498, 0x908C80, 0x501010, 1.6, false);
        h("SNOW_GOLEM", 0xF0F4F8, 0xE8ECF0, 0xA0714A, 0xE8ECF0, 0x101010, 0.9, false);
        h("ARMOR_STAND", 0xC8AA78, 0xB69364, 0xB69364, 0xA58254, 0xB69364, 1, false);
        h("GIANT", 0x5C9A48, 0x2F7E96, 0x5C9A48, 0x3A3A8A, 0x101010, 6, false);
        h("ALLAY", 0x58B8F0, 0x48A8E8, 0x48A8E8, 0x48A8E8, 0x101010, 0.55, false);
    }

    static boolean isHumanoid(String type) {
        return HUMANOIDS.containsKey(type);
    }

    /** Skin, figure size for a humanoid mob type (null when it is not one). */
    static Humanoid humanoid(String type) {
        return HUMANOIDS.get(type);
    }

    static synchronized int[] skin(Humanoid s) {
        return SKINS.computeIfAbsent(s, MobLooks::paint);
    }

    private static int[] paint(Humanoid s) {
        int[] px = new int[64 * 64];
        box(px, 0, 0, 8, 8, 8, 0xFF000000 | s.head);
        box(px, 16, 16, 8, 12, 4, 0xFF000000 | s.torso);
        box(px, 40, 16, 4, 12, 4, 0xFF000000 | s.arms);
        box(px, 32, 48, 4, 12, 4, 0xFF000000 | s.arms);
        box(px, 0, 16, 4, 12, 4, 0xFF000000 | s.legs);
        box(px, 16, 48, 4, 12, 4, 0xFF000000 | s.legs);
        int eye = 0xFF000000 | s.eyes;
        fill(px, 9, 12, 2, 1, eye); // the front of the head is columns 8..15, rows 8..15
        fill(px, 13, 12, 2, 1, eye);
        fill(px, 11, 14, 2, 1, shade(s.head, 0.7f)); // mouth
        if (s.ribs) {
            for (int r = 0; r < 12; r += 3) fill(px, 20, 20 + r, 8, 1, shade(s.torso, 0.55f)); // front ribs
            fill(px, 9, 11, 2, 2, 0xFF080808); // dark sockets
            fill(px, 13, 11, 2, 2, 0xFF080808);
        }
        fill(px, 20, 16, 8, 2, shade(s.torso, 0.85f)); // collar / shoulders line
        return px;
    }

    private static int shade(int rgb, float f) {
        return 0xFF000000 | (int) ((rgb >> 16 & 255) * f) << 16 | (int) ((rgb >> 8 & 255) * f) << 8 | (int) ((rgb & 255) * f);
    }

    private static void box(int[] px, int u, int v, int w, int h, int d, int argb) {
        fill(px, u + d, v, 2 * w, d, argb);
        fill(px, u, v + d, 2 * d + 2 * w, h, argb);
    }

    private static void fill(int[] px, int x, int y, int w, int h, int argb) {
        for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) px[j * 64 + i] = argb;
    }

    // ------------------------------------------------------------------ four-legged, creepers, spiders, birds

    /** Body, leg, head sizes in 1/16 blocks (width, height, length) and colours. */
    private record Quad(double bw, double bh, double bl, double legH, double legW, double hw, double hh, double hl,
                        int body, int head, int legs) {
    }

    private static final Map<String, Quad> QUADS = new HashMap<>();

    private static void q(String names, Quad quad) {
        for (String n : names.split(",")) QUADS.put(n.trim(), quad);
    }

    static {
        q("PIG", new Quad(10, 8, 16, 6, 4, 8, 8, 8, 0xE8A1A5, 0xE8A1A5, 0xD98A90));
        q("COW", new Quad(12, 10, 18, 12, 4, 8, 8, 6, 0x4A3B30, 0x4A3B30, 0x3D3027));
        q("MOOSHROOM", new Quad(12, 10, 18, 12, 4, 8, 8, 6, 0xB52A25, 0xB52A25, 0x9A2420));
        q("SHEEP", new Quad(8, 6, 16, 12, 4, 6, 6, 8, 0xE6E6E6, 0xC9B79C, 0xC9B79C));
        q("GOAT", new Quad(8, 8, 14, 8, 3, 6, 8, 6, 0xD8D2C8, 0xD8D2C8, 0xB8B2A8));
        q("HORSE", new Quad(10, 10, 22, 14, 4, 6, 9, 12, 0x8B5A2B, 0x8B5A2B, 0x7A4E24));
        q("DONKEY,MULE", new Quad(10, 10, 20, 12, 4, 6, 8, 10, 0x7A6A5A, 0x7A6A5A, 0x6A5A4A));
        q("SKELETON_HORSE,ZOMBIE_HORSE", new Quad(10, 10, 22, 14, 4, 6, 9, 12, 0xC8C8C0, 0xC8C8C0, 0xB0B0A8));
        q("LLAMA,TRADER_LLAMA", new Quad(12, 18, 12, 14, 4, 6, 14, 6, 0xC8B090, 0xC8B090, 0xB89F7F));
        q("WOLF", new Quad(6, 6, 9, 8, 2, 6, 6, 4, 0xCFCBC4, 0xCFCBC4, 0xB8B4AD));
        q("CAT,OCELOT", new Quad(4, 6, 10, 6, 2, 5, 4, 4, 0xC89A5A, 0xC89A5A, 0xB88A4A));
        q("FOX", new Quad(6, 6, 10, 6, 2, 6, 5, 6, 0xD9772B, 0xD9772B, 0x3A2A22));
        q("POLAR_BEAR", new Quad(14, 14, 20, 10, 4, 7, 7, 7, 0xF0F0EC, 0xF0F0EC, 0xE0E0DC));
        q("PANDA", new Quad(14, 14, 20, 8, 5, 9, 7, 6, 0xF0F0F0, 0xF0F0F0, 0x202020));
        q("RABBIT", new Quad(4, 4, 7, 3, 2, 3, 3, 3, 0xA88A64, 0xA88A64, 0x98795A));
        q("CAMEL", new Quad(14, 16, 26, 18, 5, 6, 10, 10, 0xD2B27A, 0xD2B27A, 0xC2A26A));
        q("SNIFFER", new Quad(18, 16, 28, 8, 6, 10, 10, 12, 0x8A3A2A, 0x8A3A2A, 0x7A3022));
        q("ARMADILLO,TURTLE", new Quad(8, 6, 10, 3, 3, 5, 4, 4, 0x9A7A6A, 0x9A7A6A, 0x8A6A5A));
        q("RAVAGER", new Quad(16, 14, 22, 14, 5, 10, 12, 12, 0x6A5E56, 0x6A5E56, 0x5A4E46));
        q("HOGLIN,ZOGLIN", new Quad(14, 12, 20, 10, 5, 10, 10, 10, 0xB88A6A, 0xB88A6A, 0xA87A5A));
        q("STRIDER", new Quad(10, 12, 12, 10, 3, 10, 10, 6, 0xB83A2A, 0xB83A2A, 0xA02A1E));
        q("CHICKEN", new Quad(4, 6, 6, 3, 1, 3, 6, 3, 0xF4F4F0, 0xF4F4F0, 0xE8C040));
        q("PARROT", new Quad(3, 5, 3, 2, 1, 3, 3, 3, 0xD02828, 0xD02828, 0xE8C040));
    }

    private static double templateHeight(Quad q) {
        return Math.max(q.legH + q.bh, q.legH + q.bh - q.hh * 0.6 + q.hh);
    }

    /** A four-legged mob. {@code bboxHeight} scales it to the real entity (babies, big ones). */
    static Solid quad(String type, double x, double y, double z, float bodyYaw, Figure.Anim a, double bboxHeight,
                      int bodyOverride) {
        Quad q = QUADS.get(type);
        if (q == null) return null;
        double k = bboxHeight / templateHeight(q); // blocks per template pixel
        int body = bodyOverride != 0 ? bodyOverride : q.body;
        List<Solid.Part> parts = new ArrayList<>();
        double lh = q.legH * k, bh = q.bh * k, bw = q.bw * k, bl = q.bl * k, lw = q.legW * k;
        double phase = a.limbPos() * 0.6662, amt = Math.min(1, a.limbAmount());
        double lx = bw / 2 - lw / 2, lz = bl / 2 - lw / 2;
        boolean bird = type.equals("CHICKEN") || type.equals("PARROT");
        for (int i = 0; i < 4; i++) {
            double sx = i % 2 == 0 ? -1 : 1, sz = i < 2 ? 1 : -1;
            double swing = Math.cos(phase + (i == 0 || i == 3 ? 0 : Math.PI)) * 1.4 * amt;
            parts.add(new Solid.Part(sx * lx - lw / 2, 0, sz * lz - lw / 2, sx * lx + lw / 2, lh, sz * lz + lw / 2, q.legs,
                    sx * lx, lh, sz * lz, swing));
        }
        parts.add(new Solid.Part(-bw / 2, lh, -bl / 2, bw / 2, lh + bh, bl / 2, body));
        double hw = q.hw * k, hh = q.hh * k, hl = q.hl * k;
        double hy0 = lh + bh - hh * 0.6;
        double hz0 = bl / 2 - 2 * k;
        double hy = Math.toRadians(a.headPitch()) * 0.5;
        parts.add(new Solid.Part(-hw / 2, hy0, hz0, hw / 2, hy0 + hh, hz0 + hl, q.head, 0, hy0 + hh * 0.4, hz0, hy));
        if (bird) { // beak and tail make a chicken read as one
            parts.add(new Solid.Part(-0.5 * k, hy0 + hh * 0.55, hz0 + hl, 0.5 * k, hy0 + hh * 0.8, hz0 + hl + 2 * k, 0xE8A020));
            parts.add(new Solid.Part(-bw / 2, lh + bh * 0.4, -bl / 2 - 1.5 * k, bw / 2, lh + bh + 1.5 * k, -bl / 2, q.body));
        }
        return new Solid(x, y, z, bodyYaw, parts, a.hurt());
    }

    /** Creeper, spider, slime-like cubes. Null for any other type. */
    static Solid special(String type, double x, double y, double z, float bodyYaw, Figure.Anim a, double bboxHeight,
                         double bboxWidth) {
        double phase = a.limbPos() * 0.6662, amt = Math.min(1, a.limbAmount());
        List<Solid.Part> p = new ArrayList<>();
        switch (type) {
            case "CREEPER" -> {
                double k = bboxHeight / 26.0; // the template is 26 px tall
                int g = 0x5BAA4B, g2 = 0x4A9040;
                for (int i = 0; i < 4; i++) {
                    double sx = i % 2 == 0 ? -1 : 1, sz = i < 2 ? 1 : -1;
                    double swing = Math.cos(phase + (i == 0 || i == 3 ? 0 : Math.PI)) * 1.4 * amt;
                    p.add(new Solid.Part((sx * 2 - 2) * k, 0, (sz * 2 - 2) * k, (sx * 2 + 2) * k, 6 * k, (sz * 2 + 2) * k, g2,
                            sx * 2 * k, 6 * k, sz * 2 * k, swing));
                }
                p.add(new Solid.Part(-4 * k, 6 * k, -2 * k, 4 * k, 18 * k, 2 * k, g));
                p.add(new Solid.Part(-4 * k, 18 * k, -4 * k, 4 * k, 26 * k, 4 * k, 0x6CC05A, 0, 18 * k, 0,
                        Math.toRadians(a.headPitch()) * 0.5));
                return new Solid(x, y, z, bodyYaw, p, a.hurt());
            }
            case "SPIDER", "CAVE_SPIDER" -> {
                double k = bboxWidth / 34.0; // 34 px from leg tip to leg tip
                int c = type.equals("SPIDER") ? 0x3A302C : 0x1F5F6A, leg = 0x2B2523;
                p.add(new Solid.Part(-5 * k, 4 * k, -14 * k, 5 * k, 12 * k, -2 * k, c));
                p.add(new Solid.Part(-3 * k, 5 * k, -2 * k, 3 * k, 11 * k, 3 * k, c));
                p.add(new Solid.Part(-4 * k, 4 * k, 3 * k, 4 * k, 12 * k, 11 * k, c));
                p.add(new Solid.Part(-2.5 * k, 8 * k, 10.5 * k, -1.5 * k, 9.5 * k, 11.1 * k, 0xE02020)); // eyes
                p.add(new Solid.Part(1.5 * k, 8 * k, 10.5 * k, 2.5 * k, 9.5 * k, 11.1 * k, 0xE02020));
                for (int i = 0; i < 4; i++) {
                    double zz = (-1 + i * 1.6) * k;
                    double w = 2.5 * k * Math.sin(phase + i) * amt;
                    p.add(new Solid.Part(3 * k, 6 * k, zz - k * 0.5 + w, 17 * k, 8 * k, zz + k * 0.5 + w, leg));
                    p.add(new Solid.Part(-17 * k, 6 * k, zz - k * 0.5 - w, -3 * k, 8 * k, zz + k * 0.5 - w, leg));
                }
                return new Solid(x, y, z, bodyYaw, p, a.hurt());
            }
            default -> {
                return null;
            }
        }
    }

    /** A flat colour box for kinds that have no model: slimes, fish, bats, vehicles, projectiles... */
    static int boxColour(String type, boolean monster, boolean animal, boolean living) {
        return switch (type) {
            case "SLIME" -> 0x6FC45B;
            case "MAGMA_CUBE" -> 0xB83A18;
            case "GHAST" -> 0xF0F0F0;
            case "BLAZE" -> 0xF0A020;
            case "PHANTOM" -> 0x3A4A8A;
            case "BAT" -> 0x4A3A30;
            case "BEE" -> 0xE8C030;
            case "SILVERFISH", "ENDERMITE" -> 0x7A7A82;
            case "SHULKER" -> 0x8A5A96;
            case "WARDEN" -> 0x1F3A40;
            case "VEX" -> 0x8AA8D8;
            case "GUARDIAN", "ELDER_GUARDIAN" -> 0x5A9A90;
            case "COD" -> 0xC8A878;
            case "SALMON" -> 0xA83A32;
            case "TROPICAL_FISH" -> 0xF0802A;
            case "PUFFERFISH" -> 0xE8D048;
            case "SQUID", "GLOW_SQUID" -> 0x2E4A6A;
            case "DOLPHIN" -> 0x6A7A8A;
            case "AXOLOTL" -> 0xF0A8C8;
            case "FROG" -> 0x6A8A3A;
            case "TNT" -> 0xD83A2A;
            case "ARROW", "SPECTRAL_ARROW" -> 0x9A8A6A;
            case "FIREBALL", "SMALL_FIREBALL" -> 0xF08020;
            case "EXPERIENCE_ORB" -> 0x9AF040;
            case "END_CRYSTAL" -> 0xD060F0;
            case "BOAT", "CHEST_BOAT", "OAK_BOAT", "BIRCH_BOAT", "SPRUCE_BOAT", "JUNGLE_BOAT", "ACACIA_BOAT", "DARK_OAK_BOAT",
                 "CHERRY_BOAT", "MANGROVE_BOAT", "BAMBOO_RAFT" -> 0x8A6A3A;
            case "MINECART", "CHEST_MINECART", "FURNACE_MINECART", "HOPPER_MINECART", "TNT_MINECART" -> 0x8A8E92;
            default -> monster ? 0xB33A2E : animal ? 0x8FA35A : living ? 0x7FA0B0 : 0x9A9A9A;
        };
    }

    static String key(org.bukkit.entity.Entity e) {
        return e.getType().name().toUpperCase(Locale.ROOT);
    }
}
