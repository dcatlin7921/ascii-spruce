// ASCII Spruce for Android. Original 3D ASCII Christmas Tree designed and
// developed by Jesse C. Hale (JesseCHale), Copyright (c) 2026, MIT License.
// https://github.com/JesseCHale/HaleHound-ASCII-Tree

package com.dave.asciispruce;

import static com.dave.asciispruce.SpruceModel.*;

import java.util.Arrays;

/** Camera, animation and back-to-front projection, owned only by the rendering thread. */
final class Scene {
    private static final float TAU = 6.2831853f;
    private static final float AUTO_SPEED = .38f;
    private static final int WHITE = 0xffffff;
    private static final float[] DEPTH_BIAS = {-.18f, 0, 0, .03f, .045f, .06f, .08f, .12f};

    private final Point[] points = new SpruceModel().points;
    private final int[] first = new int[2048], next = new int[points.length];
    private final float[] screenX = new float[points.length], screenY = new float[points.length];
    private final float[] depth = new float[points.length], perspective = new float[points.length];
    private final float[] dustY = new float[points.length];

    private Backdrop sky;
    private int width, height;
    private float sx, sy, cx, base, size, unit;
    private double time;
    private float angle = .35f, velocity = AUTO_SPEED, build = 6, wave = -1;
    private boolean dragging;

    void resize(int w, int h) {
        if (width == w && height == h) return;
        width = w;
        height = h;
        // The tall cover gets a slimmer spruce. Keep the snow, presents and
        // star clear of the dock and status bar, including after unfolding.
        sx = Math.min(w * .84f, h * .655f);
        float openness = clamp((w / (float)h - .43f) / .37f);
        sy = Math.min(h * (.544f + .071f * openness), sx * 1.58f);
        size = (float)Math.sqrt(sx * sy);
        unit = size / 480;
        cx = .5f * w;
        base = Math.min(h * .77f, (h + sy) * .5f);
        sky = new Backdrop(w, h);
    }

    void tap(boolean replay) {
        if (replay) {
            build = 0;
            wave = -1;
        } else {
            wave = 0;
        }
    }

    void drag(float delta, float seconds) {
        dragging = true;
        float radians = delta * 4.7f / Math.max(1, sx);
        angle += radians;
        velocity = Math.max(-3.5f, Math.min(3.5f, radians / Math.max(.016f, seconds)));
    }

    void release() {
        dragging = false;
    }

    void draw(Sprites batch, float dt) {
        time += dt;
        if (!dragging) {
            velocity += (AUTO_SPEED - velocity) * Math.min(1, 2 * dt);
            angle = (angle + velocity * dt) % TAU;
        }
        build = Math.min(6, build + dt);
        if (wave >= 0) {
            wave += dt * .9f;
            if (wave > 1.38f) wave = -1;
        }
        batch.begin();
        sky.draw(batch, dt, time);
        batch.add(cx, base - sy * .46f, sx * 1.44f, sy * 1.44f, Sprites.CANOPY, WHITE, 1);
        batch.add(cx, base, sx * 1.22f, sx * .43f, Sprites.POOL, WHITE, 1);
        project();
        for (int head : first) {
            for (int i = head; i >= 0; i = next[i]) drawPoint(batch, i);
        }
        drawStar(batch);
        batch.flush(width, height);
    }

    private boolean revealed(Point p) {
        return switch (p.kind) {
            case GROUND -> build >= .55f * p.value;
            case TRUNK -> build >= .25f + .55f * p.y / .21f;
            case NEEDLE -> build >= .45f + 2.5f * (p.y - .09f) / .93f;
            case TINSEL -> build >= 2f + 1.4f * p.value;
            case LIGHT -> build >= 2.2f + 1.5f * p.value;
            case ORNAMENT -> build >= 2.7f + 1.2f * p.value;
            case GIFT -> build >= 3.5f + .9f * p.value / 7f;
            default -> true;
        };
    }

    private void project() {
        Arrays.fill(first, -1);
        float sin = (float)Math.sin(angle), cos = (float)Math.cos(angle);
        for (int i = 0; i < points.length; i++) {
            Point p = points[i];
            if (build < 4.4f && !revealed(p)) continue;
            float x = p.x, y = p.y, z = p.z;
            if (p.kind == DUST) {
                double orbit = x + p.value * time;
                y = .04f + (float)((y + p.speed * time) % 1.04);
                dustY[i] = y;
                float r = Math.max(.08f, (1 - y * .85f) * .54f) + z;
                x = r * (float)Math.cos(orbit);
                z = r * (float)Math.sin(orbit);
            }
            float rx = x * cos - z * sin;
            float rz = x * sin + z * cos;
            if ((p.kind == TINSEL && rz < -.15f) || (p.kind == ORNAMENT && rz < -.16f)) continue;
            float scale = 2.32f / (2.32f - rz);
            float vertical = p.kind == GIFT ? sx * .72f + sy * .28f : sy;
            screenX[i] = cx + rx * sx * scale;
            screenY[i] = base - (y * vertical - rz * sx * .135f) * scale;
            depth[i] = rz;
            perspective[i] = scale;
            // Bucket the projected depths without allocating a draw list or sorting objects.
            int slot = (int)((rz + DEPTH_BIAS[p.kind] + 1) * 1024);
            next[i] = first[slot];
            first[slot] = i;
        }
    }

