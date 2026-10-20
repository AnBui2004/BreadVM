package hey.bread.vm.creator;

import static android.os.Build.VERSION.SDK_INT;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.gson.Gson;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.R;
import hey.bread.vm.StartVM;
import hey.bread.vm.VMManager;
import hey.bread.vm.creator.utils.ImExporter;
import hey.bread.vm.databinding.ActivityExportRomBinding;
import hey.bread.vm.file.FilePickerDialog;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.PackageUtils;
import hey.bread.vm.utils.UIUtils;
import hey.bread.vm.utils.ZipUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

public class ExportRomActivity extends AppCompatActivity {

    private final String TAG = "ExportRomActivity";
    ActivityExportRomBinding binding;
    private SharedPreferences data;
    private boolean isExporting = false;
    private ActivityResultLauncher<String> folderPicker;
    private DataMainRoms current;

    String outputFileName;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UIUtils.edgeToEdge(this);
        binding = ActivityExportRomBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UIUtils.setOnApplyWindowInsetsListener(findViewById(R.id.main));
        binding.appbar.post(() -> binding.appbar.setExpanded(false, false));
        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        binding.btnDone.setOnClickListener(v -> {
            binding.edAuthor.setEnabled(false);
            binding.edContent.setEnabled(false);
            binding.edAuthor.setEnabled(true);
            binding.edContent.setEnabled(true);

            if (MainSettingsManager.getBuiltInFilePicker(this)) {
                FilePickerDialog filePickerDialog = new FilePickerDialog();
                filePickerDialog.pick(this, FilePickerDialog.TYPE_FOLDER, (path -> new Thread(() -> {
                    String exportFolder = path + "/";
                    String outputPath;
                    String outputFileName = current.name + ".cvbi7";

                    if (!FileUtils.isFileExists(exportFolder + current.name + ".cvbi7")) {
                        outputPath = exportFolder + outputFileName;
                    } else {
                        int prefix = 0;
                        while (true) {
                            if (!FileUtils.isFileExists(exportFolder + current.name + " (" + prefix + ").cvbi7")) {
                                outputFileName = current.name + " (" + prefix + ").cvbi7";
                                outputPath = exportFolder + outputFileName;
                                break;
                            } else {
                                prefix++;
                            }
                        }
                    }

                    this.outputFileName = outputFileName;

                    runOnUiThread(() -> startCreate(FileProvider.getUriForFile(this, getPackageName() + ".provider", new File(outputPath)), path));
                }).start()));
            } else {
                this.outputFileName = current.name + ".cvbi7";
                folderPicker.launch(current.name + ".cvbi7");
            }
        });

        data = getSharedPreferences("data", Activity.MODE_PRIVATE);

        binding.edAuthor.setText(data.getString("author", ""));
        binding.edContent.setText(data.getString("desc", ""));

        DataMainRoms waitingData = SDK_INT >= Build.VERSION_CODES.TIRAMISU ? getIntent().getSerializableExtra("data", DataMainRoms.class) : (DataMainRoms) getIntent().getSerializableExtra("data");

        if (waitingData == null) {
            DialogUtils.oopsDialog(this, getString(R.string.an_error_occurred_while_loading_vm_configs), true);
            return;
        }

        current = waitingData;

