package io.freemytv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** A fixed backdrop. The display list draws one gradient or one softly sampled light field per frame. */
final class AmbientLight extends View {
    private final EditorialPrism prism;
    private final Paint light = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF fieldBounds = new RectF();
    private final Shader gradient = new LinearGradient(-1, 0, 1, 0,
            new int[] {0, 0x14FFFFFF, 0x95FFFFFF, 0xE8FFFFFF, 0x56FFFFFF, 0x10FFFFFF, 0},
            new float[] {0, .25f, .43f, .51f, .60f, .77f, 1}, Shader.TileMode.CLAMP);
    private Bitmap field;
    private int animationQuality = AmbientMotion.animationQuality;
    private boolean drawLight, animateLight, animatePrism, scheduled;
    private double lightTime, prismTime;
    private long lastFrame, pulseAt = -1;
    private float x, y, targetX, targetY;

    private final Runnable frame = new Runnable() {
        @Override public void run() {
            long now = SystemClock.uptimeMillis();
            double dt = Math.min(0.10, Math.max(0, now - lastFrame) / 1000.0);
            lastFrame = now;
            if (animateLight) {
                lightTime += dt * AmbientMotion.ambientSpeed;
                float follow = (float) (1 - Math.exp(-dt / 0.27));
                x += (targetX - x) * follow;
                y += (targetY - y) * follow;
                invalidate();
            }
            if (animatePrism) {
                prismTime += dt;
                prism.pose(prismTime, getHeight() / 720f, animationQuality);
            }
            int interval = Math.round(1000f / AmbientMotion.targetFPS(animationQuality));
            postDelayed(this, Math.max(1, interval - (SystemClock.uptimeMillis() - now)));
        }
    };

    AmbientLight(Context context, EditorialPrism prism) {
        super(context);
        this.prism = prism;
        setFocusable(false);
        setVisibility(INVISIBLE);
    }

    void configure(int quality, boolean backdrop, boolean moveLight, boolean movePrism) {
        animateLight = moveLight;
        animatePrism = movePrism;
        if (drawLight != backdrop || animationQuality != quality) {
            drawLight = backdrop;
            animationQuality = quality;
            field = null;
            setVisibility(backdrop ? VISIBLE : INVISIBLE);
            invalidate();
        }
        schedule();
    }

    void focus(float normalizedX, float normalizedY) {
        targetX = Ui.clamp(normalizedX) - 0.5f;
        targetY = Ui.clamp(normalizedY) - 0.5f;
    }

    void pulse() {
        if (!animateLight) return;
        pulseAt = SystemClock.uptimeMillis();
        invalidate();
    }

    private void schedule() {
        boolean wanted = (animateLight || animatePrism) && isAttachedToWindow() && getWindowVisibility() == VISIBLE;
        if (wanted == scheduled) return;
        scheduled = wanted;
        if (wanted) {
            lastFrame = SystemClock.uptimeMillis();
            post(frame);
        } else {
            removeCallbacks(frame);
            pulseAt = -1;
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        schedule();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        schedule();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(frame);
        scheduled = false;
        field = null;
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.drawColor(EditorialGrid.BLACK);
        if (!drawLight) return;
        float width = getWidth(), height = getHeight();
        float centerX = width * (.49f + .13f * AmbientMotion.wave(lightTime, 23) + x * .11f);
        float centerY = height * (.50f + .05f * AmbientMotion.wave(lightTime + 3, 17) + y * .08f);
        float secondsSincePulse = pulseAt < 0 ? 1 : (SystemClock.uptimeMillis() - pulseAt) / 460f;
        float pulse = 1 - Ui.clamp(secondsSincePulse);
        light.setAlpha(Math.round(255 * AmbientMotion.ambientOpacity *
                (AmbientMotion.ambientIntensity + .095f * pulse * pulse)));
        int save = canvas.save();
        canvas.translate(centerX, centerY);
        canvas.rotate(-24 + 8 * AmbientMotion.wave(lightTime, 19));
        if (animationQuality == 0) {
            canvas.scale(width * .47f, height);
            light.setShader(gradient);
            canvas.drawRect(-1, -1, 1, 1, light);
            light.setShader(null);
        } else {
            if (field == null) field = makeField(animationQuality == 2);
            fieldBounds.set(-width * .58f, -height, width * .58f, height);
            canvas.drawBitmap(field, null, fieldBounds, light);
        }
        canvas.restoreToCount(save);
    }

    /** Rasterize the warped light once per quality level. Per-frame work is a transform and an opacity change. */
    private static Bitmap makeField(boolean high) {
        int width = high ? 224 : 112, height = high ? 144 : 72;
        int[] pixels = new int[width * height];
        for (int row = 0; row < height; row++) {
            double v = row / (double) (height - 1);
            double fade = Math.min(1, Math.min(v, 1 - v) * 10);
            fade *= fade;
            double bend = .095 * Math.sin(v * 6.5 + .4) + .026 * Math.sin(v * 17);
            for (int column = 0; column < width; column++) {
                double d = column / (double) (width - 1) - .5 - bend;
                double beam = .50 * glow(d, .17) + .43 * glow(d + .02, .055);
                if (high) {
                    double filament = d - .10 - .045 * Math.cos(v * 19);
                    beam += .23 * glow(filament, .045) + .14 * glow(d + .06, .022);
                }
                int alpha = (int) Math.round(255 * Math.min(1, fade * beam));
                pixels[row * width + column] = alpha << 24 | 0x00FFFFFF;
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
    }

    private static double glow(double distance, double radius) {
        double normalized = distance / radius;
        return Math.exp(-normalized * normalized);
    }
}
