package hey.bread.vm.manager;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.anbui.elephant.retrofit2utils.Retrofit2Utils;
import com.anbui.elephant.utils.IOFileUtils;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.BreadVmApplication;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.setupwizard.SetupFeatureCore;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.NotificationUtils;

import java.io.File;

public class ToolsManager {
    public static void mount3dfxWrappers(Activity activity) {
        new Thread(() -> {
            if (!IOFileUtils.exists(AppConfig.basefiledir + "3dfx-wrappers-i686.iso"))
                SetupFeatureCore.copyAssetToFile(activity, "driver/3dfx-wrappers-i686.iso", AppConfig.basefiledir + "3dfx-wrappers-i686.iso");

            activity.runOnUiThread(() -> QmpSender.changeDynamicOpticalDisc(activity, AppConfig.basefiledir + "3dfx-wrappers-i686.iso", ""));
        }).start();
    }

    public static void mountVirtIOWin(Activity activity) {
        new Thread(() -> {
            if (!IOFileUtils.exists(AppConfig.basefiledir + "virtio-win.iso")) {
                IOFileUtils.delete(new File(AppConfig.basefiledir + "virtio-win.bin"));
                activity.runOnUiThread(() -> DialogUtils.twoDialog(
                        activity,
                        activity.getString(R.string.download_required),
                        activity.getString(R.string.this_tool_needs_to_be_downloaded_before_use),
                        activity.getString(R.string.ok),
                        activity.getString(R.string.cancel),
                        true,
                        R.drawable.arrow_downward_24px,
                        true,
                        () -> new Thread(() -> {

                            int notificationId = 30;

                            if (!NotificationUtils.isChannelExist(NotificationUtils.downloadChannelId, activity)) {
                                NotificationUtils.createChannel("Download", "View the file download process.",
                                        NotificationUtils.downloadChannelId, NotificationManager.IMPORTANCE_DEFAULT, activity);
                            }

                            NotificationManagerCompat manager = NotificationManagerCompat.from(BreadVmApplication.getContext());
                            NotificationCompat.Builder builder = new NotificationCompat.Builder(BreadVmApplication.getContext(), NotificationUtils.downloadChannelId)
                                    .setSmallIcon(R.drawable.arrow_cool_down_24px)
                                    .setContentTitle(activity.getString(R.string.virtio_tools_for_windows))
                                    .setContentText("0%")
                                    .setPriority(NotificationCompat.PRIORITY_LOW)
                                    .setOngoing(true)
                                    .setOnlyAlertOnce(true);

                            builder.setProgress(100, 0, false);
                            manager.notify(notificationId, builder.build());

                            Retrofit2Utils.download(AppConfig.virtIOWinUrl, AppConfig.basefiledir + "virtio-win.bin", new Retrofit2Utils.DownloadCallback() {
                                @Override
                                public void onProgress(int percent) {
                                    builder.setProgress(100, percent, false)
                                            .setContentText(percent + "%");
                                    manager.notify(notificationId, builder.build());
                                    Log.d("DL", percent + "%");
                                }

                                @Override
                                public void onResult(boolean success, String path, Throwable error) {
                                    if (success) {
                                        IOFileUtils.move(AppConfig.basefiledir + "virtio-win.bin", AppConfig.basefiledir + "virtio-win.iso");

                                        if (DialogUtils.isAllowShow(activity)) {
                                            NotificationUtils.recall(activity, notificationId);

                                            activity.runOnUiThread(() -> DialogUtils.twoDialog(
                                                    activity,
                                                    activity.getString(R.string.virtio_tools_for_windows_is_now_ready_to_use),
                                                    activity.getString(R.string.do_you_want_to_insert_it_into_the_optical_drive_right_now),
                                                    activity.getString(R.string.ok),
                                                    activity.getString(R.string.cancel),
                                                    true,
                                                    R.drawable.check_24px,
                                                    true,
                                                    () -> QmpSender.changeDynamicOpticalDisc(activity, AppConfig.basefiledir + "virtio-win.iso", ""),
                                                    null,
                                                    null)
                                            );
                                        } else {
                                            Context context = BreadVmApplication.getContext();

                                            builder.setProgress(0, 0, false)
                                                    .setSmallIcon(R.drawable.check_24px)
                                                    .setContentText(context.getString(R.string.virtio_tools_for_windows_is_now_ready_to_use))
                                                    .setOngoing(false);

                                            manager.notify(notificationId, builder.build());
                                        }
                                    } else {
                                        IOFileUtils.delete(new File(AppConfig.basefiledir + "virtio-win.bin"));

                                        if (DialogUtils.isAllowShow(activity)) {
                                            activity.runOnUiThread(() -> DialogUtils.oopsDialog(activity, activity.getString(R.string.download_failed_note)));
                                        } else {
                                            Context context = BreadVmApplication.getContext();

                                            builder.setProgress(0, 0, false)
                                                    .setSmallIcon(R.drawable.error_96px)
                                                    .setContentText(context.getString(R.string.download_failed_note))
                                                    .setOngoing(false);

                                            manager.notify(notificationId, builder.build());
                                        }
                                    }
                                }
                            });
                        }).start(),
                        null,
                        null));
            } else {
                QmpSender.changeDynamicOpticalDisc(activity, AppConfig.basefiledir + "virtio-win.iso", "");
            }
        }).start();
    }
}
