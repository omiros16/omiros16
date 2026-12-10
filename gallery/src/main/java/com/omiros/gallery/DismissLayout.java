package com.omiros.gallery;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Swipe down to close: the photo or video follows the finger, shrinks a little and lets the screen
 * underneath (the grid, or the camera) show through; let go far or fast enough and the viewer closes,
 * otherwise it springs back. Only a clear downward slide counts, so taps, sideways swipes, zoom and
 * video seeking are left alone.
 */
final class DismissLayout extends FrameLayout {
    interface Host {
        /** False while zoomed in, or when there is nothing to close. */
        boolean canDismiss();

        /** The views that move with the finger. */
        View[] moving();

        void onDismissDrag(boolean started);

        void dismiss();
    }

    private final Host host;
    private final int slop;
    private final float flingVelocity;
    private VelocityTracker velocity;
    private float downX;
    private float downY;
    private boolean dragging;
    private float offset;
    private ValueAnimator back;

    DismissLayout(Context c, Host host) {
        super(c);
        this.host = host;
        slop = Theme.dp(c, 20);
        flingVelocity = Theme.dp(c, 900);
        setBackgroundColor(0xFF000000);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX();
                downY = ev.getY();
                dragging = false;
                if (velocity != null) velocity.clear();
                track(ev);
                return false;
            case MotionEvent.ACTION_MOVE:
                track(ev);
                if (ev.getPointerCount() > 1) return false;
                float dx = ev.getX() - downX;
                float dy = ev.getY() - downY;
                if (dy > slop && dy > 2 * Math.abs(dx) && host.canDismiss()) {
                    dragging = true;
                    downY = ev.getY(); // start from here so nothing jumps
                    if (back != null) back.cancel();
                    host.onDismissDrag(true);
                    return true;
                }
                return false;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!dragging) return false;
        track(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                apply(Math.max(0, ev.getY() - downY));
                return true;
            case MotionEvent.ACTION_UP:
                velocity.computeCurrentVelocity(1000);
                float vy = velocity.getYVelocity();
                dragging = false;
                if (offset > getHeight() * 0.12f || (vy > flingVelocity && offset > slop / 2f)) host.dismiss();
                else settleBack();
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                settleBack();
                return true;
            default:
                return true;
        }
    }

    private void track(MotionEvent ev) {
        if (velocity == null) velocity = VelocityTracker.obtain();
        velocity.addMovement(ev);
    }

    /** Move the content down by {@code y} pixels, shrinking it and fading the black behind it. */
    void apply(float y) {
        offset = y;
        float f = getHeight() == 0 ? 0 : Math.min(1, y / (getHeight() * 0.5f));
        float scale = 1 - 0.25f * f;
        for (View v : host.moving()) {
            v.setTranslationY(y);
            v.setScaleX(scale);
            v.setScaleY(scale);
        }
        setBackgroundColor(Theme.alpha(0xFF000000, 1 - 0.85f * f));
    }

    float offset() {
        return offset;
    }

    private void settleBack() {
        back = ValueAnimator.ofFloat(offset, 0);
        back.setDuration(200);
        back.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                apply((Float) a.getAnimatedValue());
            }
        });
        back.start();
        host.onDismissDrag(false);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (velocity != null) {
            velocity.recycle();
            velocity = null;
        }
    }
}
