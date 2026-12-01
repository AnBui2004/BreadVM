package hey.bread.vm;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.ElephantConfigs;
import com.anbui.elephant.database.DataCoordinationCenter;
import com.anbui.elephant.database.DatabaseManager;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.anbui.elephant.utils.ui.WindowUtils;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.crashtracker.CrashTrackerData;
import hey.bread.vm.crashtracker.CrashTrackerUtils;
import hey.bread.vm.crashtracker.LastCrashActivity;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.manager.VmFileManager;
import com.anbui.elephant.database.DatabaseTree;

import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.setupwizard.SetupConfigs;
import hey.bread.vm.setupwizard.SetupFeatureCore;
import hey.bread.vm.setupwizard.SetupWizard2Activity;
import hey.bread.vm.utils.FileUtils;

import java.io.File;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Scanner;

public class SplashActivity extends AppCompatActivity {
    private static final String TAG = "SplashActivity";

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        WindowUtils.edgeToEdge(this);
        setContentView(R.layout.activity_splash);
        WindowInsetsUtils.setOnApplyListener(findViewById(R.id.main));

        new Thread(() -> {
            MainSettingsManager.setOrientationSetting(this, 1);
            setupFiles();
            cleanUp();
            checkLastANR();
            runOnUiThread(this::finishSplash);
        }).start();
    }

    public void setupFiles() {
        File tmpDir = new File(getFilesDir(), "usr/tmp");
        if (!tmpDir.isDirectory()) {
            if (tmpDir.mkdirs()) {
                FileUtils.chmod(tmpDir, 0771);
            } else {
                Log.e(TAG, "tmpDir: Directory creation failed!");
            }
        }

        File vDir = new File(AppConfig.mainDirectory);
        if (!vDir.exists()) {
            if (!vDir.mkdirs())
                Log.e(TAG, AppConfig.mainDirectory + ": Directory creation failed!");
        }

        File distroDir = new File(AppConfig.internalDataDirPath + "distro");
        if (!distroDir.exists()) {
            if (!distroDir.mkdirs()) Log.e(TAG, "distro: Directory creation failed!");
        }

        File sharedDir = new File(AppConfig.sharedFolder);
        if (!sharedDir.exists()) {
            if (!sharedDir.mkdirs())
                Log.e(TAG, AppConfig.sharedFolder + ": Directory creation failed!");
        }

        if (IOFileUtils.exists(AppConfig.mainDirectory + "/roms-data.json") && VmListManager.isValid(AppConfig.mainDirectory + "/roms-data.json"))
            IOFileUtils.move(AppConfig.mainDirectory + "/roms-data.json", AppConfig.databaseFile);

        String raw = IOFileUtils.read(AppConfig.databaseFile);
        if (raw == null) return;

        File oldVmFolder = new File(AppConfig.mainDirectory, "roms");
        if (oldVmFolder.isDirectory() && raw.contains(oldVmFolder.getAbsolutePath())) {

            IOFileUtils.move(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder);
            IOFileUtils.writeString(AppConfig.databaseFile, raw.replace(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder));

            File treeFolder = new File(AppConfig.vmTree);
            if (treeFolder.listFiles() != null) {
                for (File file : treeFolder.listFiles()) {
                    if (file.isFile() && file.getName().endsWith(".json") && DatabaseManager.read(file.getAbsolutePath()) != null) {
                        String rawBranch = IOFileUtils.read(file.getAbsolutePath());
                        if (rawBranch == null) continue;
                        IOFileUtils.writeString(file.getAbsolutePath(), rawBranch.replace(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder));
                    }
                }
            }

            File vmFolder = new File(AppConfig.vmFolder);
            if (vmFolder.listFiles() != null) {
                for (File file : vmFolder.listFiles()) {
                    if (DatabaseManager.read(VmFileManager.getConfigFile(file.getName())) != null) {
                        String rawConfig = IOFileUtils.read(VmFileManager.getConfigFile(file.getName()));
                        if (rawConfig == null) continue;
                        IOFileUtils.writeString(VmFileManager.getConfigFile(file.getName()), rawConfig.replace(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder));
                    }

                    if (DatabaseManager.read(VmFileManager.getCreateCommandConfigFile(file.getName())) != null) {
                        String rawConfig = IOFileUtils.read(VmFileManager.getCreateCommandConfigFile(file.getName()));
                        if (rawConfig == null) continue;
                        IOFileUtils.writeString(VmFileManager.getCreateCommandConfigFile(file.getName()), rawConfig.replace(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder));
                    }
                }
            }
        }
    }

    private void cleanUp() {
        IOFileUtils.delete(AppConfig.vmFolder + "QuickRun");
        IOFileUtils.delete(Config.getCacheDir());
        VmFileManager.quickCleanUp(this);
        if (ElephantConfigs.isInitialized()) DatabaseTree.quickCleanUp();
    }

    private void finishSplash() {
        if (MainSettingsManager.getShowLastCrashLog(this)) {
            startActivity(new Intent(this, LastCrashActivity.class));
        } else if (SetupFeatureCore.isInstalledQemu(this)) {
            if (MainSettingsManager.getCoreSetupVersion(this) != SetupConfigs.coreSetupVersion) {
                Intent intent = new Intent();
                intent.putExtra("action", SetupWizard2Activity.ACTION_CORE_SYSTEM_UPDATE);
                intent.setClass(this, SetupWizard2Activity.class);
                startActivity(intent);
            } else if (MainSettingsManager.getStandardSetupVersion(this) != SetupConfigs.standardSetupVersion &&
                    !MainSettingsManager.getsetUpWithManualSetupBefore(this)) {
                Intent intent = new Intent();
                intent.putExtra("action", SetupWizard2Activity.ACTION_SYSTEM_UPDATE);
                intent.setClass(this, SetupWizard2Activity.class);
                startActivity(intent);
            } else {
                startActivity(new Intent(this, MainActivity.class));
            }
        } else {
            startActivity(new Intent(this, SetupWizard2Activity.class));
            //For Android 14+
           /* if (!DeviceUtils.is64bit() || Build.VERSION.SDK_INT >= 34) {
                MainSettingsManager.setVmUi(this, "VNC");
            }*/
        }
        finish();
    }

    private void checkLastANR() {
        if (Build.VERSION.SDK_INT >= 30) {
            CrashTrackerData crashTrackerData = new CrashTrackerData(this);

            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            List<ApplicationExitInfo> exitInfos = am.getHistoricalProcessExitReasons(null, 0, 1);

            if (!exitInfos.isEmpty()) {
                ApplicationExitInfo lastExit = exitInfos.get(0);

                if (lastExit.getReason() == ApplicationExitInfo.REASON_ANR) {
                    long anrTimestamp = lastExit.getTimestamp();

                    if (anrTimestamp != crashTrackerData.getLastANR()) {
                        File file = new File(AppConfig.lastCrashLogPath);

                        try (InputStream traceStream = lastExit.getTraceInputStream()) {

                            if (traceStream == null) return;

                            Scanner scanner = new Scanner(traceStream, "UTF-8").useDelimiter("\\A");
                            String traceText = scanner.hasNext() ? scanner.next() : "";

                            if (traceText.isEmpty()) return;

                            LinkedHashMap<String, String> head = CrashTrackerUtils.getClientInfo(this, anrTimestamp, true);
                            String diagnosticResults = CrashTrackerUtils.arnDiagnosis(traceText);

                            StringBuilder builder = new StringBuilder();

                            for (String key : head.keySet()) {
                                if (builder.length() != 0)
                                    builder.append("\n");
                                builder.append(key);
                                builder.append(" :    ");
                                builder.append(head.get(key));
                            }

                            builder.append("\n\n");

                            if (!diagnosticResults.isEmpty()) {
                                builder.append("Diagnostic results:\n");
                                builder.append(diagnosticResults);
                                builder.append("\n\n");
                            }

                            builder.append(traceText);

                            if (IOFileUtils.writeString(file.getAbsolutePath(), builder.toString())) {
                                MainSettingsManager.setShowLastCrashLog(this, true);
                                crashTrackerData.setLastANR(anrTimestamp);
                            }
                        } catch (Exception ignored) {

                        }
                    }
                }
            }
        }
    }
}
