package io.freemytv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.animation.PathInterpolator;

/** Shared coordinates for the dark home screen, expressed as fractions of the safe TV viewport. */
final class EditorialGrid {
    static final float LEFT_RAIL = 0.073f;
    static final float ART_LEFT = 0.108f;
    static final float PANEL_LEFT = 0.442f;
    static final float PANEL_RIGHT = 0.923f;
    static final float APPS_TOP = 0.462f;
    static final float APP_CELLS_TOP = 0.561f;
    static final float INFO_TOP = 0.698f;
    static final float QUOTES_TOP = 0.851f;
    static final float SHORTCUTS_TOP = 0.279f;
    static final float RETRO_TOP = 0.429f;
    static final float SHORTCUT_HEIGHT = 0.115f;
    static final float CONTENT_LEFT = ART_LEFT;
    static final float CONTENT_RIGHT = PANEL_RIGHT;
    static final int BLACK = 0xFF000000;
    static final int SURFACE = 0xFF0A0A0A;
    static final int ELEVATED = 0xFF202020;
    static final int SELECTED = 0xFFF2F2F2;
    static final int RULE = 0xFF404040;
    static final int SUBRULE = 0xFF262626;
    static final int SECONDARY = 0xFFA0A0A0;
    static final int INACTIVE = 0xFF858585;
    static final float FOCUS_SECONDS = 0.10f;
    static final float GAME_SCROLL_SECONDS = 0.16f;
    static final long PAGE_TRANSITION_MS = 250;
    static final long INTRO_MS = 380;
    static final PathInterpolator PAGE_EASING = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
    private static final float[] RAILS = {LEFT_RAIL, ART_LEFT, PANEL_RIGHT};

    private final Paint line = new Paint();
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);

    static float space(float scale, int units) {
        return 8f * scale * units;
    }

    static int edge(float span, float fraction) {
        return Math.round(span * fraction);
    }

    static int column(float left, float right, int index, int count) {
        return Math.round(left + (right - left) * index / count);
    }

    void horizontal(Canvas c, float left, float right, float y, int color) {
        line.setColor(color);
        int pixel = Math.round(y);
        c.drawRect(Math.round(left), pixel, Math.round(right), pixel + 1, line);
    }

    void vertical(Canvas c, float x, float top, float bottom, int color) {
        line.setColor(color);
        int pixel = Math.round(x);
        c.drawRect(pixel, Math.round(top), pixel + 1, Math.round(bottom), line);
    }

    void focus(Canvas c, RectF bounds, float amount, float scale) {
        if (amount <= 0.001f) return;
        float half = Math.min(space(scale, 3), bounds.width() / 4);
        horizontal(c, bounds.centerX() - half, bounds.centerX() + half, bounds.bottom,
                Ui.alpha(SELECTED, amount));
    }

    void drawRails(Canvas canvas, float width, float height, String appName) {
        float scale = width / 1920f;
        for (float x : RAILS) vertical(canvas, x * width, 0, height, RULE);
        label.setTypeface(Ui.medium);
        label.setTextSize(20 * scale);
        label.setColor(0xBFFFFFFF);
        label.setTextAlign(Paint.Align.CENTER);
        float x = width * ((LEFT_RAIL + ART_LEFT) / 2);
        canvas.drawText("01", x, height * 0.082f, label);
        float y = height * 0.869f;
        int save = canvas.save();
        canvas.clipRect(width * LEFT_RAIL + space(scale, 1), height * 0.76f,
                width * ART_LEFT - space(scale, 1), height * 0.955f);
        canvas.rotate(-90, x, y);
        float labelWidth = height * 0.168f;
        label.setTextSize(label.getTextSize() * Math.min(1, labelWidth / label.measureText(appName)));
        canvas.drawText(appName, x, y - (label.ascent() + label.descent()) / 2, label);
        canvas.restoreToCount(save);
    }

    void draw(Canvas canvas, float width, float height) {
        float scale = width / 1920f;
        float left = edge(width, PANEL_LEFT), right = edge(width, PANEL_RIGHT);
        vertical(canvas, left, 0, height, RULE);
        horizontal(canvas, left + 1, right, APPS_TOP * height, RULE);
        horizontal(canvas, left + 1, right, INFO_TOP * height, RULE);
        horizontal(canvas, left + 1, right, APP_CELLS_TOP * height, SUBRULE);

        label.setTypeface(Ui.medium);
        label.setTextSize(20 * scale);
        label.setColor(0xBFFFFFFF);
        label.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("02", width * 0.131f, height * 0.082f, label);

        float crossX = width * 0.808f, crossY = height * 0.207f, arm = height * 0.039f;
        horizontal(canvas, crossX - arm, crossX + arm, crossY, RULE);
        vertical(canvas, crossX, crossY - arm, crossY + arm, RULE);
    }

    void drawDrawerRules(Canvas canvas, float width, float height, float bottomRule) {
        float left = edge(width, CONTENT_LEFT), right = edge(width, CONTENT_RIGHT);
        horizontal(canvas, left + 1, right, height * 0.185f, RULE);
        horizontal(canvas, left + 1, right, height * bottomRule, RULE);
        float x = right - width * 0.018f, y = height * 0.124f, arm = height * 0.022f;
        horizontal(canvas, x - arm, x + arm, y, RULE);
        vertical(canvas, x, y - arm, y + arm, RULE);
    }
}
