package com.anbui.elephant.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;

public class ClipboardUtils {
    public static boolean add(Context context, String text) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("From " + PackageUtils.appName(context), text);
        if (clipboard == null) return false;
        clipboard.setPrimaryClip(clip);
        return true;
    }
}
