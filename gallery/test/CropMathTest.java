package com.omiros.gallery;

/** Run with java -ea (build.sh does it before building the APK). */
public class CropMathTest {
    private static void near(float[] want, float[] got) {
        for (int i = 0; i < 4; i++) {
            if (Math.abs(want[i] - got[i]) > 1e-4) {
                throw new AssertionError("expected " + java.util.Arrays.toString(want) + " got " + java.util.Arrays.toString(got));
            }
        }
    }

    public static void main(String[] args) {
        // the top-left quarter of the picture as shown after each rotation
        float[] quarter = {0, 0, 0.5f, 0.5f};
        near(quarter, CropMath.toSource(quarter, 0));
        near(new float[]{0, 0.5f, 0.5f, 1}, CropMath.toSource(quarter, 90));   // turned right: it was bottom-left
        near(new float[]{0.5f, 0.5f, 1, 1}, CropMath.toSource(quarter, 180));  // upside down: bottom-right
        near(new float[]{0.5f, 0, 1, 0.5f}, CropMath.toSource(quarter, 270));  // turned left: top-right
        near(quarter, CropMath.toSource(quarter, -360));

        // turning left four times comes back; one turn moves the top-left quarter to bottom-left
        float[] r = {0.1f, 0.2f, 0.6f, 0.9f};
        float[] t = r;
        for (int i = 0; i < 4; i++) t = CropMath.turnLeft(t);
        near(r, t);
        near(new float[]{0, 0.5f, 0.5f, 1}, CropMath.turnLeft(quarter));
        // the crop on a picture turned left once (270 clockwise) maps back to where it started
        near(r, CropMath.toSource(CropMath.turnLeft(r), 270));

        // 1:1 on a 4000x3000 landscape keeps the full height, centred
        near(new float[]{0.125f, 0, 0.875f, 1}, CropMath.fit(1, 4000, 3000));
        // 16:9 on the same picture keeps the full width
        float fh = 4000 / (16f / 9 * 3000);
        near(new float[]{0, (1 - fh) / 2, 1, (1 + fh) / 2}, CropMath.fit(16f / 9, 4000, 3000));
        near(new float[]{0, 0, 1, 1}, CropMath.fit(0, 4000, 3000));

        System.out.println("CropMathTest ok");
    }
}
