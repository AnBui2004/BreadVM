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

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.PackageUtils;
import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.anbui.elephant.utils.ui.WindowUtils;
import com.google.gson.Gson;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.R;
import hey.bread.vm.manager.param.ParamGenerator;
import hey.bread.vm.creator.utils.ImExporter;
import hey.bread.vm.databinding.ActivityExportRomBinding;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;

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
    private DataItem current;

    String outputFileName;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivityExportRomBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowInsetsUtils.setOnApplyListener(findViewById(R.id.main));
        binding.appbar.post(() -> binding.appbar.setExpanded(false, false));
        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        binding.btnDone.setOnClickListener(v -> {
            binding.edAuthor.setEnabled(false);
            binding.edContent.setEnabled(false);
            binding.edAuthor.setEnabled(true);
            binding.edContent.setEnabled(true);

            if (new FilePickerSettingsData(this).enable()) {
                FilePickerDialog filePickerDialog = new FilePickerDialog();
                filePickerDialog.pick(this, FilePickerDialog.TYPE_FOLDER, (path -> new Thread(() -> {
                    String exportFolder = path + "/";
                    String outputPath;
                    String outputFileName = current.getName() + ".cvbi7";

                    if (!IOFileUtils.exists(exportFolder + current.getName() + ".cvbi7")) {
                        outputPath = exportFolder + outputFileName;
                    } else {
                        int prefix = 0;
                        while (true) {
                            if (!IOFileUtils.exists(exportFolder + current.getName() + " (" + prefix + ").cvbi7")) {
                                outputFileName = current.getName() + " (" + prefix + ").cvbi7";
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
                this.outputFileName = current.getName() + ".cvbi7";
                folderPicker.launch(current.getName() + ".cvbi7");
            }
        });

        data = getSharedPreferences("data", Activity.MODE_PRIVATE);

        binding.edAuthor.setText(data.getString("author", ""));
        binding.edContent.setText(data.getString("desc", ""));

        DataItem waitingData = SDK_INT >= Build.VERSION_CODES.TIRAMISU ? getIntent().getSerializableExtra("data", DataItem.class) : (DataItem) getIntent().getSerializableExtra("data");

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
        String getRomPath = VmFileManager.getPath(current.getId());
        HashMap<String, Object> vmConfigMap = new HashMap<>();

        vmConfigMap.put("breadVersionCode", PackageUtils.versionCode(getApplicationContext()));

        vmConfigMap.put("name", current.getName());

        if (IOFileUtils.exists(current.getThumbnail()))
            vmConfigMap.put("thumbnail", new File(Objects.requireNonNull(Uri.parse(current.getThumbnail()).getPath())).getName());

        vmConfigMap.put("machine", current.getMachine());

        if (current.getArch().equals(MainSettingsManager.X86_64_ARCH) ||
                current.getArch().equals(MainSettingsManager.I386_ARCH))
            vmConfigMap.put("hpet", current.isHpet());

        vmConfigMap.put("cpu", current.getCpu());
        vmConfigMap.put("cores", current.getCores());
        vmConfigMap.put("threads", current.getThreads());
        if (!current.getArch().equals(MainSettingsManager.PPC_ARCH))
            vmConfigMap.put("nvirt", current.isNvirt());

        vmConfigMap.put("memory", current.getMemory());

        vmConfigMap.put("battery", current.isBattery());

        vmConfigMap.put("usbController", current.getUsbController());
        vmConfigMap.put("mouse", current.getMouse());
        vmConfigMap.put("keyboard", current.getKeyboard());

        if (IOFileUtils.exists(current.getHd0()))
            vmConfigMap.put("hd0", new File(Objects.requireNonNull(Uri.parse(current.getHd0()).getPath())).getName());

        if (IOFileUtils.exists(current.getHd1()))
            vmConfigMap.put("hd1", new File(Objects.requireNonNull(Uri.parse(current.getHd1()).getPath())).getName());

        vmConfigMap.put("hdInterface", current.getHdInterface());
        vmConfigMap.put("hdL2CacheSize", current.getHdL2CacheSize());

        if (IOFileUtils.exists(current.getCdrom0()))
            vmConfigMap.put("cdrom0", new File(Objects.requireNonNull(Uri.parse(current.getCdrom0()).getPath())).getName());

        if (IOFileUtils.exists(current.getCdrom1()))
            vmConfigMap.put("cdrom1", new File(Objects.requireNonNull(Uri.parse(current.getCdrom1()).getPath())).getName());

        if (IOFileUtils.exists(current.getFda()))
            vmConfigMap.put("fda", new File(Objects.requireNonNull(Uri.parse(current.getFda()).getPath())).getName());

        if (IOFileUtils.exists(current.getFdb()))
            vmConfigMap.put("fdb", new File(Objects.requireNonNull(Uri.parse(current.getFdb()).getPath())).getName());

        vmConfigMap.put("sharedFolder", current.isSharedFolder());

        vmConfigMap.put("graphicCard", current.getGraphicCard());

        vmConfigMap.put("networkCard", current.getNetworkCard());

        vmConfigMap.put("wifi", current.isWifi());

        vmConfigMap.put("soundCard", current.getSoundCard());

        vmConfigMap.put("bootFrom", current.getBootFrom());
        vmConfigMap.put("isShowBootMenu", current.isShowBootMenu());
        vmConfigMap.put("isUseLocalTime", current.isUseLocalTime());

        vmConfigMap.put("isUseUefi", current.isUseUefi());
        vmConfigMap.put("isUseDefaultBios", current.isUseDefaultBios());

        vmConfigMap.put("accel", current.getAccel());
        vmConfigMap.put("accelCacheSize", current.getAccelCacheSize());

        vmConfigMap.put("extra", VmFileManager.pathToTextMark(this, current.getId(), current.getExtra()));
        vmConfigMap.put("arch", current.getArch());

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

        vmConfigMap.put("versioncode", PackageUtils.versionCode(getApplicationContext()));

        String tempFolder = VmFileManager.getTempPath(this, current.getId() + "/export");

        IOFileUtils.writeString(tempFolder, VmFileManager.CONFIG_FILE_NAME, new Gson().toJson(vmConfigMap));

        String[] filePaths = new String[0];

        ArrayList<String> _filelist = new ArrayList<>();
        IOFileUtils.getList(VmFileManager.getPath(current.getId()), _filelist);
        if (!_filelist.isEmpty()) {
            ArrayList<String> pathList = new ArrayList<>();

            for (int _repeat = 0; _repeat < _filelist.size(); _repeat++) {
                if (!_filelist.get(_repeat).endsWith("vmID.txt") &&  // It is used for backward compatibility.
                        !_filelist.get(_repeat).endsWith("vmID.old.txt")) {

                    if (_filelist.get(_repeat).endsWith(VmFileManager.CONFIG_FILE_NAME) || _filelist.get(_repeat).endsWith(VmFileManager.OLD_CONFIG_FILE_NAME)) {
                        pathList.add(tempFolder + VmFileManager.CONFIG_FILE_NAME);
                    } else if (_filelist.get(_repeat).endsWith(VmFileManager.SNAPSHOT_SH_FILE_NAME)) {
                        if (VmFileManager.isSnapshotBinExists(current.getId())) {
                            String snapshotParams = IOFileUtils.read(_filelist.get(_repeat));
                            if (snapshotParams != null && !snapshotParams.isEmpty()) {
                                snapshotParams = ParamGenerator.removeQmpParams(snapshotParams);
                                snapshotParams = ParamGenerator.removeDisplayParams(snapshotParams);
                                IOFileUtils.writeString(tempFolder, VmFileManager.SNAPSHOT_SH_FILE_NAME, VmFileManager.pathToTextMark(this, current.getId(), snapshotParams));
                                pathList.add(tempFolder + VmFileManager.SNAPSHOT_SH_FILE_NAME);
                            }
                        }
                    } else if (_filelist.get(_repeat).endsWith(VmFileManager.CREATE_COMMAND_CONFIG_FILE_NAME)) {
                        String rawParamNotebookConfig = IOFileUtils.read(_filelist.get(_repeat));
                        if (rawParamNotebookConfig != null && !rawParamNotebookConfig.isEmpty()) {
                            IOFileUtils.writeString(tempFolder, VmFileManager.CREATE_COMMAND_CONFIG_FILE_NAME, VmFileManager.pathToTextMark(this, current.getId(), rawParamNotebookConfig));
                            pathList.add(tempFolder + VmFileManager.CREATE_COMMAND_CONFIG_FILE_NAME);
                        }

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
            if (outputPath.startsWith(VmFileManager.quickGetPath(current.getId()))) {
                if (new File(outputPath).isFile()) IOFileUtils.delete(outputPath);
                DialogUtils.oopsDialog(this, getString(R.string.cannot_save_here_please_choose_another_location));
                return;
            }
        } else {
            outputPath = "";
        }

        isExporting = true;

        ImExporter importer = new ImExporter(this, current.getId());
        String finalOutputPath = outputPath;
        importer.startExport(filePaths, realFolderPath != null ? realFolderPath + "/" + outputFileName : uri, new ImExporter.ImporterCallback() {
            @Override
            public void onCompleted() {
                cleanUp();

                File file = new File(finalOutputPath);
                if (realFolderPath != null)
                    file = new File(realFolderPath, file.getName());


                boolean isShowInFolder = file.exists() && file.getParent() != null && IOFileUtils.exists(file.getParent());
                File finalFile = file;
                new AlertDialog()
                        .setIcon(R.drawable.check_24px)
                        .setTitle(R.string.done)
                        .setMessage(!isShowInFolder ? getString(R.string.rom_successfully_exported) : getString(R.string.saved_in) + ": " + file.getAbsolutePath() + ".")
                        .setOnPositiveButtonClicked(!isShowInFolder ? R.string.ok : R.string.show_in_folder, () -> {
                            if (isShowInFolder) {
                                if (new FilePickerSettingsData(ExportRomActivity.this).enable()) {
                                    FilePickerDialog filePickerDialog = new FilePickerDialog();
                                    filePickerDialog.setLockHome(true);
                                    filePickerDialog.browse(ExportRomActivity.this, finalFile.getParent());
                                } else {
                                    FileUtils.openFolder(ExportRomActivity.this, finalFile.getParent());
                                }
                            }
                        })
                        .setOnNegativeButtonClicked(R.string.share, () -> share(uri))
                        .setOnNeutralButtonClicked(R.string.exit, () -> finish())
                        .setEqualButtons(true)
                        .showDialog(ExportRomActivity.this);
            }

            @Override
            public void onCanceled() {
                cleanUp();
                IOFileUtils.delete(ExportRomActivity.this, uri);
            }

            @Override
            public void onError(Exception exception) {
                cleanUp();
                IOFileUtils.delete(ExportRomActivity.this, uri);
                DialogUtils.oopsDialog(ExportRomActivity.this, getString(R.string.something_went_wrong) + ":\n\n" + exception.getMessage());
            }
        });

        isExporting = false;
    }

    void cleanUp() {
        try {
            VmFileManager.removeTemp(ExportRomActivity.this, current.getId());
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