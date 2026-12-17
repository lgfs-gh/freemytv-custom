package io.freemytv;

/** The editorial scene's motion parameters. Distances are relative to a 720p viewport. */
final class AmbientMotion {
    static final boolean ambientBackgroundEnabled = true;
    static final String ambientBackgroundType = "light-pillar";
    static final float ambientIntensity = 0.21f;
    static final float ambientSpeed = 1f;
    static final float ambientOpacity = 0.588f;
    static final boolean prismAnimationEnabled = true;
    static final float prismRotationAmplitude = 6f;
    static final float prismFloatAmplitude = 12f;
    static final float prismAnimationSpeed = 1f;
    static final int animationQuality = 1;

    static int targetFPS(int quality) {
        return quality == 0 ? 20 : quality == 1 ? 24 : 30;
    }

    static float wave(double seconds, double period) {
        return (float) Math.sin(seconds * (2 * Math.PI / period));
    }

    private AmbientMotion() {}
}