    private void drawPoint(Sprites b, int i) {
        Point p = points[i];
        float x = screenX[i], y = screenY[i], z = depth[i], u = unit * perspective[i];
        switch (p.kind) {
            case GROUND -> {
                float shade = .48f + .52f * clamp((z + .7f) / 1.4f);
                float spark = Math.sin(time * 2.8 + p.phase) > .90 ? 1.45f : 1;
                float v = Math.min(255, 196 * shade * (p.value < .56f ? .58f : 1) * spark);
                b.glyph(x, y, 9.2f * u, p.glyph, rgb(.78f * v, .92f * v, v), 1);
            }
            case TRUNK -> {
                float lit = (.42f + .58f * clamp((z + .15f) / .3f)) * p.value;
                b.glyph(x, y, 10 * u, p.glyph, rgb(145 * lit, 84 * lit, 44 * lit), 1);
            }
            case NEEDLE -> {
                float front = clamp((z + .54f) / 1.08f);
                float side = .68f - (x - cx) / (sx * 1.1f) * .36f;
                float light = front * side * (.40f + .60f * p.value);
                float hit = 1 - Math.abs(p.y - wave) / .12f;
                int color;
                if (hit > .20f) {
                    color = rgb(110 + 145 * hit, 205 + 50 * hit, 105 + 135 * hit);
                } else if (p.frost && front > .36f) {
                    float frost = 182 + 73 * front;
                    color = rgb(frost * .84f, frost, frost * .95f);
                } else {
                    color = rgb(8 + light * 46, 46 + light * 198, 26 + light * 94);
                }
                b.glyph(x, y, (9.2f + 1.8f * p.value) * u, p.glyph, color, 1);
            }
            case TINSEL -> {
                float shimmer = .55f + .45f * (float)Math.sin(time * 4.5 + p.phase);
                b.glyph(x, y, 10 * u, p.glyph, p.color, .38f + .48f * shimmer);
            }
            case GIFT -> b.glyph(x, y, (p.glyph == '✦' ? 14.5f : 9.8f) * u, p.glyph, p.color, 1);
            case ORNAMENT -> {
                float spec = Math.max(.4f, clamp((z + .25f) / .75f));
                int tint = rgb((p.color >> 16) * spec, ((p.color >> 8) & 255) * spec, (p.color & 255) * spec);
                b.glyph(x, y, 13.2f * u, p.glyph, tint, 1);
                b.add(x - 1.6f * u, y - 2.1f * u, 2.3f * u, 2.3f * u, Sprites.SQUARE, p.highlight, 1);
            }
            case LIGHT -> {
                float front = Math.max(.2f, clamp((z + .46f) / .92f));
                float twinkle = .46f + .54f * (float)Math.sin(time * p.speed + p.phase);
                if (Math.abs(p.y - wave) < .13f) twinkle = 1.45f;
                float brightness = clamp(twinkle * front);
                float diameter = (10.5f + 3.8f * twinkle) * u;
                if (brightness > .38f) {
                    float halo = diameter * (3.6f + brightness * 2.2f);
                    b.add(x, y, halo, halo, Sprites.BULB, p.color, .62f * brightness);
                }
                b.glyph(x, y, diameter, twinkle > .9f ? '✦' : '•',
                        twinkle > 1.05f ? WHITE : p.color, .5f + brightness * .5f);
            }
            case DUST -> {
                float twinkle = .35f + .65f * (float)Math.sin(time * 4.5 + p.phase);
                float fade = clamp(dustY[i] * 5) * clamp((1.08f - dustY[i]) * 5);
                b.glyph(x, y, (8.5f + twinkle * 4) * u, p.glyph, p.color, twinkle * fade * .92f);
            }
        }
    }

    private void drawStar(Sprites b) {
        float show = clamp((build - 3.3f) / .6f);
        if (show <= 0) return;
        float y = base - sy * 1.022f;
        float pulse = .82f + .18f * (float)Math.sin(time * 3.6);
        float r = size * .105f * show * pulse;
        b.add(cx, y, r * 6.8f, r * 6.8f, Sprites.SUN, WHITE, 1);
        b.add(cx, y, r * 5.2f, unit * 2.3f, Sprites.STREAK, WHITE, show);
        for (int ray = 0; ray < 12; ray++) {
            double a = TAU * ray / 12 + time * .32;
            float length = ray % 2 == 0 ? 1.65f * r : r;
            float dx = (float)Math.cos(a) * length / 3;
            float dy = (float)Math.sin(a) * length / 3;
            for (int k = 1; k <= 3; k++) {
                int tint = k == 1 ? 0xfffff0 : k == 2 ? 0xffd970 : 0xffb64a;
                b.glyph(cx + k * dx, y + k * dy, 12 * unit, "|/-\\".charAt(ray % 4),
                        tint, show * (k == 3 ? .68f : 1));
            }
        }
        b.glyph(cx, y, 32 * unit * show, '★', 0xfffff5, 1);
    }

    private static int rgb(float red, float green, float blue) {
        return Math.round(red) << 16 | Math.round(green) << 8 | Math.round(blue);
    }

    private static float clamp(float v) {
        return Math.max(0, Math.min(v, 1));
    }
}
