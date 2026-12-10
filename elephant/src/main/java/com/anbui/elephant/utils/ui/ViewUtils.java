package com.anbui.elephant.utils.ui;

import android.text.Layout;
import android.view.View;

import com.google.android.material.button.MaterialButton;

public class ViewUtils {
    public static boolean isTextClipped(MaterialButton materialButton) {
        if (materialButton.getVisibility() == View.GONE) return false;
        Layout layout = materialButton.getLayout();
        if (layout == null) return false;
        for (int i = 0; i < layout.getLineCount(); i++) {
            if (layout.getEllipsisCount(i) > 0) return true;
        }
        return false;
    }
}
