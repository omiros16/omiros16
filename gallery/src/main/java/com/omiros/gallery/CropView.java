package com.omiros.gallery;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/**
 * The picture being edited, fitted on screen and turned in 90-degree steps, under a crop frame
 * that is dragged by its corners, its edges or from inside.
 */
final class CropView extends View {
    interface Listener {
        void onCropChanged();
    }

    private static final int NONE = 0;
    private static final int MOVE = 1;
    private static final int LEFT = 2;
    private static final int TOP = 4;
    private static final int RIGHT = 8;
    private static final int BOTTOM = 16;

    private final Listener listener;
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint dim = new Paint();
    private final Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corner = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF img = new RectF();   // the turned picture on screen
    private final RectF box = new RectF();   // the crop on screen
    private final RectF draw = new RectF();
    private Bitmap bitmap;
    private int rotation;                    // clockwise degrees
    private float[] crop = {0, 0, 1, 1};     // fractions of the turned picture
    private float ratio;                     // width / height in pixels, 0 = free
    private int handle = NONE;
    private float lastX;
    private float lastY;

    CropView(Context c, Listener listener) {
        super(c);
        this.listener = listener;
        dim.setColor(0xB3000000);
        frame.setStyle(Paint.Style.STROKE);
        frame.setColor(0xFFFFFFFF);
        frame.setStrokeWidth(Theme.dp(c, 1.5f));
        corner.setStyle(Paint.Style.STROKE);
        corner.setColor(0xFFFFFFFF);
        corner.setStrokeWidth(Theme.dp(c, 4));
        corner.setStrokeCap(Paint.Cap.ROUND);
        grid.setColor(0x80FFFFFF);
        grid.setStrokeWidth(Theme.dp(c, 1));
        setContentDescription("Περιοχή περικοπής");
    }

    private float dp(float v) {
        return Theme.dp(getContext(), v);
    }

    void setBitmap(Bitmap b) {
        bitmap = b;
        place();
        invalidate();
    }

    int rotation() {
        return rotation;
    }

    float[] crop() {
        return crop.clone();
    }

    boolean isChanged() {
        return rotation != 0 || crop[0] > 0.001f || crop[1] > 0.001f || crop[2] < 0.999f || crop[3] < 0.999f;
    }

    private int turnedW() {
        return bitmap == null ? 1 : rotation % 180 == 0 ? bitmap.getWidth() : bitmap.getHeight();
    }

    private int turnedH() {
        return bitmap == null ? 1 : rotation % 180 == 0 ? bitmap.getHeight() : bitmap.getWidth();
    }

    void turnLeft() {
        rotation = (rotation + 270) % 360;
        crop = ratio > 0 ? CropMath.fit(ratio, turnedW(), turnedH()) : CropMath.turnLeft(crop);
        changed();
    }

    /** {@code r} = width / height, 0 for a free crop. */
    void setRatio(float r) {
        ratio = r;
        crop = CropMath.fit(r, turnedW(), turnedH());
        changed();
    }

    void reset() {
        rotation = 0;
        ratio = 0;
        crop = new float[]{0, 0, 1, 1};
        changed();
    }

    private void changed() {
        place();
        invalidate();
        listener.onCropChanged();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        place(); // also after the padding changes (insets)
    }

    /** Fit the turned picture inside the padding, leaving room for the corner handles. */
    private void place() {
        float l = getPaddingLeft() + dp(24);
        float t = getPaddingTop() + dp(24);
        float r = getWidth() - getPaddingRight() - dp(24);
        float b = getHeight() - getPaddingBottom() - dp(24);
        if (r <= l || b <= t || bitmap == null) {
            img.setEmpty();
            return;
        }
        float k = Math.min((r - l) / turnedW(), (b - t) / turnedH());
        float w = turnedW() * k;
        float h = turnedH() * k;
        img.set((l + r - w) / 2, (t + b - h) / 2, (l + r + w) / 2, (t + b + h) / 2);
    }

    private void updateBox() {
        box.set(img.left + crop[0] * img.width(), img.top + crop[1] * img.height(),
                img.left + crop[2] * img.width(), img.top + crop[3] * img.height());
    }

