package com.anbui.elephant.app;

import android.content.Context;
import android.content.pm.Signature;

import com.anbui.elephant.utils.PackageUtils;
import com.anbui.elephant.utils.SignatureUtil;

public class AppChecker {
    public static final String PARAM_NOTEBOOK_PACKAGE_NAME = "com.anbui.cqcm.app";
    public static final String PARAM_NOTEBOOK_SIGNATURE = "54C8AFF047890C8C7A9570BAACA2A36DA1357581BEB9886FFD001A7A8C21F4C4";
    public static final String PARAM_NOTEBOOK_SIGNATURE_PLAY_STORE = "803101169A3BA7C0488F654BFFD008B83A45DF270E7CB06E590F985A40E446F4";

    public static boolean isParamNoteBook(Context context) {
        Signature[] signatures = PackageUtils.getSignatures(context, PARAM_NOTEBOOK_PACKAGE_NAME);

        if (signatures == null) return false;

        String sha256 = new SignatureUtil().getSha256(signatures[0].toByteArray());
        return sha256.equals(PARAM_NOTEBOOK_SIGNATURE) || sha256.equals(PARAM_NOTEBOOK_SIGNATURE_PLAY_STORE);
    }

    public static final String AN_BUI_PACKAGE_NAME = "com.anbui.app";
    public static final String AN_BUI_SIGNATURE = "27861DA8B0A7A69A57FBF071343B69A724DAEEA18D7184A9264685E0177EC0A9";
    public static final String AN_BUI_SIGNATURE_PLAY_STORE = "00BCA6C21CBCDC3F02E93ABC71E9ED67BD57518262FCC184EB5834F83742F8C3";

    public static boolean isAnBui(Context context) {
        Signature[] signatures = PackageUtils.getSignatures(context, AN_BUI_PACKAGE_NAME);

        if (signatures == null) return false;

        String sha256 = new SignatureUtil().getSha256(signatures[0].toByteArray());
        return sha256.equals(AN_BUI_SIGNATURE) || sha256.equals(AN_BUI_SIGNATURE_PLAY_STORE);
    }
}
