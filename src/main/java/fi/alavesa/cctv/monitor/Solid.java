package fi.alavesa.cctv.monitor;

import java.util.List;

/**
 * A body made of solid-coloured boxes: mobs, display entities, signs. Model space is in blocks from the feet: x toward
 * the body's LEFT, y up, z forward, turned by the body yaw like a {@link Figure}. A part may swing about a joint (legs
 * of a walking animal): the ray is moved into the part's own space instead of moving the box.
 */
final class Solid implements Body {

    /**
     * @param swing rotation about the x axis through the joint, radians (positive tips the part's lower end backward)
     */
    record Part(double x0, double y0, double z0, double x1, double y1, double z1, int rgb, double jx, double jy,
                double jz, double swing) {
        Part(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
            this(x0, y0, z0, x1, y1, z1, rgb, 0, 0, 0, 0);
        }
    }

    private final double x, y, z;
    private final double lx, lz, fx, fz;
    private final Part[] parts;
    private final double[] swingCos, swingSin;
    private final double minY, maxY, radius;
    private final boolean hurt;

    Solid(double x, double y, double z, float bodyYaw, List<Part> parts, boolean hurt) {
        this.x = x;
        this.y = y;
        this.z = z;
        double r = Math.toRadians(bodyYaw);
        lx = Math.cos(r);
        lz = Math.sin(r);
        fx = -Math.sin(r);
        fz = Math.cos(r);
        this.parts = parts.toArray(new Part[0]);
        this.hurt = hurt;
        swingCos = new double[this.parts.length];
        swingSin = new double[this.parts.length];
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE, rad = 0;
        for (int i = 0; i < this.parts.length; i++) {
            Part p = this.parts[i];
            swingCos[i] = Math.cos(p.swing);
            swingSin[i] = Math.sin(p.swing);
            // a swinging part can reach its own height away from the joint
            double reach = p.swing == 0 ? 0 : Math.max(Math.abs(p.y1 - p.jy), Math.abs(p.y0 - p.jy));
            lo = Math.min(lo, p.y0 - reach);
            hi = Math.max(hi, p.y1 + reach);
            rad = Math.max(rad, Math.max(Math.max(Math.abs(p.x0), Math.abs(p.x1)), Math.max(Math.abs(p.z0), Math.abs(p.z1))) + reach);
        }
        minY = y + lo;
        maxY = y + hi;
        radius = rad * 1.42; // any yaw
    }

    @Override public double minX() { return x - radius; }

    @Override public double maxX() { return x + radius; }

    @Override public double minY() { return minY; }

    @Override public double maxY() { return maxY; }

    @Override public double minZ() { return z - radius; }

    @Override public double maxZ() { return z + radius; }

    @Override
    public boolean hit(double ox, double oy, double oz, double dx, double dy, double dz, double max, Hit out) {
        double rx = ox - x, rz = oz - z;
        double o0x = rx * lx + rz * lz, o0y = oy - y, o0z = rx * fx + rz * fz;
        double d0x = dx * lx + dz * lz, d0y = dy, d0z = dx * fx + dz * fz;
        boolean found = false;
        for (int pi = 0; pi < parts.length; pi++) {
            Part p = parts[pi];
            double[] o = {o0x, o0y, o0z}, d = {d0x, d0y, d0z};
            if (p.swing != 0) {
                // parent -> part space: rotate by -swing about x through the joint
                double c = swingCos[pi], s = swingSin[pi];
                double ay = o[1] - p.jy, az = o[2] - p.jz;
                o[1] = c * ay + s * az + p.jy;
                o[2] = -s * ay + c * az + p.jz;
                double by = d[1], bz = d[2];
                d[1] = c * by + s * bz;
                d[2] = -s * by + c * bz;
            }
            double[] lo = {p.x0, p.y0, p.z0}, hi = {p.x1, p.y1, p.z1};
            double t0 = 0, t1 = max;
            int axis = -1;
            boolean miss = false;
            for (int i = 0; i < 3 && !miss; i++) {
                if (Math.abs(d[i]) < 1e-9) {
                    miss = o[i] < lo[i] || o[i] > hi[i];
                    continue;
                }
                double a = (lo[i] - o[i]) / d[i], b = (hi[i] - o[i]) / d[i];
                if (a > b) {
                    double sw = a;
                    a = b;
                    b = sw;
                }
                if (a > t0) {
                    t0 = a;
                    axis = i;
                }
                t1 = Math.min(t1, b);
                miss = t0 > t1;
            }
            if (miss || axis < 0 || t0 >= max) continue;
            max = t0;
            out.t = t0;
            out.axis = axis;
            int rgb = p.rgb;
            if (hurt) {
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                rgb = Math.min(255, r / 2 + 128) << 16 | (g / 2) << 8 | (b / 2);
            }
            out.rgb = rgb;
            found = true;
        }
        return found;
    }
}
