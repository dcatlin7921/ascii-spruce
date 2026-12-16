// ASCII Spruce for Android. Original 3D ASCII Christmas Tree designed and
// developed by Jesse C. Hale (JesseCHale), Copyright (c) 2026, MIT License.
// https://github.com/JesseCHale/HaleHound-ASCII-Tree

package com.dave.asciispruce;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PowerManager;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.ViewConfiguration;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class SpruceWallpaper extends WallpaperService {
    private static final String TAG = "AsciiSpruce";

    @Override public Engine onCreateEngine() {
        return new SpruceEngine();
    }

    private final class SpruceEngine extends Engine {
        private final HandlerThread thread = new HandlerThread("Spruce GL");
        private Handler worker;
        private RenderLoop loop;
        private float downX, downY, lastX, tapX, tapY;
        private long lastMove, lastTap;
        private int slop, doubleSlop;
        private boolean moving;

        @Override public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            holder.setFormat(PixelFormat.RGBA_8888);
            setOffsetNotificationsEnabled(false);
            setTouchEventsEnabled(true);
            ViewConfiguration config = ViewConfiguration.get(getDisplayContext());
            slop = config.getScaledTouchSlop();
            doubleSlop = config.getScaledDoubleTapSlop();
            thread.start();
            worker = new Handler(thread.getLooper());
            worker.post(() -> loop = new RenderLoop(worker, getSystemService(PowerManager.class)));
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            Surface surface = holder.getSurface();
            worker.post(() -> loop.attach(surface, w, h));
        }

        @Override public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            // Android may reveal the new surface as soon as this callback returns.
            long requestedNanos = System.nanoTime();
            runSurfaceTask("redraw", () -> loop.redraw(requestedNanos));
        }

        @Override public void onVisibilityChanged(boolean visible) {
            worker.post(() -> loop.setVisible(visible));
        }

        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            // Release EGL on its owning thread before Android reuses the Surface.
            runSurfaceTask("release", () -> loop.detach());
            super.onSurfaceDestroyed(holder);
        }

        private void runSurfaceTask(String name, Runnable task) {
            CountDownLatch done = new CountDownLatch(1);
            if (!worker.post(() -> {
                try {
                    task.run();
                } finally {
                    done.countDown();
                }
            })) return;
            // A stalled graphics driver must never block the service indefinitely.
            try {
                if (!done.await(1, TimeUnit.SECONDS)) Log.w(TAG, "Surface " + name + " delayed");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        @Override public void onDestroy() {
            worker.post(() -> {
                loop.detach();
                thread.quitSafely();
            });
            super.onDestroy();
        }

        @Override public WallpaperColors onComputeColors() {
            return new WallpaperColors(Color.valueOf(0xff04100f),
                    Color.valueOf(0xff24af71), Color.valueOf(0xffffcb69));
        }

        @Override public void onTouchEvent(MotionEvent event) {
            float x = event.getX(), y = event.getY();
            long now = event.getEventTime();
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    downX = lastX = x;
                    downY = y;
                    lastMove = now;
                    moving = false;
                }
                case MotionEvent.ACTION_MOVE -> {
                    if (!moving && Math.hypot(x - downX, y - downY) < slop) return;
                    moving = true;
                    float dx = x - lastX, seconds = (now - lastMove) * .001f;
                    worker.post(() -> loop.scene.drag(dx, seconds));
                    lastX = x;
                    lastMove = now;
                }
                case MotionEvent.ACTION_UP -> {
                    worker.post(() -> loop.scene.release());
                    if (!moving && Math.hypot(x - downX, y - downY) < slop) tap(x, y);
                }
                case MotionEvent.ACTION_CANCEL -> worker.post(() -> loop.scene.release());
            }
        }

        // Some launchers send a command, others relay MotionEvents, some do both.
        @Override public Bundle onCommand(String action, int x, int y, int z, Bundle extras, boolean result) {
            if (WallpaperManager.COMMAND_TAP.equals(action)) tap(x, y);
            return null;
        }

        private void tap(float x, float y) {
            long now = SystemClock.uptimeMillis();
            long elapsed = now - lastTap;
            if (elapsed < 85) return;
            boolean replay = elapsed <= ViewConfiguration.getDoubleTapTimeout()
                    && Math.hypot(x - tapX, y - tapY) <= doubleSlop;
            lastTap = now;
            tapX = x;
            tapY = y;
            worker.post(() -> loop.scene.tap(replay));
        }
    }

    /** All rendering, animation time and EGL calls are confined to this handler. */
    private static final class RenderLoop implements Runnable {
        private static final int FIRST_RETRY_MS = 125, MAX_RETRY_MS = 4000;
        final Scene scene = new Scene();
        private final Handler handler;
        private final PowerManager power;
        private final GlWindow window = new GlWindow();
        private Surface surface;
        private boolean visible;
        private long previous, nextPowerCheck, lastPresentNanos;
        private int interval = 33, retryMs = FIRST_RETRY_MS;

        RenderLoop(Handler handler, PowerManager power) {
            this.handler = handler;
            this.power = power;
        }

        void attach(Surface s, int w, int h) {
            detach();
            if (w <= 0 || h <= 0) return;
            surface = s;
            retryMs = FIRST_RETRY_MS;
            scene.resize(w, h);
            requestFrame();
        }

        void detach() {
            handler.removeCallbacks(this);
            window.close();
            surface = null;
            previous = 0;
            lastPresentNanos = 0;
            scene.release();
        }

        void setVisible(boolean value) {
            visible = value;
            previous = 0;
            nextPowerCheck = 0;
            if (visible) {
                retryMs = FIRST_RETRY_MS;
                requestFrame();
            } else {
                handler.removeCallbacks(this);
                scene.release();
            }
        }

        void requestFrame() {
            handler.removeCallbacks(this);
            if (surface != null) handler.post(this);
        }

        void redraw(long requestedNanos) {
            // An in-flight frame may already have satisfied this request.
            if (lastPresentNanos != 0 && lastPresentNanos >= requestedNanos) return;
            handler.removeCallbacks(this);
            run();
        }

        private void retrySurface() {
            window.close();
            previous = 0;
            // A surface can recover without another Android callback. Keep one
            // retry pending while visible. Hide and detach cancel it like a frame.
            if (visible && surface != null) {
                handler.postDelayed(this, retryMs);
                retryMs = Math.min(MAX_RETRY_MS, retryMs * 2);
            }
        }

        @Override public void run() {
            if (surface == null) return;
            if (!surface.isValid()) {
                retrySurface();
                return;
            }
            long start = SystemClock.uptimeMillis();
            try {
                if (!window.ready()) window.open(surface);
                long now = System.nanoTime();
                float dt = previous == 0 ? 0 : Math.min(.10f, (now - previous) * 1e-9f);
                previous = now;
                scene.draw(window.sprites, dt);
                window.present();
                lastPresentNanos = System.nanoTime();
                retryMs = FIRST_RETRY_MS;
            } catch (IllegalStateException | IllegalArgumentException e) {
                // Fold and launcher transitions can invalidate an in-flight swap.
                if (retryMs == FIRST_RETRY_MS) Log.w(TAG, "Recreating wallpaper surface", e);
                retrySurface();
                return;
            }
            if (visible) {
                if (start >= nextPowerCheck) {
                    interval = power.isPowerSaveMode() ? 67 : 33;
                    nextPowerCheck = start + 5000;
                }
                // Never put a late frame ahead of pending resize or detach callbacks.
                handler.postAtTime(this, Math.max(SystemClock.uptimeMillis(), start + interval));
            }
        }
    }
}
