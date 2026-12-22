package hey.bread.vm.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

public class SettingsData {
    // System

    public static boolean alwaysShowLog(Context context) {
        return get(context, "alwaysShowLog");
    }

    public static void alwaysShowLog(Context context, boolean value) {
        set(context, "alwaysShowLog", value);
    }

    // X11

    public static boolean opengl(Context context) {
        return get(context, "opengl");
    }

    public static void opengl(Context context, boolean value) {
        set(context, "opengl", value);
    }

    public static void x11Bubble(Context context, boolean value) {
        set(context, "x11_bubble", value);
    }

    public static boolean x11Bubble(Context context) {
        return get(context, "x11_bubble");
    }

    // Hints

    public static boolean terminalWarning(Context context) {
        return get(context, "terminal_warning");
    }

    public static void terminalWarning(Context context, boolean value) {
        set(context, "terminal_warning", value);
    }

    // Diagnostics and feedback

    public static boolean sendDiagnosticData(Context context) {
        return get(context, "send_diagnostic_data", true);
    }

    public static void sendDiagnosticData(Context context, boolean value) {
        set(context, "send_diagnostic_data", value);
    }

    public static boolean sendActivityData(Context context) {
        return get(context, "send_activity_data", true);
    }

    public static void sendActivityData(Context context, boolean value) {
        set(context, "send_activity_data", value);
    }

    public static boolean requestedStoragePermission(Context context) {
        return get(context, "requested_storage_permission", false);
    }

    public static void requestedStoragePermission(Context context, boolean value) {
        set(context, "requested_storage_permission", value);
    }

    public static boolean requestedNotificationPermission(Context context) {
        return get(context, "requested_notification_permission", false);
    }

    public static void requestedNotificationPermission(Context context, boolean value) {
        set(context, "requested_notification_permission", value);
    }

    public static boolean requestedAccessLocalNetworkPermission(Context context) {
        return get(context, "requested_access_local_network_permission", false);
    }

    public static void requestedAccessLocalNetworkPermission(Context context, boolean value) {
        set(context, "requested_access_local_network_permission", value);
    }

    // Core

    public static boolean get(Context context, String key) {
        return get(context, key, false);
    }

    public static boolean get(Context context, String key, boolean defaultValue) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getBoolean(key, defaultValue);
    }

    public static void set(Context context, String key, boolean value) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor edit = prefs.edit();
        edit.putBoolean(key, value);
        edit.apply();
    }

    public static int getInt(Context context, String key) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getInt(key, 0);
    }

    public static void set(Context context, String key, int value) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor edit = prefs.edit();
        edit.putInt(key, value);
        edit.apply();
    }
}
