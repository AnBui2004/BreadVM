package hey.bread.vm.creator.editor;

import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.file.FormatManager;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.IOFileUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AppConfig;
import hey.bread.vm.Fragment.CreateImageDialogFragment;
import hey.bread.vm.R;
import hey.bread.vm.creator.configs.ListManager;
import hey.bread.vm.creator.utils.CreatorUtils;
import hey.bread.vm.creator.utils.EditorUtils;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import hey.bread.vm.databinding.CreatorStorageDialogBinding;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.IntentUtils;
import com.anbui.elephant.proot.ProotRunner;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StorageConfigsDialog extends BottomSheetDialogFragment {
    final String TAG = "StorageConfigsDialog";

    String vmId;
    DataItem configs;

    boolean isSave = true;

    long availableMemory = Integer.MAX_VALUE;
    long warningMemory = Integer.MAX_VALUE;

    public void setConfigs(DataItem configs) {
        this.configs = configs;
        if (configs != null) {
            vmId = configs.getId();
            if (isAdded()) utils = new CreatorUtils(requireActivity(), vmId);
        }
    }

    CreatorStorageDialogBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private CreatorUtils utils;
    private ActivityResultLauncher<Uri> folderPicker;

    @NonNull
    @Override
    public BottomSheetDialog onCreateDialog(Bundle savedInstanceState) {
        // This can happen after the app is freed from memory and then reopened.
        if (configs == null) {
            isSave = false;
            if (savedInstanceState == null)
                DialogUtils.oopsDialog(requireActivity(), getString(R.string.something_went_wrong));
            dismiss();
            return EditorUtils.getDummyDialog(requireActivity());
        }

        availableMemory = DeviceUtils.getAvailableMemoryCapacity(requireActivity());
        warningMemory = availableMemory / 100 * 20;

        binding = CreatorStorageDialogBinding.inflate(getLayoutInflater());

        utils = new CreatorUtils(requireActivity(), vmId);

        BottomSheetDialog dialog = new BottomSheetDialog(requireActivity());
        dialog.setContentView(binding.getRoot());

        initialize();

        dialog.setOnShowListener(d -> {
            BottomSheetBehavior<FrameLayout> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        });

        return dialog;
    }

    StorageConfigsDialogCallback callback;

    public void setOnDismiss(StorageConfigsDialogCallback callback) {
        this.callback = callback;
    }

    public interface StorageConfigsDialogCallback {
        void onDismiss(DataItem configs);
    }

    public void onDismiss(@NonNull DialogInterface dialogInterface) {
        super.onDismiss(dialogInterface);
        if (callback != null && isSave) {
            save();
            callback.onDismiss(configs);
        }
    }

    // Auto save.
    public void onPause() {
        super.onPause();
        if (callback != null && isSave) {
            save();
            callback.onDismiss(configs);
        }
    }

    private final ActivityResultLauncher<String> diskPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                handleDiskFile(uri);
            });

    @SuppressLint("SetTextI18n")
    private final ActivityResultLauncher<String> isoPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;

                String fileName = IOFileUtils.getName(requireActivity(), uri);
                if (fileName != null && !fileName.isEmpty() && !FormatManager.isOpticalFileFormat(fileName)) {
                    new AlertDialog()
                            .setIcon(R.drawable.album_24px)
                            .setTitle(R.string.problem_has_been_detected)
                            .setMessage(R.string.file_format_is_not_supported_optical_drive)
                            .setOnPositiveButtonClicked(R.string.continuetext, () -> handleFile(uri))
                            .setOnNegativeButtonClicked(R.string.cancel)
                            .showDialog(requireActivity());
                } else {
                    handleFile(uri);
                }
            });


    @SuppressLint("SetTextI18n")
    private final ActivityResultLauncher<String> floppyPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;

                String fileName = IOFileUtils.getName(requireActivity(), uri);
                if (fileName != null && !fileName.isEmpty() && !FormatManager.isFloppyFileFormat(fileName)) {
                    new AlertDialog()
                            .setIcon(R.drawable.save_24px)
                            .setTitle(R.string.problem_has_been_detected)
                            .setMessage(R.string.file_format_is_not_supported_optical_drive)
                            .setOnPositiveButtonClicked(R.string.continuetext, () -> handleFile(uri))
                            .setOnNegativeButtonClicked(R.string.cancel)
                            .showDialog(requireActivity());
                } else {
                    handleFile(uri);
                }
            });


    private void handleFile(Object path) {
        if (!isAdded()) return;

        if (MainSettingsManager.copyFile(requireActivity())) {
            utils.showProgressDialog(getString(R.string.copying_file));

            executor.execute(() -> {
                if (path instanceof Uri uri) {
                    try {

                        String finalPath = utils.copyToTemp(uri);

                        if (isAdded())
                            requireActivity().runOnUiThread(() -> setDrive(PENDING_SELECT_FILE_MODE, finalPath));
                    } catch (Exception e) {
                        if (isAdded())
                            requireActivity().runOnUiThread(() -> DialogUtils.oopsDialog(requireActivity(), getString(R.string.unable_to_copy_file_content)));
                        Log.e(TAG, "isoPicker: " + e.getMessage());
                    }
                } else {
                    String finalPath = utils.copyToTemp(path.toString());
                    if (finalPath != null) {
                        if (isAdded())
                            requireActivity().runOnUiThread(() -> setDrive(PENDING_SELECT_FILE_MODE, finalPath));
                    } else {
                        if (isAdded())
                            requireActivity().runOnUiThread(() -> DialogUtils.oopsDialog(requireActivity(), getString(R.string.unable_to_copy_file_content)));
                    }
                }

                if (isAdded())
                    requireActivity().runOnUiThread(() -> utils.dissmissProgressDialog());
            });
        } else {
            if (path instanceof Uri uri) {
                executor.execute(() -> {
                    CreatorUtils.FilePathData filePathData = utils.getFilePath(uri);

                    if (!isAdded()) return;

                    if (!filePathData.isValid) {
                        requireActivity().runOnUiThread(() -> DialogUtils.oopsDialog(requireActivity(), getString(R.string.invalid_file_path_content))
                        );
                    } else {
                        requireActivity().runOnUiThread(() -> utils.showProgressDialog(getString(R.string.just_a_moment)));
                        requireActivity().runOnUiThread(() -> {
                            setDrive(PENDING_SELECT_FILE_MODE, new File(filePathData.path).getAbsolutePath());
                            utils.dissmissProgressDialog();
                        });
                    }
                });
            } else {
                setDrive(PENDING_SELECT_FILE_MODE, path.toString());
            }
        }
    }

    private void handleDiskFile(Uri uri) {
        if (!isAdded()) return;
        utils.showProgressDialog(getString(R.string.just_a_moment));

        new Thread(() -> {
            CreatorUtils.FilePathData filePathData = utils.getFilePath(uri);

            if (!isAdded()) return;

            if (filePathData.isValid) {
                requireActivity().runOnUiThread(() -> {
                    utils.dissmissProgressDialog();

                    if (FormatManager.isHardDriveFileFormat(filePathData.name)) {
                        startHandleHardDriveFile(uri);
                    } else {
                        new AlertDialog()
                                .setIcon(R.drawable.hard_drive_24px)
                                .setTitle(R.string.problem_has_been_detected)
                                .setMessage(R.string.file_format_is_not_supported_hard_drive)
                                .setOnPositiveButtonClicked(R.string.continuetext, () -> startHandleHardDriveFile(uri))
                                .setOnNegativeButtonClicked(R.string.cancel)
                                .showDialog(requireActivity());
                    }
                });
            } else {
                requireActivity().runOnUiThread(() -> startHandleHardDriveFile(uri));
            }
        }).start();
    }

    @SuppressLint("SetTextI18n")
    private void startHandleHardDriveFile(Uri _content_describer) {
        if (!isAdded()) return;

        if (MainSettingsManager.copyFile(requireActivity())) {

            if (requireActivity().isFinishing() || requireActivity().isDestroyed()) return;
            utils.showProgressDialog(getString(R.string.copying_file));

            executor.execute(() -> {
                try {
                    if (!isAdded()) return;

                    String _filename = IOFileUtils.getName(requireActivity(), _content_describer);
                    if (_filename == null || _filename.isEmpty()) {
                        _filename = String.valueOf(System.currentTimeMillis());
                    }

                    String path = utils.copyToTemp(_content_describer);

                    String final_filename = _filename;

                    if (!isAdded()) return;

                    requireActivity().runOnUiThread(() -> {
                        if (requireActivity().isFinishing() || requireActivity().isDestroyed()) {
                            if (!vmId.isEmpty())
                                IOFileUtils.delete(new File(VmFileManager.getPath(vmId, final_filename)));
                            return;
                        }

                        setDrive(PENDING_SELECT_FILE_MODE, path);
                    });
                } catch (Exception e) {
                    if (isAdded())
                        requireActivity().runOnUiThread(() -> DialogUtils.oopsDialog(requireActivity(), getString(R.string.unable_to_copy_hard_drive_file_content)));
                } finally {
                    if (isAdded())
                        requireActivity().runOnUiThread(() -> utils.dissmissProgressDialog());
                }
            });
        } else {
            utils.showProgressDialog(getString(R.string.just_a_moment));

            new Thread(() -> {
                String path = FileUtils.getPath(requireContext(), _content_describer);

                if (!isAdded()) return;

                requireActivity().runOnUiThread(() -> {
                    utils.dissmissProgressDialog();

                    if (!FileUtils.isValidFilePath(requireActivity(), path, false)) {
                        DialogUtils.oopsDialog(requireActivity(), getString(R.string.invalid_file_path_content));
                    } else {
                        setDrive(PENDING_SELECT_FILE_MODE, path);
                    }
                });
            }).start();
        }
    }

    private void onFileChange(String fileName) {
        utils.markDelete(VmFileManager.getPath(vmId, fileName));
    }

    // STORAGE LOGIC CORE

    private void initialize() {
        if (!isAdded()) return;

        folderPicker = registerForActivityResult(
                new ActivityResultContracts.OpenDocumentTree(),
                this::startCreateOpticalDisk);

        binding.drive.setOnClickListener(v -> pickStorageFile(SELECT_DISK_0_FILE_MODE));
        binding.drive.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable editable) {
                checkL2Cache();
            }
        });
        binding.driveField.setOnClickListener(v -> pickStorageFile(SELECT_DISK_0_FILE_MODE));
        binding.driveField.setEndIconOnClickListener(v -> {
            if (Objects.requireNonNull(binding.drive.getText()).toString().isEmpty()) {
                callQcow2CreatorDialog(SELECT_DISK_0_FILE_MODE);
            } else {
                storageFileOptionDialog(SELECT_DISK_0_FILE_MODE);
            }
        });


        binding.tieHd1.setOnClickListener(v -> pickStorageFile(SELECT_DISK_1_FILE_MODE));
        binding.tieHd1.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable editable) {
                checkL2Cache();
            }
        });
        binding.tilHd1.setOnClickListener(v -> pickStorageFile(SELECT_DISK_1_FILE_MODE));
        binding.tilHd1.setEndIconOnClickListener(v -> {
            if (Objects.requireNonNull(binding.tieHd1.getText()).toString().isEmpty()) {
                callQcow2CreatorDialog(SELECT_DISK_1_FILE_MODE);
            } else {
                storageFileOptionDialog(SELECT_DISK_1_FILE_MODE);
            }
        });

        binding.sbvInterfaceType.setOnClickListener(v -> VMCreatorSelector.diskInterface(requireActivity(), configs.getHdInterface(), ((position, name, value) -> {
            configs.setHdInterface(position);
            binding.sbvInterfaceType.setItemName(name);
        })));

        binding.tietL2CacheSize.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable editable) {
                checkL2Cache();
            }
        });

        binding.cpiL2CacheSize.setEndIconOnClickListener(v -> {
            // 8 = 256
            int postion = 8;
            boolean markSelected = false;

            if (binding.tietL2CacheSize.getText() != null && !binding.tietL2CacheSize.getText().toString().isEmpty()) {
                int current = Integer.parseInt(binding.tietL2CacheSize.getText().toString());
                int nearest = Integer.MAX_VALUE;
                ArrayList<HashMap<String, Object>> list = ListManager.memoryCapacity(requireContext(), MainSettingsManager.getArch(requireContext()), true);

                for (int i = 0; i < list.size(); i++) {
                    int distance = Math.abs(((int) list.get(i).get("value")) - current);
                    if (distance == 0) {
                        postion = i;
                        markSelected = true;
                        break;
                    } else if (distance < nearest) {
                        nearest = distance;
                        postion = i;
                    }
                }
            }


            VMCreatorSelector.memory(requireActivity(), MainSettingsManager.getArch(requireContext()), true, postion, markSelected, ((position, name, value) -> {
                binding.tietL2CacheSize.setText(value.toString());
                binding.tietL2CacheSize.setSelection(value.toString().length());
            }));
        });


        if (MainSettingsManager.getArch(requireActivity()).equals(MainSettingsManager.ARM64_ARCH)) {
            binding.lnFloppyContainer.setVisibility(View.GONE);
        }

        binding.tieFda.setOnClickListener(v -> pickStorageFile(SELECT_FLOPPY_A_FILE_MODE));
        binding.tilFda.setOnClickListener(v -> pickStorageFile(SELECT_FLOPPY_A_FILE_MODE));
        binding.tilFda.setEndIconOnClickListener(v -> setDrive(SELECT_FLOPPY_A_FILE_MODE, null));

        binding.tieFdb.setOnClickListener(v -> pickStorageFile(SELECT_FLOPPY_B_FILE_MODE));
        binding.tilFdb.setOnClickListener(v -> pickStorageFile(SELECT_FLOPPY_B_FILE_MODE));
        binding.tilFdb.setEndIconOnClickListener(v -> setDrive(SELECT_FLOPPY_B_FILE_MODE, null));


        binding.cdrom.setOnClickListener(v -> pickStorageFile(SELECT_CDROM_0_FILE_MODE));
        binding.cdromField.setOnClickListener(v -> pickStorageFile(SELECT_CDROM_0_FILE_MODE));
        binding.cdromField.setEndIconOnClickListener(v -> {
            if (Objects.requireNonNull(binding.cdrom.getText()).toString().isEmpty()) {
                createOpticalDisk(SELECT_CDROM_0_FILE_MODE);
            } else {
                storageFileOptionDialog(SELECT_CDROM_0_FILE_MODE);
            }
        });

        binding.tieCdrom1.setOnClickListener(v -> pickStorageFile(SELECT_CDROM_1_FILE_MODE));
        binding.tilCdrom1.setOnClickListener(v -> pickStorageFile(SELECT_CDROM_1_FILE_MODE));
        binding.tilCdrom1.setEndIconOnClickListener(v -> {
            if (Objects.requireNonNull(binding.tieCdrom1.getText()).toString().isEmpty()) {
                createOpticalDisk(SELECT_CDROM_1_FILE_MODE);
            } else {
                storageFileOptionDialog(SELECT_CDROM_1_FILE_MODE);
            }
        });


        binding.svSharedFolder.setHint(AppConfig.sharedFolder);

        load();
    }

    private final int SELECT_DISK_0_FILE_MODE = 0;
    private final int SELECT_DISK_1_FILE_MODE = 1;
    public final int SELECT_CDROM_0_FILE_MODE = 2;
    public final int SELECT_CDROM_1_FILE_MODE = 3;
    public final int SELECT_FLOPPY_A_FILE_MODE = 4;
    public final int SELECT_FLOPPY_B_FILE_MODE = 5;
    private int PENDING_SELECT_FILE_MODE = 0;
    private String PENDING_OLD_FILE_AFTER_SELECTED_NEW_FILE = "";

    private void pickStorageFile(int mode) {
        if (!isAdded()) return;

        PENDING_SELECT_FILE_MODE = mode;
        PENDING_OLD_FILE_AFTER_SELECTED_NEW_FILE = Objects.requireNonNull(getPeddingStorageEditText().getText()).toString();

        try {
            if (PENDING_SELECT_FILE_MODE == SELECT_CDROM_0_FILE_MODE || PENDING_SELECT_FILE_MODE == SELECT_CDROM_1_FILE_MODE) {
                if (new FilePickerSettingsData(requireActivity()).enable()) {
                    builtInFilePicker(PICK_OPTICAL_FILE_MODE);
                } else {
                    isoPicker.launch("*/*");
                }
            } else if (PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_A_FILE_MODE || PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_B_FILE_MODE) {
                if (new FilePickerSettingsData(requireActivity()).enable()) {
                    builtInFilePicker(PICK_FLOPPY_FILE_MODE);
                } else {
                    floppyPicker.launch("*/*");
                }
            } else {
                if (new FilePickerSettingsData(requireActivity()).enable()) {
                    builtInFilePicker(PICK_DRIVE_FILE_MODE);
                } else {
                    diskPicker.launch("*/*");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "pickStorageFile: ", e);
            IntentUtils.showErrorDialog(requireActivity());
        }
    }

    private void storageFileOptionDialog(int mode) {
        if (!isAdded()) return;

        PENDING_SELECT_FILE_MODE = mode;
        boolean isHardDrive = mode == SELECT_DISK_0_FILE_MODE || mode == SELECT_DISK_1_FILE_MODE;

        //TextInputLayout peddingTextInputLayout = getPeddingStorageInputLayout();
        TextInputEditText peddingTextInputEditText = getPeddingStorageEditText();

        new AlertDialog()
                .setIcon(isHardDrive ? R.drawable.hard_drive_24px : R.drawable.album_24px)
                .setTitle(isHardDrive ? R.string.change_hard_drive : R.string.change_optical_drive)
                .setMessage(isHardDrive ? R.string.do_you_want_to_change_create_or_remove : R.string.do_you_want_to_change_create_or_remove_optical_drive)
                .setOnPositiveButtonClicked(R.string.change, () -> pickStorageFile(mode))
                .setOnNegativeButtonClicked(R.string.remove, () -> {
                    String path = new File(Objects.requireNonNull(peddingTextInputEditText.getText()).toString()).getAbsolutePath();
                    if (path.startsWith(VmFileManager.quickGetPath(vmId))) {
                        utils.showProgressDialog(getString(R.string.just_a_moment));
                        new Thread(() -> {
                            utils.markDelete(path);
                            requireActivity().runOnUiThread(utils::dissmissProgressDialog);
                        }).start();
                    }

                    setDrive(mode, "");
                })
                .setOnNeutralButtonClicked(R.string.create, () -> {
                    if (isHardDrive) {
                        callQcow2CreatorDialog(PENDING_SELECT_FILE_MODE);
                    } else {
                        createOpticalDisk(PENDING_SELECT_FILE_MODE);
                    }
                })
                .setEqualButtons(true)
                .showDialog(requireActivity());
    }

    private void callQcow2CreatorDialog(int mode) {
        PENDING_SELECT_FILE_MODE = mode;

        TextInputLayout peddingTextInputLayout = getPeddingStorageInputLayout();
        TextInputEditText peddingTextInputEditText = getPeddingStorageEditText();

        CreateImageDialogFragment dialogFragment = new CreateImageDialogFragment();
        dialogFragment.folder = VmFileManager.getPath(vmId);
        dialogFragment.customRom = true;
        dialogFragment.filename = configs.getName();
        dialogFragment.drive = peddingTextInputEditText;
        dialogFragment.driveLayout = peddingTextInputLayout;
        dialogFragment.isMarkPendingAdd = true;
        dialogFragment.show(requireActivity().getSupportFragmentManager(), "CreateImageDialogFragment");
    }

    private void setRemovableDriveEndIconOnClickListener(int mode, TextInputLayout textInputLayout) {
        textInputLayout.setEndIconOnClickListener(v -> {
            PENDING_SELECT_FILE_MODE = mode;
            PENDING_OLD_FILE_AFTER_SELECTED_NEW_FILE = Objects.requireNonNull(getPeddingStorageEditText().getText()).toString();
            setDrive(mode, null);
        });
    }

    private void setDrive(Integer mode, String path) {
        if (!isAdded()) return;

        if (isFileReadyinUse(path)) {
            DialogUtils.oopsDialog(requireActivity(), getString(R.string.vm_creator_this_file_is_already_in_use_content));
            utils.deleteTemp(new File(path).getName());
            return;
        }

        if (mode != null) PENDING_SELECT_FILE_MODE = mode;

        TextInputLayout peddingTextInputLayout = getPeddingStorageInputLayout();
        TextInputEditText peddingTextInputEditText = getPeddingStorageEditText();

        peddingTextInputEditText.setText(path != null ? path : "");

        if (path == null || path.isEmpty()) {
            if (PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_A_FILE_MODE || PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_B_FILE_MODE) {
                peddingTextInputLayout.setEndIconMode(TextInputLayout.END_ICON_NONE);
            } else {
                peddingTextInputLayout.setEndIconDrawable(R.drawable.add_24px);
            }
        } else {
            if (PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_A_FILE_MODE || PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_B_FILE_MODE) {
                peddingTextInputLayout.setEndIconMode(TextInputLayout.END_ICON_CUSTOM);
                peddingTextInputLayout.setEndIconDrawable(R.drawable.close_24px);
                setRemovableDriveEndIconOnClickListener(PENDING_SELECT_FILE_MODE, peddingTextInputLayout);
            } else {
                peddingTextInputLayout.setEndIconDrawable(R.drawable.more_vert_24px);
            }
        }

        if (!PENDING_OLD_FILE_AFTER_SELECTED_NEW_FILE.isEmpty()) {
            onFileChange(new File(PENDING_OLD_FILE_AFTER_SELECTED_NEW_FILE).getName());
            PENDING_OLD_FILE_AFTER_SELECTED_NEW_FILE = "";
        }
    }

    private TextInputLayout getPeddingStorageInputLayout() {
        if (PENDING_SELECT_FILE_MODE == SELECT_DISK_1_FILE_MODE) {
            return binding.tilHd1;
        } else if (PENDING_SELECT_FILE_MODE == SELECT_CDROM_0_FILE_MODE) {
            return binding.cdromField;
        } else if (PENDING_SELECT_FILE_MODE == SELECT_CDROM_1_FILE_MODE) {
            return binding.tilCdrom1;
        } else if (PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_A_FILE_MODE) {
            return binding.tilFda;
        } else if (PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_B_FILE_MODE) {
            return binding.tilFdb;
        } else {
            return binding.driveField;
        }
    }

    private TextInputEditText getPeddingStorageEditText() {
        if (PENDING_SELECT_FILE_MODE == SELECT_DISK_1_FILE_MODE) {
            return binding.tieHd1;
        } else if (PENDING_SELECT_FILE_MODE == SELECT_CDROM_0_FILE_MODE) {
            return binding.cdrom;
        } else if (PENDING_SELECT_FILE_MODE == SELECT_CDROM_1_FILE_MODE) {
            return binding.tieCdrom1;
        } else if (PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_A_FILE_MODE) {
            return binding.tieFda;
        } else if (PENDING_SELECT_FILE_MODE == SELECT_FLOPPY_B_FILE_MODE) {
            return binding.tieFdb;
        } else {
            return binding.drive;
        }
    }

    private boolean isFileReadyinUse(String path) {
        if (path == null || path.trim().isEmpty()) return false;

        String paramCollection = Objects.requireNonNull(binding.drive.getText()).toString();
        paramCollection += "\n" + Objects.requireNonNull(binding.tieHd1.getText());
        paramCollection += "\n" + Objects.requireNonNull(binding.cdrom.getText());
        paramCollection += "\n" + Objects.requireNonNull(binding.tieCdrom1.getText());
        paramCollection += "\n" + Objects.requireNonNull(binding.tieFda.getText());
        paramCollection += "\n" + Objects.requireNonNull(binding.tieFdb.getText());
        paramCollection += "\n" + Objects.requireNonNull(configs.getExtra());

        return paramCollection.contains(path);
    }

    final int PICK_DRIVE_FILE_MODE = 0;
    final int PICK_OPTICAL_FILE_MODE = 1;
    final int PICK_FLOPPY_FILE_MODE = 2;

    private void builtInFilePicker(int mode) {
        if (!isAdded()) return;

        FilePickerDialog filePickerDialog = new FilePickerDialog();

        int finalMode;
        if (mode == PICK_DRIVE_FILE_MODE) {
            finalMode = FilePickerDialog.FIT_PICK_DISK_FILE_MODE;
        } else if (mode == PICK_OPTICAL_FILE_MODE) {
            finalMode = FilePickerDialog.FIT_PICK_OPTICAL_FILE_MODE;
        } else {
            finalMode = FilePickerDialog.FIT_PICK_FLOPPY_FILE_MODE;
        }

        filePickerDialog.pick(requireActivity(), finalMode, this::handleFile);
    }

    private void load() {
        if (configs.getHd0() != null && !configs.getHd0().isEmpty()) {
            setDrive(SELECT_DISK_0_FILE_MODE, (configs.getHd0().contains("/") ? "" : VmFileManager.getPath(vmId)).concat(configs.getHd0()));
        }

        if (configs.getHd1() != null && !configs.getHd1().isEmpty()) {
            setDrive(SELECT_DISK_1_FILE_MODE, (configs.getHd1().contains("/") ? "" : VmFileManager.getPath(vmId)).concat(configs.getHd1()));
        }

        binding.sbvInterfaceType.setItemName(Objects.requireNonNull(VMCreatorSelector.getDiskInterface(requireActivity(), configs.getHdInterface()).get("name")).toString());

        if (configs.getHdL2CacheSize() > 0) binding.tietL2CacheSize.setText(String.valueOf(configs.getHdL2CacheSize()));

        if (MainSettingsManager.getArch(getContext()).equals(MainSettingsManager.ARM64_ARCH)) {
            binding.lnFloppyContainer.setVisibility(View.GONE);
        } else {
            if (configs.getFda() != null && !configs.getFda().isEmpty()) {
                setDrive(SELECT_FLOPPY_A_FILE_MODE, (configs.getFda().contains("/") ? "" : VmFileManager.getPath(vmId)).concat(configs.getFda()));
            }

            if (configs.getFdb() != null && !configs.getFdb().isEmpty()) {
                setDrive(SELECT_FLOPPY_B_FILE_MODE, (configs.getFdb().contains("/") ? "" : VmFileManager.getPath(vmId)).concat(configs.getFdb()));
            }
        }

        if (configs.getCdrom0() != null && !configs.getCdrom0().isEmpty()) {
            setDrive(SELECT_CDROM_0_FILE_MODE, (configs.getCdrom0().contains("/") ? "" : VmFileManager.getPath(vmId)).concat(configs.getCdrom0()));
        }

        if (configs.getCdrom1() != null && !configs.getCdrom1().isEmpty()) {
            setDrive(SELECT_CDROM_1_FILE_MODE, (configs.getCdrom1().contains("/") ? "" : VmFileManager.getPath(vmId)).concat(configs.getCdrom1()));
        }

        binding.cbvAlwaysUseOpticalDrive.setChecked(configs.isAlwaysUseCdrom());

        binding.svSharedFolder.setChecked(configs.isSharedFolder());
    }

    private void save() {
        configs.setHd0(Objects.requireNonNull(binding.drive.getText()).toString());
        configs.setHd1(Objects.requireNonNull(binding.tieHd1.getText()).toString());

        configs.setHdL2CacheSize(binding.tietL2CacheSize.getText() == null || binding.tietL2CacheSize.getText().toString().isEmpty() ? 0 : Integer.parseInt(binding.tietL2CacheSize.getText().toString()));

        configs.setFda(Objects.requireNonNull(binding.tieFda.getText()).toString());
        configs.setFdb(Objects.requireNonNull(binding.tieFdb.getText()).toString());

        configs.setCdrom0(Objects.requireNonNull(binding.cdrom.getText()).toString());
        configs.setCdrom1(Objects.requireNonNull(binding.tieCdrom1.getText()).toString());

        configs.setAlwaysUseCdrom(binding.cbvAlwaysUseOpticalDrive.isChecked());

        configs.setSharedFolder(binding.svSharedFolder.isChecked());
    }

    private void createOpticalDisk(int mode) {
        if (!isAdded()) return;

        PENDING_SELECT_FILE_MODE = mode;

        if (new FilePickerSettingsData(requireActivity()).enable()) {
            FilePickerDialog filePickerDialog = new FilePickerDialog();
            filePickerDialog.setDoNotSelectInSystemFolder(true);
            filePickerDialog.pick(requireActivity(), FilePickerDialog.TYPE_FOLDER, (path -> startCreateOpticalDisk(Uri.fromFile(new File(path)))));
        } else {
            try {
                folderPicker.launch(null);
            } catch (Exception e) {
                Log.e(TAG, "createOpticalDisk: ", e);
                IntentUtils.showErrorDialog(requireActivity());
            }
        }
    }

    private void startCreateOpticalDisk(Uri uri) {
        if (uri != null) {
            utils.showProgressDialog(getString(R.string.just_a_moment));

            new Thread(() -> {
                CreatorUtils.FilePathData filePathData = utils.getFilePath(uri);

                if (!isAdded()) return;

                requireActivity().runOnUiThread(() -> {
                    utils.dissmissProgressDialog();
                    utils.makeTempDirectory();

                    if (filePathData.isValid) {
                        String oldPath = PENDING_SELECT_FILE_MODE == SELECT_CDROM_0_FILE_MODE ? Objects.requireNonNull(binding.cdrom.getText()).toString() : Objects.requireNonNull(binding.tieCdrom1.getText()).toString();
                        if (!oldPath.isEmpty()) utils.markDelete(oldPath);

                        String fileTempPath = utils.getTempPath(PENDING_SELECT_FILE_MODE == SELECT_CDROM_0_FILE_MODE ? VmFileManager.OPTICAL_DISC_0 : VmFileManager.OPTICAL_DISC_1);
                        String filePath = PENDING_SELECT_FILE_MODE == SELECT_CDROM_0_FILE_MODE ? VmFileManager.getOpticalDisk0(vmId) : VmFileManager.getOpticalDisk1(vmId);

                        String COMPLETED_MARK = "iso file has been created.";

                        if (!isAdded()) return;

                        ProotRunner prootRunner = new ProotRunner(requireActivity());
                        prootRunner.setShowProgressDialog(true);
                        prootRunner.execute("mkisofs -o \"" + fileTempPath + "\" -r \"" + filePathData.path + "\" && echo \"" + COMPLETED_MARK + "\"", new ProotRunner.ProotRunnerCallback() {
                            @Override
                            public void onRunning(String command, String newLine) {
                                // Nothing to do.
                            }

                            @Override
                            public void onFinished(String command, String log, int status) {
                                if (!isAdded()) return;

                                requireActivity().runOnUiThread(() -> {
                                    if (log.contains(COMPLETED_MARK)) {
                                        setDrive(PENDING_SELECT_FILE_MODE, filePath);
                                    } else {
                                        if (!oldPath.isEmpty()) utils.unMarkDelete(oldPath);
                                        DialogUtils.oopsDialog(requireActivity(), getString(R.string.something_went_wrong) + "\n\n" + log);
                                    }
                                });
                            }

                            @Override
                            public void onError(String command, Exception exception) {
                                if (!isAdded()) return;

                                requireActivity().runOnUiThread(() -> {
                                    if (!oldPath.isEmpty()) utils.unMarkDelete(oldPath);
                                    DialogUtils.oopsDialog(requireActivity(), getString(R.string.something_went_wrong) + "\n\n" + exception.getMessage());
                                    PENDING_SELECT_FILE_MODE = -1;
                                });
                            }
                        });
                    } else {
                        DialogUtils.oopsDialog(requireActivity(), getString(R.string.invalid_file_path_content));
                        PENDING_SELECT_FILE_MODE = -1;
                    }
                });
            }).start();
        } else {
            PENDING_SELECT_FILE_MODE = -1;
        }
    }

    void checkL2Cache() {
        if (
                binding.tietL2CacheSize.getText() != null &&
                        !binding.tietL2CacheSize.getText().toString().isEmpty() &&
                        Integer.parseInt(binding.tietL2CacheSize.getText().toString()) >= warningMemory
        ) {
            binding.cpiL2CacheSize.setError(getString(R.string.capacity_too_large));
            return;
        }

        if (binding.tietL2CacheSize.getText() != null &&
                !binding.tietL2CacheSize.getText().toString().isEmpty() &&
                (
                        binding.drive.getText() != null &&
                                !binding.drive.getText().toString().isEmpty() &&
                                !FormatManager.isQcow2Format(binding.drive.getText().toString())
                ) ||
                (
                        binding.tieHd1.getText() != null &&
                                !binding.tieHd1.getText().toString().isEmpty() &&
                                !FormatManager.isQcow2Format(binding.tieHd1.getText().toString())
                )
        ) {
            binding.cpiL2CacheSize.setError(getString(R.string.only_qcow2_format_is_supported));
            return;
        }

        binding.cpiL2CacheSize.setError(null);
    }
}
