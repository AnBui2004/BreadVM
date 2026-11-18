package hey.bread.vm.creator;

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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.app.AppChecker;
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
import hey.bread.vm.manager.database.IdManager;
import hey.bread.vm.manager.database.VmTree;
import hey.bread.vm.store.RomInfo;
import hey.bread.vm.SplashActivity;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.databinding.ActivityVmCreatorBinding;
import hey.bread.vm.databinding.DialogProgressStyleBinding;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.ClipboardUltils;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.IntentUtils;
import hey.bread.vm.utils.JSONUtils;
import hey.bread.vm.utils.ProgressDialog;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import hey.bread.vm.utils.PermissionUtils;
import hey.bread.terminal.Terminal2;

public class VMCreatorActivity extends AppCompatActivity {

    private final String TAG = "VMCreatorActivity";
    private ActivityVmCreatorBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private DialogProgressStyleBinding dialogProgressStyleBinding;
    private AlertDialog progressDialog;
    public String previousName = "";
    public boolean addromnowdone = false;
    private boolean created = false;
    boolean modify;
    private boolean isProcessingFile = false;
    public static DataMainRoms current = new DataMainRoms();
    private String thumbnailPath = "";
    private String vmID = IdManager.generateVmId();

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
                filePickerDialog.setHomeName(current.name);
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

