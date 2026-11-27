package fi.alavesa.cctv.monitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FeedBodiesTest {

    @Test
    void solidIsHitFromTheFrontAndTurnsWithItsYaw() {
        Solid s = new Solid(0, 0, 0, 0f, List.of(new Solid.Part(-0.5, 0, -0.5, 0.5, 1, 0.5, 0xFF0000)), false);
        Body.Hit h = new Body.Hit();
        assertTrue(s.hit(0, 0.5, -5, 0, 0, 1, 100, h));
        assertEquals(4.5, h.t, 1e-9);
        assertEquals(2, h.axis);
        assertEquals(0xFF0000, h.rgb);
        assertFalse(s.hit(3, 0.5, -5, 0, 0, 1, 100, h)); // beside it
        // a long box turned 90 degrees now spans z instead of x
        Solid longBox = new Solid(0, 0, 0, 90f, List.of(new Solid.Part(-2, 0, -0.25, 2, 1, 0.25, 0x00FF00)), false);
        assertTrue(longBox.hit(-5, 0.5, 1.5, 1, 0, 0, 100, h) || longBox.hit(5, 0.5, 1.5, -1, 0, 0, 100, h));
    }

    @Test
    void aSwingingLegMovesTheBoxItHits() {
        double j = 1.0;
        Solid still = new Solid(0, 0, 0, 0f, List.of(new Solid.Part(-0.2, 0, -0.2, 0.2, 1, 0.2, 0xFFFFFF, 0, j, 0, 0)), false);
        Solid swung = new Solid(0, 0, 0, 0f, List.of(new Solid.Part(-0.2, 0, -0.2, 0.2, 1, 0.2, 0xFFFFFF, 0, j, 0, 0.8)), false);
        Body.Hit h = new Body.Hit();
        assertTrue(still.hit(0, 0.1, -3, 0, 0, 1, 100, h));
        assertEquals(2.8, h.t, 1e-6);
        // the foot swung backward: a low ray no longer meets it where it used to
        assertFalse(swung.hit(0, 0.1, -3, 0, 0, 1, 100, h) && Math.abs(h.t - 2.8) < 1e-3);
    }

    @Test
    void mobsHaveBodies() {
        Figure.Anim a = Figure.Anim.STILL;
        assertNotNull(MobLooks.quad("PIG", 0, 0, 0, 0f, a, 0.9, 0));
        assertNotNull(MobLooks.quad("COW", 0, 0, 0, 0f, a, 1.4, 0));
        assertNotNull(MobLooks.special("CREEPER", 0, 0, 0, 0f, a, 1.7, 0.6));
        assertNotNull(MobLooks.special("SPIDER", 0, 0, 0, 0f, a, 0.9, 1.4));
        assertNull(MobLooks.quad("BLAZE", 0, 0, 0, 0f, a, 1.8, 0));
        Solid pig = MobLooks.quad("PIG", 0, 0, 0, 0f, a, 0.9, 0);
        assertEquals(0.9, pig.maxY() - pig.minY(), 0.12); // the template is scaled to the real height
        assertTrue(MobLooks.isHumanoid("ZOMBIE"));
        assertFalse(MobLooks.isHumanoid("PIG"));
        int[] skin = MobLooks.skin(MobLooks.humanoid("SKELETON"));
        assertEquals(64 * 64, skin.length);
        assertTrue((skin[12 * 64 + 10] >>> 24) == 255); // the face is painted
    }

    @Test
    void osdNeverTouchesTheSentinelPixels() {
        int tw = 2, th = 2;
        byte[][] tiles = new byte[tw * th][Screen.SIZE * Screen.SIZE];
        for (byte[] t : tiles) Screen.stamp(t, Screen.State.LIVE, 0, false);
        byte[][] before = new byte[tiles.length][];
        for (int i = 0; i < tiles.length; i++) before[i] = tiles[i].clone();
        Osd.draw(tiles, tw, th, new Osd.Info("CAM LOBBY", "Front door", "27.11.2026", "17:42:10", true, "NIGHT VISION", null));
        for (int t = 0; t < tiles.length; t++) {
            int[] keep = {0, 1, 2, 3, Screen.SIZE - 1, (Screen.SIZE - 1) * Screen.SIZE, (Screen.SIZE - 1) * Screen.SIZE + 1,
                    (Screen.SIZE - 1) * Screen.SIZE + 2, (Screen.SIZE - 1) * Screen.SIZE + 3, (Screen.SIZE - 1) * Screen.SIZE + Screen.SIZE - 1};
            for (int k : keep) assertEquals(before[t][k], tiles[t][k], "tile " + t + " pixel " + k);
        }
        // something was drawn
        int changed = 0;
        for (int t = 0; t < tiles.length; t++) for (int i = 0; i < tiles[t].length; i++) if (tiles[t][i] != before[t][i]) changed++;
        assertTrue(changed > 300, "changed " + changed);
    }
}
