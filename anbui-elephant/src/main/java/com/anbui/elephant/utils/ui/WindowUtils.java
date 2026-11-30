package com.anbui.elephant.utils.ui;

import android.app.Activity;
import android.content.Context;
import android.view.View;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.window.layout.WindowMetricsCalculator;

public class WindowUtils {
    public static void edgeToEdge(ComponentActivity _activity) {
        EdgeToEdge.enable(_activity);
    }

    public static void fullScreen(Activity activity) {
        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());

        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars());
        windowInsetsController.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );
    }

    public static boolean isLarge(Context context) {
        return WindowMetricsCalculator.getOrCreate()
                .computeCurrentWindowMetrics(context)
                .getBounds().width() / context.getResources().getDisplayMetrics().density >= 600;
    }

    public static float getHeight(Context context) {
        return WindowMetricsCalculator.getOrCreate()
                .computeCurrentWindowMetrics(context)
                .getBounds().height();
    }

    public static int dpToPx(View view, float dp) {
        float density = view.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
