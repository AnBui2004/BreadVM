package hey.bread.vm.manager;

import android.app.Activity;
import android.content.Context;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;

import hey.bread.vm.R;
import hey.bread.vm.utils.ClipboardUltils;
import hey.bread.vm.utils.DialogUtils;
import com.anbui.elephant.proot.ProotRunner;

public class HostSharedFolder {
    public static final String TAG = "HostSharedFolder";
    public static final String MAIN_URL = "http://10.0.2.2:19000";
    public static final String EX_UPLOAD_COMMAND = "curl -T myfile.txt http://10.0.2.2:19000/myfile.txt";
    public static final String SHARED_DIR = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getAbsolutePath();

    public static void start(Context context) {
        ProgressDialog progressDialog = new ProgressDialog(context);
        progressDialog.setText(context.getString(R.string.just_a_moment));
        progressDialog.setFixTextColor(true);
        progressDialog.show();

        new Thread(() -> {
            boolean isRuning;

            ProotRunner prootRunner = new ProotRunner(context);

            if (prootRunner.executeOnThisThread("pgrep -f 'http.server 19000'").isEmpty()) {
                if (!prootRunner.executeOnThisThread("which python3").contains("python3"))
                    prootRunner.executeOnThisThread("apk add python3");

                new ProotRunner(context).execute("python3 -m http.server 19000 --bind 127.0.0.1 --directory " + SHARED_DIR);

                isRuning = !prootRunner.executeOnThisThread("sleep 1; pgrep -f 'http.server 19000'").isEmpty();
            } else {
                isRuning = true;
            }

            new Handler(Looper.getMainLooper()).post(() -> {
                progressDialog.reset();

                if (isRuning) {
                    new AlertDialog()
                            .setIcon(R.drawable.folder_24px)
                            .setTitle(R.string.the_server_is_running)
                            .setMessage(String.format(context.getString(R.string.host_shared_folder_format_content), MAIN_URL, EX_UPLOAD_COMMAND))
                            .setOnPositiveButtonClicked(R.string.copy_link, () -> ClipboardUltils.copyToClipboard(context, MAIN_URL))
                            .setOnNegativeButtonClicked(R.string.copy_upload_command, () -> ClipboardUltils.copyToClipboard(context, EX_UPLOAD_COMMAND))
                            .setOnNeutralButtonClicked(R.string.close)
                            .setEqualButtons(true)
                            .showDialog((Activity) context);
                } else {
                    DialogUtils.oopsDialog(context, context.getString(R.string.host_shared_folder_error_content));
                }
            });
        }).start();
    }
}
