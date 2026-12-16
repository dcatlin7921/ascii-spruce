// ASCII Spruce for Android. Original 3D ASCII Christmas Tree designed and
// developed by Jesse C. Hale (JesseCHale), Copyright (c) 2026, MIT License.
// https://github.com/JesseCHale/HaleHound-ASCII-Tree

package com.dave.asciispruce;

import static android.opengl.GLES30.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.opengl.GLUtils;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * One atlas and one instanced draw for the whole scene. All colors in the atlas
 * are premultiplied by Android. Text is rasterized only when a context is made.
 */
final class Sprites {
    static final int NIGHT = 0, AURORA = 1, CANOPY = 2, POOL = 3, MIST = 4, BULB = 5,
            SUN = 6, STREAK = 7, FLAKE = 8, SQUARE = 9, STAR = 10, SPARK = 11,
            BLOCK = 12, LIGHT = 13, MID_DOT = 14, SHADE = 15;
    private static final int TILE = 64;
    private static final int STRIDE = 9 * Float.BYTES;
    private static final int LIMIT = 18000;
    private final FloatBuffer data = ByteBuffer.allocateDirect(LIMIT * STRIDE)
            .order(ByteOrder.nativeOrder()).asFloatBuffer();
    private int viewport;

    private static final String VERTEX = """
            #version 300 es
            layout(location=0) in vec4 rect;
            layout(location=1) in float cell;
            layout(location=2) in vec4 tint;
            uniform vec2 viewport;
            out vec2 uv;
            out lowp vec4 color;
            void main() {
                vec2 corner = vec2(gl_VertexID & 1, gl_VertexID >> 1);
                vec2 xy = rect.xy + (corner - 0.5) * rect.zw;
                gl_Position = vec4(xy / viewport * vec2(2.,-2.) + vec2(-1.,1.), 0., 1.);
                vec2 tile = vec2(mod(cell, 16.), floor(cell / 16.));
                uv = (tile + (0.5 + 63.0 * corner) / 64.0) / vec2(16., 8.);
                color = vec4(tint.rgb * tint.a, tint.a);
            }
            """;
    private static final String FRAGMENT = """
            #version 300 es
            precision highp float;
            in vec2 uv;
            in lowp vec4 color;
            uniform sampler2D atlas;
            out vec4 pixel;
            void main() {
                pixel = texture(atlas, uv) * color;
            }
            """;

    void init() {
        int vs = compile(GL_VERTEX_SHADER, VERTEX);
        int fs = compile(GL_FRAGMENT_SHADER, FRAGMENT);
        int program = glCreateProgram();
        glAttachShader(program, vs);
        glAttachShader(program, fs);
        glLinkProgram(program);
        glDeleteShader(vs);
        glDeleteShader(fs);
        int[] id = new int[1];
        glGetProgramiv(program, GL_LINK_STATUS, id, 0);
        if (id[0] == 0) throw new IllegalStateException(glGetProgramInfoLog(program));
        glUseProgram(program);
        viewport = glGetUniformLocation(program, "viewport");
        glGenTextures(1, id, 0);
        glBindTexture(GL_TEXTURE_2D, id[0]);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, 3);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        Bitmap atlas = makeAtlas();
        GLUtils.texImage2D(GL_TEXTURE_2D, 0, atlas, 0);
        atlas.recycle();
        glGenerateMipmap(GL_TEXTURE_2D);

