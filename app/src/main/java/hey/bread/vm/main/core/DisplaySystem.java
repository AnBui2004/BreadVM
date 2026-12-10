package hey.bread.vm.main.core;

import static hey.bread.vm.utils.LibraryChecker.isPackageInstalled2;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.Signature;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.picker.PickerDialogListBuilder;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.PackageUtils;
import com.termux.app.TermuxService;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.qemu.MainVNCActivity;
import hey.bread.vm.R;
import hey.bread.vm.BreadVmApplication;
import hey.bread.vm.core.ShellExecutor;
import hey.bread.vm.core.TermuxX11;
import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.manager.database.VmPicker;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.setupwizard.SetupConfigs;
import hey.bread.vm.setupwizard.SetupFeatureCore;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.PermissionUtils;
import hey.bread.vm.x11.X11Activity;
import com.anbui.elephant.proot.ProotRunner;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class DisplaySystem {
    private static final String TAG = "DisplaySystem";
    private static boolean isTermuxClassLoaded = false;

    public static boolean isUseBuiltInX11() {
        //return SDK_INT < 34 && DeviceUtils.isArm();
        return !MainSettingsManager.getExternalX11(BreadVmApplication.getContext());
    }

    public static void launch(Context context, String vmId) {
        if (vmId != null) Config.vmID = vmId;

        if (MainSettingsManager.getVmUi(context).equals("VNC")) {
            if (vmId == null && !RunManager.exist(Config.vmID)) {
                PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
                pickerDialogListBuilder.set(VmListManager.getAllVmForPickRunningVncSocketOnly());

                if (pickerDialogListBuilder.isEmpty()) {
                    if (context instanceof Activity activity)
                        DialogUtils.oopsDialog(activity, activity.getString(R.string.no_vms_are_available));

                    return;
                }

                if (pickerDialogListBuilder.getSize() == 1) {
                    Config.vmID = pickerDialogListBuilder.getValue(0).toString();
                    MainVNCActivity.started = true;
                    context.startActivity(new Intent(context, MainVNCActivity.class));
                    Toast.makeText(context, context.getString(R.string.connecting_to, pickerDialogListBuilder.getName(0).toString()), Toast.LENGTH_SHORT).show();
                } else {
                    if (context instanceof Activity activity) {
                        VmPicker vmPicker = new VmPicker(activity);
                        vmPicker.title = context.getString(R.string.select_a_virtual_machine);
                        vmPicker.listVm = pickerDialogListBuilder.getData();
                        vmPicker.pick((position, name, value) -> {
                            Config.vmID = value;
                            MainVNCActivity.started = true;
                            context.startActivity(new Intent(context, MainVNCActivity.class));
                        });
                    }
                }
            } else {
                MainVNCActivity.started = true;
                context.startActivity(new Intent(context, MainVNCActivity.class));
            }
        } else if (MainSettingsManager.getVmUi(context).equals("X11")) {
            DisplaySystem.launchX11(context);
        }
    }

    public static void reLaunchVNC(Activity activity) {
        if (MainSettingsManager.getVmUi(activity).equals("VNC") &&
                IOFileUtils.exists(Config.getLocalQMPSocketPath()) &&
                !activity.isFinishing() &&
                MainVNCActivity.started)
            activity.startActivity(new Intent(activity, MainVNCActivity.class));
    }

    public static void launchX11(Context context) {
        if (isUseBuiltInX11()) {
            if (context instanceof Activity activity) {
                if (!PermissionUtils.postNotificationPermission(activity, true)) return;

                ((BreadVmApplication) activity.getApplication()).initX11();
            }
        } else {
            if (!PackageUtils.installed(context, "com.termux.x11")) {
                DialogUtils.needInstallTermuxX11(context);
                return;
            }
        }

        // XFCE4 meta-package
        String necessaryPackages = SetupConfigs.requiredX11Packages();

        // Check if XFCE4 is installed
        isPackageInstalled2(context, "fluxbox", (output, errors) -> {
            boolean isInstalled = false;

            // Check if the package exists in the installed packages output
            if (output != null) {
                Set<String> installedPackages = new HashSet<>();
                for (String installedPackage : output.split("\n")) {
                    installedPackages.add(installedPackage.trim());
                }

                isInstalled = installedPackages.contains("fluxbox");
            }

            // If not installed, show a dialog to install it
            if (!isInstalled) {
                new AlertDialog()
                        .setIcon(R.drawable.desktop_24px)
                        .setTitle(R.string.action_needed)
                        .setMessage(R.string.the_required_package_is_not_installed_content)
                        .setOnPositiveButtonClicked(R.string.install, () -> {
                                    String installCommand = "apk add " + necessaryPackages + " && echo \"Installed: " + necessaryPackages + "\"";

                                    ProotRunner prootRunner = new ProotRunner(context);
                                    prootRunner.setShowProgressDialog(true);
                                    prootRunner.execute(installCommand, new ProotRunner.ProotRunnerCallback() {
                                        @Override
                                        public void onRunning(String command, String newLine) {
                                            // Nothing to do.
                                        }

                                        @Override
                                        public void onFinished(String command, String log, int status) {
                                            new Handler(Looper.getMainLooper()).post(() -> {
                                                if (status == prootRunner.SUCCESS) {
                                                    launchX11(context);
                                                } else {
                                                    DialogUtils.oopsDialog(context, log);
                                                }
                                            });
                                        }

                                        @Override
                                        public void onError(String command, Exception exception) {
                                            new Handler(Looper.getMainLooper()).post(() -> DialogUtils.oopsDialog(context, exception.getMessage()));
                                        }
                                    });
                                }
                        )
                        .setOnNegativeButtonClicked(R.string.cancel)
                        .showDialog((Activity) context);
            } else {
                if (!isUseBuiltInX11()) {
                    if (!PackageUtils.installed(context, "com.termux.x11")) {
                        DialogUtils.needInstallTermuxX11(context);
                        return;
                    }

                    Log.d(TAG, "launchX11: Opened: com.termux.x11.MainActivity.");
                    Intent intent = new Intent();
                    intent.setClassName("com.termux.x11", "com.termux.x11.MainActivity");
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    intent.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                    context.startActivity(intent);

                    startTermuxX11(context);
                } else {
                    Intent intent = new Intent();
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    intent.setClass(context, X11Activity.class);
                    context.startActivity(intent);
                }
                startDesktop(context);
            }
        });
    }

    public static void startDesktop(Context context) {
        ProotRunner prootRunner = new ProotRunner(context);
        prootRunner.setDefaultShellBash();
        prootRunner.execute("export DISPLAY=:0 && fluxbox > /dev/null");
    }

    public static void startTermuxX11(Context context) {
        if (isTermuxClassLoaded || !MainSettingsManager.getVmUi(context).equals("X11")) return;
        Log.d(TAG, "startTermuxX11...");
        if (isUseBuiltInX11()) {
            if (context instanceof Activity activity) {
                ((BreadVmApplication) activity.getApplication()).initX11();
            }

            Log.d(TAG, "startTermuxX11: Loading loader.apk...");
            new Thread(() -> {
                SetupFeatureCore.extractX11LoaderApk(context);

                try {
                    Signature[] appSignatures = PackageUtils.getSignatures(context, context.getPackageName());
                    Signature[] loaderSignatures = PackageUtils.getArchiveSignatures(context, TermuxService.PREFIX_PATH + "/libexec/termux-x11/loader.apk");

                    if (
                            appSignatures != null &&
                                    loaderSignatures != null &&
                                    appSignatures.length > 0 &&
                                    loaderSignatures.length > 0 &&
                                    appSignatures[0].equals(loaderSignatures[0])
                    ) {
                        isTermuxClassLoaded = true;
                    } else {
                        handleWhenLoaderInvalid(context);
                        return;
                    }
                } catch (Exception e) {
                    handleWhenLoaderInvalid(context);
                    return;
                }

                ShellExecutor shellExec = new ShellExecutor();
                shellExec.exec("""
                        export CLASSPATH=/data/data/hey.bread.vm/files/usr/libexec/termux-x11/loader.apk
                        unset LD_LIBRARY_PATH LD_PRELOAD
                        exec /system/bin/app_process -Xnoimage-dex2oat / hey.bread.vm.Loader :0
                        """);
            }).start();
        } else {
            if (PackageUtils.installed(context, "com.termux.x11")) {
                try {
                    TermuxX11.main(new String[]{":0"});
                } catch (Exception e) {
                    Log.e(TAG, "TermuxX11.main: ", e);
                }
            }
        }
    }

    static void handleWhenLoaderInvalid(Context context) {
        new Handler(Looper.getMainLooper()).post(() -> {
            DialogUtils.oopsDialog(context, context.getString(R.string.x11_loader_exception_content));
        });

        IOFileUtils.delete(TermuxService.PREFIX_PATH + "/libexec/termux-x11/loader.apk");
    }
}