    @Override
    protected void onDraw(Canvas c) {
        if (bitmap == null || img.isEmpty()) return;
        // the bitmap, turned about the centre of its place on screen
        c.save();
        c.translate(img.centerX(), img.centerY());
        c.rotate(rotation);
        float bw = rotation % 180 == 0 ? img.width() : img.height();
        float bh = rotation % 180 == 0 ? img.height() : img.width();
        draw.set(-bw / 2, -bh / 2, bw / 2, bh / 2);
        c.drawBitmap(bitmap, null, draw, bitmapPaint);
        c.restore();

        updateBox();
        c.drawRect(img.left, img.top, img.right, box.top, dim);
        c.drawRect(img.left, box.bottom, img.right, img.bottom, dim);
        c.drawRect(img.left, box.top, box.left, box.bottom, dim);
        c.drawRect(box.right, box.top, img.right, box.bottom, dim);
        if (handle != NONE) { // rule of thirds while adjusting
            for (int i = 1; i < 3; i++) {
                float x = box.left + box.width() * i / 3;
                float y = box.top + box.height() * i / 3;
                c.drawLine(x, box.top, x, box.bottom, grid);
                c.drawLine(box.left, y, box.right, y, grid);
            }
        }
        c.drawRect(box, frame);
        float len = Math.min(dp(22), Math.min(box.width(), box.height()) / 3);
        float o = corner.getStrokeWidth() / 2;
        drawCorner(c, box.left - o, box.top - o, len, len);
        drawCorner(c, box.right + o, box.top - o, -len, len);
        drawCorner(c, box.left - o, box.bottom + o, len, -len);
        drawCorner(c, box.right + o, box.bottom + o, -len, -len);
    }

    private void drawCorner(Canvas c, float x, float y, float dx, float dy) {
        c.drawLine(x, y, x + dx, y, corner);
        c.drawLine(x, y, x, y + dy, corner);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (bitmap == null || img.isEmpty()) return false;
        float x = e.getX();
        float y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                updateBox();
                handle = handleAt(x, y);
                if (handle == NONE) return false;
                lastX = x;
                lastY = y;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (handle == NONE) return false;
                drag((x - lastX) / img.width(), (y - lastY) / img.height());
                lastX = x;
                lastY = y;
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (handle != NONE) {
                    handle = NONE;
                    invalidate();
                    listener.onCropChanged();
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                }
                return true;
            default:
                return handle != NONE;
        }
    }

    /** Corners and edges have a finger-sized grab area; a fixed ratio only resizes from the corners. */
    private int handleAt(float x, float y) {
        float near = dp(28);
        boolean l = Math.abs(x - box.left) < near;
        boolean r = Math.abs(x - box.right) < near && !l;
        boolean t = Math.abs(y - box.top) < near;
        boolean b = Math.abs(y - box.bottom) < near && !t;
        boolean inX = x > box.left - near && x < box.right + near;
        boolean inY = y > box.top - near && y < box.bottom + near;
        int h = NONE;
        if (inY && l) h |= LEFT;
        if (inY && r) h |= RIGHT;
        if (inX && t) h |= TOP;
        if (inX && b) h |= BOTTOM;
        boolean cornerHit = (h & (LEFT | RIGHT)) != 0 && (h & (TOP | BOTTOM)) != 0;
        if (h != NONE && (ratio == 0 || cornerHit)) return h;
        return box.contains(x, y) ? MOVE : NONE;
    }

    private void drag(float dx, float dy) {
        float minW = dp(64) / img.width();
        float minH = dp(64) / img.height();
        float[] c = crop;
        if (handle == MOVE) {
            dx = Math.max(-c[0], Math.min(1 - c[2], dx));
            dy = Math.max(-c[1], Math.min(1 - c[3], dy));
            crop = new float[]{c[0] + dx, c[1] + dy, c[2] + dx, c[3] + dy};
            return;
        }
        float l = c[0];
        float t = c[1];
        float r = c[2];
        float b = c[3];
        if ((handle & LEFT) != 0) l = Math.max(0, Math.min(r - minW, l + dx));
        if ((handle & RIGHT) != 0) r = Math.min(1, Math.max(l + minW, r + dx));
        if ((handle & TOP) != 0) t = Math.max(0, Math.min(b - minH, t + dy));
        if ((handle & BOTTOM) != 0) b = Math.min(1, Math.max(t + minH, b + dy));
        if (ratio > 0) {
            // keep the ratio: the width leads, the height follows from the fixed corner, and both shrink to fit
            float k = ratio * turnedH() / (float) turnedW(); // fraction-width per fraction-height
            float w = r - l;
            float h = w / k;
            boolean up = (handle & TOP) != 0;
            float room = up ? b : 1 - t;
            if (h > room) {
                h = room;
                w = h * k;
                if ((handle & LEFT) != 0) l = r - w;
                else r = l + w;
            }
            if (up) t = b - h;
            else b = t + h;
        }
        crop = new float[]{l, t, r, b};
    }
}
