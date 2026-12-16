// ASCII Spruce for Android. Original 3D ASCII Christmas Tree designed and
// developed by Jesse C. Hale (JesseCHale), Copyright (c) 2026, MIT License.
// https://github.com/JesseCHale/HaleHound-ASCII-Tree

package com.dave.asciispruce;

import java.util.ArrayList;
import java.util.List;

final class SpruceModel {
    static final int GROUND = 0, TRUNK = 1, NEEDLE = 2, TINSEL = 3;
    static final int GIFT = 4, ORNAMENT = 5, LIGHT = 6, DUST = 7;

    private static final double TAU = Math.PI * 2;
    private static final String NEEDLE_WORD = "EVERGREEN*+#^/\\01";
    private static final String TINSEL_GLYPHS = "~=*";
    private static final int[] LIGHT_COLORS = {
        0xff203a, 0xffda68, 0xff862a, 0x40f692, 0x82eaff, 0xff6cc0
    };
    private static final int[] ORNAMENT_COLORS = {
        0xf01632, 0xfac63e, 0xff4060, 0x2cd680, 0x6edaff
    };
    private static final int[] ORNAMENT_HIGHLIGHTS = {
        0xffd2da, 0xfffcdc, 0xffe4ec, 0xdcffec, 0xebfaff
    };

    private static final Tier[] TIERS = {
        new Tier(0.12, 0.34, 0.50, 12, 1450, 0.00),
        new Tier(0.25, 0.46, 0.44, 11, 1220, 0.48),
        new Tier(0.37, 0.58, 0.38, 10, 1020, 1.02),
        new Tier(0.49, 0.69, 0.32,  9,  840, 1.56),
        new Tier(0.61, 0.79, 0.25,  8,  660, 2.12),
        new Tier(0.72, 0.89, 0.18,  7,  480, 2.68),
        new Tier(0.83, 0.99, 0.11,  6,  320, 3.24)
    };

    private static final Gift[] GIFTS = {
        new Gift(0.35, 0.25, 0.135, 0.115, 0.125, 0xde142c, 0xffd970),
        new Gift(1.25, 0.28, 0.115, 0.135, 0.115, 0x17944f, 0xff334b),
        new Gift(2.18, 0.25, 0.140, 0.095, 0.120, 0xd49824, 0xff1e38),
        new Gift(3.12, 0.29, 0.120, 0.115, 0.120, 0x233c59, 0xffd970),
        new Gift(4.05, 0.26, 0.125, 0.105, 0.115, 0x960e24, 0xffffff),
        new Gift(4.98, 0.29, 0.110, 0.125, 0.110, 0x106b3a, 0xffd970),
        new Gift(5.75, 0.24, 0.115, 0.095, 0.115, 0xb8142c, 0xff9eb0)
    };

    final Point[] points;

    SpruceModel() {
        List<Point> model = new ArrayList<>();
        // The original uses one stream across every group, including conditional draws.
        Mulberry32 random = new Mulberry32(20261224);
        addTrunk(model, random);
        addGround(model, random);
        addNeedles(model, random);
        addTinsel(model, random);
        addLights(model, random);
        addOrnaments(model, random);
        addGifts(model);
        addDust(model, random);
        points = model.toArray(new Point[0]);
    }

    private static void addTrunk(List<Point> model, Mulberry32 random) {
        for (int i = 0; i < 290; i++) {
            double y = random.next() * 0.21;
            double angle = random.next() * TAU;
            double radius = 0.056 * (1 - y * 0.42) * (0.86 + random.next() * 0.24);
            char glyph = random.pick("|#H[]");
            double shade = 0.68 + random.next() * 0.42;
            model.add(new Point(TRUNK, Math.cos(angle) * radius, y, Math.sin(angle) * radius,
                glyph, 0, 0, 0, 0, shade, false));
        }
    }

    private static void addGround(List<Point> model, Mulberry32 random) {
        for (int i = 0; i < 820; i++) {
            double u = Math.sqrt(random.next());
            double angle = random.next() * TAU;
            double radius = 0.05 + u * 0.68;
            double y = -0.02 + Math.cos(u * Math.PI * 0.5) * 0.048
                + (random.next() - 0.5) * 0.012;
            char glyph = random.pick(".,-~=:*·");
            double twinkle = random.next() * TAU;
            model.add(new Point(GROUND, Math.cos(angle) * radius, y, Math.sin(angle) * radius,
                glyph, 0, 0, twinkle, 0, u, false));
        }
    }

