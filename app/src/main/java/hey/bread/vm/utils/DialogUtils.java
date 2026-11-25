package hey.bread.vm.utils;

import android.app.Activity;
import androidx.appcompat.app.AlertDialog;
import android.content.Context;

import hey.bread.vm.R;

public class DialogUtils {
    public static void oopsDialog(Activity activity, String message, boolean isForceFinish) {
        if (isForceFinish) {
            com.anbui.elephant.dialog.AlertDialog dialog = new com.anbui.elephant.dialog.AlertDialog()
                    .setIcon(R.drawable.error_96px)
                    .setTitle(R.string.oops)
                    .setMessage(message)
                    .setOnPositiveButtonClicked(R.string.ok)
                    .setOnDismiss(activity::finish)
                    .setError(true);
            dialog.setCancelable(false);
            dialog.showDialog(activity);
        } else {
            oopsDialog(activity, message);
        }
    }

    public static void oopsDialog(Context context, String message) {
        new com.anbui.elephant.dialog.AlertDialog()
                .setIcon(R.drawable.error_96px)
                .setTitle(R.string.oops)
                .setMessage(message)
                .setOnPositiveButtonClicked(R.string.ok)
                .setError(true)
                .showDialog((Activity) context);
    }

    public static boolean isAllowShow(Context context) {
        if (context instanceof Activity activity) {
            return !activity.isFinishing() && !activity.isDestroyed();
        }
        return false;
    }

    public static void safeDismiss(Activity activity, AlertDialog dialog) {
        if(isSafeDismiss(activity, dialog)) dialog.dismiss();
    }

    public static boolean isSafeDismiss(Activity activity, AlertDialog dialog) {
        if (activity.isFinishing() || activity.isDestroyed()) return false;
        if (dialog == null || !dialog.isShowing() || dialog.getWindow() == null) return false;
        return dialog.getWindow().getDecorView().getWindowToken() != null;
    }

    public static void needInstallTermuxX11(Context _context) {
        new com.anbui.elephant.dialog.AlertDialog()
                .setIcon(R.drawable.warning_24px)
                .setTitle(R.string.action_needed)
                .setMessage(R.string.need_install_termux_x11_content)
                .setOnPositiveButtonClicked(R.string.install, () -> IntentUtils.openUrl(_context, "https://github.com/termux/termux-x11/releases", true))
                .setOnNegativeButtonClicked(R.string.cancel)
                .showDialog((Activity) _context);
    }

    public static void fileDeletionResult(Context _context, boolean isCompleted) {
        if (isCompleted) {
            new com.anbui.elephant.dialog.AlertDialog()
                    .setIcon(R.drawable.check_24px)
                    .setTitle(R.string.done)
                    .setMessage(R.string.file_deleted)
                    .setOnPositiveButtonClicked(R.string.ok)
                    .showDialog((Activity) _context);
        } else {
            DialogUtils.oopsDialog(_context, _context.getString(R.string.delete_file_failed_content));
        }
    }
}
