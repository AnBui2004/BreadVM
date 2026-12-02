package hey.bread.vm.main.core;

import hey.bread.vm.utils.UIUtils;

import static android.view.View.GONE;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.utils.IOFileUtils;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import hey.bread.qemu.Config;
import hey.bread.vm.creator.BranchCreator;
import hey.bread.vm.creator.VMCreatorActivity;
import hey.bread.vm.creator.ExportRomActivity;
import hey.bread.vm.R;
import hey.bread.vm.main.MainActivity;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.FirmwareManager;
import hey.bread.vm.manager.FreezeManager;
import hey.bread.vm.manager.UniversalActions;
import com.anbui.elephant.database.TreeBrowserDialog;
import hey.bread.vm.manager.VmActions;
import hey.bread.vm.manager.VmAudioManager;
import hey.bread.vm.manager.VmControllerDialog;
import hey.bread.vm.manager.VmFileManager;
import com.anbui.elephant.database.DatabaseTree;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;

import java.io.File;

public class RomOptionsDialog {
    public static void show(Activity activity, DataItem vmConfig) {
        if (!vmConfig.isFolder() && RunManager.exist(vmConfig.getId())) {
            Config.vmID = vmConfig.getId();

            VmControllerDialog vmControllerDialog = new VmControllerDialog();
            vmControllerDialog.audioStreamer = VmAudioManager.audioStreamer;
            vmControllerDialog.vmConfig = vmConfig;
            vmControllerDialog.show(((FragmentActivity) activity).getSupportFragmentManager(), "VmControllerDialog");
        } else {
            BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(activity);

            bottomSheetDialog.setOnShowListener(d -> {
                BottomSheetBehavior<FrameLayout> behavior = bottomSheetDialog.getBehavior();
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            });

            View v = activity.getLayoutInflater().inflate(R.layout.rom_options_dialog, null);
            if (vmConfig.isFolder()) hideOptionsForVmOnly(v);
            bottomSheetDialog.setContentView(v);

            ImageView thumbnail = v.findViewById(R.id.ivIcon);
            TextView name = v.findViewById(R.id.textName);
            TextView arch = v.findViewById(R.id.textArch);

            name.setText(vmConfig.getName());
            arch.setText(vmConfig.isFolder() ? activity.getString(R.string.folder) : vmConfig.getArch());


            if (!vmConfig.getThumbnail().isEmpty() && IOFileUtils.exists(vmConfig.getThumbnail())){
                File file = new File(vmConfig.getThumbnail());
                Glide.with(thumbnail)
                        .load(file)
                        .signature(new ObjectKey(file.lastModified()))
                        .placeholder(vmConfig.isFolder() ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                        .error(vmConfig.isFolder() ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                        .into(thumbnail);
            } else if (VmFileManager.isScreenshotPngExists(vmConfig.getId())) {
                File file = new File(VmFileManager.getScreenshotPng(vmConfig.getId()));
                Glide.with(thumbnail)
                        .load(file)
                        .signature(new ObjectKey(file.lastModified()))
                        .placeholder(vmConfig.isFolder() ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                        .error(vmConfig.isFolder() ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                        .into(thumbnail);
            } else if (vmConfig.isFolder()) {
                thumbnail.setImageResource(R.drawable.default_folder_thumbnail);
            } else {
                thumbnail.setImageResource(UIUtils.getDefaultThumbnail(vmConfig.getName()));
            }

            v.findViewById(R.id.btn_start).setOnClickListener(v4 -> {
                MainStartVM.startNow(activity, vmConfig);

                if (activity instanceof MainActivity mainActivity)
                    mainActivity.binding.searchview.hide();

                bottomSheetDialog.cancel();
            });

            if (vmConfig.isPin()) {
                ((ImageView) v.findViewById(R.id.iv_pin)).setImageDrawable(AppCompatResources.getDrawable(activity, R.drawable.keep_off_24px));
                ((TextView) v.findViewById(R.id.tv_pin)).setText(activity.getString(R.string.unpin));
            }

            v.findViewById(R.id.ln_pin).setOnClickListener(v9 -> {
                if (DatabaseTree.pin(MainConfigs.currentBranch, vmConfig)) {
                    MainConfigs.refreshVmIds.add(vmConfig.getId());

                    requestRefreshVmList(activity, vmConfig.getId());

                    if (activity instanceof MainActivity mainActivity)
                        mainActivity.binding.searchview.hide();
                } else {
                    DialogUtils.oopsDialog(activity, activity.getString(R.string.pin_failed_content));
                }

                bottomSheetDialog.cancel();
            });

            if (DatabaseTree.canMoveUp(activity, MainConfigs.currentBranch, vmConfig.getId())) {
                v.findViewById(R.id.ln_move_up).setOnClickListener(v9 -> {
                    if (!DatabaseTree.moveUp(activity, MainConfigs.currentBranch, vmConfig.getId())) {
                        DialogUtils.oopsDialog(activity, activity.getString(R.string.something_went_wrong_please_try_again_later));
                        return;
                    }

                    if (activity instanceof MainActivity mainActivity)
                        mainActivity.binding.searchview.hide();

                    requestRefreshVmList(activity, null);

                    bottomSheetDialog.cancel();
                });
            } else {
                v.findViewById(R.id.ln_move_up).setVisibility(GONE);
            }

            if (DatabaseTree.canMoveDown(activity, MainConfigs.currentBranch, vmConfig.getId())) {
                v.findViewById(R.id.ln_move_down).setOnClickListener(v9 -> {
                    if (!DatabaseTree.moveDown(activity, MainConfigs.currentBranch, vmConfig.getId())) {
                        DialogUtils.oopsDialog(activity, activity.getString(R.string.something_went_wrong_please_try_again_later));
                        return;
                    }

                    if (activity instanceof MainActivity mainActivity)
                        mainActivity.binding.searchview.hide();

                    requestRefreshVmList(activity, null);

                    bottomSheetDialog.cancel();
                });
            } else {
                v.findViewById(R.id.ln_move_down).setVisibility(GONE);
            }

            v.findViewById(R.id.ln_edit).setOnClickListener(v3 -> {
                if (vmConfig.isFolder()) {
                    BranchCreator branchCreator = new BranchCreator(vmConfig);
                    branchCreator.show(((FragmentActivity) activity).getSupportFragmentManager(), "new_folder_dialog");
                } else {
                    activity.startActivity(new Intent(activity, VMCreatorActivity.class).putExtra("data", vmConfig).putExtra("VMID", vmConfig.getId()));
                }

                if (activity instanceof MainActivity mainActivity)
                    mainActivity.binding.searchview.hide();

                bottomSheetDialog.cancel();
            });

            v.findViewById(R.id.ln_export).setOnClickListener(v2 -> {
                Intent intent = new Intent();
                intent.setClass(activity, ExportRomActivity.class);
                intent.putExtra("data", vmConfig);
                activity.startActivity(intent);
                bottomSheetDialog.cancel();
            });

            v.findViewById(R.id.ln_clone).setOnClickListener(v8 -> {
                new AlertDialog()
                        .setIcon(R.drawable.content_copy_24px)
                        .setTitle(R.string.clone)
                        .setMessage(R.string.would_you_like_to_create_a_copy_of_this_virtual_machine)
                        .setOnPositiveButtonClicked(R.string.clone, () -> {
                            ProgressDialog progressDialog = new ProgressDialog(activity);
                            progressDialog.setText(activity.getString(R.string.cloning));
                            progressDialog.show();

                            new Thread(() -> {
                                boolean isCloned = VmActions.clone(MainConfigs.currentBranch, vmConfig);
                                activity.runOnUiThread(() -> {
                                    progressDialog.reset();

                                    if (isCloned) {
                                        requestRefreshVmList(activity, null);
                                    } else {
                                        DialogUtils.oopsDialog(activity, activity.getString(R.string.clone_failed_content));
                                    }
                                });
                            }).start();
                        })
                        .setOnNegativeButtonClicked(R.string.cancel)
                        .setEqualButtons(true)
                        .setNegativeBehavior(true)
                        .showDialog(activity);

                if (activity instanceof MainActivity mainActivity)
                    mainActivity.binding.searchview.hide();

                bottomSheetDialog.cancel();
            });

            v.findViewById(R.id.ln_cut).setOnClickListener(v10 -> {
                TreeBrowserDialog treeBrowserDialog = new TreeBrowserDialog();
                treeBrowserDialog.setBlockBranch(MainConfigs.currentBranch);
                if (vmConfig.isFolder()) treeBrowserDialog.setBlockSecondaryBranch(vmConfig.getId());
                treeBrowserDialog.setChooseButtonText(activity.getString(R.string.paste));
                if (!MainConfigs.historyBranchLevel.isEmpty())
                    treeBrowserDialog.setHistory(MainConfigs.historyBranchLevel);
                treeBrowserDialog.pick(activity, TreeBrowserDialog.TYPE_BRANCH, id -> {
                    DatabaseTree.move(MainConfigs.currentBranch, vmConfig, id == null || id.isEmpty() ? DatabaseTree.MAIN_BRANCH : id);
                    requestRefreshVmList(activity, vmConfig.getId());
                });
                bottomSheetDialog.cancel();
            });

            v.findViewById(R.id.ln_cleanup).setOnClickListener(v5 -> {
                ProgressDialog progressDialog = new ProgressDialog(activity);
                progressDialog.setText(activity.getString(R.string.just_a_sec));
                progressDialog.show();

                new Thread(() -> {
                    VmFileManager.removeTemp(activity, vmConfig.getId());
                    activity.runOnUiThread(() -> {
                        progressDialog.reset();
                        Toast.makeText(activity, activity.getString(R.string.done), Toast.LENGTH_SHORT).show();
                        bottomSheetDialog.cancel();
                    });
                }).start();
            });

            if (vmConfig.isUseDefaultBios() && FirmwareManager.isAVarFileExist(VmFileManager.getPath(vmConfig.getId())) && !FreezeManager.exist(vmConfig.getId())) {
                v.findViewById(R.id.ln_reset_uefi_bios).setOnClickListener(v7 -> {
                    new AlertDialog()
                            .setIcon(R.drawable.restore_page_24px)
                            .setTitle(R.string.reset_uefi_bios)
                            .setMessage(R.string.reset_uefi_bios_note)
                            .setOnPositiveButtonClicked(R.string.reset, () -> {
                                ProgressDialog progressDialog = new ProgressDialog(activity);
                                progressDialog.show();

                                new Thread(() -> {
                                    FirmwareManager.erase(VmFileManager.getPath(vmConfig.getId()));
                                    activity.runOnUiThread(() -> {
                                        progressDialog.dismiss();
                                        Toast.makeText(activity, activity.getString(R.string.done), Toast.LENGTH_LONG).show();
                                    });
                                }).start();
                            })
                            .setOnNegativeButtonClicked(R.string.cancel)
                            .setNegativeBehavior(true)
                            .showDialog(activity);

                    bottomSheetDialog.cancel();
                });
            } else {
                v.findViewById(R.id.ln_reset_uefi_bios).setVisibility(GONE);
            }

            v.findViewById(R.id.ln_show_in_folder).setOnClickListener(v6 -> {
                if (new FilePickerSettingsData(activity).enable()) {
                    FilePickerDialog filePickerDialog = new FilePickerDialog();
                    filePickerDialog.setHomeName(vmConfig.getName());
                    filePickerDialog.setLockHome(true);
                    filePickerDialog.browse(activity, VmFileManager.getPath(vmConfig.getId()));
                } else {
                    FileUtils.openFolder(activity, VmFileManager.getPath(vmConfig.getId()));
                }
                bottomSheetDialog.cancel();
            });

            v.findViewById(R.id.ln_remove).setOnClickListener(v1 -> {
                if (vmConfig.isFolder()) {
                    new AlertDialog()
                            .setIcon(R.drawable.delete_24px)
                            .setTitle(activity.getString(R.string.remove) + " " + vmConfig.getName())
                            .setMessage(R.string.do_you_want_to_remove_this_folder)
                            .setOnPositiveButtonClicked(R.string.remove, () -> new Thread(() -> {
                                if (MainConfigs.historyBranchLevel.size() > 1) {
                                    DatabaseTree.deleteBranch(MainConfigs.currentBranch, vmConfig.getId(), MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 1).getId());
                                } else {
                                    DatabaseTree.deleteBranch(MainConfigs.currentBranch, vmConfig.getId());
                                }
                                activity.runOnUiThread(() -> requestRefreshVmList(activity, vmConfig.getId()));
                            }).start())
                            .setOnNegativeButtonClicked(R.string.cancel)
                            .setError(true)
                            .setNegativeBehavior(true)
                            .showDialog(activity);
                } else {
                    UniversalActions.requestDeleteVm(vmConfig.getName(), vmConfig.getId(), activity);
                }

                if (activity instanceof MainActivity mainActivity)
                    mainActivity.binding.searchview.hide();

                bottomSheetDialog.cancel();
            });

            bottomSheetDialog.show();
        }
    }

    public static void requestRefreshVmList(Activity activity, String vmId) {
        if (vmId != null) MainConfigs.refreshVmIds.add(vmId);
        SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) activity).get(SharedViewModel.class);
        sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));
    }

    public static void hideOptionsForVmOnly(View view) {
        if (view == null) return;

        if ("only_for_vm".equals(view.getTag())) {
            view.setVisibility(GONE);
        }

        if (view instanceof ViewGroup viewGroup) {
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                hideOptionsForVmOnly(viewGroup.getChildAt(i));
            }
        }
    }
}
