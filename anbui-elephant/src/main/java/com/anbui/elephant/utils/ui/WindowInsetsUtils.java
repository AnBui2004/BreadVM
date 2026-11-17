package com.anbui.elephant.utils.ui;

import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class WindowInsetsUtils {
    public static void setOnApplyListener(View _view) {
        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    public static void setOnApplyListenerNoIme(View _view) {
        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    public static void setOnApplyListenerTop(View _view) {
        int originalPaddingLeft = _view.getPaddingLeft();
        int originalPaddingTop = _view.getPaddingTop();
        int originalPaddingRight = _view.getPaddingRight();
        int originalPaddingBottom = _view.getPaddingBottom();


        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left + originalPaddingLeft, systemBars.top + originalPaddingTop, systemBars.right + originalPaddingRight, originalPaddingBottom);
            return insets;
        });
    }

    public static void setOnApplyListenerBottom(View _view) {
        int originalPaddingLeft = _view.getPaddingLeft();
        int originalPaddingTop = _view.getPaddingTop();
        int originalPaddingRight = _view.getPaddingRight();
        int originalPaddingBottom = _view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left + originalPaddingLeft, originalPaddingTop, systemBars.right + originalPaddingRight, systemBars.bottom + originalPaddingBottom);
            return insets;
        });
    }

    public static void setOnApplyListenerBottomOnly(View _view) {
        int originalPaddingLeft = _view.getPaddingLeft();
        int originalPaddingTop = _view.getPaddingTop();
        int originalPaddingRight = _view.getPaddingRight();
        int originalPaddingBottom = _view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(originalPaddingLeft, originalPaddingTop, originalPaddingRight, systemBars.bottom + originalPaddingBottom);
            return insets;
        });
    }


    public static void setOnApplyListenerLeftOnly(View _view) {
        int originalPaddingLeft = _view.getPaddingLeft();
        int originalPaddingTop = _view.getPaddingTop();
        int originalPaddingRight = _view.getPaddingRight();
        int originalPaddingBottom = _view.getPaddingBottom();


        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left + originalPaddingLeft, originalPaddingTop, originalPaddingRight, originalPaddingBottom);
            return insets;
        });
    }

    public static void setOnApplyListenerHorizontal(View _view) {
        int originalPaddingLeft = _view.getPaddingLeft();
        int originalPaddingTop = _view.getPaddingTop();
        int originalPaddingRight = _view.getPaddingRight();
        int originalPaddingBottom = _view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left + originalPaddingLeft, originalPaddingTop, systemBars.right + originalPaddingRight, originalPaddingBottom);
            return insets;
        });
    }

    public static void setOnApplyListenerNavigationView(View _view) {
        int originalPaddingLeft = _view.getPaddingLeft();
        int originalPaddingTop = _view.getPaddingTop();
        int originalPaddingRight = _view.getPaddingRight();
        int originalPaddingBottom = _view.getPaddingBottom();


        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left + originalPaddingLeft, originalPaddingTop, originalPaddingRight, originalPaddingBottom);

            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.bottomMargin = systemBars.bottom;
            v.setLayoutParams(lp);
            return insets;
        });
    }
}
