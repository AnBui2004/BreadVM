package com.anbui.elephant.proot;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.IOFileUtils;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public class ProotRunner {
    final String TAG = "ProotRunner";
    public final int SUCCESS = 0;
    public final int ERROR = 1;
    public Context context;
    String user = "root";
    String home = "/root";
    String display = ":0";
    String shell = "/bin/sh";
    String startup = "";
    String logs = "";
    String lastLog = "";
    boolean useLogger = true;
    boolean isShowProgressDialog;

    ProgressDialog progressDialog = null;

    public interface ProotRunnerCallback {
        void onRunning(String command, String newLine);
        void onFinished(String command, String log, int status);
        void onError(String command, Exception exception);
    }

    public ProotRunner(Context context) {
        this.context = context;
    }

    public void setUserName(String user) {
        this.user = user;
        home = user.equals("root") ? "/root" : "/home/" + user;
    }

    public String getUsername() {
        return user;
    }

    public void setRootMode() {
        this.user = "root";
        home = "/root";
    }

    public void setDefaultShell() {
        this.shell = "/bin/sh";
    }

    public void setDefaultShellBash() {
        this.shell = "/bin/bash";
    }

    public void setStartup(String command) {
        this.startup = command;
    }

    public String getLogs() {
        return logs;
    }

    public void clearLog() {
        logs = "";
    }
    public void setUseLogger(boolean useLogger) {
        this.useLogger = useLogger;
    }

    public void setShowProgressDialog(boolean isShow) {
        this.isShowProgressDialog = isShow;
    }

    public String executeOnThisThread(String command) {
        execute(command, null, false);
        return lastLog;
    }

    public void execute(String command) {
        execute(command, null);
    }

    public void execute(String command, ProotRunnerCallback callback) {
        execute(command, callback, true);
    }

    public void execute(String command, ProotRunnerCallback callback, boolean isNewThread) {
        ProcessBuilder processBuilder = new ProcessBuilder();
        processBuilder.redirectErrorStream(true);

        String filesDir = Objects.requireNonNull(context.getFilesDir().getAbsolutePath());
        String tmpDir = new File(filesDir, "usr/tmp").getAbsolutePath();

        if (!IOFileUtils.exists(filesDir + "/distro" + shell)) {
            setDefaultShell();
        }

        if (!IOFileUtils.exists(filesDir + "/distro" + home)) {
            IOFileUtils.makeDirectory(filesDir + "/distro" + home);
        }

        processBuilder.environment().put("PROOT_LOADER", getNativeDir("libproot-loader.so"));
        if (DeviceUtils.is64bit()) processBuilder.environment().put("PROOT_LOADER_32", getNativeDir("libproot-loader32.so"));
        processBuilder.environment().put("PROOT_TMP_DIR", tmpDir);
        processBuilder.environment().put("HOME", home);
        processBuilder.environment().put("USER", user);
        processBuilder.environment().put("TERM", "xterm-256color");
        processBuilder.environment().put("TMPDIR", "/tmp");
        processBuilder.environment().put("SHELL", shell);
        processBuilder.environment().put("DISPLAY", display);
        processBuilder.environment().put("XDG_RUNTIME_DIR", "/tmp");
        processBuilder.environment().put("SDL_VIDEODRIVER", "x11");

        String[] prootCommand = {
                getNativeDir("libproot.so"),
                "--kill-on-exit",
                "--link2symlink",
                "-0",
                "-r", filesDir + "/distro",
                "-b", "/dev",
                "-b", "/proc",
                "-b", "/sys",
                "-b", filesDir + "/distro" + home + ":/dev/shm",
                "-b", "/sdcard",
                "-b", "/storage",
                "-b", "/data",
                "-b", filesDir + "/usr/tmp:/tmp",
                "-w", home,
                shell,
                "--login"
        };

        processBuilder.command(prootCommand);

        execute(command, processBuilder, callback, isNewThread);
    }

    public void execute(String command, ProcessBuilder processBuilder, ProotRunnerCallback callback, boolean isNewThread) {
        AtomicReference<Process> process = new AtomicReference<>();

        Runnable runnable = () -> {
            if (isShowProgressDialog) {
                progressDialog = new ProgressDialog(context);
                progressDialog.setText(context.getString(com.anbui.elephant.R.string.just_a_moment));
                new Handler(Looper.getMainLooper()).post((progressDialog::show));
            }

            try {
                process.set(processBuilder.start());

                resultData data = startProcess((startup.isEmpty() ? "" : startup + " && ") + command, process.get(), callback);

                if (callback != null) callback.onFinished(command, data.log.toString(), data.status);
            } catch (Exception e) {
                if (callback != null) callback.onError(command, e);

                addToLogs(command, e.getMessage());
            } finally {
                if (progressDialog != null) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        progressDialog.reset();
                        progressDialog = null;
                    });
                }
            }
        };

        if (isNewThread) {
            new Thread(runnable).start();
        } else {
            runnable.run();
        }
    }

    Process runnningProcess;

    resultData startProcess(String command, Process process, ProotRunnerCallback callback) {
        runnningProcess = process;

        resultData data = new resultData();

        int MAX_LOG_SIZE = 200_000; // ~200KB text
        StringBuilder output = new StringBuilder();
        try {
            data.status = ERROR;

            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

            writer.write(command);
            writer.newLine();
            writer.flush();
            writer.close();

            String line;
            long lastProgressUpdate = 0;
            while ((line = reader.readLine()) != null) {
//                Log.d(TAG, line);
                output.append(line).append("\n");
                if (callback != null) callback.onRunning(command, line);

                if (output.length() > MAX_LOG_SIZE) {
                    output.delete(0, output.length() - MAX_LOG_SIZE);
                }

                if (progressDialog != null) {
                    // Throttle main-thread posts: QEMU can emit thousands of
                    // lines per second; posting each one floods the main looper.
                    long now = System.currentTimeMillis();
                    if (now - lastProgressUpdate >= 100) {
                        lastProgressUpdate = now;
                        String finalLine = line;
                        new Handler(Looper.getMainLooper()).post(() -> progressDialog.setText(finalLine));
                    }
                }
            }

            try {
                data.status = process.waitFor();
            } catch (InterruptedException e) {
                data.status = ERROR;
            }

            reader.close();
        } catch (Exception e) {
            output.append(e.getMessage());
            data.status = ERROR;
            Log.e(TAG, "streamLog: ", e);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && process.isAlive())
            process.destroy();

        data.log = output;

        addToLogs(command, output.toString());

        return data;
    }

    public void destroyProgress() {
        runnningProcess.destroy();
    }

    void addToLogs(String command,String log) {
        lastLog = log;

        if (!logs.isEmpty()) {
            logs += "\n\n----------\n\n";
        }

        logs += "$ " + command + "\n\n";

        logs += log;

        if (logs.contains("\n") && logs.lastIndexOf("\n") > 1000)
            logs = logs.substring(logs.lastIndexOf("\n") + 1);
    }

    String nativeDir;

    public String getNativeDir() {
        return getNativeDir(null);
    }

    public String getNativeDir(String lib) {
        if (nativeDir == null)
            nativeDir = context.getApplicationInfo().nativeLibraryDir;

        if (nativeDir == null) return null;

        return nativeDir + (lib != null ? ("/" + lib) : "");
    }

    class resultData {
        StringBuilder log;
        int status;
    }
}