package hey.bread.vm.utils;

import android.app.Activity;
import android.content.Context;

import hey.bread.vm.R;

public class IntentUtils {
    public static boolean openUrl(Context context, String url, boolean isShowErrorDialog) {
        boolean result = com.anbui.elephant.utils.IntentUtils.openUrl(context, url);
        if (isShowErrorDialog && !result) {
            showErrorDialog(context);
        }
        return result;
    }

    public static void openApp(Context context, String packageName) {
        if (!com.anbui.elephant.utils.IntentUtils.launchApp(context, packageName, true, true)) {
            showErrorDialog(context);
        }
    }

    public static void showErrorDialog(Context context) {
        if (!DialogUtils.isAllowShow(context)) return;

        DialogUtils.oopsDialog(
                context,
                context.getString(R.string.there_is_no_app_to_perform_this_action)
        );
    }
}
