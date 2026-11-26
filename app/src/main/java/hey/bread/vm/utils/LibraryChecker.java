package hey.bread.vm.utils;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.utils.DeviceUtils;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import com.anbui.elephant.proot.ProotRunner;

import java.util.HashSet;
import java.util.Set;

public class LibraryChecker {
    private Context context;

    public interface LibraryCheckerCallback {
        void onCommandCompleted(String output, String errors);
    }

    public LibraryChecker(Context context) {
        this.context = context;
    }

    public void checkMissingLibraries(Activity activity) {
        // List of required libraries
        String[] requiredLibraries = DeviceUtils.is64bit() ? AppConfig.neededPkgs().split(" ") : AppConfig.neededPkgs32bit().split(" ");

        // Get the list of installed packages
        isPackageInstalled(null, (output, errors) -> {
            // Split the installed packages output into an array and convert to a set for fast lookup
            Set<String> installedPackages = new HashSet<>();
            for (String installedPackage : output.split("\n")) {
                installedPackages.add(installedPackage.trim());
            }

            // StringBuilder to collect missing libraries
            StringBuilder missingLibraries = new StringBuilder();

            // Loop over required libraries and check if they're installed
            for (String lib : requiredLibraries) {
                if (!installedPackages.contains(lib.trim())) {
                    missingLibraries.append(lib).append("\n");
                }
            }

            // Show dialog if any libraries are missing
            if (missingLibraries.toString().trim().length() > 0) {
                showMissingLibrariesDialog(activity, missingLibraries.toString());
            } else {
                // show a dialog if all libraries are installed
                // showAllLibrariesInstalledDialog(activity);
            }
        });
    }

    // Method to show the missing libraries dialog
    private void showMissingLibrariesDialog(Activity activity, String missingLibraries) {
        new AlertDialog()
                .setIcon(R.drawable.warning_48px)
                .setTitle(R.string.missing_packages)
                .setMessage(activity.getString(R.string.missing_packages_content) + "\n\n" + missingLibraries)
                .setOnPositiveButtonClicked(R.string.install, () -> {
                    // Create the installation command
                    String installCommand = "apk add " + missingLibraries.replace("\n", " ");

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
                                    new AlertDialog()
                                            .setIcon(R.drawable.check_24px)
                                            .setTitle(R.string.done)
                                            .setMessage(R.string.the_necessary_packages_have_been_installed)
                                            .setOnPositiveButtonClicked(R.string.ok)
                                            .showDialog(activity);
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
                })
                .setOnNegativeButtonClicked(R.string.cancel)
                .setError(true)
                .showDialog(activity);
    }

    // Method to check if the package is installed
    public void isPackageInstalled(String packageName, LibraryCheckerCallback callback) {
        String command = "apk info";

        ProotRunner prootRunner = new ProotRunner(context);
        prootRunner.execute(command, new ProotRunner.ProotRunnerCallback() {
            @Override
            public void onRunning(String command, String newLine) {
                // Nothing to do.
            }

            @Override
            public void onFinished(String command, String log, int status) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (callback != null) {
                        if (status == prootRunner.SUCCESS) {
                            callback.onCommandCompleted(log, "");
                        } else {
                            callback.onCommandCompleted(log, log);
                        }
                    }
                });
            }

            @Override
            public void onError(String command, Exception exception) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onCommandCompleted("", exception.getMessage()));
            }
        });
    }

    // Method to check if the package is installed
    public static void isPackageInstalled2(Context context, String packageName, LibraryCheckerCallback callback) {
        String command = "apk info";

        ProotRunner prootRunner = new ProotRunner(context);
        prootRunner.execute(command, new ProotRunner.ProotRunnerCallback() {
            @Override
            public void onRunning(String command, String newLine) {
                // Nothing to do.
            }

            @Override
            public void onFinished(String command, String log, int status) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (callback != null) {
                        if (status == prootRunner.SUCCESS) {
                            callback.onCommandCompleted(log, "");
                        } else {
                            callback.onCommandCompleted(log, log);
                        }
                    }
                });
            }

            @Override
            public void onError(String command, Exception exception) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onCommandCompleted("", exception.getMessage()));
            }
        });
    }
}
