package com.omwaghmare.signlearn.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.FrameLayout;

/** FrameLayout whose height follows its width at a fixed ratio (16:9 by default) — the lesson "media stage". */
public class AspectRatioFrameLayout extends FrameLayout {
    private float ratio = 16f / 9f;

    public AspectRatioFrameLayout(Context context) { super(context); }
    public AspectRatioFrameLayout(Context context, AttributeSet attrs) { super(context, attrs); }

    public void setAspectRatio(float widthOverHeight) {
        if (widthOverHeight > 0 && widthOverHeight != ratio) { ratio = widthOverHeight; requestLayout(); }
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = Math.round(width / ratio);
        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }
}
