package fi.alavesa.cctv.monitor;

import java.util.List;
import org.bukkit.map.MapFont;
import org.bukkit.map.MinecraftFont;

/**
 * The on-screen display of a live feed: camera id and name, a blinking REC dot, the clock, the look of the camera and
 * viewfinder corner brackets, burnt into the map pixels (white text with a black drop shadow, so it reads on any
 * picture). Drawn on the finished tiles at full 128 px per tile, so the text stays sharp however the picture itself was
 * rendered. Pixels the CRT shader reads as its sentinel (tile corners and the state row) are never touched.
 */
final class Osd {

    /** What to show. {@code quad}: one small label per quadrant instead of the full display. */
    record Info(String cam, String name, String date, String time, boolean rec, String look, List<String> quad) {
    }

    private static final byte WHITE = MapColors.pixel(MapColors.SNOW, 2);
    private static final byte DIM = MapColors.pixel(MapColors.LIGHT_GRAY, 2);
    private static final byte SHADOW = MapColors.pixel(MapColors.BLACK, 0);
    private static final byte RED = MapColors.pixel(4, 2); // base id 4 = pure red
    private static final byte GREEN = MapColors.pixel(MapColors.GREEN, 2);

    private final byte[][] tiles;
    private final int tw, th, sw, sh;

    private Osd(byte[][] tiles, int tw, int th) {
        this.tiles = tiles;
        this.tw = tw;
        this.th = th;
        this.sw = tw * Screen.SIZE;
        this.sh = th * Screen.SIZE;
    }

    /** Draws {@code info} on the screen made of {@code tiles} (tile index = row from the bottom * width + column). */
    static void draw(byte[][] tiles, int tw, int th, Info info) {
        Osd o = new Osd(tiles, tw, th);
        if (info.quad() != null && !info.quad().isEmpty()) {
            for (int q = 0; q < Math.min(4, info.quad().size()); q++) {
                int qx = (q % 2) * (o.sw / 2) + 5, qy = (q / 2) * (o.sh / 2) + 4;
                o.text(info.quad().get(q), qx, qy, 1, WHITE);
            }
            return;
        }
        int scale = tw >= 2 || th >= 2 ? 2 : 1;
        int m = 5 * scale;
        int lineH = 9 * scale;
        // top left: camera id, then its name
        o.text(info.cam(), m, m, scale, WHITE);
        if (!info.name().isBlank()) o.text(fit(info.name(), (o.sw / 2 - m) / (6 * scale)), m, m + lineH, scale, DIM);
        // top right: REC with a blinking dot
        int recW = o.width("REC", scale);
        o.text("REC", o.sw - m - recW, m, scale, WHITE);
        if (info.rec()) o.disc(o.sw - m - recW - 4 * scale - 2, m + 3 * scale, 2 * scale, RED);
        // bottom left: date and time
        o.text(info.time(), m, o.sh - m - 8 * scale, scale, WHITE);
        o.text(info.date(), m, o.sh - m - 8 * scale - lineH, scale, DIM);
        // bottom right: how this camera sees
        if (!info.look().isBlank()) o.text(info.look(), o.sw - m - o.width(info.look(), scale), o.sh - m - 8 * scale, scale, GREEN);
        // viewfinder brackets
        int in = 2 * scale, len = 7 * scale;
        o.bracket(in, in, len, 1, 1);
        o.bracket(o.sw - 1 - in, in, len, -1, 1);
        o.bracket(in, o.sh - 1 - in, len, 1, -1);
        o.bracket(o.sw - 1 - in, o.sh - 1 - in, len, -1, -1);
    }

    private static String fit(String s, int chars) {
        String t = s.toUpperCase();
        return t.length() <= chars ? t : t.substring(0, Math.max(1, chars - 1)) + ".";
    }

    private int width(String text, int scale) {
        MapFont font = MinecraftFont.Font;
        int w = 0;
        for (char ch : text.toUpperCase().toCharArray()) {
            MapFont.CharacterSprite sp = font.getChar(font.getChar(ch) != null ? ch : '?');
            w += (sp.getWidth() + 1) * scale;
        }
        return w;
    }

    private void text(String text, int x0, int y, int scale, byte color) {
        MapFont font = MinecraftFont.Font;
        for (int pass = 0; pass < 2; pass++) { // shadows first, so a letter's shadow never covers the previous letter
            int x = x0;
            for (char ch : text.toUpperCase().toCharArray()) {
                MapFont.CharacterSprite sp = font.getChar(font.getChar(ch) != null ? ch : '?');
                for (int r = 0; r < sp.getHeight(); r++) {
                    for (int c = 0; c < sp.getWidth(); c++) {
                        if (!sp.get(r, c)) continue;
                        for (int dy = 0; dy < scale; dy++) {
                            for (int dx = 0; dx < scale; dx++) {
                                int px = x + c * scale + dx, py = y + r * scale + dy;
                                if (pass == 0) put(px + scale, py + scale, SHADOW, false);
                                else put(px, py, color, true);
                            }
                        }
                    }
                }
                x += (sp.getWidth() + 1) * scale;
            }
        }
    }

    private void disc(int cx, int cy, int r, byte color) {
        for (int y = -r - 1; y <= r + 1; y++) {
            for (int x = -r - 1; x <= r + 1; x++) {
                double d = Math.hypot(x, y);
                if (d <= r + 0.5) put(cx + x, cy + y, color, true);
                else if (d <= r + 1.5) put(cx + x, cy + y, SHADOW, false);
            }
        }
    }

    private void bracket(int x, int y, int len, int dx, int dy) {
        for (int i = 0; i < len; i++) {
            put(x + dx * i, y, WHITE, true);
            put(x, y + dy * i, WHITE, true);
        }
    }

    /** Writes one screen pixel (x right, y down from the top left). {@code over}: false = only where nothing bright is. */
    private void put(int x, int y, byte color, boolean over) {
        if (x < 0 || y < 0 || x >= sw || y >= sh) return;
        int i = x / Screen.SIZE, col = x % Screen.SIZE;
        int j = th - 1 - y / Screen.SIZE, row = y % Screen.SIZE;
        // the sentinel: tile corners and the state/style/panel pixels (row 0, columns 1..3; and the flipped copy)
        boolean edgeRow = row == 0 || row == Screen.SIZE - 1, edgeCol = col == 0 || col == Screen.SIZE - 1;
        if (edgeRow && (edgeCol || (col >= 1 && col <= 3))) return;
        byte[] tile = tiles[j * tw + i];
        int at = row * Screen.SIZE + col;
        if (!over && (tile[at] == WHITE || tile[at] == DIM || tile[at] == RED || tile[at] == GREEN)) return;
        tile[at] = color;
    }
}
