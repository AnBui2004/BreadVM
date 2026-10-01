package hey.bread.vm.utils;

import android.app.Activity;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Point;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.InputType;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.PointerIcon;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.R;
import hey.bread.vm.logger.BreadStatus;

import java.util.Scanner;

public class UIUtils {

    private static final String TAG = "UIUtils";

    public static Spannable formatAndroidLog(String contents) {

        Scanner scanner = null;
        Spannable formattedString = new SpannableString(contents);
        if (contents.isEmpty())
            return formattedString;

        try {
            scanner = new Scanner(contents);
            int counter = 0;
            ForegroundColorSpan colorSpan = null;
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                //FIXME: some devices don't have standard format for the log
                if (line.startsWith("E/") || line.contains(" E ")) {
                    colorSpan = new ForegroundColorSpan(Color.rgb(255, 22, 22));
                } else if (line.startsWith("W/") || line.contains(" W ")) {
                    colorSpan = new ForegroundColorSpan(Color.rgb(22, 44, 255));
                } else {
                    colorSpan = null;
                }
                if (colorSpan != null) {
                    formattedString.setSpan(colorSpan, counter, counter + line.length(),
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                counter += line.length() + 1;
            }

        } catch (Exception ex) {
            Log.e(TAG, "Could not format bread log: " + ex.getMessage());
        } finally {
            if (scanner != null) {
                try {
                    scanner.close();
                } catch (Exception ex) {
                    if (Config.debug)
                        Log.e(TAG, "formatAndroidLog: ", ex);
                }
            }

        }
        return formattedString;
    }

    public static void toastLong(final Context activity, final String errStr) {
        new Handler(Looper.getMainLooper()).post(() -> {

            Toast toast = Toast.makeText(activity, errStr, Toast.LENGTH_LONG);
            toast.show();
            BreadStatus.logInfo("<font color='#009688'>[I] " + errStr + "</font>");

        });

    }

    public static void showFileNotSupported(Activity context) {
        UIAlert(context, "Error", "File path is not supported. Make sure you choose a file/directory from your internal storage or external sd card. Root and Download Directories are not supported.");
    }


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

    public static void hideKeyboard(Activity activity, View view) {
        InputMethodManager inputMgr = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (view != null) {
            inputMgr.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    public static void toastShortTop(final Activity activity, final String errStr) {
        if (!activity.isFinishing() && !activity.isDestroyed())
            UIUtils.toast(activity, errStr, Gravity.TOP | Gravity.CENTER, Toast.LENGTH_SHORT);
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

    public static void UIAlert(Activity activity, String title, String body) {

        AlertDialog alertDialog;
        alertDialog = new AlertDialog.Builder(activity, R.style.MainDialogTheme).create();
        alertDialog.setTitle(title);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            alertDialog.setMessage(Html.fromHtml(body, Html.FROM_HTML_MODE_LEGACY));
        } else {
            alertDialog.setMessage(body);
        }
        alertDialog.setButton(DialogInterface.BUTTON_POSITIVE, "OK", (dialog, which) -> {
            return;
        });
        alertDialog.show();
    }

    public static void UIAlertLog(final Activity activity, String title, Spannable body) {

        AlertDialog alertDialog;
        alertDialog = new AlertDialog.Builder(activity, R.style.MainDialogTheme).create();
        alertDialog.setTitle(title);
        TextView textView = new TextView(activity);
        textView.setPadding(20, 20, 20, 20);
        textView.setText(body);
        textView.setBackgroundColor(Color.BLACK);
        textView.setTextSize(12);
        textView.setInputType(InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        textView.setSingleLine(false);
        ScrollView view = new ScrollView(activity);
        view.addView(textView);
        alertDialog.setView(view);
        alertDialog.setCanceledOnTouchOutside(false);
        alertDialog.setButton(DialogInterface.BUTTON_POSITIVE, "OK", (dialog, which) -> {
            return;
        });
        alertDialog.setButton(DialogInterface.BUTTON_NEUTRAL, "Copy To", (dialog, which) -> {
            ClipboardManager clipboardManager = (ClipboardManager)
                    activity.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clipData = ClipData.newPlainText("nonsense_data",
                    body);
            clipboardManager.setPrimaryClip(clipData);
            UIUtils.toastShort(activity, "Copied to clipboard successfully!");
            return;
        });
        alertDialog.show();
    }

    public static void oneDialog(String _title, String _message, boolean _cancel, boolean _finish, Activity _activity) {
        AlertDialog alertDialog = new AlertDialog.Builder(_activity, R.style.MainDialogTheme).create();
        alertDialog.setTitle(_title);
        alertDialog.setMessage(_message);
        if (!_cancel) {
            alertDialog.setCancelable(false);
        }
        alertDialog.setButton(DialogInterface.BUTTON_POSITIVE, "OK", (dialog, which) -> {
            if (_finish) {
                _activity.finish();
            }
        });
        alertDialog.show();
    }

    public static void edgeToEdge(ComponentActivity _activity) {
        EdgeToEdge.enable(_activity);
    }

    public static void setOnApplyWindowInsetsListener(View _view) {
        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    public static void setOnApplyWindowInsetsListenerNoIme(View _view) {
        ViewCompat.setOnApplyWindowInsetsListener(_view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    public static void setOnApplyWindowInsetsListenerTop(View _view) {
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

    public static void setOnApplyWindowInsetsListenerBottom(View _view) {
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

    public static void setOnApplyWindowInsetsListenerBottomOnly(View _view) {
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


    public static void setOnApplyWindowInsetsListenerLeftOnly(View _view) {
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

    public static void setOnApplyWindowInsetsListenerHorizontal(View _view) {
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

    public static void setOnApplyWindowInsetsListenerNavigationView(View _view) {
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

    public static boolean isUsingThemeNightMode() {
        int nightMode = AppCompatDelegate.getDefaultNightMode();
        return nightMode == AppCompatDelegate.MODE_NIGHT_YES;
    }

    public static boolean isColorLight(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        double luminance = 0.299 * r + 0.587 * g + 0.114 * b;
        return luminance > 186;
    }

    public static void setDarkOrLight(int mode) {
        if (mode == MainSettingsManager.THEME_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (mode == MainSettingsManager.THEME_DARK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public static void setLightStatusBar(boolean isEnable, Activity _activity) {
        Window window = _activity.getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);

        WindowCompat.getInsetsController(window, window.getDecorView())
                .setAppearanceLightStatusBars(isEnable);
    }

    public static void fullScreen(Activity activity) {
        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());

        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars());
        windowInsetsController.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );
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

    public static void setMouseVisible(View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return;

        view.setPointerIcon(PointerIcon.getSystemIcon(view.getContext(), PointerIcon.TYPE_ARROW));
    }

    public static void setMouseInvisible(View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return;

        Bitmap bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
        PointerIcon invisiblePointerIcon = PointerIcon.create(bitmap, 0, 0);
        view.setPointerIcon(invisiblePointerIcon);
    }
}
