package com.anbui.elephant.view;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.Arrays;

public class CheckboxView extends LinearLayout {
    MaterialCheckBox checkBox;

    public interface OnCheckedChangeListener {
        void onCheckedChanged(CheckboxView view, boolean isChecked);
    }

    private OnCheckedChangeListener listener;

    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        this.listener = listener;
    }

    public CheckboxView(Context context, AttributeSet attrs) {
        super(context, attrs);

        checkBox = new MaterialCheckBox(getContext());
        checkBox.setLayoutParams(new ViewGroup.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        ));
        checkBox.setLayoutDirection(LAYOUT_DIRECTION_RTL);
        checkBox.setClickable(false);

        addView(checkBox);

        if (attrs != null) {
            int[] systemAttrs = new int[]{
                    android.R.attr.checked,
                    android.R.attr.text
            };

            try (TypedArray typedArray = context.obtainStyledAttributes(attrs, systemAttrs)) {
                setChecked(typedArray.getBoolean(Arrays.binarySearch(systemAttrs, android.R.attr.checked), false));
                setText(typedArray.getString(Arrays.binarySearch(systemAttrs, android.R.attr.text)));
            }
        }

        checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) listener.onCheckedChanged(this, isChecked);
        });

        setOnClickListener(_v -> setChecked(!checkBox.isChecked()));
    }

    public void setChecked(boolean value) {
        checkBox.setChecked(value);
    }

    public boolean isChecked() {
        return checkBox.isChecked();
    }

    public void setText(String text) {
        checkBox.setText(text);
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (isEnabled() == enabled) return;
        super.setEnabled(enabled);
        setAlpha(enabled ? 1f : 0.5f);
        checkBox.setEnabled(enabled);
    }
}
