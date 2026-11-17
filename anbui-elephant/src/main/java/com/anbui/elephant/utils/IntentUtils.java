package com.anbui.elephant.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

public class IntentUtils {
    public static boolean openUrl(Context context, String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        intent.setData(Uri.parse(url));

        PackageManager packagemanager = context.getPackageManager();
        if (intent.resolveActivity(packagemanager) != null) {
            try {
                context.startActivity(intent);
                return true;
            } catch (SecurityException e) {
                try {
                    Intent chooserIntent = Intent.createChooser(intent, null);
                    if (!(context instanceof Activity)) {
                        chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    }
                    context.startActivity(chooserIntent);
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    public static boolean launchApp(Context context, String packageName, boolean isOpenAsNewTask, boolean isOpenPlayStore) {
        PackageManager pm = context.getPackageManager();
        Intent intent = pm.getLaunchIntentForPackage(packageName);

        if (intent != null) {
            if (isOpenAsNewTask) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } else if (isOpenPlayStore) {
            return openUrl(context, "https://play.google.com/store/apps/details?id=" + packageName);
        } else {
            return false;
        }

        return true;
    }

    public static String getCallingPackageName(Activity activity) {
        return getCallingPackageName(activity, false);
    }

    // If the device is running a custom rom, it could be tampered with and rendered completely useless.
    public static String getCallingPackageName(Activity activity, boolean isTruthNeeded) {
        // Work with ActivityResultLauncher.
        if (activity.getCallingActivity() != null)
            return activity.getCallingActivity().getPackageName();

        if (isTruthNeeded) return null;

        // Unreliable and susceptible to forgery.
        Uri referrer = activity.getReferrer();
        if (referrer != null) {
            if ("android-app".equals(referrer.getScheme())) {
                return referrer.getAuthority();
            }

            return referrer.toString().replace("android-app://", "");
        }

        return null;
    }
}
