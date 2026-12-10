package com.omiros.gallery;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.widget.LinearLayout;

/**
 * A frosted-glass panel (Android 17 style): it shows a blurred, slightly more saturated copy of the
 * {@link #setSource source} view behind it, under a translucent tint. The copy references the source's
 * children by their live render nodes, so scrolling and loading thumbnails show through without extra work;
 * {@link #invalidate()} after the source adds or removes children (a scroll) re-records it.
 * Without hardware rendering or before Android 12 it falls back to a near-solid tint.
 */
final class Glass extends LinearLayout {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final int[] at = new int[2];
    private final int[] from = new int[2];
    private final float blur;
    private float radius;
    private int tint;
    private int solid;
    private int backdrop = Theme.BG;
    private View source;
    private Object node; // RenderNode on Android 12+
    private static boolean broken; // a device whose renderer refused the blur once: solid from then on

    Glass(Context c, float radius) {
        super(c);
        this.radius = radius;
        blur = Theme.dp(c, 28);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Math.max(1, Theme.dp(c, 1) * 0.75f));
        setWillNotDraw(false);
        setColors(Theme.alpha(Theme.BG, 0.72f), Theme.alpha(Theme.SURFACE, 0.97f), Theme.alpha(Theme.dark ? 0xFFFFFFFF : 0xFF000000, 0.08f));
    }

    /** {@code tint} over the blur, {@code solid} when there is no blur, {@code edge} for the hairline (0 for none). */
    void setColors(int tint, int solid, int edge) {
        this.tint = tint;
        this.solid = solid;
        line.setColor(edge);
        invalidate();
    }

    /** {@code backdrop} fills the gaps between the source's children, so nothing sharp shows through the blur. */
    void setSource(View v, int backdrop) {
        source = v;
        this.backdrop = backdrop;
        invalidate();
    }

    void setRadius(float r) {
        radius = r;
        outline();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        outline();
    }

    private void outline() {
        shape.reset();
        float r = Math.min(radius, getHeight() / 2f);
        float inset = line.getStrokeWidth() / 2;
        shape.addRoundRect(inset, inset, getWidth() - inset, getHeight() - inset, r, r, Path.Direction.CW);
    }

    /** True when the blur can be drawn here; tests and Android 11 get the solid tint. */
    private boolean canBlur(Canvas c) {
        return !broken && Build.VERSION.SDK_INT >= 31 && c.isHardwareAccelerated() && source != null
                && source.getVisibility() == VISIBLE && source.isAttachedToWindow() && getWidth() > 0 && getHeight() > 0;
    }

    @Override
    protected void onDraw(Canvas c) {
        boolean blurred = canBlur(c);
        if (blurred) {
            try {
                drawBlur(c);
            } catch (RuntimeException e) {
                broken = true; // never crash over a visual effect
                blurred = false;
            }
        }
        fill.setColor(blurred ? tint : solid);
        c.drawPath(shape, fill);
        if (line.getColor() != 0) c.drawPath(shape, line);
    }

    private void drawBlur(Canvas c) {
        RenderNode n = (RenderNode) node;
        if (n == null) {
            n = new RenderNode("glass");
            ColorMatrix saturate = new ColorMatrix();
            saturate.setSaturation(1.35f);
            n.setRenderEffect(RenderEffect.createChainEffect(
                    RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP),
                    RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(saturate))));
            node = n;
        }
        int w = getWidth();
        int h = getHeight();
        source.getLocationInWindow(from);
        getLocationInWindow(at);
        n.setPosition(0, 0, w, h);
        RecordingCanvas rc = n.beginRecording(w, h);
        try {
            rc.drawColor(backdrop);
            rc.translate(from[0] - at[0], from[1] - at[1]);
            source.draw(rc);
        } finally {
            n.endRecording();
        }
        int saved = c.save();
        c.clipPath(shape);
        c.drawRenderNode(n);
        c.restoreToCount(saved);
    }
}
