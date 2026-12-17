package io.freemytv;

import android.content.Context;
import android.graphics.ColorMatrixColorFilter;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** The page translates this view, the inner wrapper floats, and the PNG tilts about its own centre. */
final class EditorialPrism extends FrameLayout {
    private static final ColorMatrixColorFilter LUMINANCE_AS_ALPHA = new ColorMatrixColorFilter(new float[] {
            0, 0, 0, 0, 255,
            0, 0, 0, 0, 255,
            0, 0, 0, 0, 255,
            .213f, .715f, .072f, 0, 0
    });

    private final FrameLayout floating;
    private final ImageView artwork;
    private boolean composited;

    EditorialPrism(Context context) {
        super(context);
        setClipChildren(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        floating = new FrameLayout(context);
        floating.setClipChildren(false);
        artwork = new ImageView(context);
        artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artwork.setCameraDistance(3200f * getResources().getDisplayMetrics().density);
        floating.addView(artwork, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(floating, new LayoutParams(0, 0, Gravity.CENTER));
    }

    void setArtworkSize(int size) {
        // The stage spans the art panel. Only the inner image is limited to its original square.
        LayoutParams params = (LayoutParams) floating.getLayoutParams();
        params.width = params.height = size;
    }

    void prepare(boolean illuminated) {
        if (artwork.getDrawable() == null) artwork.setImageResource(R.drawable.editorial_prism);
        if (illuminated == composited) return;
        composited = illuminated;
        artwork.setColorFilter(illuminated ? LUMINANCE_AS_ALPHA : null);
    }

    void pose(double elapsed, float viewportScale, int quality) {
        double t = elapsed * AmbientMotion.prismAnimationSpeed;
        floating.setTranslationY(AmbientMotion.prismFloatAmplitude * viewportScale * AmbientMotion.wave(t, 13));
        artwork.setRotation(AmbientMotion.prismRotationAmplitude * AmbientMotion.wave(t, 19));
        artwork.setRotationX(quality == 0 ? 0 : 2.2f * AmbientMotion.wave(t, 17));
        artwork.setRotationY(quality == 0 ? 0 : 3.0f * AmbientMotion.wave(t, 23));
        float scale = 1 + 0.0175f * (1 - AmbientMotion.wave(t + 3, 22));
        artwork.setScaleX(scale);
        artwork.setScaleY(scale);
    }

    void rest() {
        floating.setTranslationY(0);
        artwork.setRotation(0);
        artwork.setRotationX(0);
        artwork.setRotationY(0);
        artwork.setScaleX(1);
        artwork.setScaleY(1);
    }
}
