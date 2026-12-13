package hey.bread.vm.creator;

import hey.bread.vm.utils.UIUtils;

import static android.os.Build.VERSION.SDK_INT;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.app.AppChecker;
import com.anbui.elephant.database.DataCoordinationCenter;
import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.file.FormatManager;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.FileFinder;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.ImageUtils;
import com.anbui.elephant.utils.PackageUtils;
import com.anbui.elephant.utils.TextUtils;
import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.anbui.elephant.utils.hardware.CpuUtils;
import com.anbui.elephant.utils.ui.WindowUtils;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.creator.configs.ListManager;
import hey.bread.vm.creator.editor.AccelerationConfigsDialog;
import hey.bread.vm.creator.editor.AdvancedConfigsDialog;
import hey.bread.vm.creator.editor.BoardConfigsDialog;
import hey.bread.vm.creator.editor.GraphicsConfigsDialog;
import hey.bread.vm.creator.editor.InputDevicesConfigsDialog;
import hey.bread.vm.creator.editor.NetworkConfigsDialog;
import hey.bread.vm.creator.editor.SoundConfigsDialog;
import hey.bread.vm.creator.utils.CreatorUtils;
import hey.bread.vm.creator.editor.FirmwareConfigsDialog;
import hey.bread.vm.creator.editor.StorageConfigsDialog;
import hey.bread.vm.creator.utils.ImExporter;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.manager.UniversalActions;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.param.ParamManager;
import hey.bread.vm.store.RomInfo;
import hey.bread.vm.SplashActivity;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.databinding.ActivityVmCreatorBinding;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.ClipboardUltils;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.IntentUtils;
import hey.bread.vm.utils.JSONUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import hey.bread.vm.utils.PermissionUtils;
import com.anbui.elephant.proot.ProotRunner;

public class VMCreatorActivity extends AppCompatActivity {

    private final String TAG = "VMCreatorActivity";
    private ActivityVmCreatorBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    public String previousName = "";
    public boolean addromnowdone = false;
    private boolean created = false;
    boolean modify;
    private boolean isProcessingFile = false;
    public static DataItem current = new DataItem();
    private String thumbnailPath = "";
    private String vmID = DatabaseCenter.generateId();

