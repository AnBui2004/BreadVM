package com.anbui.elephant.verify;

import android.app.Activity;

import com.anbui.elephant.app.AppChecker;
import com.anbui.elephant.utils.IntentUtils;

public class AnBuiVerifier {
    public static boolean verify(Activity activity) {
        String sourcePackageName = IntentUtils.getCallingPackageName(activity, true);
        return sourcePackageName != null && sourcePackageName.equals(AppChecker.AN_BUI_PACKAGE_NAME) && AppChecker.isAnBui(activity);
    }
}