    private static void addNeedles(List<Point> model, Mulberry32 random) {
        int wordCursor = 0;
        for (Tier tier : TIERS) {
            for (int i = 0; i < tier.count; i++) {
                double u = Math.pow(random.next(), 0.66);
                double angle = random.next() * TAU;
                double lobe = Math.sin(angle * tier.lobes + tier.twist);
                double shell = 0.52 + 0.48 * Math.pow(random.next(), 0.36);
                double radius = tierRadius(tier, u, lobe) * shell;
                double droop = (0.044 * u * u) * (0.68 + 0.32 * lobe) - (shell > 0.94 ? 0.009 : 0);
                double y = tier.top - u * (tier.top - tier.bottom) - droop;

                char glyph;
                if (shell > 0.93 && u > 0.72) {
                    glyph = random.pick("^*/\\");
                } else if (random.next() < 0.40) {
                    glyph = NEEDLE_WORD.charAt(wordCursor++ % NEEDLE_WORD.length());
                } else {
                    glyph = random.pick("#*+=-:^~");
                }

                boolean frost = shell > 0.90 && lobe > 0.42 && random.next() < 0.38;
                model.add(new Point(NEEDLE, Math.cos(angle) * radius, y, Math.sin(angle) * radius,
                    glyph, 0, 0, 0, 0, shell, frost));
            }
        }
    }

    private static double tierRadius(Tier tier, double u, double lobe) {
        double lobeScale = 0.82 + 0.24 * Math.pow(0.5 + 0.5 * lobe, 1.3) * u;
        return tier.maxRadius * (0.12 + 0.88 * Math.pow(u, 0.86)) * lobeScale;
    }

    private static double surfaceRadius(double y, double angle) {
        double radius = 0.038;
        for (Tier tier : TIERS) {
            if (y >= tier.bottom - 0.03 && y <= tier.top) {
                double u = Math.min(1, (tier.top - y) / (tier.top - tier.bottom));
                double lobe = Math.sin(angle * tier.lobes + tier.twist);
                radius = Math.max(radius, tierRadius(tier, u, lobe));
            }
        }
        return radius;
    }

    private static void addTinsel(List<Point> model, Mulberry32 random) {
        for (int i = 0; i < 420; i++) {
            double fraction = i / 419.0;
            double y = 0.14 + fraction * 0.83;
            double angle = fraction * 6.8 * TAU;
            double swag = Math.sin(fraction * 6.8 * 6 * Math.PI) * 0.011;
            double radius = surfaceRadius(y, angle) * 1.028;
            int color = i % 4 == 0 ? 0xe0f2ff : 0xffda70;
            model.add(new Point(TINSEL, Math.cos(angle) * radius, y + swag, Math.sin(angle) * radius,
                TINSEL_GLYPHS.charAt(i % TINSEL_GLYPHS.length()), color, 0,
                random.next() * TAU, 0, fraction, false));
        }
    }

    private static void addLights(List<Point> model, Mulberry32 random) {
        double[] turns = {6.8, -5.8, 4.2};
        int[] counts = {110, 110, 100};
        for (int strand = 0; strand < turns.length; strand++) {
            int count = counts[strand];
            double offset = strand * (TAU / 3);
            for (int i = 0; i < count; i++) {
                double fraction = (double) i / (count - 1);
                double y = 0.13 + fraction * 0.84;
                double angle = fraction * turns[strand] * TAU + offset;
                double radius = surfaceRadius(y, angle) * 1.04;
                int color = LIGHT_COLORS[(i + strand * 2) % LIGHT_COLORS.length];
                model.add(new Point(LIGHT, Math.cos(angle) * radius, y + Math.sin(i * 1.5) * 0.007,
                    Math.sin(angle) * radius, '•', color, 0, random.next() * TAU,
                    2.0 + random.next() * 3.4, fraction, false));
            }
        }
    }

    private static void addOrnaments(List<Point> model, Mulberry32 random) {
        for (int i = 0; i < 48; i++) {
            double fraction = 0.06 + (i / 48.0) * 0.87;
            double y = 0.15 + fraction * 0.78;
            double angle = i * 2.39996 + random.next() * 0.18;
            double radius = surfaceRadius(y, angle) * 1.015;
            int palette = i % ORNAMENT_COLORS.length;
            model.add(new Point(ORNAMENT, Math.cos(angle) * radius, y, Math.sin(angle) * radius,
                '@', ORNAMENT_COLORS[palette], ORNAMENT_HIGHLIGHTS[palette], 0, 0, fraction, false));
        }
    }