    private CreatorUtils utils;

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.add_file) {
            try {
                if (new FilePickerSettingsData(this).enable()) {
                    FilePickerDialog filePickerDialog = new FilePickerDialog();
                    filePickerDialog.pick(this, FilePickerDialog.TYPE_FILE, (this::handleAddFile));
                } else {
                    filePicker.launch("*/*");
                }
            } catch (Exception e) {
                IntentUtils.showErrorDialog(this);
            }
            return true;
        } else if (id == R.id.show_in_folder) {
            if (new FilePickerSettingsData(this).enable()) {
                FilePickerDialog filePickerDialog = new FilePickerDialog();
                filePickerDialog.setHomeName(current.getName());
                filePickerDialog.setLockHome(true);
                filePickerDialog.browse(this, VmFileManager.getPath(vmID));
            } else {
                FileUtils.openFolder(this, VmFileManager.getPath(vmID));
            }
            return true;
        } else {
            return super.onOptionsItemSelected(item);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.vm_creator_toolbar_menu, menu);
        return true;
    }

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivityVmCreatorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);

        WindowInsetsUtils.setOnApplyListener(binding.main);

        binding.collapsingToolbarLayout.setSubtitle(MainSettingsManager.getArch(this));

        binding.btnCreate.setOnClickListener(v -> startCreateVM());

        TextWatcher afterTextChangedListener = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // ignore
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

                if (!thumbnailPath.isEmpty())
                    return;

                binding.ivIcon.setImageResource(UIUtils.getDefaultThumbnail(Objects.requireNonNull(binding.title.getText()).toString()));
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        };
        binding.title.addTextChangedListener(afterTextChangedListener);

        binding.ivIcon.setOnClickListener(v -> {
            if (tempThumbnailFile == null && (thumbnailPath.isEmpty() || !IOFileUtils.exists(thumbnailPath))) {
                thumbnailPicker.launch("image/*");
            } else {
                new AlertDialog()
                        .setIcon(R.drawable.photo_24px)
                        .setTitle(R.string.change_thumbnail)
                        .setMessage(R.string.do_you_want_to_change_or_remove)
                        .setOnPositiveButtonClicked(R.string.change, () -> thumbnailPicker.launch("image/*"))
                        .setOnNegativeButtonClicked(R.string.remove, () -> {
                            tempThumbnailFile = null;
                            thumbnailPath = "";
                            binding.ivAddThubnail.setImageResource(R.drawable.add_24px);
                            binding.ivIcon.setImageResource(UIUtils.getDefaultThumbnail(Objects.requireNonNull(binding.title.getText()).toString()));

                            if (IOFileUtils.exists(VmFileManager.getThumbnail(vmID))) utils.markDelete(VmFileManager.getThumbnail(vmID));
                        })
                        .showDialog(this);
            }
        });

        binding.lineardisclaimer.setOnClickListener(v -> {
            AlertDialog dialog = new AlertDialog()
                    .setIcon(R.drawable.verified_user_24px)
                    .setTitle(R.string.dont_miss_out)
                    .setMessage(R.string.disclaimer_when_using_rom)
                    .setOnPositiveButtonClicked(R.string.i_agree);
            dialog.setCancelable(false);
            dialog.showDialog(this);
        });

        binding.lnBoard.setOnClickListener(v -> {
            save();

            BoardConfigsDialog dialog = new BoardConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "board_configs_dialog");
        });

        binding.lnInputDevices.setOnClickListener(v -> {
            save();

            InputDevicesConfigsDialog dialog = new InputDevicesConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "input_devices_configs_dialog");
        });

        binding.lnStorage.setOnClickListener(v -> {
            save();

            StorageConfigsDialog dialog = new StorageConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "storage_configs_dialog");
        });

        binding.lnFirmware.setOnClickListener(v -> {
            save();

            FirmwareConfigsDialog dialog = new FirmwareConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "firmware_configs_dialog");
        });

        binding.lnGraphics.setOnClickListener(v -> {
            save();

            GraphicsConfigsDialog dialog = new GraphicsConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "graphics_configs_dialog");
        });

        binding.lnNetwork.setOnClickListener(v -> {
            save();

            NetworkConfigsDialog dialog = new NetworkConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "network_configs_dialog");
        });

        binding.lnSound.setOnClickListener(v -> {
            save();

            SoundConfigsDialog dialog = new SoundConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "sound_configs_dialog");
        });

        binding.lnAcceleration.setOnClickListener(v -> {
            save();

            AccelerationConfigsDialog dialog = new AccelerationConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "acceleration_configs_dialog");
        });

        binding.lnAdvanced.setOnClickListener(v -> {
            save();

            AdvancedConfigsDialog dialog = new AdvancedConfigsDialog();
            dialog.setConfigs(current);
            dialog.setOnDismiss(this::loadConfig);
            dialog.show(getSupportFragmentManager(), "advanced_configs_dialog");
        });

        DataItem waitingData = SDK_INT >= Build.VERSION_CODES.TIRAMISU ? getIntent().getSerializableExtra("data", DataItem.class) : (DataItem) getIntent().getSerializableExtra("data");
        if (waitingData != null) {
            modify = true;
            binding.collapsingToolbarLayout.setTitle(getString(R.string.edit));
            created = true;

            try {
                loadConfig(waitingData);
                stopCheckId = true;
            } catch (IllegalStateException e) {
                DialogUtils.oopsDialog(this, getString(R.string.an_error_occurred_while_loading_vm_configs), true);
            }

//            vmID = getIntent().getStringExtra("VMID");
//
//            if (vmID == null || vmID.isEmpty()) {
//                vmID = VMManager.idGenerator();
//            }

            previousName = current.getName();
        } else {
            checkVMID();
            stopCheckId = true;

            utils = new CreatorUtils(this, vmID);

            if (getIntent().hasExtra("addromnow")) {
                if (!getIntent().hasExtra("romextra") || Objects.requireNonNull(getIntent().getStringExtra("romextra")).isEmpty()) {
                    setDefault();
                } else {
                    current.setExtra(VmFileManager.textMarkToPath(this, vmID, Objects.requireNonNull(getIntent().getStringExtra("romextra"))));
                }

                if (getIntent().hasExtra("romname"))
                    binding.title.setText(getIntent().getStringExtra("romname"));

                if (getIntent().hasExtra("romicon") && !Objects.requireNonNull(getIntent().getStringExtra("romicon")).isEmpty()) {
                    handleThumbnail(Uri.parse(getIntent().getStringExtra("romicon")));
                }

                if (FormatManager.isRomFormat(Objects.requireNonNull(getIntent().getStringExtra("romfilename")))) {
                    importRom(
                            getIntent().hasExtra("romuri") ?
                                    Uri.parse(getIntent().getStringExtra("romuri")) :
                                    null, Objects.requireNonNull(getIntent().getStringExtra("rompath")),
                            Objects.requireNonNull(getIntent().getStringExtra("romfilename")));
                } else {
                    addromnowdone = true;
                    if (!Objects.requireNonNull(getIntent().getStringExtra("rompath")).isEmpty()) {
                        handleDiskFile(Uri.fromFile(new File((Objects.requireNonNull(getIntent().getStringExtra("rompath"))))), false);
                    }
                    if (!Objects.requireNonNull(getIntent().getStringExtra("addtodrive")).isEmpty()) {
                        current.setHd0(VmFileManager.getPath(vmID, getIntent().getStringExtra("romfilename")));
                    } else {
                        current.setHd0("");
                    }
                }

            } else if (getIntent().hasExtra("importcvbinow")) {
                setDefault();
                try {
                    if (new FilePickerSettingsData(this).enable()) {
                        FilePickerDialog filePickerDialog = new FilePickerDialog();
                        filePickerDialog.pick(this, FilePickerDialog.ROM_FILE, (path -> importRom(null, path, new File(path).getName())));
                    } else {
                        cvbiPicker.launch("*/*");
                    }
                } catch (Exception e) {
                    IntentUtils.showErrorDialog(this);
                }
            } else {
                setDefault();
                if (MainSettingsManager.autoCreateDisk(this)) {
                    if (createVMFolder(true)) {
                        ProotRunner prootRunner = new ProotRunner(this);
                        prootRunner.setShowProgressDialog(true);
                        prootRunner.execute("qemu-img create -f qcow2 " + VmFileManager.getPath(vmID, "disk.qcow2") + " 128G", new ProotRunner.ProotRunnerCallback() {
                            @Override
                            public void onRunning(String command, String newLine) {
                                // Nothing to do.
                            }

                            @Override
                            public void onFinished(String command, String log, int status) {
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    if (status == prootRunner.SUCCESS)
                                        current.setHd0(VmFileManager.getPath(vmID, "disk.qcow2"));
                                });
                            }

                            @Override
                            public void onError(String command, Exception exception) {
                                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(getApplicationContext(), getString(R.string.an_error_occurred_while_creating_the_virtual_drive), Toast.LENGTH_SHORT).show());

                            }
                        });
                    }
                } else {
                    current.setHd0("");
                }

            }
        }

        utils.removeTemp();

        checkCreateCommandConfig();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                onBack();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        PermissionUtils.storagepermission(this, true);
    }

    private void onBack() {
        if (isProcessingFile) return;

        if (!created && !modify) {
            new Thread(() -> VmFileManager.delete(this, vmID)).start();
        }
        modify = false;
        finish();
    }

    public void onDestroy() {
        if (!created && !modify) {
            new Thread(() -> VmFileManager.delete(this, vmID)).start();
        } else {
            new Thread(() -> {
                VmFileManager.unMarkAllPendingDelete(vmID);
                VmFileManager.removeAllPendingAddMarkFiles(vmID);
            }).start();
        }

        modify = false;
        new Thread(() -> VmFileManager.removeTemp(getApplicationContext(), vmID)).start();

        super.onDestroy();
    }

    private final ActivityResultLauncher<String> thumbnailPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                handleThumbnail(uri);
            });


    private final ActivityResultLauncher<String> cvbiPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) {
                    finish();
                    return;
                }

                executor.execute(() -> {
                    String filePath;
                    try {
                        File selectedFilePath = new File(getPath(uri));
                        filePath = selectedFilePath.getAbsolutePath();
                    } catch (Exception e) {
                        filePath = "";
                    }

                    String finalFilePath = filePath;
                    runOnUiThread(() -> importRom(uri, finalFilePath, IOFileUtils.getName(this, uri)));
                });
            });

    @SuppressLint("SetTextI18n")
    private final ActivityResultLauncher<String> filePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null)
                    return;

                handleAddFile(uri);
            });

    public void handleAddFile(Object path) {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.show();
        isProcessingFile = true;

        if (path instanceof Uri uri) {
            executor.execute(() -> {
                try {
                    String filePath = utils.copyToTemp(uri);

                    runOnUiThread(() -> new AlertDialog()
                            .setIcon(R.drawable.check_24px)
                            .setTitle(R.string.file_added)
                            .setMessage(filePath)
                            .setOnPositiveButtonClicked(R.string.copy_full_path, () -> ClipboardUltils.copyToClipboard(this, filePath))
                            .setOnNegativeButtonClicked(R.string.close)
                            .showDialog(this));
                } catch (Exception e) {
                    runOnUiThread(() -> DialogUtils.oopsDialog(this, getString(R.string.adding_file_failed_content)));
                    Log.e(TAG, "filePicker: " + e.getMessage());
                } finally {
                    isProcessingFile = false;
                    runOnUiThread(progressDialog::reset);
                }
            });
        } else {
            executor.execute(() -> {
                String finalPath = utils.copyToTemp(path.toString());
                runOnUiThread(() -> {
                    if (finalPath != null) {
                        new AlertDialog()
                                .setIcon(R.drawable.check_24px)
                                .setTitle(R.string.file_added)
                                .setMessage(finalPath)
                                .setOnPositiveButtonClicked(R.string.copy_full_path, () -> ClipboardUltils.copyToClipboard(this, finalPath))
                                .setOnNegativeButtonClicked(R.string.close)
                                .showDialog(this);
                    } else {
                        DialogUtils.oopsDialog(this, getString(R.string.adding_file_failed_content));
                    }

                    isProcessingFile = false;
                    progressDialog.reset();
                });
            });
        }
    }

    private void loadConfig(DataItem vmConfig) {
        if (vmConfig != null) current = vmConfig;
        if (binding != null && current != null) {
            if (!current.getId().isEmpty()) {
                vmID = current.getId();
                checkVMID();
            }

            utils = new CreatorUtils(this, vmID);

            if (current.getArch() != null) {
                UniversalActions.setArch(current.getArch(), this);
                binding.collapsingToolbarLayout.setSubtitle(MainSettingsManager.getArch(this));
            }

            if (current.getName() != null) {
                binding.title.setText(current.getName());
            }

            ArrayList<HashMap<String, Object>> listCpuCores = ListManager.cores(MainSettingsManager.getArch(this));
            if (current.getCores() >= listCpuCores.size())
                current.setCores(listCpuCores.size() - 1);

            if (current.getThumbnail() != null && !current.getThumbnail().isEmpty()) {
                thumbnailPath = (current.getThumbnail().contains("/") ? current.getThumbnail() : VmFileManager.getPath(vmID, current.getThumbnail()));
            } else {
                thumbnailPath = "";
            }

            updateThumbnailViewer(tempThumbnailFile != null ? tempThumbnailFile : thumbnailPath);

            if (current.getHd0() != null && !current.getHd0().isEmpty())
                current.setHd0(current.getHd0().contains("/") ? current.getHd0() : VmFileManager.getPath(vmID, current.getHd0()));

            if (current.getHd1() != null && !current.getHd1().isEmpty())
                current.setHd1(current.getHd1().contains("/") ? current.getHd1() : VmFileManager.getPath(vmID, current.getHd1()));


            if (current.getCdrom0() != null && !current.getCdrom0().isEmpty())
                current.setCdrom0(current.getCdrom0().contains("/") ? current.getCdrom0() : VmFileManager.getPath(vmID, current.getCdrom0()));

            if (current.getCdrom1() != null && !current.getCdrom1().isEmpty())
                current.setCdrom1(current.getCdrom1().contains("/") ? current.getCdrom1() : VmFileManager.getPath(vmID, current.getCdrom1()));


            if (current.getFda() != null && !current.getFda().isEmpty())
                current.setFda(current.getFda().contains("/") ? current.getFda() : VmFileManager.getPath(vmID, current.getFda()));

            if (current.getFdb() != null && !current.getFdb().isEmpty())
                current.setFdb(current.getFdb().contains("/") ? current.getFdb() : VmFileManager.getPath(vmID, current.getFdb()));
        }
    }

    private void setDefault() {
        current = new DataItem();

        binding.title.setText(getString(R.string.new_vm));

        String currentArch = MainSettingsManager.getArch(this);

        switch (currentArch) {
            case MainSettingsManager.X86_64_ARCH ->
                    current.setCores(Math.min(1, VMCreatorSelector.getCpuCorePosition(new CpuUtils().getCpuCores() - 1)));
            case MainSettingsManager.ARM64_ARCH -> {
                current.setCores(Math.min(2, VMCreatorSelector.getCpuCorePosition(new CpuUtils().getCpuCores() - 1)));
                current.setNvirt(true);
            }
            case MainSettingsManager.PPC_ARCH -> current.setCores(0);
        }

        current.setMemory(512);

        // Force the display output from the graphic card to take priority over the monitor when using ARM64.
        current.setGraphicCard(currentArch.equals(MainSettingsManager.ARM64_ARCH) ? 2 : 1); // Standard VGA : Default

        current.setNetworkCard(3); // Intel E1000 (82540EM)

        // ENSONIQ AudioPCI ES1370 : Intel HD Audio Controller (ich6)
        current.setSoundCard(currentArch.equals(MainSettingsManager.PPC_ARCH) ? 5 : 2);

        if (currentArch.equals(MainSettingsManager.X86_64_ARCH) || currentArch.equals(MainSettingsManager.I386_ARCH)) {
            // Default
            current.setUsbController(1);
        } else if (currentArch.equals(MainSettingsManager.ARM64_ARCH)) {
            // QEMU XHCI
            current.setUsbController(3);
            // USB tablet
            current.setMouse(2);
            // USB keyboard
            current.setKeyboard(1);
        }

        // TCG (multi-threaded) : TCG (single-threaded)
        current.setAccel(DeviceUtils.is64bit() ? 2 : 1);
    }

    boolean stopCheckId;

    private void checkVMID() {
        if (stopCheckId) return;

        while (vmID.isEmpty() || (!modify && VmFileManager.isInUse(vmID))) {
            vmID = DatabaseCenter.generateId();
            Log.d(TAG, "Changed to ID:" + vmID);
        }
    }

    private boolean createVMFolder(boolean isShowDialog) {
        File romDir = new File(VmFileManager.quickGetPath(vmID));
        if (!romDir.exists()) {
            if (!romDir.mkdirs()) {
                if (isShowDialog) DialogUtils.oopsDialog(this, getResources().getString(R.string.unable_to_create_the_directory_to_create_the_vm));
                return false;
            }
        }
        return true;
    }

    private void startCreateVM() {
        save();

        if (current.getName().isEmpty()) {
            DialogUtils.oopsDialog(this, getString(R.string.need_set_name));
        } else {
            String _contentDialog = "";
//            if (current.extra.isEmpty()) {
//                _contentDialog = getResources().getString(R.string.qemu_params_is_empty);
//            }

            if (isAllDriveEmpty() && !ParamManager.hasADrive(current.getExtra())) {
//                if (!_contentDialog.isEmpty()) {
//                    _contentDialog += "\n\n";
//                }
                _contentDialog += getResources().getString(R.string.you_have_not_added_any_storage_devices);
            }

            if (current.getGraphicCard() == 0 && !ParamManager.hasVga(current.getExtra())) {
                if (!_contentDialog.isEmpty()) _contentDialog += "\n\n";
                _contentDialog += getResources().getString(R.string.no_graphics_card_is_attached_content);
            }

            if (_contentDialog.isEmpty()) {
                createNewVM();
            } else {
                new AlertDialog()
                        .setIcon(R.drawable.warning_48px)
                        .setTitle(R.string.problem_has_been_detected)
                        .setMessage(_contentDialog)
                        .setOnPositiveButtonClicked(R.string.continuetext, this::createNewVM)
                        .setOnNegativeButtonClicked(R.string.cancel)
                        .showDialog(this);
            }
        }
    }

    private void createNewVM() {
        if (!DatabaseCenter.check(this, true)) return;

        if (!IOFileUtils.writeString(VmFileManager.getConfigFile(current.getId()), new Gson().toJson(current))) {
            DialogUtils.oopsDialog(this, getString(R.string.unable_to_save_please_try_again_later));
            return;
        }

        if (modify ? !DataCoordinationCenter.edit(MainConfigs.currentBranch, current) : !DataCoordinationCenter.add(MainConfigs.currentBranch, current)) {
            DialogUtils.oopsDialog(this, getString(R.string.unable_to_save_please_try_again_later));
            return;
        }

        // Clean up the old rom-data.json after import and save.
        if (IOFileUtils.exists(VmFileManager.getOldConfigFile(current.getId())))
            IOFileUtils.move(VmFileManager.getOldConfigFile(current.getId()), VmFileManager.quickGetPath(current.getId(), VmFileManager.CONFIG_FILE_NAME));

        created = true;

        if (getIntent().hasExtra("addromnow")) {
            RomInfo.isFinishNow = true;
            MainActivity.isOpenHome = true;
        }

        if (modify) MainConfigs.refreshVmIds.add(current.getId());

        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.show();

        new Thread(() -> {
            utils.moveAllFromTemp();
            VmFileManager.unMarkAllPendingAdd(vmID);
            VmFileManager.removeAllPendingDeleteMarkFiles(vmID);

            runOnUiThread(() -> {
                progressDialog.reset();
                if (!MainActivity.isActivate) {
                    startActivity(new Intent(this, SplashActivity.class));
                } else {
                    Intent intent = new Intent();
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    intent.setClass(this, MainActivity.class);
                    startActivity(intent);
                }

                finish();
            });
        }).start();
    }

    private void save() {
        current.setId(vmID);
        current.setArch(MainSettingsManager.getArch(this));

        current.setName(Objects.requireNonNull(binding.title.getText()).toString());
        current.setThumbnail(thumbnailPath);

        // Place it here so that it remains functional even when the rom is imported.
        current.setExtra(current.getExtra().trim().replace("\n", " "));
    }

    String tempThumbnailFile;

    private void handleThumbnail(Uri uri) {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.show();

        executor.execute(() -> {
            try {
                isProcessingFile = true;

                if (IOFileUtils.exists(VmFileManager.getThumbnail(vmID)))
                    VmFileManager.markPendingDelete(VmFileManager.getThumbnail(vmID));

                tempThumbnailFile = utils.getTempPath(VmFileManager.THUMBNAIL_FILE_NAME);

                ImageUtils.convertToPngForThumbnail(this, uri, tempThumbnailFile);

                thumbnailPath = VmFileManager.getThumbnail(vmID);
                runOnUiThread(() -> updateThumbnailViewer(tempThumbnailFile));
            } catch (Exception e) {
                runOnUiThread(() -> DialogUtils.oopsDialog(this, getString(R.string.unable_to_process_thumbnail_content)));
            } finally {
                isProcessingFile = false;
                runOnUiThread(progressDialog::reset);
            }
        });
    }

    private void updateThumbnailViewer(String path) {
        if (isFinishing() || isDestroyed()) return;

        if (!thumbnailPath.isEmpty() || !path.isEmpty()) {
            binding.ivAddThubnail.setImageResource(R.drawable.edit_24px);
            File imgFile = new File(path.isEmpty() ? thumbnailPath : path);

            if (imgFile.exists()) {
                Glide.with(this)
                        .load(imgFile)
                        .signature(new ObjectKey(imgFile.lastModified()))
                        .placeholder(R.drawable.default_vm_thumbnail)
                        .error(R.drawable.default_vm_thumbnail)
                        .into(binding.ivIcon);
            } else {
                binding.ivAddThubnail.setImageResource(R.drawable.add_24px);
                binding.ivIcon.setImageResource(UIUtils.getDefaultThumbnail(Objects.requireNonNull(binding.title.getText()).toString()));
            }
        } else {
            binding.ivAddThubnail.setImageResource(R.drawable.add_24px);
        }
    }

    private void handleDiskFile(Uri _content_describer, boolean _addtodrive) {
        ProgressDialog progressDialog1 = new ProgressDialog(this);
        progressDialog1.show();
        new Thread(() -> {
            if (FileUtils.isValidFilePath(this, FileUtils.getPath(this, _content_describer), false)) {
                File selectedFilePath = new File(getPath(_content_describer));
                runOnUiThread(() -> {
                    progressDialog1.reset();

                    if (FormatManager.isHardDriveFileFormat(selectedFilePath.getName())) {
                        startHandleHardDriveFile(_content_describer, _addtodrive);
                    } else {
                        new AlertDialog()
                                .setIcon(R.drawable.hard_drive_24px)
                                .setTitle(R.string.problem_has_been_detected)
                                .setMessage(R.string.file_format_is_not_supported_hard_drive)
                                .setOnPositiveButtonClicked(R.string.continuetext, () -> startHandleHardDriveFile(_content_describer, _addtodrive))
                                .setOnNegativeButtonClicked(R.string.cancel)
                                .showDialog(this);
                    }
                });
            } else {
                runOnUiThread(() -> startHandleHardDriveFile(_content_describer, _addtodrive));
            }
        }).start();
    }

    @SuppressLint("SetTextI18n")
    private void startHandleHardDriveFile(Uri _content_describer, boolean _addtodrive) {
        if (MainSettingsManager.copyFile(this)) {

            if (isFinishing() || isDestroyed() || !createVMFolder(true)) return;
            ProgressDialog progressDialog = new ProgressDialog(this);
            progressDialog.show();

            executor.execute(() -> {
                try {
                    String _filename = IOFileUtils.getName(this, _content_describer);
                    if (_filename == null || _filename.isEmpty()) {
                        _filename = String.valueOf(System.currentTimeMillis());
                    }

                    String path = utils.copyToTemp(_content_describer);

                    String final_filename = _filename;
                    runOnUiThread(() -> {
                        if ((isFinishing() || isDestroyed())) {
                            if (!vmID.isEmpty())
                                IOFileUtils.delete(new File(VmFileManager.getPath(vmID, final_filename)));
                            return;
                        }
                        if (_addtodrive) {
                            current.setHd0(path);
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> DialogUtils.oopsDialog(this, getString(R.string.unable_to_copy_hard_drive_file_content)));
                } finally {
                    runOnUiThread(progressDialog::reset);
                }
            });
        } else {
            ProgressDialog progressDialog1 = new ProgressDialog(this);
            progressDialog1.show();
            new Thread(() -> {
                String path = getPath(_content_describer);
                runOnUiThread(() -> {
                    progressDialog1.reset();

                    if (!FileUtils.isValidFilePath(this, path, false)) {
                        DialogUtils.oopsDialog(this, getString(R.string.invalid_file_path_content));
                    } else {
                        current.setHd0(path);
                    }
                });
            }).start();
        }
    }

    @SuppressLint("SetTextI18n")
    private void importRom(Uri fileUri, String filePath, String fileName) {
        if (isFinishing() || isDestroyed()) return;

        // fileName is always present (it comes from the picker/URI), while
        // filePath can legitimately be empty when the file lives on a
        // content provider - exactly the case the URI import path exists
        // for. So the extension must be checked against fileName, which
        // also covers the .cvbi.zip bundle form.
        if (!FormatManager.isRomFormat(fileName)) {
            new AlertDialog()
                    .setIcon(R.drawable.error_96px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(R.string.format_not_supported_please_select_file_with_format_cvbi)
                    .setOnPositiveButtonClicked(R.string.ok)
                    .setOnDismiss(getIntent().hasExtra("addromnow") ? this::finish : null)
                    .showDialog(this);
            return;
        }

        boolean isUseUri;

        if (filePath.isEmpty() || !IOFileUtils.exists(filePath)) {
            if (fileUri != null && !fileUri.toString().isEmpty()) {
                isUseUri = true;
            } else {
                new AlertDialog()
                        .setIcon(R.drawable.error_96px)
                        .setTitle(R.string.problem_has_been_detected)
                        .setMessage(R.string.error_CR_CVBI1)
                        .setOnPositiveButtonClicked(R.string.ok)
                        .setOnDismiss(getIntent().hasExtra("addromnow") ? this::finish : null)
                        .showDialog(this);
                return;
            }
        } else {
            isUseUri = false;
        }

        if (!createVMFolder(false)) {
            DialogUtils.oopsDialog(this, getString(R.string.unable_to_cvbi_file_vm_dir_content));
            return;
        }

        isProcessingFile = true;

        Log.i(TAG, "importRom: Extracting with " + (isUseUri ? "uri" : "path") + " from " + filePath + " to " + VmFileManager.quickGetPath(vmID));

        ImExporter importer = new ImExporter(this, vmID);
        importer.startImport((isUseUri ? fileUri : filePath), new ImExporter.ImporterCallback() {
            @Override
            public void onCompleted() {
                afterExtractCVBIFile(fileName);
            }

            @Override
            public void onCanceled() {
                VMCreatorActivity.this.finish();
            }

            @Override
            public void onError(Exception exception) {
                runOnUiThread(() -> DialogUtils.oopsDialog(VMCreatorActivity.this, getString(R.string.could_not_process_cvbi_file_content) + "\n\n" + exception.getMessage()));
            }
        });
    }

    @SuppressLint("SetTextI18n")
    private void afterExtractCVBIFile(String _filename) {
        isProcessingFile = false;
        binding.ivIcon.setEnabled(true);
        try {
            if (!VmFileManager.isConfigFileExists(vmID)) {
                String _getDiskFile = FileFinder.quickDiskFile(VmFileManager.getPath(vmID));
                if (_getDiskFile != null) {
                    //Error code: CR_CVBI2
                    if (getIntent().hasExtra("addromnow") && !addromnowdone) {
                        addromnowdone = true;
                        if (Objects.requireNonNull(getIntent().getStringExtra("romextra")).isEmpty()) {
                            setDefault();
                            current.setHd0(_getDiskFile);
                        } else {
                            if (Objects.requireNonNull(getIntent().getStringExtra("romextra")).contains(Objects.requireNonNull(getIntent().getStringExtra("finalromfilename")))) {
                                current.setExtra(Objects.requireNonNull(getIntent().getStringExtra("romextra")).replaceAll(Objects.requireNonNull(getIntent().getStringExtra("finalromfilename")), "\"" + _getDiskFile + "\""));
                            } else {
                                current.setHd0(_getDiskFile);
                                current.setExtra(VmFileManager.textMarkToPath(this, vmID, Objects.requireNonNull(getIntent().getStringExtra("romextra"))));
                            }
                        }

                        binding.title.setText(getIntent().getStringExtra("romname"));

                        if (getIntent().hasExtra("romicon") && !Objects.requireNonNull(getIntent().getStringExtra("romicon")).isEmpty()) {
                            handleThumbnail(Uri.parse(getIntent().getStringExtra("romicon")));
                        }
                    } else {
                        if (current.getExtra().isEmpty()) setDefault();
                        if (Objects.requireNonNull(binding.title.getText()).toString().isEmpty() || binding.title.getText().toString().equals("New VM")) {
                            binding.title.setText(_filename.replace(".cvbi", ""));
                        }
                        current.setHd0(_getDiskFile);
                        UniversalActions.setArch("", this);
                    }

                    DialogUtils.oopsDialog(this, getResources().getString(R.string.error_CR_CVBI2));
                } else {
                    //Error code: CR_CVBI3
                    if (getIntent().hasExtra("addromnow")) {
                        new AlertDialog()
                                .setIcon(R.drawable.error_96px)
                                .setTitle(R.string.oops)
                                .setMessage(R.string.error_CR_CVBI3)
                                .setOnPositiveButtonClicked(R.string.ok)
                                .setOnDismiss(this::finish)
                                .showDialog(this);
                    } else {
                        DialogUtils.oopsDialog(this, getResources().getString(R.string.error_CR_CVBI3));
                    }
                }
            } else {
                if (!JSONUtils.isValidFromFile(VmFileManager.getConfigFile(vmID))) {
                    DialogUtils.oopsDialog(this, getResources().getString(R.string.error_CR_CVBI4));
                    return;
                }

                try {
                    DataItem newConfigs = new Gson().fromJson(IOFileUtils.read(VmFileManager.getConfigFile(vmID)), DataItem.class);

                    if (newConfigs == null) {
                        DialogUtils.oopsDialog(this, getResources().getString(R.string.error_CR_CVBI4));
                        return;
                    }

                    newConfigs.setExtra(VmFileManager.textMarkToPath(this, vmID, newConfigs.getExtra()));
                    loadConfig(newConfigs);
                    stopCheckId = true;
                } catch (JsonSyntaxException e) {
                    DialogUtils.oopsDialog(this, getResources().getString(R.string.error_CR_CVBI4));
                    return;
                }

                JSONObject jObj = new JSONObject(Objects.requireNonNull(IOFileUtils.read(VmFileManager.getConfigFile(vmID))));

                // It is not used due to security concerns, and there have been virtually no situations requiring it.
//                if (jObj.has("vmID")) {
//                    if (!jObj.isNull("vmID")) {
//                        if (!jObj.getString("vmID").isEmpty()) {
//                            FileUtils.move(VmFileManager.getConfigFile(vmID), VmFileManager.getConfigFile(jObj.getString("vmID")));
//                            vmID = jObj.getString("vmID");
//                        }
//                    }
//                }

                //It can be deleted because there are few users of the old version.
                if (!_filename.replace(".cvbi", "").isEmpty())
                    IOFileUtils.move(AppConfig.vmFolder + _filename.replace(".cvbi", ""), VmFileManager.getPath(vmID));

                if (!jObj.has("versioncode")) {
                    new AlertDialog()
                            .setIcon(R.drawable.warning_24px)
                            .setTitle(R.string.problem_has_been_detected)
                            .setMessage(R.string.this_rom_may_not_be_compatible)
                            .setOnPositiveButtonClicked(R.string.ok)
                            .showDialog(this);
                } else if (!jObj.isNull("versioncode") && TextUtils.isNumberOnly(jObj.getString("versioncode"))) {
                    // Compatible with older roms to avoid issues where a graphics card is missing.
                    if (jObj.isNull("breadVersionCode") && Integer.parseInt(jObj.getString("versioncode")) < 155)
                        current.setGraphicCard(ParamManager.hasVga(current.getExtra()) ? 1 : 2);
                }

                if (jObj.has("author") && !jObj.isNull("author") && jObj.has("desc") && !jObj.isNull("desc")) {
                    new AlertDialog()
                            .setIcon(R.drawable.info_24px)
                            .setTitle(getString(R.string.from) + " " + jObj.getString("author"))
                            .setMessage(jObj.getString("desc"))
                            .setOnPositiveButtonClicked(R.string.ok)
                            .setHtml(true)
                            .showDialog(this);
                }
            }
        } catch (JSONException e) {
            Log.e(TAG, "afterExtractCVBIFile: " + e.getMessage());
        }

        if (VmFileManager.isCreateCommandConfigFileExists(vmID)) {
            String rawParamNotebookConfig = IOFileUtils.read(VmFileManager.getCreateCommandConfigFile(vmID));
            if (rawParamNotebookConfig != null && !rawParamNotebookConfig.isEmpty()) {
                IOFileUtils.writeString(VmFileManager.getCreateCommandConfigFile(vmID), VmFileManager.textMarkToPath(this, vmID, rawParamNotebookConfig));
                checkCreateCommandConfig();
            }
        }

        if (VmFileManager.isSnapshotShExists(vmID)) {
            String snapshotParams = IOFileUtils.read(VmFileManager.getSnapshotSh(vmID));
            if (snapshotParams == null || snapshotParams.isEmpty()) return;
            IOFileUtils.writeString(VmFileManager.getSnapshotSh(vmID), VmFileManager.textMarkToPath(this, vmID, snapshotParams));
        }
    }

    public String getPath(Uri uri) {
        return FileUtils.getPath(this, uri);
    }

    private boolean isAllDriveEmpty() {
        return (current.getHd0().isEmpty() &&
                current.getHd1().isEmpty() &&
                current.getCdrom0().isEmpty() &&
                current.getCdrom1().isEmpty() &&
                current.getFda().isEmpty() &&
                current.getFdb().isEmpty());
    }

    private void checkCreateCommandConfig() {
        if (!AppChecker.isParamNoteBook(this) || PackageUtils.versionCode(this, "com.anbui.cqcm.app") < 735 || !IOFileUtils.exists(VmFileManager.getCreateCommandConfigFile(vmID))) {
            binding.opencqcm.setVisibility(View.GONE);
        } else {
            binding.opencqcm.setOnClickListener(v -> {
                if (AppChecker.isParamNoteBook(this) && PackageUtils.versionCode(this, "com.anbui.cqcm.app") >= 735) {
                    Intent intentcqcm = new Intent();
                    intentcqcm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    intentcqcm.setComponent(new ComponentName("com.anbui.cqcm.app", "com.anbui.cqcm.app.DownloadActivity"));
                    intentcqcm.putExtra("content", IOFileUtils.read(VmFileManager.getCreateCommandConfigFile(vmID)));
                    intentcqcm.putExtra("vectrasVMId", vmID);
                    startActivity(intentcqcm);
                    finish();
                } else {
                    IntentUtils.openUrl(this, "https://play.google.com/store/apps/details?id=com.anbui.cqcm.app", true);
                }
            });
        }
    }
}
