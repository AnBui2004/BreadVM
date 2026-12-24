package hey.bread.vm.manager;

import android.app.Activity;
import android.content.Context;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;

import com.anbui.elephant.proot.ProotRunner;
import hey.bread.vm.MainService;
import hey.bread.vm.R;
import hey.bread.vm.utils.DialogUtils;

public class ProcessManager {
    public static boolean isQemuRunning(Context context) {
        return new ProotRunner(context).executeOnThisThread("ps -e").contains("qemu-system-");
    }

    public static void requestKillAllQemu(Activity activity, Runnable runnable) {
        new AlertDialog()
                .setIcon(R.drawable.power_settings_new_24px)
                .setTitle(R.string.do_you_want_to_kill_all_qemu_processes)
                .setMessage(R.string.all_running_vms_will_be_forcibly_shut_down)
                .setOnPositiveButtonClicked(R.string.kill_all, () -> {
                    ProgressDialog progressDialog = new ProgressDialog(activity);
                    progressDialog.setText(activity.getString(R.string.shutting_down));
                    progressDialog.show();
                    new Thread(() -> {
                        killAllQemu(activity);
                        activity.runOnUiThread(() -> {
                            progressDialog.reset();
                            VmServiceManager.forceStopService(activity);
                            if (runnable != null) runnable.run();
                        });
                    }).start();
                })
                .setOnNegativeButtonClicked(R.string.cancel)
                .setNegativeBehavior(true)
                .showDialog(activity);
    }

    public static void killAllQemu(Context context) {
        new ProotRunner(context).executeOnThisThread("pkill -15 -f qemu-system-; sleep 1; pkill -9 -f qemu-system-");
    }
}