    private static void addGifts(List<Point> model) {
        int steps = 6;
        for (int i = 0; i < GIFTS.length; i++) {
            Gift gift = GIFTS[i];
            double centerX = Math.cos(gift.angle) * gift.distance;
            double centerZ = Math.sin(gift.angle) * gift.distance;
            double cos = Math.cos(gift.angle * 0.7);
            double sin = Math.sin(gift.angle * 0.7);
            for (int face = 0; face < 5; face++) {
                boolean top = face == 4;
                double ribbonWidth = top ? 0.13 : 0.12;
                for (int ix = 0; ix <= steps; ix++) {
                    for (int iy = 0; iy <= steps; iy++) {
                        double u = (double) ix / steps - 0.5;
                        double v = (double) iy / steps - 0.5;
                        double x;
                        double y = top ? gift.height : (v + 0.5) * gift.height;
                        double z;
                        switch (face) {
                            case 0 -> { x = u * gift.width; z = gift.depth * 0.5; }
                            case 1 -> { x = u * gift.width; z = -gift.depth * 0.5; }
                            case 2 -> { x = gift.width * 0.5; z = u * gift.depth; }
                            case 3 -> { x = -gift.width * 0.5; z = u * gift.depth; }
                            default -> { x = u * gift.width; z = v * gift.depth; }
                        }
                        boolean ribbon = Math.abs(u) < ribbonWidth || Math.abs(v) < ribbonWidth;
                        char glyph = ribbon ? '#' : top ? '=' : '▓';
                        int color = ribbon ? gift.ribbonColor : gift.boxColor;
                        model.add(new Point(GIFT, centerX + x * cos - z * sin, y - 0.005,
                            centerZ + x * sin + z * cos, glyph, color, 0, 0, 0, i, false));
                    }
                }
            }
            model.add(new Point(GIFT, centerX, gift.height + 0.02, centerZ, '✦', gift.ribbonColor,
                0, 0, 0, i, false));
        }
    }

    private static void addDust(List<Point> model, Mulberry32 random) {
        for (int i = 0; i < 75; i++) {
            double y = random.next() * 1.06;
            double angle = random.next() * TAU;
            double radiusOffset = 0.06 + random.next() * 0.18;
            double verticalSpeed = 0.055 + random.next() * 0.09;
            double angularSpeed = 0.55 + random.next() * 0.85;
            double phase = random.next() * TAU;
            char glyph = random.pick("✦*·+");
            int color = random.next() < 0.72 ? 0xffe484 : 0xff526c;
            model.add(new Point(DUST, angle, y, radiusOffset, glyph, color, 0, phase,
                verticalSpeed, angularSpeed, false));
        }
    }

    static final class Point {
        final int kind, color, highlight;
        final char glyph;
        final float x, y, z, phase, speed, value;
        final boolean frost;

        private Point(int kind, double x, double y, double z, char glyph, int color, int highlight,
                     double phase, double speed, double value, boolean frost) {
            this.kind = kind;
            this.x = (float) x;
            this.y = (float) y;
            this.z = (float) z;
            this.glyph = glyph;
            this.color = color;
            this.highlight = highlight;
            this.phase = (float) phase;
            this.speed = (float) speed;
            this.value = (float) value;
            this.frost = frost;
        }
    }

    private record Tier(double bottom, double top, double maxRadius, int lobes, int count, double twist) {}

    private record Gift(double angle, double distance, double width, double height, double depth,
                        int boxColor, int ribbonColor) {}

    private static final class Mulberry32 {
        private int state;

        private Mulberry32(int seed) {
            state = seed;
        }

        private double next() {
            state += 0x6d2b79f5;
            int t = (state ^ (state >>> 15)) * (1 | state);
            t = (t + (t ^ (t >>> 7)) * (61 | t)) ^ t;
            return Integer.toUnsignedLong(t ^ (t >>> 14)) / 4294967296.0;
        }

        private char pick(String glyphs) {
            return glyphs.charAt((int) (next() * glyphs.length()));
        }
    }
}
