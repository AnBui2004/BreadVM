package hey.bread.vm.settings;

import static android.content.Intent.ACTION_VIEW;
import static android.view.View.GONE;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.PackageUtils;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import hey.bread.vm.databinding.ActivityMinitoolsBinding;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.manager.ProcessManager;
import hey.bread.vm.manager.UniversalActions;
import com.anbui.elephant.database.DatabaseTree;

import hey.bread.vm.manager.VmServiceManager;
import hey.bread.vm.setupwizard.SetupWizard2Activity;
import hey.bread.vm.utils.CommandUtils;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.ListUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

public class Minitools extends AppCompatActivity {
    private final String TAG = "Minitools";
    private ActivityMinitoolsBinding binding;
    private final ArrayList<HashMap<String, Object>> mirrorlist = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMinitoolsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
//        UIUtils.setOnApplyWindowInsetsListener(findViewById(R.id.main));

        setSupportActionBar(binding.toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        binding.toolbar.setTitle(getString(R.string.mini_tools));

        binding.setupsoundfortermux.setOnClickListener(v -> {
            if (PackageUtils.installed(getApplicationContext(), "com.termux")) {
                new AlertDialog()
                        .setIcon(R.drawable.volume_up_24px)
                        .setTitle(R.string.setup_sound)
                        .setMessage(R.string.setup_sound_guide_content)
                        .setOnPositiveButtonClicked(R.string.start_setup, () -> {
                            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                            ClipData clip = ClipData.newPlainText("Setup", "curl -o setup.sh https://raw.githubusercontent.com/AnBui2004/termux/refs/heads/main/installpulseaudio.sh && chmod +rwx setup.sh && ./setup.sh && rm setup.sh");
                            clipboard.setPrimaryClip(clip);
                            Intent intent = getPackageManager()
                                    .getLaunchIntentForPackage("com.termux");

                            if (intent != null) {
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(intent);
                            }
                            Toast.makeText(getApplicationContext(), getResources().getString(R.string.copied), Toast.LENGTH_LONG).show();
                        })
                        .setOnNegativeButtonClicked(R.string.cancel)
                        .showDialog(Minitools.this);
            } else {
                new AlertDialog()
                        .setIcon(R.drawable.arrow_downward_24px)
                        .setTitle(R.string.termux_is_not_installed)
                        .setMessage(R.string.you_need_to_install_termux)
                        .setOnPositiveButtonClicked(R.string.install, () -> {
                            Intent intent = new Intent();
                            intent.setAction(ACTION_VIEW);
                            intent.setData(Uri.parse("https://github.com/termux/termux-app/releases"));
                            startActivity(intent);
                        })
                        .setOnNegativeButtonClicked(R.string.cancel)
                        .showDialog(Minitools.this);
            }

        });

        binding.mirror.setOnClickListener(v -> VMCreatorSelector.showDialog(Minitools.this, mirrorlist, MainSettingsManager.getSelectedMirror(this), ((position, name, value) -> {
            MainSettingsManager.setSelectedMirror(Minitools.this, position);
            CommandUtils.run(value + "&& exit", false, Minitools.this);
        }), getString(R.string.mirrors)));

        binding.cleanup.setOnClickListener(v -> new AlertDialog()
                .setIcon(R.drawable.cleaning_services_24px)
                .setTitle(R.string.clean_up)
                .setMessage(R.string.clean_up_content)
                .setOnPositiveButtonClicked(R.string.clean_up, this::cleanUp)
                .setOnNegativeButtonClicked(R.string.cancel)
                .showDialog(Minitools.this));

        binding.restore.setOnClickListener(v -> new AlertDialog()
                .setIcon(R.drawable.settings_backup_restore_24px)
                .setTitle(R.string.restore)
                .setMessage(R.string.restore_content)
                .setOnPositiveButtonClicked(R.string.continuetext, this::restore)
                .setOnNegativeButtonClicked(R.string.cancel)
                .showDialog(Minitools.this));

        binding.deleteallvm.setOnClickListener(v -> new AlertDialog()
                .setIcon(R.drawable.delete_24px)
                .setTitle(R.string.delete_all_vm)
                .setMessage(R.string.delete_all_vm_content)
                .setOnPositiveButtonClicked(R.string.delete_all, this::eraserAllVM)
                .setOnNegativeButtonClicked(R.string.cancel)
                .setNegativeBehavior(true)
                .setError(true)
                .showDialog(Minitools.this));

        binding.deleteall.setOnClickListener(v -> new AlertDialog()
                .setIcon(R.drawable.delete_forever_24px)
                .setTitle(R.string.delete_all)
                .setMessage(R.string.delete_all_content)
                .setOnPositiveButtonClicked(R.string.delete_all, this::eraserData)
                .setOnNegativeButtonClicked(R.string.cancel)
                .setNegativeBehavior(true)
                .setError(true)
                .showDialog(Minitools.this));

        binding.reinstallsystem.setOnClickListener(v -> new AlertDialog()
                .setIcon(R.drawable.system_update_24px)
                .setTitle(R.string.reinstall_system)
                .setMessage(R.string.reinstall_system_content)
                .setOnPositiveButtonClicked(R.string.continuetext, this::eraserSystem)
                .setOnNegativeButtonClicked(R.string.cancel)
                .setNegativeBehavior(true)
                .showDialog(Minitools.this));

//        if (FirmwareManager.isExistOne()) {
//            binding.lnResetUefiBios.setOnClickListener(v -> {
//                ProgressDialog progressDialog = new ProgressDialog(this);
//                progressDialog.setText(getString(R.string.just_a_sec));
//                progressDialog.show();
//
//                new Thread(() -> {
//                    boolean isQemuRunning = ProcessManager.isQemuRunning(this);
//                    runOnUiThread(() -> {
//                        progressDialog.dismiss();
//
//                        if (isQemuRunning) {
//                            DialogUtils.oopsDialog(Minitools.this, getString(R.string.need_to_shut_down_all_running_vm_note));
//                        } else {
//                            DialogUtils.twoDialog(
//                                    Minitools.this,
//                                    getString(R.string.reset_uefi_bios),
//                                    getString(R.string.reset_uefi_bios_note),
//                                    getString(R.string.reset),
//                                    getString(R.string.cancel),
//                                    true,
//                                    R.drawable.restore_page_24px,
//                                    true,
//                                    () -> {
//                                        progressDialog.show();
//
//                                        new Thread(() -> {
//                                            FirmwareManager.erase();
//                                            runOnUiThread(() -> {
//                                                progressDialog.dismiss();
//
//                                                binding.lnResetUefiBios.setVisibility(GONE);
//                                                Toast.makeText(Minitools.this, getString(R.string.done), Toast.LENGTH_LONG).show();
//                                            });
//                                        }).start();
//                                    },
//                                    null,
//                                    null);
//                        }
//                    });
//                }).start();
//            });
//        } else {
//            binding.lnResetUefiBios.setVisibility(GONE);
//        }

        ListUtils.setupMirrorListForListmap(mirrorlist);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {

        return switch (item.getItemId()) {
            case 0 -> true;
            case android.R.id.home -> {
                finish();
                yield true;
            }
            default -> super.onOptionsItemSelected(item);
        };
    }

    private void cleanUp() {
        ProgressDialog progressDialog = new ProgressDialog(this);

        new Thread(() -> {
            int result = UniversalActions.cleanUp();

            runOnUiThread(() -> {
                progressDialog.reset();
                new AlertDialog()
                        .setIcon(R.drawable.cleaning_services_24px)
                        .setTitle(R.string.done)
                        .setMessage(result + " " + getString(R.string.items_have_been_cleared))
                        .setOnPositiveButtonClicked(R.string.show_recycle_bin, () -> {
                            IOFileUtils.makeDirectory(AppConfig.recycleBinDirectory);
                            if (new FilePickerSettingsData(this).enable()) {
                                FilePickerDialog filePickerDialog = new FilePickerDialog();
                                filePickerDialog.setHomeName(getString(R.string.app_name));
                                filePickerDialog.setLockHome(true);
                                filePickerDialog.browse(this, AppConfig.recycleBinDirectory);
                            } else {
                                try {
                                    FileUtils.openFolder(this, AppConfig.recycleBinDirectory);
                                } catch (Exception e) {
                                    DialogUtils.oopsDialog(this, getString(R.string.something_went_wrong));
                                }
                            }
                        })
                        .setOnNegativeButtonClicked(R.string.close)
                        .showDialog(this);

                binding.restore.setVisibility(GONE);
                binding.cleanup.setVisibility(GONE);
            });
        }).start();
    }

    private void restore() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setText(getString(R.string.just_a_sec));
        progressDialog.show();
        new Thread(() -> {
            int result = UniversalActions.restoreAll();
            runOnUiThread(() -> {
                progressDialog.dismiss();
                new AlertDialog()
                        .setIcon(R.drawable.settings_backup_restore_24px)
                        .setTitle(R.string.done)
                        .setMessage(getString(R.string.restored) + " " + result + ".")
                        .setOnPositiveButtonClicked(R.string.ok)
                        .showDialog(Minitools.this);
                binding.restore.setVisibility(GONE);
            });
        }).start();
    }