        dialogProgressStyleBinding = DialogProgressStyleBinding.inflate(getLayoutInflater());
        progressDialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogProgressStyleBinding.getRoot())
                .setCancelable(false)
                .create();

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

                binding.ivIcon.setImageResource(VmTree.getDefaultThumbnail(Objects.requireNonNull(binding.title.getText()).toString()));
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        };
        binding.title.addTextChangedListener(afterTextChangedListener);

        binding.ivIcon.setOnClickListener(v -> {
            if (thumbnailPath.isEmpty() || !IOFileUtils.exists(thumbnailPath)) {
                thumbnailPicker.launch("image/*");
            } else {
                DialogUtils.twoDialog(this,
                        getString(R.string.change_thumbnail),
                        getString(R.string.do_you_want_to_change_or_remove),
                        getString(R.string.change), getString(R.string.remove),
                        true,
                        R.drawable.photo_24px,
                        true,
                        () -> thumbnailPicker.launch("image/*"),
                        () -> {
                            tempThumbnailFile = null;
                            thumbnailPath = "";
                            binding.ivAddThubnail.setImageResource(R.drawable.add_24px);
                            binding.ivIcon.setImageResource(VmTree.getDefaultThumbnail(Objects.requireNonNull(binding.title.getText()).toString()));

                            if (IOFileUtils.exists(VmFileManager.getThumbnail(vmID))) utils.markDelete(VmFileManager.getThumbnail(vmID));
                        }, null);
            }
        });

        binding.lineardisclaimer.setOnClickListener(v -> DialogUtils.oneDialog(this, getResources().getString(R.string.dont_miss_out), getResources().getString(R.string.disclaimer_when_using_rom), getResources().getString(R.string.i_agree), true, R.drawable.verified_user_24px, true, null, null));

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

        DataMainRoms waitingData = SDK_INT >= Build.VERSION_CODES.TIRAMISU ? getIntent().getSerializableExtra("data", DataMainRoms.class) : (DataMainRoms) getIntent().getSerializableExtra("data");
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

            previousName = current.name;
        } else {
            checkVMID();
            stopCheckId = true;

            utils = new CreatorUtils(this, vmID);

            if (getIntent().hasExtra("addromnow")) {
                if (!getIntent().hasExtra("romextra") || Objects.requireNonNull(getIntent().getStringExtra("romextra")).isEmpty()) {
                    setDefault();
                } else {
                    current.extra = VmFileManager.textMarkToPath(this, vmID, Objects.requireNonNull(getIntent().getStringExtra("romextra")));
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
                        current.hd0 =  VmFileManager.getPath(vmID, getIntent().getStringExtra("romfilename"));
                    } else {
                        current.hd0 = "";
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
                        Terminal2 terminal2 = new Terminal2(this);
                        terminal2.setShowProgressDialog(true);
                        terminal2.execute("qemu-img create -f qcow2 " + VmFileManager.getPath(vmID, "disk.qcow2") + " 128G", new Terminal2.Terminal2Callback() {
                            @Override
                            public void onRunning(String command, String newLine) {
                                // Nothing to do.
                            }

                            @Override
                            public void onFinished(String command, String log, int status) {
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    if (status == terminal2.SUCCESS)
                                        current.hd0 = VmFileManager.getPath(vmID, "disk.qcow2");
                                });
                            }

                            @Override
                            public void onError(String command, Exception exception) {
                                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(getApplicationContext(), getString(R.string.an_error_occurred_while_creating_the_virtual_drive), Toast.LENGTH_SHORT).show());

                            }
                        });
                    }
                } else {
                    current.hd0 = "";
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
                if (uri == null)
                    return;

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
        showProgressDialog(getString(R.string.copying_file));
        isProcessingFile = true;

        if (path instanceof Uri uri) {
            executor.execute(() -> {
                try {
                    String filePath = utils.copyToTemp(uri);

                    runOnUiThread(() -> DialogUtils.twoDialog(this,
                            getString(R.string.file_added),
                            filePath,
                            getString(R.string.copy_full_path),
                            getString(R.string.close),
                            true,
                            R.drawable.check_24px,
                            true,
                            () -> ClipboardUltils.copyToClipboard(this, filePath),
                            null,
                            null));
                } catch (Exception e) {
                    runOnUiThread(() -> DialogUtils.oneDialog(this,
                            getString(R.string.oops),
                            getString(R.string.adding_file_failed_content),
                            getString(R.string.ok),
                            true,
                            R.drawable.error_96px,
                            true,
                            null,
                            null));
                    Log.e(TAG, "filePicker: " + e.getMessage());
                } finally {
                    isProcessingFile = false;
                    runOnUiThread(() -> DialogUtils.safeDismiss(this, progressDialog));
                }
            });
        } else {
            executor.execute(() -> {
                String finalPath = utils.copyToTemp(path.toString());
                runOnUiThread(() -> {
                    if (finalPath != null) {
                        DialogUtils.twoDialog(this,
                                getString(R.string.file_added),
                                finalPath,
                                getString(R.string.copy_full_path),
                                getString(R.string.close),
                                true,
                                R.drawable.check_24px,
                                true,
                                () -> ClipboardUltils.copyToClipboard(this, finalPath),
                                null,
                                null);
                    } else {
                        DialogUtils.oneDialog(this,
                                getString(R.string.oops),
                                getString(R.string.adding_file_failed_content),
                                getString(R.string.ok),
                                true,
                                R.drawable.error_96px,
                                true,
                                null,
                                null);
                    }

                    isProcessingFile = false;
                    DialogUtils.safeDismiss(this, progressDialog);
                });
            });
        }
    }

    private void loadConfig(DataMainRoms vmConfig) {
        if (vmConfig != null) current = vmConfig;
        if (binding != null && current != null) {
            if (!current.id.isEmpty()) {
                vmID = current.id;
                checkVMID();
            }

            utils = new CreatorUtils(this, vmID);

            if (current.arch != null) {
                UniversalActions.setArch(current.arch, this);
                binding.collapsingToolbarLayout.setSubtitle(MainSettingsManager.getArch(this));
            }

            if (current.name != null) {
                binding.title.setText(current.name);
            }

            ArrayList<HashMap<String, Object>> listCpuCores = ListManager.cores(MainSettingsManager.getArch(this));
            if (current.cores >= listCpuCores.size())
                current.cores = listCpuCores.size() - 1;

            if (current.thumbnail != null && !current.thumbnail.isEmpty()) {
                thumbnailPath = (current.thumbnail.contains("/") ? current.thumbnail : VmFileManager.getPath(vmID, current.thumbnail));
            } else {
                thumbnailPath = "";
            }

            updateThumbnailViewer(tempThumbnailFile != null ? tempThumbnailFile : thumbnailPath);

            if (current.hd0 != null && !current.hd0.isEmpty())
                current.hd0 = (current.hd0.contains("/") ? current.hd0 : VmFileManager.getPath(vmID, current.hd0));

            if (current.hd1 != null && !current.hd1.isEmpty())
                current.hd1 = (current.hd1.contains("/") ? current.hd1 : VmFileManager.getPath(vmID, current.hd1));


            if (current.cdrom0 != null && !current.cdrom0.isEmpty())
                current.cdrom0 = (current.cdrom0.contains("/") ? current.cdrom0 : VmFileManager.getPath(vmID, current.cdrom0));

            if (current.cdrom1 != null && !current.cdrom1.isEmpty())
                current.cdrom1 = (current.cdrom1.contains("/") ? current.cdrom1 : VmFileManager.getPath(vmID, current.cdrom1));


            if (current.fda != null && !current.fda.isEmpty())
                current.fda = (current.fda.contains("/") ? current.fda : VmFileManager.getPath(vmID, current.fda));

            if (current.fdb != null && !current.fdb.isEmpty())
                current.fdb = (current.fdb.contains("/") ? current.fdb : VmFileManager.getPath(vmID, current.fdb));
        }
    }

    private void setDefault() {
        current = new DataMainRoms();

        binding.title.setText(getString(R.string.new_vm));

        String currentArch = MainSettingsManager.getArch(this);

        switch (currentArch) {
            case MainSettingsManager.X86_64_ARCH ->
                    current.cores = Math.min(1, VMCreatorSelector.getCpuCorePosition(new CpuUtils().getCpuCores() - 1));
            case MainSettingsManager.ARM64_ARCH -> {
                current.cores = Math.min(2, VMCreatorSelector.getCpuCorePosition(new CpuUtils().getCpuCores() - 1));
                current.nvirt = true;
            }
            case MainSettingsManager.PPC_ARCH -> current.cores = 0;
        }

        current.memory = 512;

        // Force the display output from the graphic card to take priority over the monitor when using ARM64.
        current.graphicCard = currentArch.equals(MainSettingsManager.ARM64_ARCH) ? 2 : 1; // Standard VGA : Default

        current.networkCard = 3; // Intel E1000 (82540EM)

        // ENSONIQ AudioPCI ES1370 : Intel HD Audio Controller (ich6)
        current.soundCard = currentArch.equals(MainSettingsManager.PPC_ARCH) ? 5 : 2;

        if (currentArch.equals(MainSettingsManager.X86_64_ARCH) || currentArch.equals(MainSettingsManager.I386_ARCH)) {
            // Default
            current.usbController = 1;
        } else if (currentArch.equals(MainSettingsManager.ARM64_ARCH)) {
            // QEMU XHCI
            current.usbController = 3;
            // USB tablet
            current.mouse = 2;
            // USB keyboard
            current.keyboard = 1;
        }

        // TCG (multi-threaded) : TCG (single-threaded)
        current.accel = DeviceUtils.is64bit() ? 2 : 1;
    }

    boolean stopCheckId;

    private void checkVMID() {
        if (stopCheckId) return;

        while (vmID.isEmpty() || (!modify && VmFileManager.isInUse(vmID))) {
            vmID = IdManager.generateVmId();
            Log.d(TAG, "Changed to ID:" + vmID);
        }
    }

    private boolean createVMFolder(boolean isShowDialog) {
        File romDir = new File(VmFileManager.quickGetPath(vmID));
        if (!romDir.exists()) {
            if (!romDir.mkdirs()) {
                if (isShowDialog) DialogUtils.oneDialog(this,
                        getResources().getString(R.string.oops),
                        getResources().getString(R.string.unable_to_create_the_directory_to_create_the_vm),
                        getResources().getString(R.string.ok),
                        true,
                        R.drawable.error_96px,
                        true,
                        getIntent().hasExtra("addromnow") ? this::finish : null,
                        getIntent().hasExtra("addromnow") ? this::finish : null
                );
                return false;
            }
        }
        return true;
    }

    private void startCreateVM() {
        save();

        if (current.name.isEmpty()) {
            DialogUtils.oneDialog(this, getString(R.string.oops), getString(R.string.need_set_name), getString(R.string.ok), true, R.drawable.error_96px, true, null, null);
        } else {
            String _contentDialog = "";
//            if (current.extra.isEmpty()) {
//                _contentDialog = getResources().getString(R.string.qemu_params_is_empty);
//            }

            if (isAllDriveEmpty() && !ParamManager.hasADrive(current.extra)) {
//                if (!_contentDialog.isEmpty()) {
//                    _contentDialog += "\n\n";
//                }
                _contentDialog += getResources().getString(R.string.you_have_not_added_any_storage_devices);
            }

            if (current.graphicCard == 0 && !ParamManager.hasVga(current.extra)) {
                if (!_contentDialog.isEmpty()) _contentDialog += "\n\n";
                _contentDialog += getResources().getString(R.string.no_graphics_card_is_attached_content);
            }

            if (_contentDialog.isEmpty()) {
                createNewVM();
            } else {
                DialogUtils.twoDialog(this, getString(R.string.problem_has_been_detected), _contentDialog, getString(R.string.continuetext), getString(R.string.cancel), true, R.drawable.warning_48px, true,
                        this::createNewVM, null, null);
            }
        }
    }

    private void createNewVM() {
        if (!DatabaseCenter.check(this, true)) return;

        if (modify ? !DatabaseCenter.edit(current) : !DatabaseCenter.add(current)) {
            DialogUtils.oneDialog(
                    this,
                    getString(R.string.oops),
                    getString(R.string.unable_to_save_please_try_again_later),
                    R.drawable.error_96px);
            return;
        }

        // Clean up the old rom-data.json after import and save.
        if (IOFileUtils.exists(VmFileManager.getOldConfigFile(current.id)))
            IOFileUtils.move(VmFileManager.getOldConfigFile(current.id), VmFileManager.quickGetPath(current.id, VmFileManager.CONFIG_FILE_NAME));

        created = true;

        if (getIntent().hasExtra("addromnow")) {
            RomInfo.isFinishNow = true;
            MainActivity.isOpenHome = true;
        }

        if (modify) MainConfigs.refreshVmIds.add(current.id);

        showProgressDialog(getString(R.string.just_a_sec));
        new Thread(() -> {
            utils.moveAllFromTemp();
            VmFileManager.unMarkAllPendingAdd(vmID);
            VmFileManager.removeAllPendingDeleteMarkFiles(vmID);

            runOnUiThread(() -> {
                DialogUtils.safeDismiss(this, progressDialog);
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
        current.id = vmID;
        current.arch = MainSettingsManager.getArch(this);

        current.name = Objects.requireNonNull(binding.title.getText()).toString();
        current.thumbnail = thumbnailPath;

        // Place it here so that it remains functional even when the rom is imported.
        current.extra = current.extra.trim().replace("\n", " ");
    }

    String tempThumbnailFile;

    private void handleThumbnail(Uri uri) {
        showProgressDialog(getString(R.string.just_a_sec));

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
                runOnUiThread(() -> DialogUtils.oneDialog(this,
                        getString(R.string.oops),
                        getString(R.string.unable_to_process_thumbnail_content),
                        getString(R.string.ok),
                        true,
                        R.drawable.warning_48px,
                        true,
                        null,
                        null));
            } finally {
                isProcessingFile = false;
                runOnUiThread(() -> DialogUtils.safeDismiss(this, progressDialog));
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
                binding.ivIcon.setImageResource(VmTree.getDefaultThumbnail(Objects.requireNonNull(binding.title.getText()).toString()));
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
                        DialogUtils.twoDialog(this, getString(R.string.problem_has_been_detected), getString(R.string.file_format_is_not_supported_hard_drive), getResources().getString(R.string.continuetext), getResources().getString(R.string.cancel), true, R.drawable.hard_drive_24px, true,
                                () -> startHandleHardDriveFile(_content_describer, _addtodrive), null, null);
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
            showProgressDialog(getString(R.string.copying_file));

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
                            current.hd0 = path;
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> DialogUtils.oneDialog(this,
                            getString(R.string.oops),
                            getString(R.string.unable_to_copy_hard_drive_file_content),
                            getString(R.string.ok),
                            true,
                            R.drawable.warning_48px,
                            true,
                            null,
                            null));
                } finally {
                    runOnUiThread(() -> DialogUtils.safeDismiss(this, progressDialog));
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
                        DialogUtils.oneDialog(this,
                                getString(R.string.problem_has_been_detected),
                                getString(R.string.invalid_file_path_content),
                                getString(R.string.ok),
                                true,
                                R.drawable.warning_48px,
                                true,
                                null,
                                null);
                    } else {
                        current.hd0 = path;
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
            DialogUtils.oneDialog(this,
                    getResources().getString(R.string.problem_has_been_detected),
                    getResources().getString(R.string.format_not_supported_please_select_file_with_format_cvbi),
                    getResources().getString(R.string.ok),
                    true,
                    R.drawable.error_96px,
                    true,
                    getIntent().hasExtra("addromnow") ? this::finish : null,
                    getIntent().hasExtra("addromnow") ? this::finish : null
            );
            return;
        }

        boolean isUseUri;

        if (filePath.isEmpty() || !IOFileUtils.exists(filePath)) {
            if (fileUri != null && !fileUri.toString().isEmpty()) {
                isUseUri = true;
            } else {
                DialogUtils.oneDialog(this,
                        getResources().getString(R.string.oops),
                        getResources().getString(R.string.error_CR_CVBI1),
                        getResources().getString(R.string.ok),
                        true,
                        R.drawable.error_96px,
                        true,
                        getIntent().hasExtra("addromnow") ? this::finish : null,
                        getIntent().hasExtra("addromnow") ? this::finish : null
                );
                return;
            }
        } else {
            isUseUri = false;
        }

        if (!createVMFolder(false)) {
            DialogUtils.oneDialog(this,
                    getString(R.string.oops),
                    getString(R.string.unable_to_cvbi_file_vm_dir_content),
                    getString(R.string.ok),
                    true,
                    R.drawable.warning_48px,
                    true,
                    null,
                    null);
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
                runOnUiThread(() -> DialogUtils.oneDialog(VMCreatorActivity.this,
                        getString(R.string.oops),
                        getString(R.string.could_not_process_cvbi_file_content) + "\n\n" + exception.getMessage(),
                        getString(R.string.ok),
                        true,
                        R.drawable.warning_48px,
                        true,
                        null,
                        null));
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
                            current.hd0 = _getDiskFile;
                        } else {
                            if (Objects.requireNonNull(getIntent().getStringExtra("romextra")).contains(Objects.requireNonNull(getIntent().getStringExtra("finalromfilename")))) {
                                current.extra = Objects.requireNonNull(getIntent().getStringExtra("romextra")).replaceAll(Objects.requireNonNull(getIntent().getStringExtra("finalromfilename")), "\"" + _getDiskFile + "\"");
                            } else {
                                current.hd0 = _getDiskFile;
                                current.extra = VmFileManager.textMarkToPath(this, vmID, Objects.requireNonNull(getIntent().getStringExtra("romextra")));
                            }
                        }

                        binding.title.setText(getIntent().getStringExtra("romname"));

                        if (getIntent().hasExtra("romicon") && !Objects.requireNonNull(getIntent().getStringExtra("romicon")).isEmpty()) {
                            handleThumbnail(Uri.parse(getIntent().getStringExtra("romicon")));
                        }
                    } else {
                        if (current.extra.isEmpty()) setDefault();
                        if (Objects.requireNonNull(binding.title.getText()).toString().isEmpty() || binding.title.getText().toString().equals("New VM")) {
                            binding.title.setText(_filename.replace(".cvbi", ""));
                        }
                        current.hd0 = _getDiskFile;
                        UniversalActions.setArch("", this);
                    }

                    DialogUtils.oneDialog(this, getResources().getString(R.string.oops), getResources().getString(R.string.error_CR_CVBI2), getResources().getString(R.string.ok), true, R.drawable.warning_48px, true, null, null);
                } else {
                    //Error code: CR_CVBI3
                    if (getIntent().hasExtra("addromnow")) {
                        DialogUtils.oneDialog(this, getResources().getString(R.string.oops), getResources().getString(R.string.error_CR_CVBI3), getResources().getString(R.string.ok), true, R.drawable.error_96px, true,
                                this::finish, this::finish);
                    } else {
                        DialogUtils.oneDialog(this, getResources().getString(R.string.oops), getResources().getString(R.string.error_CR_CVBI3), getResources().getString(R.string.ok), true, R.drawable.error_96px, true, null, null);
                    }
                }
            } else {
                if (!JSONUtils.isValidFromFile(VmFileManager.getConfigFile(vmID))) {
                    DialogUtils.oneDialog(this, getResources().getString(R.string.oops), getResources().getString(R.string.error_CR_CVBI4), getResources().getString(R.string.ok), true, R.drawable.warning_48px, true, null, null);
                    return;
                }

                try {
                    DataMainRoms newConfigs = new Gson().fromJson(IOFileUtils.read(VmFileManager.getConfigFile(vmID)), DataMainRoms.class);

                    if (newConfigs == null) {
                        DialogUtils.oneDialog(this, getResources().getString(R.string.oops), getResources().getString(R.string.error_CR_CVBI4), getResources().getString(R.string.ok), true, R.drawable.warning_48px, true, null, null);
                        return;
                    }

                    newConfigs.extra = VmFileManager.textMarkToPath(this, vmID, newConfigs.extra);
                    loadConfig(newConfigs);
                    stopCheckId = true;
                } catch (JsonSyntaxException e) {
                    DialogUtils.oneDialog(this, getResources().getString(R.string.oops), getResources().getString(R.string.error_CR_CVBI4), getResources().getString(R.string.ok), true, R.drawable.warning_48px, true, null, null);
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
                    DialogUtils.oneDialog(this, getResources().getString(R.string.problem_has_been_detected), getResources().getString(R.string.this_rom_may_not_be_compatible), R.drawable.warning_24px);
                } else if (!jObj.isNull("versioncode") && TextUtils.isNumberOnly(jObj.getString("versioncode"))) {
                    // Compatible with older roms to avoid issues where a graphics card is missing.
                    if (jObj.isNull("breadVersionCode") && Integer.parseInt(jObj.getString("versioncode")) < 155)
                        current.graphicCard = ParamManager.hasVga(current.extra) ? 1 : 2;
                }

                if (jObj.has("author") && !jObj.isNull("author") && jObj.has("desc") && !jObj.isNull("desc")) {
                    DialogUtils.oneDialog(this,
                            getString(R.string.from) + " " + jObj.getString("author"),
                            jObj.getString("desc"),
                            getString(R.string.ok),
                            true,
                            R.drawable.info_24px,
                            false,
                            null,
                            null);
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

    private void showProgressDialog(String message) {
        dialogProgressStyleBinding.progressText.setText(message);
        dialogProgressStyleBinding.progressBar.setIndeterminate(true);
        if (!isFinishing() && !isDestroyed()) progressDialog.show();
    }

    public String getPath(Uri uri) {
        return FileUtils.getPath(this, uri);
    }

    private boolean isAllDriveEmpty() {
        return (current.hd0.isEmpty() &&
                current.hd1.isEmpty() &&
                current.cdrom0.isEmpty() &&
                current.cdrom1.isEmpty() &&
                current.fda.isEmpty() &&
                current.fdb.isEmpty());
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
