package com.anbui.elephant.picker;

import android.app.Activity;
import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.anbui.elephant.ElephantConfigs;
import com.anbui.elephant.R;
import com.anbui.elephant.utils.ui.WindowUtils;

import java.util.Arrays;

public class PickerView extends LinearLayout {
    TextView title;
    TextView itemName;

    public PickerView(Context context, AttributeSet attrs) {
        super(context, attrs);

        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);

        title = new TextView(getContext());
        title.setLayoutParams(new ViewGroup.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        ));
        title.setPadding(0, 0, 0, WindowUtils.dpToPx(this, 4));
        title.setTextSize(18);

        itemName = new TextView(getContext());
        itemName.setLayoutParams(new ViewGroup.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        ));
        itemName.setAlpha(0.98f);
        itemName.setText(R.string.defaulttext);
        itemName.setTextSize(14);

        LinearLayout linearLayout = new LinearLayout(getContext());
        LayoutParams layoutParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        layoutParams.rightMargin = WindowUtils.dpToPx(this, 8);
        linearLayout.setLayoutParams(layoutParams);
        linearLayout.setOrientation(VERTICAL);

        linearLayout.addView(title);
        linearLayout.addView(itemName);

        ImageView imageView = new ImageView(getContext());
        imageView.setLayoutParams(new ViewGroup.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT
        ));
        imageView.setImageResource(R.drawable.elephant_keyboard_arrow_right_24px);

        addView(linearLayout);
        addView(imageView);

        if (attrs != null) {
            int[] systemAttrs = new int[]{
                    android.R.attr.text
            };

            try (TypedArray typedArray = context.obtainStyledAttributes(attrs, systemAttrs)) {
                setText(typedArray.getString(Arrays.binarySearch(systemAttrs, android.R.attr.text)));
            }
        }
    }

    public void setText(String text) {
        title.setText(text == null ? "" : text);
    }

    public void setItemName(String text) {
        if (getContext() instanceof Activity activity) {
            if (activity.isFinishing() || activity.isDestroyed())
                return;
        }

        if (!isAttachedToWindow()) {
            itemName.setText(text == null ? "" : text);
            return;
        }

        itemName.animate().alpha(0f).setDuration(ElephantConfigs.ANIMATION_DURATION).withEndAction(() -> {
            if (!isAttachedToWindow()) return;
            itemName.setText(text == null ? "" : text);
            itemName.animate().alpha(1f).setDuration(ElephantConfigs.ANIMATION_DURATION);
        });
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (isEnabled() == enabled) return;
        super.setEnabled(enabled);
        setAlpha(enabled ? 1f : 0.5f);
    }
}
