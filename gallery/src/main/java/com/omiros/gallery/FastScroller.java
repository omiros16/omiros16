package com.omiros.gallery;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/**
 * A thumb on the right edge of the timeline: it appears while the list scrolls, and dragging it jumps
 * through the years with the month shown beside the finger. Touches anywhere else fall through to the grid.
 */
final class FastScroller extends View {
    private final MediaGrid grid;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF thumb = new RectF();
    private final RectF bubble = new RectF();
    private final Runnable hide = new Runnable() {
        @Override
        public void run() {
            shown = false;
            animate().alpha(0).setDuration(250).start();
        }
    };
    private boolean shown;
    private boolean dragging;
    private float fraction;
    private float grab;
    private String month = "";

    FastScroller(Context c, MediaGrid grid) {
        super(c);
        this.grid = grid;
        text.setTextSize(Theme.dp(c, 15));
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        setAlpha(0);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); // TalkBack users scroll the list itself
    }

    private int dp(float v) {
        return Theme.dp(getContext(), v);
    }

    /** Called from the grid's scroll listener. */
    void onGridScrolled() {
        if (dragging) return;
        if (grid.getVisibility() != VISIBLE || !grid.isLong()) {
            removeCallbacks(hide);
            if (shown) hide.run();
            return;
        }
        fraction = grid.scrollFraction();
        if (!shown) {
            shown = true;
            animate().alpha(1).setDuration(150).start();
        }
        invalidate();
        removeCallbacks(hide);
        postDelayed(hide, 1500);
    }

    private float top() {
        return grid.getPaddingTop() + dp(8);
    }

    private float bottom() {
        return getHeight() - grid.getPaddingBottom() - dp(8);
    }

    private float thumbHeight() {
        return dragging ? dp(56) : dp(44);
    }

    private void layoutThumb() {
        float h = thumbHeight();
        float w = dragging ? dp(10) : dp(6);
        float right = getWidth() - grid.getPaddingRight() - dp(6);
        float y = top() + fraction * Math.max(0, bottom() - top() - h);
        thumb.set(right - w, y, right, y + h);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (getAlpha() == 0) return;
        layoutThumb();
        paint.setColor(dragging ? Theme.ACCENT : Theme.alpha(Theme.DIM, 0.7f));
        c.drawRoundRect(thumb, thumb.width() / 2, thumb.width() / 2, paint);
        if (!dragging || month.isEmpty()) return;
        float tw = text.measureText(month);
        float h = dp(44);
        float cy = Math.max(top() + h / 2, Math.min(bottom() - h / 2, thumb.centerY()));
        float right = thumb.left - dp(14);
        bubble.set(right - tw - dp(36), cy - h / 2, right, cy + h / 2);
        paint.setColor(Theme.ACCENT_BG);
        c.drawRoundRect(bubble, h / 2, h / 2, paint);
        text.setColor(Theme.ON_ACCENT_BG);
        Paint.FontMetrics fm = text.getFontMetrics();
        c.drawText(month, bubble.left + dp(18), cy - (fm.ascent + fm.descent) / 2, text);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!shown) return false;
                layoutThumb();
                // a generous target: the right edge, a little above and below the thumb
                boolean hit = e.getX() > getWidth() - grid.getPaddingRight() - dp(48)
                        && e.getY() > thumb.top - dp(24) && e.getY() < thumb.bottom + dp(24);
                if (!hit) return false;
                dragging = true;
                grab = Math.max(0, Math.min(thumbHeight(), e.getY() - thumb.top));
                removeCallbacks(hide);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                month = grid.monthAt(fraction);
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) return false;
                float track = Math.max(1, bottom() - top() - thumbHeight());
                fraction = Math.max(0, Math.min(1, (e.getY() - grab - top()) / track));
                grid.jumpTo(fraction);
                String m = grid.monthAt(fraction);
                if (!m.equals(month)) {
                    month = m;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!dragging) return false;
                dragging = false;
                invalidate();
                postDelayed(hide, 1500);
                return true;
            default:
                return dragging;
        }
    }

    boolean isDragging() {
        return dragging;
    }
}
