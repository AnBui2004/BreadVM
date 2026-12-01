package com.anbui.elephant.view;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.anbui.elephant.utils.ui.WindowUtils;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.Arrays;

public class SwitchView extends LinearLayout {
    TextView title;
    TextView hint;
    MaterialSwitch materialSwitch;

    public interface OnCheckedChangeListener {
        void onCheckedChanged(SwitchView view, boolean isChecked);
    }

    private OnCheckedChangeListener listener;

    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        this.listener = listener;
    }

    public SwitchView(Context context, AttributeSet attrs) {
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

        hint = new TextView(getContext());
        hint.setLayoutParams(new ViewGroup.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        ));
        hint.setAlpha(0.98f);
        hint.setTextSize(14);

        LinearLayout linearLayout = new LinearLayout(getContext());
        LayoutParams layoutParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        layoutParams.rightMargin = WindowUtils.dpToPx(this, 8);
        linearLayout.setLayoutParams(layoutParams);
        linearLayout.setOrientation(VERTICAL);

        linearLayout.addView(title);
        linearLayout.addView(hint);

        materialSwitch = new MaterialSwitch(getContext());
        materialSwitch.setLayoutParams(new ViewGroup.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT
        ));
        materialSwitch.setClickable(false);

        addView(linearLayout);
        addView(materialSwitch);

        if (attrs != null) {
            int[] systemAttrs = new int[]{
                    android.R.attr.checked,
                    android.R.attr.text,
                    android.R.attr.hint
            };

            try (TypedArray typedArray = context.obtainStyledAttributes(attrs, systemAttrs)) {
                setChecked(typedArray.getBoolean(Arrays.binarySearch(systemAttrs, android.R.attr.checked), false));
                setText(typedArray.getString(Arrays.binarySearch(systemAttrs, android.R.attr.text)));
                setHint(typedArray.getString(Arrays.binarySearch(systemAttrs, android.R.attr.hint)));
            }
        }

        materialSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) listener.onCheckedChanged(this, isChecked);
        });

        setOnClickListener(_v -> setChecked(!materialSwitch.isChecked()));
    }

    public void setText(String text) {
        title.setText(text == null ? "" : text);
    }

    public void setHint(String text) {
        hint.setText(text == null ? "" : text);
    }

    public void setChecked(boolean value) {
        materialSwitch.setChecked(value);
    }

    public boolean isChecked() {
        return materialSwitch.isChecked();
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (isEnabled() == enabled) return;
        super.setEnabled(enabled);
        setAlpha(enabled ? 1f : 0.5f);
        materialSwitch.setEnabled(enabled);
    }
}