        glGenBuffers(1, id, 0);
        glBindBuffer(GL_ARRAY_BUFFER, id[0]);
        glVertexAttribPointer(0, 4, GL_FLOAT, false, STRIDE, 0);
        glVertexAttribPointer(1, 1, GL_FLOAT, false, STRIDE, 16);
        glVertexAttribPointer(2, 4, GL_FLOAT, false, STRIDE, 20);
        for (int i = 0; i < 3; i++) {
            glEnableVertexAttribArray(i);
            glVertexAttribDivisor(i, 1);
        }
        glDisable(GL_DEPTH_TEST);
        glEnable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        int error = glGetError();
        if (error != GL_NO_ERROR) throw new IllegalStateException("GL init " + error);
    }

    private static int compile(int type, String src) {
        int id = glCreateShader(type);
        glShaderSource(id, src);
        glCompileShader(id);
        int[] ok = new int[1];
        glGetShaderiv(id, GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new IllegalStateException(glGetShaderInfoLog(id));
        return id;
    }

    void begin() {
        data.clear();
    }

    void glyph(float x, float y, float size, char ch, int rgb, float alpha) {
        int cell = switch (ch) {
            case '✦' -> SPARK;
            case '★' -> STAR;
            case '•' -> LIGHT;
            case '·' -> MID_DOT;
            case '▓', '█' -> BLOCK;
            case '▒', '░' -> SHADE;
            default -> ch;
        };
        float side = size * (64f / 48f);
        add(x, y, side, side, cell, rgb, alpha);
    }

    void add(float x, float y, float w, float h, int cell, int rgb, float alpha) {
        if (alpha <= 0 || w <= 0 || h <= 0) return;
        data.put(x).put(y).put(w).put(h).put(cell);
        data.put(((rgb >> 16) & 255) * (1f / 255)).put(((rgb >> 8) & 255) * (1f / 255))
                .put((rgb & 255) * (1f / 255)).put(Math.min(1, alpha));
    }

    void flush(int w, int h) {
        glViewport(0, 0, w, h);
        glUniform2f(viewport, w, h);
        int bytes = data.position() * Float.BYTES;
        data.flip();
        glBufferData(GL_ARRAY_BUFFER, bytes, data, GL_STREAM_DRAW);
        glDrawArraysInstanced(GL_TRIANGLE_STRIP, 0, 4, bytes / STRIDE);
    }

    private static Bitmap makeAtlas() {
        Bitmap bitmap = Bitmap.createBitmap(16 * TILE, 8 * TILE, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bitmap);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setTextSize(48);
        p.setColor(Color.WHITE);
        Rect bounds = new Rect();
        for (int i = 33; i <= 126; i++) {
            String s = String.valueOf((char)i);
            p.getTextBounds(s, 0, 1, bounds);
            c.drawText(s, (i % 16) * TILE + 32 - bounds.exactCenterX(),
                    (i / 16) * TILE + 32 - bounds.exactCenterY(), p);
        }
        for (int i = NIGHT; i <= SHADE; i++) {
            c.save();
            c.translate(i * TILE, 0);
            c.clipRect(0, 0, 64, 64);
            p.setColor(Color.WHITE);
            p.setShader(null);
            switch (i) {
                case NIGHT -> p.setShader(new LinearGradient(0, 0, 0, 64,
                        new int[]{0xff0a0206, 0xff04070b, 0xff03120c, 0xff020507},
                        new float[]{0f, .36f, .76f, 1f}, Shader.TileMode.CLAMP));
                case AURORA -> radial(p, new int[]{0x281ca55c, 0x15b9142a, 0x00000000},
                        new float[]{0, .45f, 1});
                case CANOPY -> radial(p, new int[]{0x421e944e, 0x14ffc44e, 0x17a51224, 0},
                        new float[]{0, .45f, .72f, 1});
                case POOL -> radial(p, new int[]{0x38ffb848, 0x19dc1c34, 0},
                        new float[]{0, .50f, 1});
                case MIST -> radial(p, new int[]{0xffffffff, 0x00ffffff}, null);
                case BULB -> radial(p, new int[]{0xffffffff, 0xb8ffffff, 0x38ffffff, 0x00ffffff},
                        new float[]{0, .22f, .55f, 1});
                case SUN -> radial(p, new int[]{0xf5ffffee, 0x94ffd660, 0x2eff4438, 0x00ffb432},
                        new float[]{0, .20f, .52f, 1});
                case STREAK -> p.setShader(new LinearGradient(0, 0, 64, 0,
                        new int[]{0x00ffe082, 0xc0fff8d6, 0x00ffe082}, null, Shader.TileMode.CLAMP));
                case FLAKE, LIGHT, MID_DOT -> c.drawCircle(32, 32,
                        i == FLAKE ? 29 : i == LIGHT ? 9 : 5, p);
                case BLOCK, SHADE -> {
                    if (i == SHADE) p.setAlpha(110);
                    c.drawRect(17, 10, 47, 54, p);
                }
                case STAR, SPARK -> {
                    int n = i == STAR ? 5 : 4;
                    Path path = new Path();
                    for (int j = 0; j < 2 * n; j++) {
                        double a = j * Math.PI / n - Math.PI / 2;
                        float r = j % 2 == 0 ? 25 : i == STAR ? 11.5f : 7f;
                        float x = 32 + r * (float)Math.cos(a);
                        float y = 32 + r * (float)Math.sin(a);
                        if (j == 0) path.moveTo(x, y);
                        else path.lineTo(x, y);
                    }
                    path.close();
                    c.drawPath(path, p);
                }
            }
            if (p.getShader() != null || i == SQUARE) c.drawRect(0, 0, 64, 64, p);
            c.restore();
        }
        return bitmap;
    }

    private static void radial(Paint paint, int[] colors, float[] stops) {
        paint.setShader(new RadialGradient(32, 32, 32, colors, stops, Shader.TileMode.CLAMP));
    }
}
