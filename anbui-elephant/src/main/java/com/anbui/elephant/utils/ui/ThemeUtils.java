package com.anbui.elephant.utils.ui;

import android.app.Activity;
import android.view.Window;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.WindowCompat;

public class ThemeUtils {
    public static boolean isNightTheme() {
        int nightMode = AppCompatDelegate.getDefaultNightMode();
        return nightMode == AppCompatDelegate.MODE_NIGHT_YES;
    }

    public static void setNightMode(int mode) {
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static void setLightStatusBar(Activity activity, boolean isEnable) {
        Window window = activity.getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);

        WindowCompat.getInsetsController(window, window.getDecorView())
                .setAppearanceLightStatusBars(isEnable);
    }
}
