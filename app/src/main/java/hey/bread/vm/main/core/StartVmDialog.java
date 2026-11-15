package hey.bread.vm.main.core;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.signature.ObjectKey;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import hey.bread.qemu.Config;
import hey.bread.vm.R;
import hey.bread.vm.VMManager;
import hey.bread.vm.manager.database.VmTree;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;

import java.io.File;

public class StartVmDialog {
    Activity activity;

    AlertDialog progressDialog;
    View progressView;
    TextView tvVMName;
    TextView vmBootNote;

    String vmName;
    String vmId;
    String thumbnailFile;

    boolean isShuttingDown;

    public interface StartVmDialogCallBack {
        void onStop();
    }

    public StartVmDialog(Activity activity, String vmId, String vmName, String thumbnailFile) {
        this.activity = activity;
        this.vmName = vmName;
        this.vmId = vmId;
        this.thumbnailFile = thumbnailFile;
    }

    public void show(StartVmDialogCallBack callBack) {
        progressView = LayoutInflater.from(activity).inflate(R.layout.dialog_start_vm, null);
        tvVMName = progressView.findViewById(R.id.vm_name);
        vmBootNote = progressView.findViewById(R.id.vm_boot_note);
        tvVMName.setText(vmName);

        if (thumbnailFile != null) {
            ImageView ivThumbnail = progressView.findViewById(R.id.iv_thumbnail);

            if (!thumbnailFile.isEmpty() && FileUtils.exists(thumbnailFile)) {
                File file = new File(thumbnailFile);
                Glide.with(activity.getApplicationContext())
                        .load(file)
                        .signature(new ObjectKey(file.lastModified()))
                        .placeholder(R.drawable.default_vm_thumbnail)
                        .error(R.drawable.default_vm_thumbnail)
                        .into(ivThumbnail);
            } else if (VmFileManager.isScreenshotPngExists(vmId)) {
                File file = new File(VmFileManager.getScreenshotPng(vmId));
                Glide.with(activity.getApplicationContext())
                        .load(file)
                        .signature(new ObjectKey(file.lastModified()))
                        .placeholder(R.drawable.default_vm_thumbnail)
                        .error(R.drawable.default_vm_thumbnail)
                        .skipMemoryCache(true)
                        .diskCacheStrategy(DiskCacheStrategy.NONE)
                        .into(ivThumbnail);
            } else {
                ivThumbnail.setImageResource(VmTree.getDefaultThumbnail(vmName));
            }
        }

        ImageView ivStop = progressView.findViewById(R.id.ivStop);
        ivStop.setOnClickListener(v -> {
            isShuttingDown = true;
            ivStop.setVisibility(View.GONE);
            vmBootNote.setText(R.string.shutting_down);
            new Thread(() -> {
                QmpSender.shutdown();
                new Handler(Looper.getMainLooper()).post(callBack::onStop);

                final int MAX_TRY = 10;
                int triedCount = 0;

                boolean isVmRuning = RunManager.exist(vmId);

                if (!isVmRuning) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        isShuttingDown = false;
                        dismiss();
                    });
                } else {
                    while (true) {
                        Config.vmID = vmId;

                        isVmRuning = RunManager.exist(vmId);

                        QmpSender.shutdown();

                        if (!isVmRuning || VMManager.isQemuStopedWithError || triedCount >= MAX_TRY) {
                            if (triedCount < MAX_TRY) FileUtils.delete(Config.getLocalQMPSocketPath(vmId));

                            new Handler(Looper.getMainLooper()).post(() -> {
                                isShuttingDown = false;
                                dismiss();
                            });

                            break;
                        }

                        try {
                            Thread.sleep(1000);
                        } catch (InterruptedException ignored) {

                        }

                        triedCount++;
                    }
                }
            }).start();
        });

        progressDialog = new MaterialAlertDialogBuilder(activity, R.style.CenteredDialogTheme)
                .setView(progressView)
                .setCancelable(false)
                .create();

        if (!activity.isFinishing() && !activity.isDestroyed()) progressDialog.show();
    }

    public void setStatus(String status) {
        vmBootNote.setText(status);
    }

    public void setStatus(int resourceId) {
        vmBootNote.setText(resourceId);
    }

    public boolean isShowing() {
        return progressDialog != null && progressDialog.isShowing();
    }

    public void dismiss() {
        if (isShuttingDown) return;

        DialogUtils.safeDismiss(activity, progressDialog);
        progressDialog = null;
        progressView = null;
    }
}
