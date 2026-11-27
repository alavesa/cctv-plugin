package fi.alavesa.cctv.monitor;

/**
 * Something drawn on a monitor feed that is more than one shaded box: a player-shaped {@link Figure} in a skin, or a
 * {@link Solid} made of coloured boxes (mobs, signs, displays). Built on the main thread, immutable, read by the
 * render threads.
 */
interface Body {

    /** Result of {@link #hit}: distance, the face's axis for shading (0 x, 1 y, 2 z) and its colour. */
    final class Hit {
        double t;
        int axis;
        int rgb;
    }

    double minX();

    double maxX();

    double minY();

    double maxY();

    double minZ();

    double maxZ();

    /** Nearest hit of the ray (origin o, direction d) closer than {@code max}; fills {@code out}, returns true. */
    boolean hit(double ox, double oy, double oz, double dx, double dy, double dz, double max, Hit out);
}