        folderPicker = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/octet-stream"),
                uri -> {
                    if (uri != null) {
                        startCreate(uri, null);
                    }
                });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                onBack();
            }
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        data.edit().putString("author", Objects.requireNonNull(binding.edAuthor.getText()).toString()).apply();
        data.edit().putString("desc", Objects.requireNonNull(binding.edContent.getText()).toString()).apply();
    }

    private void onBack() {
        if (!isExporting) finish();
    }

    @SuppressLint("SetTextI18n")
    private void startCreate(Uri uri, String realFolderPath) {
        String getRomPath = VmFileManager.getPath(current.id);
        HashMap<String, Object> vmConfigMap = new HashMap<>();

        vmConfigMap.put("breadVersionCode", PackageUtils.getThisVersionCode(getApplicationContext()));

        vmConfigMap.put("name", current.name);

        if (FileUtils.isFileExists(current.thumbnail)) {
            vmConfigMap.put("thumbnail", new File(Objects.requireNonNull(Uri.parse(current.thumbnail).getPath())).getName());
        } else {
            vmConfigMap.put("thumbnail", "");
        }

        vmConfigMap.put("machine", current.machine);

        if (current.arch.equals(MainSettingsManager.X86_64_ARCH) ||
                current.arch.equals(MainSettingsManager.I386_ARCH))
            vmConfigMap.put("hpet", current.hpet);

        vmConfigMap.put("cpu", current.cpu);
        vmConfigMap.put("cores", current.cores);
        vmConfigMap.put("threads", current.threads);
        if (!current.arch.equals(MainSettingsManager.PPC_ARCH))
            vmConfigMap.put("nvirt", current.nvirt);

        vmConfigMap.put("memory", current.memory);

        vmConfigMap.put("battery", current.battery);

        vmConfigMap.put("usbController", current.usbController);
        vmConfigMap.put("mouse", current.mouse);
        vmConfigMap.put("keyboard", current.keyboard);

        boolean isUsingDiskInQemuExtraParams = VMManager.isHaveADisk(current.extra);

        if (FileUtils.isFileExists(current.hd0)) {
            vmConfigMap.put("hd0", new File(Objects.requireNonNull(Uri.parse(current.hd0).getPath())).getName());
        } else {
            vmConfigMap.put("hd0", isUsingDiskInQemuExtraParams ? "" : VMManager.quickScanDiskFileInFolder(getRomPath));
        }

        if (FileUtils.isFileExists(current.hd1)) {
            vmConfigMap.put("hd1", new File(Objects.requireNonNull(Uri.parse(current.hd1).getPath())).getName());
        }

        vmConfigMap.put("hdInterface", current.hdInterface);
        vmConfigMap.put("hdL2CacheSize", current.hdL2CacheSize);

        if (FileUtils.isFileExists(current.cdrom0)) {
            vmConfigMap.put("cdrom0", new File(Objects.requireNonNull(Uri.parse(current.cdrom0).getPath())).getName());
        } else {
            vmConfigMap.put("cdrom0", isUsingDiskInQemuExtraParams || FileUtils.isFileExists(Objects.requireNonNull(vmConfigMap.get("drive")).toString()) ? "" : VMManager.quickScanISOFileInFolder(getRomPath));
        }

        if (FileUtils.isFileExists(current.cdrom1)) {
            vmConfigMap.put("cdrom1", new File(Objects.requireNonNull(Uri.parse(current.cdrom1).getPath())).getName());
        } else {
            vmConfigMap.put("cdrom1", isUsingDiskInQemuExtraParams || FileUtils.isFileExists(Objects.requireNonNull(vmConfigMap.get("drive")).toString()) ? "" : VMManager.quickScanISOFileInFolder(getRomPath));
        }

        if (FileUtils.isFileExists(current.fda)) {
            vmConfigMap.put("fda", new File(Objects.requireNonNull(Uri.parse(current.fda).getPath())).getName());
        } else {
            vmConfigMap.put("fda", "");
        }

        if (FileUtils.isFileExists(current.fdb)) {
            vmConfigMap.put("fdb", new File(Objects.requireNonNull(Uri.parse(current.fdb).getPath())).getName());
        } else {
            vmConfigMap.put("fdb", "");
        }

        vmConfigMap.put("sharedFolder", current.sharedFolder);

        vmConfigMap.put("graphicCard", current.graphicCard);

        vmConfigMap.put("networkCard", current.networkCard);

        vmConfigMap.put("wifi", current.wifi);

        vmConfigMap.put("soundCard", current.soundCard);

        vmConfigMap.put("bootFrom", current.bootFrom);
        vmConfigMap.put("isShowBootMenu", current.isShowBootMenu);
        vmConfigMap.put("isUseLocalTime", current.isUseLocalTime);

        vmConfigMap.put("isUseUefi", current.isUseUefi);
        vmConfigMap.put("isUseDefaultBios", current.isUseDefaultBios);

        vmConfigMap.put("accel", current.accel);
        vmConfigMap.put("accelCacheSize", current.accelCacheSize);

        vmConfigMap.put("extra", VmFileManager.pathToTextMark(this, current.id, current.extra));
        vmConfigMap.put("arch", current.arch);

        if (Objects.requireNonNull(binding.edAuthor.getText()).toString().isEmpty()) {
            vmConfigMap.put("author", "Unknow");
        } else {
            vmConfigMap.put("author", binding.edAuthor.getText().toString());
        }
        if (Objects.requireNonNull(binding.edContent.getText()).toString().isEmpty()) {
            vmConfigMap.put("desc", "Empty.");
        } else {
            vmConfigMap.put("desc", binding.edContent.getText().toString());
        }

        vmConfigMap.put("versioncode", PackageUtils.getThisVersionCode(getApplicationContext()));

        String tempFolder = VmFileManager.getTempPath(this, current.id + "/export");

        FileUtils.writeToFile(tempFolder, VmFileManager.CONFIG_FILE_NAME, new Gson().toJson(vmConfigMap));

        String[] filePaths = new String[0];

        ArrayList<String> _filelist = new ArrayList<>();
        FileUtils.getAListOfAllFilesAndFoldersInADirectory(VmFileManager.getPath(current.id), _filelist);
        if (!_filelist.isEmpty()) {
            ArrayList<String> pathList = new ArrayList<>();

            for (int _repeat = 0; _repeat < _filelist.size(); _repeat++) {
                if (!_filelist.get(_repeat).endsWith("vmID.txt") &&  // It is used for backward compatibility.
                        !_filelist.get(_repeat).endsWith("vmID.old.txt")) {

                    if (_filelist.get(_repeat).endsWith(VmFileManager.CONFIG_FILE_NAME) || _filelist.get(_repeat).endsWith(VmFileManager.OLD_CONFIG_FILE_NAME)) {
                        pathList.add(tempFolder + VmFileManager.CONFIG_FILE_NAME);
                    } else if (_filelist.get(_repeat).endsWith(VmFileManager.SNAPSHOT_SH_FILE_NAME)) {
                        if (VmFileManager.isSnapshotBinExists(current.id)) {
                            String snapshotParams = FileUtils.readAFile(_filelist.get(_repeat));
                            snapshotParams = StartVM.removeQmpParams(snapshotParams);
                            snapshotParams = StartVM.removeDisplayParams(snapshotParams);
                            FileUtils.writeToFile(tempFolder, VmFileManager.SNAPSHOT_SH_FILE_NAME, VmFileManager.pathToTextMark(this, current.id, snapshotParams));
                            pathList.add(tempFolder + VmFileManager.SNAPSHOT_SH_FILE_NAME);
                        }
                    } else if (_filelist.get(_repeat).endsWith(VmFileManager.CREATE_COMMAND_CONFIG_FILE_NAME)) {
                        FileUtils.writeToFile(tempFolder, VmFileManager.CREATE_COMMAND_CONFIG_FILE_NAME, FileUtils.readAFile(_filelist.get(_repeat)).replace(getRomPath, VmFileManager.TEXT_MARK_VM_PATH));
                        pathList.add(tempFolder + VmFileManager.CREATE_COMMAND_CONFIG_FILE_NAME);
                    } else if (_filelist.get(_repeat).endsWith(VmFileManager.SCREENSHOT_PNG_FILE_NAME) || _filelist.get(_repeat).endsWith(VmFileManager.AUDIO_STREAM_FILE_NAME)) {
                        //ignore
                    } else {
                        pathList.add(_filelist.get(_repeat));
                    }
                }
            }

            filePaths = pathList.toArray(new String[0]);
        }

        String outputPath = FileUtils.getPath(this, uri);

        if (outputPath != null) {
            if (outputPath.startsWith(VmFileManager.quickGetPath(current.id))) {
                if (new File(outputPath).isFile()) FileUtils.delete(outputPath);
                DialogUtils.oopsDialog(this, getString(R.string.cannot_save_here_please_choose_another_location));
                return;
            }
        } else {
            outputPath = "";
        }

        isExporting = true;

        ImExporter importer = new ImExporter(this, current.id);
        String finalOutputPath = outputPath;
        importer.startExport(filePaths, realFolderPath != null ? realFolderPath + "/" + outputFileName : uri, new ImExporter.ImporterCallback() {
            @Override
            public void onCompleted() {
                cleanUp();

                File file = new File(finalOutputPath);
                if (realFolderPath != null)
                    file = new File(realFolderPath, file.getName());


                boolean isShowInFolder = file.exists() && file.getParent() != null && FileUtils.isFileExists(file.getParent());
                File finalFile = file;
                DialogUtils.threeDialog(ExportRomActivity.this,
                        getString(R.string.done),
                        !isShowInFolder ? getString(R.string.rom_successfully_exported) : getString(R.string.saved_in) + ": " + file.getAbsolutePath() + ".",
                        getString(!isShowInFolder ? R.string.ok : R.string.show_in_folder),
                        getString(R.string.share),
                        getString(R.string.exit),
                        true,
                        R.drawable.check_24px,
                        true,
                        () -> {
                            if (isShowInFolder) {
                                if (MainSettingsManager.getBuiltInFilePicker(ExportRomActivity.this)) {
                                    FilePickerDialog filePickerDialog = new FilePickerDialog();
                                    filePickerDialog.setLockHome(true);
                                    filePickerDialog.browse(ExportRomActivity.this, finalFile.getParent());
                                } else {
                                    FileUtils.openFolder(ExportRomActivity.this, finalFile.getParent());
                                }
                            }
                        },
                        () -> share(uri),
                        null,
                        null);
            }

            @Override
            public void onCanceled() {
                cleanUp();
                FileUtils.delete(ExportRomActivity.this, uri);
            }

            @Override
            public void onError() {
                cleanUp();
                FileUtils.delete(ExportRomActivity.this, uri);

                DialogUtils.twoDialog(ExportRomActivity.this,
                        getString(R.string.oops),
                        getString(R.string.something_went_wrong) + ":\n\n" + ZipUtils.lastErrorContent,
                        getString(R.string.ok),
                        getString(R.string.exit),
                        true,
                        R.drawable.error_96px,
                        true,
                        null,
                        () -> finish(),
                        null);
            }
        });

        isExporting = false;
    }

    void cleanUp() {
        try {
            VmFileManager.removeTemp(ExportRomActivity.this, current.id);
        } catch (Exception e) {
            Log.e(TAG, "startCreate: ", e);
        }
    }

    public void share(Uri fileUri) {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/zip");
        shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        Intent chooser = Intent.createChooser(shareIntent, getString(R.string.share_via));
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(chooser);
    }
}