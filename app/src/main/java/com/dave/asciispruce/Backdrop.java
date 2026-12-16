// ASCII Spruce for Android. Original 3D ASCII Christmas Tree designed and
// developed by Jesse C. Hale (JesseCHale), Copyright (c) 2026, MIT License.
// https://github.com/JesseCHale/HaleHound-ASCII-Tree

package com.dave.asciispruce;

import java.util.Random;

/** Procedural code rain, bokeh and snow behind the model. */
final class Backdrop {
    private static final String CODE = "0101010101010101░▒▓█ABCDEF0123456789";
    private static final int[] TINTS = {0x20aa60, 0xdc1a30, 0xf0c05e};
    private static final int[] HEADS = {0xc3ffdc, 0xff949e, 0xfff4cd};
    private static final int[] ORBS = {0xe82a3c, 0xffce62, 0x40e08a};

    private final Random random = new Random(20261225);
    private final Particle[] streams, flakes, orbs;
    private final float width, height, scale;

    Backdrop(int w, int h) {
        // Work in virtual pixels, keeping the rain legible on tall and wide surfaces.
        scale = Math.max(w / 1376f, Math.min(Math.min(w, h) / 455f, Math.max(w, h) / 825f));
        width = w / scale;
        height = h / scale;
        streams = new Particle[(int)Math.ceil(width / 16)];
        for (int i = 0; i < streams.length; i++) {
            Particle p = streams[i] = new Particle();
            p.x = i * 16 + 8;
            p.length = 8 + random.nextInt(17);
            reset(p);
            p.y = random.nextFloat() * (height + 15 * p.length);
        }
        flakes = new Particle[Math.max(95, Math.min(270, Math.round(width * height / 6800)))];
        for (int i = 0; i < flakes.length; i++) {
            Particle p = flakes[i] = particle();
            float distance = random.nextFloat();
            p.radius = .6f + 2.2f * distance;
            p.vy = 11 + 44 * distance;
            p.vx = (random.nextFloat() - .5f) * 20;
            p.speed = .35f + random.nextFloat() * 1.1f;
            p.alpha = .16f + .52f * distance;
        }
        orbs = new Particle[30];
        for (int i = 0; i < orbs.length; i++) {
            Particle p = orbs[i] = particle();
            p.radius = 7 + 22 * random.nextFloat();
            p.vy = -4 - 11 * random.nextFloat();
            p.vx = (random.nextFloat() - .5f) * 6;
            p.speed = .3f + .85f * random.nextFloat();
            p.alpha = .08f + .14f * random.nextFloat();
            p.tint = ORBS[random.nextInt(3)];
        }
    }

    private static final class Particle {
        float x, y, vx, vy, radius, phase, speed, alpha;
        int length, tint;
    }

    private Particle particle() {
        Particle p = new Particle();
        p.x = random.nextFloat() * width;
        p.y = random.nextFloat() * height;
        p.phase = random.nextFloat() * 6.283185f;
        return p;
    }

    private void reset(Particle p) {
        p.y = -random.nextFloat() * 180;
        p.vy = 70 * (.95f + 2.1f * random.nextFloat());
        float f = random.nextFloat();
        p.tint = f < .16f ? 2 : f < .614f ? 1 : 0;
    }

    void draw(Sprites b, float dt, double time) {
        float w = width * scale, h = height * scale;
        b.add(.5f * w, .5f * h, w, h, Sprites.NIGHT, 0xffffff, 1);
        float auraX = w * (.5f + .08f * (float)Math.sin(time * .35));
        b.add(auraX, .4f * h, 1.1f * w, 1.1f * w, Sprites.AURORA, 0xffffff, 1);
        for (Particle p : streams) {
            p.y += dt * p.vy;
            if (p.y - p.length * 15 > height) reset(p);
            float edge = Math.min(1, Math.abs(p.x / width - .5f) * 2);
            float fade = .27f + .61f * edge * edge;
            int offset = (int)(p.y * .18f + p.x);
            for (int k = 0; k < p.length; k++) {
                float y = p.y - k * 15;
                if (y < -8 || y > height + 8) continue;
                int tint = k == 0 ? HEADS[p.tint] : TINTS[p.tint];
                float a = (1 - (float)k / p.length) * fade * (k == 0 ? .88f : .48f);
                b.glyph(p.x * scale, y * scale, 12.5f * scale,
                        CODE.charAt((offset + k * 7) % CODE.length()), tint, a);
            }
        }
        for (Particle p : orbs) {
            p.x += (p.vx + 6 * (float)Math.sin(time * p.speed + p.phase)) * dt;
            p.y += p.vy * dt;
            if (p.y < -3 * p.radius) {
                p.y = height + 3 * p.radius;
                p.x = random.nextFloat() * width;
            }
            float twinkle = .55f + .45f * (float)Math.sin(time * p.speed * 1.5 + p.phase);
            float diameter = 5.6f * p.radius * scale;
            b.add(p.x * scale, p.y * scale, diameter, diameter, Sprites.MIST, p.tint, p.alpha * twinkle);
        }
        for (Particle p : flakes) {
            p.y += dt * p.vy;
            p.x += dt * (p.vx + 15 * (float)Math.sin(time * p.speed + p.phase));
            if (p.y > height + 5) {
                p.y = -5;
                p.x = random.nextFloat() * width;
            }
            if (p.x < -5) p.x = width + 5;
            if (p.x > width + 5) p.x = -5;
            float size = p.radius * 2.2f * scale;
            b.add(p.x * scale, p.y * scale, size, size, Sprites.FLAKE, 0xe8f5ff, p.alpha);
        }
    }
}
