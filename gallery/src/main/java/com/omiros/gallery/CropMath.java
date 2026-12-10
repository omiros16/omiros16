package com.omiros.gallery;

/**
 * The editor's arithmetic, kept free of Android so it is tested on the JVM. Rectangles are
 * {left, top, right, bottom} as fractions of the image (0..1); rotations are clockwise degrees.
 */
final class CropMath {
    private CropMath() {
    }

    /** A crop drawn on the rotated picture, as the same region of the original (unrotated) picture. */
    static float[] toSource(float[] r, int rotation) {
        switch (((rotation % 360) + 360) % 360) {
            case 90:
                return new float[]{r[1], 1 - r[2], r[3], 1 - r[0]};
            case 180:
                return new float[]{1 - r[2], 1 - r[3], 1 - r[0], 1 - r[1]};
            case 270:
                return new float[]{1 - r[3], r[0], 1 - r[1], r[2]};
            default:
                return r.clone();
        }
    }

    /** The crop after the picture turns 90 degrees to the left, so it keeps covering the same part. */
    static float[] turnLeft(float[] r) {
        return new float[]{r[1], 1 - r[2], r[3], 1 - r[0]};
    }

    /** The largest centred crop with {@code ratio} = width / height in pixels, on a w x h picture. */
    static float[] fit(float ratio, int w, int h) {
        if (ratio <= 0 || w <= 0 || h <= 0) return new float[]{0, 0, 1, 1};
        if (w / (float) h > ratio) {
            float fw = ratio * h / w;
            return new float[]{(1 - fw) / 2, 0, (1 + fw) / 2, 1};
        }
        float fh = w / (ratio * h);
        return new float[]{0, (1 - fh) / 2, 1, (1 + fh) / 2};
    }
}
