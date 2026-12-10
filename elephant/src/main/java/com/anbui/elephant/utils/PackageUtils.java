package com.anbui.elephant.utils;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;

public class PackageUtils {
    public static String appName(Context context) {
        return context.getApplicationInfo().loadLabel(context.getPackageManager()).toString();
    }

    public static boolean installed(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName,PackageManager.GET_ACTIVITIES);
            return true;
        } catch (NullPointerException | PackageManager.NameNotFoundException ignored) {
            return false;
        }
    }

    public static long versionCode(Context context) {
        return versionCode(context, context.getPackageName());
    }

    public static long versionCode(Context context, String packageName) {
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(packageName, 0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return packageInfo.getLongVersionCode();
            } else {
                return packageInfo.versionCode;
            }
        } catch (Exception ignored){
            return -1;
        }
    }

    public static String versionName(Context context) {
        return versionName(context, context.getPackageName());
    }

    public static String versionName(Context context, String packageName) {
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(packageName, 0);
            return packageInfo.versionName;
        } catch (Exception ignored){
            return null;
        }
    }

    public static Signature[] getSignatures(Context context, String packageName) {
        try {
            return getSignatures(context.getPackageManager().getPackageInfo(packageName, Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES));
        } catch (NullPointerException | PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    public static Signature[] getArchiveSignatures(Context context, String archivePath) {
        return getSignatures(context.getPackageManager().getPackageArchiveInfo(archivePath, Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES));
    }

    public static Signature[] getSignatures(PackageInfo packageInfo) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                if (packageInfo.signingInfo == null) return null;

                if (packageInfo.signingInfo.hasMultipleSigners()) {
                    return packageInfo.signingInfo.getApkContentsSigners();
                } else {
                    return packageInfo.signingInfo.getSigningCertificateHistory();
                }
            } else {
                return packageInfo.signatures;
            }
        } catch (Exception e) {
            return null;
        }
    }
}
