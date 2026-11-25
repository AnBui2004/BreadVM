package hey.bread.vm.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.anbui.elephant.dialog.AlertDialog;

import hey.bread.vm.R;

public class PermissionUtils {
    public static int storageRequestsCount = 0;
    public static int notificationRequestsCount = 0;

    public static boolean storagepermission(Activity activity, boolean request) {
        boolean isAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? Environment.isExternalStorageManager() : ContextCompat.checkSelfPermission(activity, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;

        if (isAllowed) {
            return true;
        } else {
            if (request && !activity.isFinishing() && !activity.isDestroyed()) {
                new AlertDialog()
                        .setIcon(R.drawable.folder_24px)
                        .setTitle(R.string.allow_permissions)
                        .setMessage(R.string.you_need_to_grant_permission_to_access_the_storage_before_use)
                        .setOnPositiveButtonClicked(R.string.allow, () -> requestStoragePermission(activity))
                        .showDialog(activity);
            }
            return false;
        }
    }

    public static void requestStoragePermission(Activity activity) {
        storageRequestsCount++;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
            intent.setData(Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
        } else if (storageRequestsCount > 1 || activity.shouldShowRequestPermissionRationale(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
            Toast.makeText(activity, activity.getResources().getString(R.string.find_and_allow_access_to_storage_in_settings), Toast.LENGTH_LONG).show();
        } else {
            ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1000);
        }
    }

    public static boolean postNotificationPermission(Activity activity, boolean request) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;

        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            return true;
        } else {
            if (request && !activity.isFinishing() && !activity.isDestroyed()) {
                new AlertDialog()
                        .setIcon(R.drawable.notifications_24px)
                        .setTitle(R.string.allow_permissions)
                        .setMessage(R.string.you_need_to_grant_permission_to_post_notifications_before_continue)
                        .setOnPositiveButtonClicked(R.string.allow, () -> requestPostNotificationPermission(activity))
                        .showDialog(activity);
            }
            return false;
        }
    }

    public static void requestPostNotificationPermission(Activity activity) {
        notificationRequestsCount++;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (notificationRequestsCount > 1 || activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(intent);
                Toast.makeText(activity, activity.getResources().getString(R.string.find_and_grant_permission_to_post_notifications), Toast.LENGTH_LONG).show();
            } else {
                ActivityCompat.requestPermissions(activity, new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1000);
            }
        }
    }
}
