package com.anbui.elephant.utils.ui;

import android.graphics.Bitmap;
import android.os.Build;
import android.view.PointerIcon;
import android.view.View;

public class PointerUtils {
    public static void visible(View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return;

        view.setPointerIcon(PointerIcon.getSystemIcon(view.getContext(), PointerIcon.TYPE_ARROW));
    }

    public static void invisible(View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return;

        Bitmap bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
        PointerIcon invisiblePointerIcon = PointerIcon.create(bitmap, 0, 0);
        view.setPointerIcon(invisiblePointerIcon);
    }
}
