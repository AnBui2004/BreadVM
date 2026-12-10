package com.anbui.elephant.dialog;

import android.app.Activity;
import android.content.Context;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

public class DialogUtils {
    public static boolean isSafeShow(Context context) {
        if (context instanceof Activity activity) {
            return !activity.isFinishing() && !activity.isDestroyed();
        }
        return false;
    }

    public static void safeDismiss(Activity activity, AlertDialog dialog) {
        if(isSafeDismiss(activity, dialog)) dialog.dismiss();
    }

    public static void safeDismiss(DialogFragment dialog) {
        if (!dialog.isAdded()) return;

        if (!dialog.isStateSaved()) {
            dialog.dismiss();
        } else {
            dialog.dismissAllowingStateLoss();
        }
    }

    public static boolean isSafeDismiss(Activity activity, AlertDialog dialog) {
        if (activity.isFinishing() || activity.isDestroyed()) return false;
        if (dialog == null || !dialog.isShowing() || dialog.getWindow() == null) return false;
        return dialog.getWindow().getDecorView().getWindowToken() != null;
    }
}
