package hey.bread.vm.setupwizard;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.transition.TransitionManager;
import android.util.Log;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.retrofit2utils.Retrofit2Utils;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.archive.TarUtils;
import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.anbui.elephant.utils.ui.WindowUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AppConfig;
import hey.bread.vm.MainService;
import hey.bread.vm.R;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import hey.bread.vm.databinding.ActivitySetupWizard2Binding;
import hey.bread.vm.databinding.SetupQemuDoneBinding;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.manager.ProcessManager;
import hey.bread.vm.manager.VmServiceManager;
import hey.bread.vm.store.RomInfo;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.IntentUtils;
import hey.bread.vm.utils.JSONUtils;
import hey.bread.vm.utils.ListUtils;
import hey.bread.vm.utils.PermissionUtils;
import com.anbui.elephant.proot.ProotRunner;
import hey.bread.terminal.TerminalManager;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SetupWizard2Activity extends AppCompatActivity {
    ActivitySetupWizard2Binding binding;
    SetupQemuDoneBinding bindingFinalSteps;
    public static final int ACTION_SYSTEM_UPDATE = 1;
    public static final int ACTION_CORE_SYSTEM_UPDATE = 2;
    int ACTION;
    final int STEP_REQUEST_PERMISSION = 1;
    final int STEP_EXTRACTING_SYSTEM_FILES = 2;
    final int STEP_GETTING_DATA = 3;
    final int STEP_SETUP_OPTIONS = 4;
    final int STEP_INSTALLING_PACKAGES = 5;
    final int STEP_ERROR = 6;
    final int STEP_JOIN_COMMUNITY = 7;
    final int STEP_FINISH = 8;
    final int STEP_SYSTEM_UPDATE = -1;
    int currentStep = 0;
    String logs = "";
    String bootstrapFileLink = "";
    String libusbPackageUrl;
    String selectedMirrorCommand = "echo ";
    String selectedMirrorLocation = "";
    String downloadBootstrapsCommand = "";
    String tarPath = "";
    String progressText ="0%";
    boolean isExecutingCommand = false;
    boolean isLibProotError = false;
    boolean aria2Error = false;
    boolean isServerError = false;
    boolean isNotEnoughStorageSpace = false;
    boolean isCustomSetupMode = false;
    final ArrayList<HashMap<String, Object>> mirrorList = new ArrayList<>();
    ExecutorService executor = Executors.newSingleThreadExecutor();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivitySetupWizard2Binding.inflate(getLayoutInflater());
        bindingFinalSteps = binding.layoutFinalSteps;
        setContentView(binding.getRoot());
        WindowInsetsUtils.setOnApplyListener(findViewById(R.id.main));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentStep > STEP_JOIN_COMMUNITY) {
                    uiControllerFinalSteps(currentStep - 1);
                } else if (!isExecutingCommand) {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        initialize();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentStep == 1 && PermissionUtils.storagepermission(this, false)) {
            extractSystemFiles();
        }
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        loadingIndicatorController(currentStep);
    }

    private void initialize() {
        tarPath = getExternalFilesDir("data") + "/data.tar.gz";

        ListUtils.setupMirrorListForListmap(mirrorList);

        HashMap<String, Object> item = mirrorList.get(MainSettingsManager.getSelectedMirror(this));
        selectedMirrorCommand = Objects.requireNonNull(item.get("value")).toString();
        selectedMirrorLocation = Objects.requireNonNull(item.get("name")).toString();

        bindingFinalSteps.main.setVisibility(View.GONE);

        if (!DeviceUtils.is64bit()) binding.ln32BitWarning.setVisibility(View.VISIBLE);

        binding.btnLetStart.setOnClickListener(v -> {
            if (PermissionUtils.storagepermission(this, false)) {
                extractSystemFiles();
            } else {
                uiController(STEP_REQUEST_PERMISSION);
            }
        });

        binding.btnAllowPermission.setOnClickListener(v -> PermissionUtils.requestStoragePermission(this));

        binding.standardSetupOption.setOnClickListener(v -> {
            if (downloadBootstrapsCommand.isEmpty()) {
                new AlertDialog()
                        .setIcon(R.drawable.warning_48px)
                        .setTitle(R.string.oops)
                        .setMessage(R.string.this_option_is_temporarily_unavailable_because_the_server_cannot_be_connected)
                        .setOnPositiveButtonClicked(R.string.try_again, this::getDataForStandardSetup)
                        .setOnNegativeButtonClicked(R.string.close)
                        .setError(true)
                        .showDialog(SetupWizard2Activity.this);
            } else {
                isCustomSetupMode = false;
                startSetup();
            }

        });

        binding.customSetupOption.setOnClickListener(v -> {
            if (new FilePickerSettingsData(this).enable()) {
                FilePickerDialog filePickerDialog = new FilePickerDialog();
                filePickerDialog.setDoNotSelectInSystemFolder(true);
                filePickerDialog.pick(this, FilePickerDialog.ZIP_FILE, (path -> handleBootStrapFile(Uri.fromFile(new File(path)))));
            } else {
                try {
                    bootstrapFilePicker.launch("*/*");
                } catch (Exception e) {
                    FilePickerDialog filePickerDialog = new FilePickerDialog();
                    filePickerDialog.setDoNotSelectInSystemFolder(true);
                    filePickerDialog.pick(this, FilePickerDialog.ZIP_FILE, (path -> handleBootStrapFile(Uri.fromFile(new File(path)))));
                }
            }
        });

        binding.selectMirrorOption.setOnClickListener(v -> selectMirror());

        binding.ivOpenTerminal.setOnClickListener(v -> TerminalManager.openTerminal(this));

        binding.btnTryAgain.setOnClickListener(v -> {
            if (ACTION == ACTION_SYSTEM_UPDATE) {
                uiController(STEP_SYSTEM_UPDATE);
                binding.btnSkipSystemUpdate.setVisibility(View.GONE);
            } else if (isLibProotError) {
                IntentUtils.openUrl(this, AppConfig.communityUrl, true);
            } else if (SetupFeatureCore.isInstalledSystemFiles(this)) {
                getDataForStandardSetup();
            } else {
                extractSystemFiles();
            }
        });

        //Final steps
        bindingFinalSteps.tvLater.setOnClickListener(v -> uiControllerFinalSteps(currentStep + 1));

        bindingFinalSteps.btnContinue.setOnClickListener(v -> {
            if (currentStep == STEP_JOIN_COMMUNITY) {
                uiControllerFinalSteps(currentStep + 1);
                IntentUtils.openUrl(this, AppConfig.communityUrl, true);
            } else {
                startActivity(new Intent(this, MainActivity.class));
                finish();
            }
        });


        //System update
        binding.btnSkipSystemUpdate.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });

        binding.btnSystemUpdate.setOnClickListener(v -> {
            uiController(STEP_EXTRACTING_SYSTEM_FILES);
            new Thread(() -> {
                ProcessManager.killAllQemu(this);
                VmServiceManager.forceStopService(this);
                if (ACTION == ACTION_CORE_SYSTEM_UPDATE) {
                    IOFileUtils.delete(getFilesDir().getAbsolutePath() + "/data");
                    IOFileUtils.delete(getFilesDir().getAbsolutePath() + "/distro");
                    IOFileUtils.delete(getFilesDir().getAbsolutePath() + "/usr");
                }
                runOnUiThread(this::extractSystemFiles);
            }).start();
        });

        if (getIntent().hasExtra("action")) {
            ACTION = getIntent().getIntExtra("action", -1);

            if (ACTION == ACTION_CORE_SYSTEM_UPDATE) {
                uiController(STEP_SYSTEM_UPDATE);
                binding.btnSkipSystemUpdate.setVisibility(View.GONE);
            } else if (ACTION == ACTION_SYSTEM_UPDATE) {
                uiController(STEP_SYSTEM_UPDATE);
            }
        }
    }

    private void uiController(int step) {
        uiController(step, "");
    }

    private void uiController(int step, String log) {
        TransitionManager.beginDelayedTransition(binding.main);

        binding.lnWelcome.setVisibility(View.GONE);
        binding.lnAllowPermission.setVisibility(View.GONE);
        binding.lnExtractingSystemFiles.setVisibility(View.GONE);
        binding.lnGettingData.setVisibility(View.GONE);
        binding.lnSetupOptions.setVisibility(View.GONE);
        binding.lnInstallingPackages.setVisibility(View.GONE);
        binding.lnSystemUpdate.setVisibility(View.GONE);
        binding.lnInstallingPackagesFailed.setVisibility(View.GONE);

        TransitionManager.beginDelayedTransition(binding.main);

        if (step == STEP_REQUEST_PERMISSION) {
            binding.lnAllowPermission.setVisibility(View.VISIBLE);
        } else if (step == STEP_EXTRACTING_SYSTEM_FILES) {
            binding.lnExtractingSystemFiles.setVisibility(View.VISIBLE);
        } else if (step == STEP_GETTING_DATA) {
            binding.lnGettingData.setVisibility(View.VISIBLE);
        } else if (step == STEP_SETUP_OPTIONS) {
            binding.lnSetupOptions.setVisibility(View.VISIBLE);
        } else if (step == STEP_INSTALLING_PACKAGES) {
            binding.lnInstallingPackages.setVisibility(View.VISIBLE);
        } else if (step == STEP_SYSTEM_UPDATE) {
            binding.lnSystemUpdate.setVisibility(View.VISIBLE);
        } else if (step == STEP_ERROR) {
            binding.lnInstallingPackagesFailed.setVisibility(View.VISIBLE);
            binding.tvErrorLogContent.setText(log.isEmpty() ? getString(R.string.there_are_no_logs) : log);

            if (isNotEnoughStorageSpace) {
                binding.ivErrorLarge.setImageResource(R.drawable.disc_full_100px);
                binding.tvErrorTitle.setText(getString(R.string.not_enough_storage_space));
                binding.tvErrorSubtitle.setText(getString(R.string.not_enough_storage_to_set_up_content));
                binding.btnTryAgain.setText(getString(R.string.join_our_community));
            } else if (isLibProotError) {
                binding.ivErrorLarge.setImageResource(R.drawable.error_96px);
                binding.tvErrorTitle.setText(getString(R.string.bread_vm_cannot_run_on_this_device));
                binding.tvErrorSubtitle.setText(getString(R.string.a_serious_problem_has_occurred));
                binding.btnTryAgain.setText(getString(R.string.join_our_community));
            } else if (isServerError || aria2Error) {
                binding.ivErrorLarge.setImageResource(R.drawable.android_wifi_3_bar_alert_100px);
                binding.tvErrorTitle.setText(getString(R.string.unable_to_connect_to_server));
                binding.tvErrorSubtitle.setText(getString(R.string.check_your_internet_connection));
            } else {
                binding.ivErrorLarge.setImageResource(R.drawable.error_96px);
                binding.tvErrorTitle.setText(getString(R.string.something_went_wrong));
                binding.tvErrorSubtitle.setText(getString(R.string.the_setup_could_not_be_completed_and_below_is_the_log));
            }
        } else if (step == STEP_JOIN_COMMUNITY) {
            bindingFinalSteps.main.setVisibility(View.VISIBLE);
        }

        loadingIndicatorController(step);

        currentStep = step;
    }

    private void loadingIndicatorController(int step) {
        float dp = 200f;
        float px = dp * getResources().getDisplayMetrics().density;

        if (step == STEP_EXTRACTING_SYSTEM_FILES) {
            binding.lnExtractingSystemFilesCpiContainer.post(() -> {
                int heightPx = binding.lnExtractingSystemFilesCpiContainer.getHeight();

                if (heightPx < px) {
                    binding.cpiExtractingSystemFiles.setVisibility(View.GONE);
                    binding.lpiExtractingSystemFiles.setVisibility(View.VISIBLE);
                } else {
                    binding.cpiExtractingSystemFiles.setVisibility(View.VISIBLE);
                    binding.lpiExtractingSystemFiles.setVisibility(View.GONE);
                }
            });
        } else if (step == STEP_GETTING_DATA) {
            binding.lnGettingDataCpiContainer.post(() -> {
                int heightPx = binding.lnGettingDataCpiContainer.getHeight();

                if (heightPx < px) {
                    binding.cpiGettingData.setVisibility(View.GONE);
                    binding.lpiGettingData.setVisibility(View.VISIBLE);
                } else {
                    binding.cpiGettingData.setVisibility(View.VISIBLE);
                    binding.lpiGettingData.setVisibility(View.GONE);
                }
            });
        } else if (step == STEP_INSTALLING_PACKAGES) {
            binding.lnInstallingPackagesCpiContainer.post(() -> {
                int heightPx = binding.lnInstallingPackagesCpiContainer.getHeight();

                if (heightPx < px) {
                    binding.cpiInstallingPackages.setVisibility(View.GONE);
                    binding.lpiInstallingPackages.setVisibility(View.VISIBLE);
                } else {
                    binding.cpiInstallingPackages.setVisibility(View.VISIBLE);
                    binding.lpiInstallingPackages.setVisibility(View.GONE);
                }
            });
        }
    }

    private void uiControllerFinalSteps(int step) {
        TransitionManager.beginDelayedTransition(bindingFinalSteps.mainContent);

        bindingFinalSteps.linearcommunity.setVisibility(View.GONE);
        bindingFinalSteps.linearwelcomehome.setVisibility(View.GONE);

        TransitionManager.beginDelayedTransition(bindingFinalSteps.mainContent);

        if (step == STEP_JOIN_COMMUNITY) {
            bindingFinalSteps.linearcommunity.setVisibility(View.VISIBLE);
            bindingFinalSteps.tvLater.setVisibility(View.VISIBLE);
            bindingFinalSteps.btnContinue.setText(getString(R.string.join));
        } else if (step == STEP_FINISH) {
            bindingFinalSteps.linearwelcomehome.setVisibility(View.VISIBLE);
            bindingFinalSteps.tvLater.setVisibility(View.GONE);
            bindingFinalSteps.btnContinue.setText(getString(R.string.done));
        }

        currentStep = step;
    }

    private void extractSystemFiles() {
        if (ACTION == ACTION_SYSTEM_UPDATE) {
            getDataForStandardSetup();
            return;
        }

        uiController(STEP_EXTRACTING_SYSTEM_FILES);

        executor.execute(() -> {
            isNotEnoughStorageSpace = DeviceUtils.isStorageLow(this, false);
            runOnUiThread(() -> {
                if (isNotEnoughStorageSpace) {
                    uiController(STEP_ERROR);
                    return;
                }

                new Thread(() -> {
                    boolean result = SetupFeatureCore.startExtractSystemFiles(this);

                    runOnUiThread(() -> new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (result) {
                            getDataForStandardSetup();
                        } else {
                            uiController(STEP_ERROR, getString(R.string.system_files_installation_failed_content) + (!SetupFeatureCore.lastErrorLog.isEmpty() ? "\n\n" + SetupFeatureCore.lastErrorLog : ""));
                        }
                    }, 1000));
                }).start();
            });
        });
    }

    private void getDataForStandardSetup() {
        uiController(STEP_GETTING_DATA);

        Retrofit2Utils.get(AppConfig.setupConfigUrl, ((isSuccess, body, status, error) -> {
            if (isSuccess) {
                if (JSONUtils.isValidFromString(body)) {
                    HashMap<String, Object> mmap;
                    mmap = new Gson().fromJson(body, new TypeToken<HashMap<String, Object>>() {
                    }.getType());
                    if (mmap != null && mmap.containsKey("aarch64") && mmap.containsKey("armhf") && mmap.containsKey("amd64") && mmap.containsKey("x86")) {
                        if (DeviceUtils.isArm()) {
                            bootstrapFileLink = Objects.requireNonNull(mmap.get(DeviceUtils.is64bit() ? "aarch64" : "armhf")).toString();
                        } else {
                            bootstrapFileLink = Objects.requireNonNull(mmap.get(DeviceUtils.is64bit() ? "amd64" : "x86")).toString();
                        }
                        downloadBootstrapsCommand = " aria2c -x 4 --async-dns=false --disable-ipv6 -o setup.tar.gz " + bootstrapFileLink;

                        if (mmap.containsKey("libusb_aarch64") && mmap.containsKey("libusb_armhf") && mmap.containsKey("libusb_amd64") && mmap.containsKey("libusb_x86")) {
                            if (DeviceUtils.isArm()) {
                                libusbPackageUrl = Objects.requireNonNull(mmap.get(DeviceUtils.is64bit() ? "libusb_aarch64" : "libusb_armhf")).toString();
                            } else {
                                libusbPackageUrl = Objects.requireNonNull(mmap.get(DeviceUtils.is64bit() ? "libusb_amd64" : "libusb_x86")).toString();
                            }
                            downloadBootstrapsCommand += "; echo \"Downloading libusb...\"; aria2c -x 4 --async-dns=false --disable-ipv6 -o libusb.tar.gz " + libusbPackageUrl;
                        }
                    }
                }
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (ACTION == ACTION_SYSTEM_UPDATE) {
                        startSetup();
                    } else {
                        uiController(STEP_SETUP_OPTIONS);
                    }
                }, 1000);
            } else {
                new Handler(Looper.getMainLooper()).postDelayed(() -> uiController(STEP_SETUP_OPTIONS), 1000);
                Log.e("SetupWizard2Activity", "getDataForStandardSetup: " + error);
            }
        }));
    }

    private void startSetup() {
        uiController(STEP_INSTALLING_PACKAGES);

        new Thread(() -> {
            if (isCustomSetupMode) {
                runOnUiThread(() -> appendTextAndScroll(" | " + getString(R.string.checking)));

                try {
                    if (!TarUtils.isSafeToExtract(this, tarPath)) {
                        runOnUiThread(() -> uiController(STEP_ERROR, getString(R.string.this_bootstrap_file_is_invalid)));
                        return;
                    }
                } catch (Exception e) {
                    TarUtils.cleanUp(this);
                    runOnUiThread(() -> uiController(STEP_ERROR, e.toString()));
                    return;
                }
            }

            runOnUiThread(() -> {
                logs = "";
                progressText = "";
                aria2Error = false;
                isServerError = false;

                String cmd = selectedMirrorCommand + ";" +
                        " set -e;" +
                        " echo \"Starting setup...\";" +
                        " apk update;" +
                        " echo \"Installing packages...\";" +
                        " apk add " + SetupConfigs.requiredPackages() + ";";

                if (ACTION == ACTION_SYSTEM_UPDATE) {
                    cmd += "echo \"Uninstalling...\";" +
                            "set +e;" +
                            " rm -f /usr/local/bin/elf2dmp;" +
                            " rm -f /usr/local/bin/qemu-*;" +
                            " rm -f /usr/local/include/qemu-*;" +
                            " rm -f /usr/local/libexec/qemu-*;" +
                            " rm -f /usr/local/libexec/vhost-user-gpu;" +
                            " rm -f /usr/local/libexec/virtfs-proxy-helper;" +
                            " rm -f /usr/local/libexec/virtiofsd;" +
                            " rm -rf /usr/local/share/doc/qemu;" +
                            " rm -f /usr/local/share/applications/qemu.desktop;" +
                            " rm -f /usr/local/share/icons/hicolor/*/qemu.png;" +
                            " rm -f /usr/local/share/locale/*/qemu.mo;" +
                            " rm -f /usr/local/share/man/man1/qemu*;" +
                            " rm -f /usr/local/share/man/man1/virtfs-proxy-helper.1;" +
                            " rm -f /usr/local/share/man/man1/virtiofsd.1;" +
                            " rm -f /usr/local/share/man/man7/qemu*;" +
                            " rm -f /usr/local/share/man/man8/qemu*;" +
                            " rm -rf /usr/local/share/qemu;" +
                            " set -e;" +
                            " echo \"Downloading Qemu...\";" +
                            downloadBootstrapsCommand + ";" +
                            " echo \"Installing Qemu...\";" +
                            " tar -xzvf setup.tar.gz -C /;" +
                            " rm setup.tar.gz;" +
                            (
                                    libusbPackageUrl != null &&
                                            !libusbPackageUrl.isEmpty() ? (
                                                    " echo \"Installing libusb...\";" +
                                                            " tar -xzvf libusb.tar.gz -C /;" +
                                                            " rm libusb.tar.gz;"
                                    )
                                            :
                                            ""
                            ) +
                            " chmod 755 /usr/local/bin/*;";
                } else {
                    if (isCustomSetupMode) {
                        cmd += " echo \"Installing Qemu...\";" +
                                " tar -xzvf " + tarPath + " -C /;" +
                                " rm " + tarPath + ";" +
                                " chmod 755 /usr/local/bin/*;" +
                                " echo \"Just a sec...\";" +
                                " mkdir -p ~/.vnc && echo -e \"555555\\n555555\" | vncpasswd -f > ~/.vnc/passwd && chmod 0600 ~/.vnc/passwd;";
                    } else {
                        if (IOFileUtils.exists(getFilesDir().getAbsolutePath() + "/distro/root/setup.tar.gz"))
                            IOFileUtils.delete(getFilesDir().getAbsolutePath() + "/distro/root/setup.tar.gz");

                        cmd +=  " echo \"Downloading Qemu...\";" +
                                downloadBootstrapsCommand + ";" +
                                " echo \"Installing Qemu...\";" +
                                " tar -xzvf setup.tar.gz -C /;" +
                                " rm setup.tar.gz;" +
                                (
                                        libusbPackageUrl != null &&
                                                !libusbPackageUrl.isEmpty() ? (
                                                " echo \"Installing libusb...\";" +
                                                        " tar -xzvf libusb.tar.gz -C /;" +
                                                        " rm libusb.tar.gz;"
                                        )
                                                :
                                                ""
                                ) +
                                " chmod 755 /usr/local/bin/*;" +
                                " echo \"Just a sec...\";" +
                                " mkdir -p ~/.vnc && echo -e \"555555\\n555555\" | vncpasswd -f > ~/.vnc/passwd && chmod 0600 ~/.vnc/passwd;";

                    }
                }

                cmd += " echo \"Installation successful! xssFjnj58Id\"";

                if (AppConfig.firmwareDirectory.contains("/.qemu"))
                    IOFileUtils.delete(AppConfig.firmwareDirectory);

                execute(cmd);
            });
        }).start();
    }

    private final ActivityResultLauncher<String> bootstrapFilePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleBootStrapFile);

    void handleBootStrapFile(Uri uri) {
        if (uri != null) {
            String abi = Build.SUPPORTED_ABIS[0];
            if (IOFileUtils.getName(this, uri).endsWith(abi + ".tar.gz")) {
                new AlertDialog()
                        .setIcon(R.drawable.warning_48px)
                        .setTitle(R.string.warning)
                        .setMessage(R.string.install_custom_bootstrap_warning_content)
                        .setOnPositiveButtonClicked(R.string.continuetext, () -> {
                            uiController(STEP_INSTALLING_PACKAGES);
                            new Thread(() -> {
                                try {
                                    IOFileUtils.copy(this, uri, tarPath);
                                    runOnUiThread(() -> {
                                        isCustomSetupMode = true;
                                        startSetup();
                                    });
                                } catch (Exception e) {
                                    runOnUiThread(() -> uiController(STEP_ERROR, getString(R.string.the_file_could_not_be_processed_content)));
                                }
                            }).start();
                        })
                        .setOnNegativeButtonClicked(R.string.cancel)
                        .setEqualButtons(true)
                        .showDialog(this);
            } else {
                new AlertDialog()
                        .setIcon(R.drawable.warning_48px)
                        .setTitle(R.string.invalid_file)
                        .setMessage(getString(R.string.please_select) + " bread-vm-" + abi + ".tar.gz.")
                        .setOnPositiveButtonClicked(R.string.ok)
                        .showDialog(this);
            }
        }
    }

    private void execute(String command) {
        ProotRunner prootRunner = new ProotRunner(this);
        prootRunner.execute(command, new ProotRunner.ProotRunnerCallback() {
            @Override
            public void onRunning(String command, String newLine) {
                runOnUiThread(() -> appendTextAndScroll(newLine + "\n"));
            }

            @Override
            public void onFinished(String command, String log, int status) {
                if (status != prootRunner.SUCCESS) {
                    isExecutingCommand = false;
                    if (aria2Error && downloadBootstrapsCommand.contains("aria2c")) {
                        runOnUiThread(() -> {
                            downloadBootstrapsCommand = " curl -o setup.tar.gz -L " + bootstrapFileLink;
                            if (libusbPackageUrl != null && !libusbPackageUrl.isEmpty())
                                downloadBootstrapsCommand += "; echo \"Downloading libusb...\"; curl -o libusb.tar.gz -L " + libusbPackageUrl;
                            startSetup();
                        });
                    } else {
                        runOnUiThread(() -> {
                            String toastMessage = "Command failed with exit code: " + status;
                            appendTextAndScroll("Error: " + toastMessage + "\n");
                            uiController(STEP_ERROR, logs);
                        });
                    }
                }
            }

            @Override
            public void onError(String command, Exception exception) {
                runOnUiThread(() -> {
                    appendTextAndScroll("Error: " + exception.getMessage() + "\n");
                    uiController(STEP_ERROR, logs);
                });
            }
        });
    }

    @SuppressLint("SetTextI18n")
    private void appendTextAndScroll(String newLog) {
        logs += newLog;

        if (newLog.contains("xssFjnj58Id")) {
            isExecutingCommand = false;
            MainSettingsManager.setStandardSetupVersion(this, SetupConfigs.standardSetupVersion);
            MainSettingsManager.setCoreSetupVersion(this, SetupConfigs.coreSetupVersion);
            MainSettingsManager.setsetUpWithManualSetupBefore(this, isCustomSetupMode);
            uiController(STEP_JOIN_COMMUNITY);
            if (ACTION == ACTION_SYSTEM_UPDATE) {
                uiControllerFinalSteps(STEP_FINISH);
            }
        } else if (newLog.contains("libproot.so --help") || newLog.contains("/bin/sh: can't fork:")) {
            isLibProotError = true;
        } else if (newLog.contains("not complete: /root/setup.tar.gz")) {
            aria2Error = true;
        } else if (newLog.contains("temporary error")) {
            isServerError = true;
        }

        if (newLog.contains("Starting setup...")) {
            progressText = "5% | ";
        } else if (newLog.contains("fetch http")) {
            progressText = "10% | ";
        } else if (newLog.contains("Installing packages...")) {
            progressText = "20% | ";
        } else if (newLog.contains("(50/")) {
            progressText = "25% | ";
        } else if (newLog.contains("100/")) {
            progressText = "30% | ";
        } else if (newLog.contains("150/")) {
            progressText = "35% | ";
        } else if (newLog.contains("200/")) {
            progressText = "40% | ";
        } else if (newLog.contains("250/")) {
            progressText = "50% | ";
        } else if (newLog.contains("300/")) {
            progressText = "60% | ";
        } else if (newLog.contains("325/")) {
            progressText = "65% | ";
        } else if (newLog.contains("350/")) {
            progressText = "68% | ";
        } else if (newLog.contains("375/")) {
            progressText = "69% | ";
        } else if (newLog.contains("Downloading Qemu...") || newLog.contains("tar -xzvf ")) {
            progressText = "70% | ";
        } else if (newLog.contains("Installing Qemu...")) {
            progressText = "75% | ";
        } else if (newLog.contains("qemu-system")) {
            progressText = "80% | ";
        } else if (newLog.contains("Just a sec...")) {
            progressText = "95% | ";
        }

        binding.tvLastestCommandResult.setText(progressText + newLog);
    }

    private void selectMirror() {
        VMCreatorSelector.showDialog(this, mirrorList, MainSettingsManager.getSelectedMirror(this), ((position, name, value) -> {
            selectedMirrorCommand = value.toString();
            selectedMirrorLocation = name;
            MainSettingsManager.setSelectedMirror(SetupWizard2Activity.this, position);
        }), getString(R.string.mirrors));
    }

    public String getPath(Uri uri) {
        return FileUtils.getPath(this, uri);
    }
}