    private void eraserAllVM() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setText(getString(R.string.just_a_moment));
        progressDialog.show();

        new Thread(() -> {
            ProcessManager.killAllQemu(this);
            VmServiceManager.forceStopService(this);
            IOFileUtils.delete(new File(AppConfig.vmFolder));
            IOFileUtils.delete(new File(AppConfig.recycleBinDirectory));
            IOFileUtils.delete(new File(AppConfig.vmTree));
            IOFileUtils.delete(new File(AppConfig.databaseFile));
            File vDir = new File(AppConfig.mainDirectory);
            if (!vDir.mkdirs()) Log.e(TAG, "Unable to create folder: " + AppConfig.mainDirectory);
            IOFileUtils.writeString(AppConfig.databaseFile, "[]");
            IOFileUtils.writeString(DatabaseTree.getBranchPath(), "[]");

            runOnUiThread(() -> {
                progressDialog.dismiss();
                binding.cleanup.setVisibility(GONE);
                binding.restore.setVisibility(GONE);
                binding.deleteallvm.setVisibility(GONE);
                Toast.makeText(this, getResources().getString(R.string.done), Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private void eraserData() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setText(getString(R.string.just_a_moment));
        progressDialog.show();

        new Thread(() -> {
            ProcessManager.killAllQemu(this);
            VmServiceManager.forceStopService(this);
            IOFileUtils.delete(new File(AppConfig.mainDirectory));
            File vDir = new File(AppConfig.mainDirectory);
            if (!vDir.mkdirs()) Log.e(TAG, "Unable to create folder: " + AppConfig.mainDirectory);
            IOFileUtils.writeString(AppConfig.databaseFile, "[]");

           runOnUiThread(() -> {
                progressDialog.dismiss();
                binding.cleanup.setVisibility(GONE);
                binding.restore.setVisibility(GONE);
                binding.deleteallvm.setVisibility(GONE);
                binding.deleteall.setVisibility(GONE);
                Toast.makeText(this, getResources().getString(R.string.done), Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private void eraserSystem() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setText(getString(R.string.just_a_moment));
        progressDialog.show();

        new Thread(() -> {
            MainActivity.isActivate = false;
            AppConfig.needreinstallsystem = true;
            ProcessManager.killAllQemu(this);
            VmServiceManager.forceStopService(this);
            IOFileUtils.delete(new File(getFilesDir().getAbsolutePath() + "/data"));
            IOFileUtils.delete(new File(getFilesDir().getAbsolutePath() + "/distro"));
            IOFileUtils.delete(new File(getFilesDir().getAbsolutePath() + "/usr"));

            runOnUiThread(() -> {
                progressDialog.dismiss();
                Intent intent = new Intent();
                intent.setClass(this, SetupWizard2Activity.class);
                startActivity(intent);
                finishAffinity();
            });
        }).start();
    }
}