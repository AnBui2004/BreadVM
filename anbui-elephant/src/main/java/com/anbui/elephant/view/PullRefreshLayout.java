package com.anbui.elephant.view;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

public class PullRefreshLayout extends SwipeRefreshLayout {
    public PullRefreshLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        if (getChildCount() > 0) {
            circle = getChildAt(0);
            circle.setAlpha(0f);
        }
    }

    public interface OnPullListener {
        void onPull(float fraction);
    }

    private OnPullListener pullListener;
    private View circle;
    private float lastFraction = -1f;

    public void setOnPullListener(OnPullListener l) { pullListener = l; }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        super.dispatchDraw(canvas);
        if (pullListener == null || circle == null) return;

        int start = getProgressViewStartOffset();
        int end = getProgressViewEndOffset();
        float fraction = (circle.getTop() - start) / (float) Math.max(1, end - start);
        fraction = Math.max(0f, fraction);

        if (fraction != lastFraction) {
            lastFraction = fraction;
            pullListener.onPull(fraction);
        }
    }
}
