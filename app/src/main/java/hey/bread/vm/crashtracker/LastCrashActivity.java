package hey.bread.vm.crashtracker;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.anbui.elephant.utils.ui.WindowUtils;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.SplashActivity;
import hey.bread.vm.databinding.ActivityLastCrashBinding;
import hey.bread.vm.store.RomInfo;
import hey.bread.vm.utils.ClipboardUltils;
import hey.bread.vm.utils.DialogUtils;
import com.anbui.elephant.proot.ProotRunner;

public class LastCrashActivity extends AppCompatActivity {
    ActivityLastCrashBinding binding;

    String log = "";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivityLastCrashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowInsetsUtils.setOnApplyListener(findViewById(R.id.main));

        read();

        binding.btnReport.setOnClickListener(v -> {
            new AlertDialog()
                    .setIcon(R.drawable.send_24px)
                    .setTitle(R.string.report)
                    .setMessage(R.string.send_log_to_server_content)
                    .setOnPositiveButtonClicked(R.string.send, this::send)
                    .setOnNegativeButtonClicked(R.string.cancel)
                    .showDialog(this);
        });

        binding.btnCopy.setOnClickListener(v -> ClipboardUltils.copyToClipboard(this, log));

        MainSettingsManager.setShowLastCrashLog(this, false);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                startActivity(new Intent(LastCrashActivity.this, SplashActivity.class));
                finish();
            }
        });
    }

    private void read() {
        log = IOFileUtils.exists(AppConfig.lastCrashLogPath) ? IOFileUtils.read(AppConfig.lastCrashLogPath) : "";

        if (log == null || log.isEmpty()) {
            binding.btnReport.setVisibility(View.GONE);
            binding.tvContent.setText(R.string.there_are_no_logs);
            return;
        }

        binding.tvContent.setText(log.length() > 100000 ? log.substring(0, 100000) + "..." : log);
    }

    private void send() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setText(getString(R.string.sending));
        progressDialog.show();

        if (IOFileUtils.exists(AppConfig.lastCrashLogPath)) {
            new Thread(() -> {
                String fileName = getResources().getInteger(R.integer.app_version_code) + "_" + System.currentTimeMillis() + ".txt";

                if (!IOFileUtils.copyFile(AppConfig.lastCrashLogPath, AppConfig.internalDataDirPath + "usr/tmp", fileName)) {
                    runOnUiThread(() -> {
                        progressDialog.dismiss();
                        DialogUtils.oopsDialog(LastCrashActivity.this, getString(R.string.send_the_report_failed_content));
                    });

                    return;
                }

                runOnUiThread(() -> {
                    ProotRunner prootRunner = new ProotRunner(this);
                    prootRunner.setDefaultShellBash();
                    prootRunner.execute("curl -F \"file=@/tmp/" + fileName + "\" -H \"X-Upload-Token:2026_07_30\" https://go.anbui.ovh/uploadlog; rm /tmp/" + fileName, new ProotRunner.ProotRunnerCallback() {
                        @Override
                        public void onRunning(String command, String newLine) {
                            // Nothing to do.
                        }

                        @Override
                        public void onFinished(String command, String log, int status) {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }

                            // "Upload finished" = response from the server.
                            if (log.contains("Upload finished")) {
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    progressDialog.dismiss();

                                    new AlertDialog()
                                            .setIcon(R.drawable.check_24px)
                                            .setTitle(R.string.done)
                                            .setMessage(R.string.thank_you_for_sending_the_report)
                                            .setOnPositiveButtonClicked(R.string.ok)
                                            .showDialog(LastCrashActivity.this);

                                    binding.btnReport.setVisibility(View.GONE);
                                });
                            } else {
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    progressDialog.dismiss();
                                    DialogUtils.oopsDialog(LastCrashActivity.this, getString(R.string.send_the_report_failed_content));
                                });
                            }
                        }

                        @Override
                        public void onError(String command, Exception exception) {
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }

                            new Handler(Looper.getMainLooper()).post(() -> {
                                progressDialog.dismiss();
                                DialogUtils.oopsDialog(LastCrashActivity.this, getString(R.string.send_the_report_failed_content));
                            });
                        }
                    });
                });
            }).start();
        } else {
            progressDialog.dismiss();
            DialogUtils.oopsDialog(LastCrashActivity.this, getString(R.string.send_the_report_failed_content));
        }
    }
}