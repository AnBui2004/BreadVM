package hey.bread.vm.utils;

import android.app.Activity;

import androidx.appcompat.app.AppCompatDelegate;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Point;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import com.anbui.elephant.utils.ui.ThemeUtils;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.R;

public class UIUtils {
    public static boolean onKeyboard(Activity activity, boolean toggle, View view) {
        InputMethodManager inputMgr = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);

        //XXX: we need to get the focused view to make this always work
        //inputMgr.toggleSoftInput(0, 0);


//        View view = activity.getCurrentFocus();
        if (toggle || !Config.enableToggleKeyboard) {
            if (view != null) {
                view.requestFocus();
                inputMgr.showSoftInput(view, InputMethodManager.SHOW_FORCED);
            }
        } else {
            if (view != null) {
                inputMgr.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }

        return !toggle;
    }

    public static void toast(final Context context, final String errStr, final int gravity, final int length) {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (context instanceof Activity && ((Activity) context).isFinishing()) {
                return;
            }
            Toast toast = Toast.makeText(context, errStr, length);
            toast.setGravity(gravity, 0, 0);
            toast.show();

        });

    }

    public static void toastShort(final Context context, final String errStr) {
        toast(context, errStr, Gravity.CENTER, Toast.LENGTH_SHORT);

    }

    public static void setOrientation(Activity activity) {
        int orientation = MainSettingsManager.getOrientationSetting(activity);
        switch (orientation) {
            case 0:
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                break;
            case 1:
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                break;
            case 2:
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE);
                break;
            case 3:
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                break;
            case 4:
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT);
                break;
        }
    }

    public static boolean isLandscapeOrientation(Activity activity) {
        Display display = activity.getWindowManager().getDefaultDisplay();
        Point screenSize = new Point();
        display.getSize(screenSize);
        if (screenSize.x < screenSize.y)
            return false;
        return true;
    }

    public static void setDarkOrLight(int mode) {
        if (mode == MainSettingsManager.THEME_LIGHT) {
            ThemeUtils.setNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (mode == MainSettingsManager.THEME_DARK) {
            ThemeUtils.setNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            ThemeUtils.setNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public static void setBackgroundItemInList(View view, int position, int listsize, boolean isBrighter) {
        if (listsize == 1) {
            view.setBackgroundResource(isBrighter ? R.drawable.object_shape_single_high : R.drawable.object_shape_single);
        } else if (position == 0) {
            view.setBackgroundResource(isBrighter ? R.drawable.object_shape_top_high : R.drawable.object_shape_top);
        } else if (position == listsize - 1) {
            view.setBackgroundResource(isBrighter ? R.drawable.object_shape_bottom_high : R.drawable.object_shape_bottom);
        } else {
            view.setBackgroundResource(isBrighter ? R.drawable.object_shape_middle_high : R.drawable.object_shape_middle);
        }
    }

    public static int getDefaultThumbnail(String name) {
        if (name == null) return R.drawable.default_vm_thumbnail;
        String itemName = name.toLowerCase();
        if (itemName.contains("linux") || itemName.contains("ubuntu") || itemName.contains("debian") || itemName.contains("arch") || itemName.contains("kali")) {
            return R.drawable.thumbnail_linux;
        } else if (itemName.contains("windows")) {
            return R.drawable.thumbnail_windows;
        } else if (itemName.contains("macos") || itemName.contains("mac os")) {
            return R.drawable.thumbnail_macos;
        } else if (itemName.contains("android")) {
            return R.drawable.thumbnail_android;
        } else {
            return R.drawable.default_vm_thumbnail;
        }
    }
}
