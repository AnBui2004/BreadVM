package hey.bread.vm.main.core;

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

import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.utils.IOFileUtils;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.creator.BranchCreator;
import hey.bread.vm.creator.VMCreatorActivity;
import hey.bread.vm.creator.ExportRomActivity;
import hey.bread.vm.R;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.FirmwareManager;
import hey.bread.vm.manager.FreezeManager;
import hey.bread.vm.manager.UniversalActions;
import hey.bread.vm.manager.database.TreeBrowserDialog;
import hey.bread.vm.manager.VmActions;
import hey.bread.vm.manager.VmAudioManager;
import hey.bread.vm.manager.VmControllerDialog;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.VmTree;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;

import java.io.File;

public class RomOptionsDialog {
    public static void show(Activity activity, DataMainRoms vmConfig) {
        if (!vmConfig.isFolder && RunManager.exist(vmConfig.id)) {
            Config.vmID = vmConfig.id;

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
            if (vmConfig.isFolder) hideOptionsForVmOnly(v);
            bottomSheetDialog.setContentView(v);

            ImageView thumbnail = v.findViewById(R.id.ivIcon);
            TextView name = v.findViewById(R.id.textName);
            TextView arch = v.findViewById(R.id.textArch);

            name.setText(vmConfig.name);
            arch.setText(vmConfig.isFolder ? activity.getString(R.string.folder) : vmConfig.arch);


            if (!vmConfig.thumbnail.isEmpty() && IOFileUtils.exists(vmConfig.thumbnail)){
                File file = new File(vmConfig.thumbnail);
                Glide.with(thumbnail)
                        .load(file)
                        .signature(new ObjectKey(file.lastModified()))
                        .placeholder(vmConfig.isFolder ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                        .error(vmConfig.isFolder ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                        .into(thumbnail);
            } else if (VmFileManager.isScreenshotPngExists(vmConfig.id)) {
                File file = new File(VmFileManager.getScreenshotPng(vmConfig.id));
                Glide.with(thumbnail)
                        .load(file)
                        .signature(new ObjectKey(file.lastModified()))
                        .placeholder(vmConfig.isFolder ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                        .error(vmConfig.isFolder ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                        .into(thumbnail);
            } else if (vmConfig.isFolder) {
                thumbnail.setImageResource(R.drawable.default_folder_thumbnail);
            } else {
                thumbnail.setImageResource(VmTree.getDefaultThumbnail(vmConfig.name));
            }

            v.findViewById(R.id.btn_start).setOnClickListener(v4 -> {
                MainStartVM.startNow(activity, vmConfig);

                if (activity instanceof MainActivity mainActivity)
                    mainActivity.binding.searchview.hide();

                bottomSheetDialog.cancel();
            });

            if (vmConfig.pin) {
                ((ImageView) v.findViewById(R.id.iv_pin)).setImageDrawable(AppCompatResources.getDrawable(activity, R.drawable.keep_off_24px));
                ((TextView) v.findViewById(R.id.tv_pin)).setText(activity.getString(R.string.unpin));
            }

            v.findViewById(R.id.ln_pin).setOnClickListener(v9 -> {
                if (VmTree.pin(MainConfigs.currentBranch, vmConfig)) {
                    MainConfigs.refreshVmIds.add(vmConfig.id);

                    requestRefreshVmList(activity, vmConfig.id);

                    if (activity instanceof MainActivity mainActivity)
                        mainActivity.binding.searchview.hide();
                } else {
                    DialogUtils.oopsDialog(activity, activity.getString(R.string.pin_failed_content));
                }

                bottomSheetDialog.cancel();
            });

            if (VmTree.canMoveUp(activity, MainConfigs.currentBranch, vmConfig.id)) {
                v.findViewById(R.id.ln_move_up).setOnClickListener(v9 -> {
                    if (!VmTree.moveUp(activity, MainConfigs.currentBranch, vmConfig.id)) {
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

            if (VmTree.canMoveDown(activity, MainConfigs.currentBranch, vmConfig.id)) {
                v.findViewById(R.id.ln_move_down).setOnClickListener(v9 -> {
                    if (!VmTree.moveDown(activity, MainConfigs.currentBranch, vmConfig.id)) {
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
                if (vmConfig.isFolder) {
                    BranchCreator branchCreator = new BranchCreator(vmConfig);
                    branchCreator.show(((FragmentActivity) activity).getSupportFragmentManager(), "new_folder_dialog");
                } else {
                    activity.startActivity(new Intent(activity, VMCreatorActivity.class).putExtra("data", vmConfig).putExtra("VMID", vmConfig.id));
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
                DialogUtils.twoDialog(
                        activity,
                        activity.getString(R.string.clone),
                        activity.getString(R.string.would_you_like_to_create_a_copy_of_this_virtual_machine),
                        activity.getString(R.string.clone),
                        activity.getString(R.string.cancel),
                        true,
                        R.drawable.content_copy_24px,
                        true,
                        () -> {
                            ProgressDialog progressDialog = new ProgressDialog(activity);
                            progressDialog.setText(activity.getString(R.string.cloning));
                            progressDialog.show();

                            new Thread(() -> {
                                boolean isCloned = VmActions.clone(vmConfig);
                                activity.runOnUiThread(() -> {
                                    progressDialog.reset();

                                    if (isCloned) {
                                        requestRefreshVmList(activity, null);
                                    } else {
                                        DialogUtils.oopsDialog(activity, activity.getString(R.string.clone_failed_content));
                                    }
                                });
                            }).start();
                        },
                        null,
                        null
                );

                if (activity instanceof MainActivity mainActivity)
                    mainActivity.binding.searchview.hide();

                bottomSheetDialog.cancel();
            });

            v.findViewById(R.id.ln_cut).setOnClickListener(v10 -> {
                TreeBrowserDialog treeBrowserDialog = new TreeBrowserDialog();
                treeBrowserDialog.setBlockBranch(MainConfigs.currentBranch);
                if (vmConfig.isFolder) treeBrowserDialog.setBlockSecondaryBranch(vmConfig.id);
                treeBrowserDialog.setChooseButtonText(activity.getString(R.string.paste));
                if (!MainConfigs.historyBranchLevel.isEmpty())
                    treeBrowserDialog.setHomeBranch(MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 1).id);
                treeBrowserDialog.pick(activity, TreeBrowserDialog.TYPE_BRANCH, id -> {
                    VmTree.move(MainConfigs.currentBranch, vmConfig, id == null || id.isEmpty() ? VmTree.MAIN_BRANCH : id);
                    requestRefreshVmList(activity, vmConfig.id);
                });
                bottomSheetDialog.cancel();
            });

            v.findViewById(R.id.ln_cleanup).setOnClickListener(v5 -> {
                ProgressDialog progressDialog = new ProgressDialog(activity);
                progressDialog.setText(activity.getString(R.string.just_a_sec));
                progressDialog.show();

                new Thread(() -> {
                    VmFileManager.removeTemp(activity, vmConfig.id);
                    activity.runOnUiThread(() -> {
                        progressDialog.reset();
                        Toast.makeText(activity, activity.getString(R.string.done), Toast.LENGTH_SHORT).show();
                        bottomSheetDialog.cancel();
                    });
                }).start();
            });

            if (vmConfig.isUseDefaultBios && FirmwareManager.isAVarFileExist(VmFileManager.getPath(vmConfig.id)) && !FreezeManager.exist(vmConfig.id)) {
                v.findViewById(R.id.ln_reset_uefi_bios).setOnClickListener(v7 -> {
                    DialogUtils.twoDialog(
                            activity,
                            activity.getString(R.string.reset_uefi_bios),
                            activity.getString(R.string.reset_uefi_bios_note),
                            activity.getString(R.string.reset),
                            activity.getString(R.string.cancel),
                            true,
                            R.drawable.restore_page_24px,
                            true,
                            () -> {
                                ProgressDialog progressDialog = new ProgressDialog(activity);
                                progressDialog.show();

                                new Thread(() -> {
                                    FirmwareManager.erase(VmFileManager.getPath(vmConfig.id));
                                    activity.runOnUiThread(() -> {
                                        progressDialog.dismiss();
                                        Toast.makeText(activity, activity.getString(R.string.done), Toast.LENGTH_LONG).show();
                                    });
                                }).start();
                            },
                            null,
                            null);

                    bottomSheetDialog.cancel();
                });
            } else {
                v.findViewById(R.id.ln_reset_uefi_bios).setVisibility(GONE);
            }

            v.findViewById(R.id.ln_show_in_folder).setOnClickListener(v6 -> {
                if (new FilePickerSettingsData(activity).enable()) {
                    FilePickerDialog filePickerDialog = new FilePickerDialog();
                    filePickerDialog.setHomeName(vmConfig.name);
                    filePickerDialog.setLockHome(true);
                    filePickerDialog.browse(activity, VmFileManager.getPath(vmConfig.id));
                } else {
                    FileUtils.openFolder(activity, VmFileManager.getPath(vmConfig.id));
                }
                bottomSheetDialog.cancel();
            });

            v.findViewById(R.id.ln_remove).setOnClickListener(v1 -> {
                if (vmConfig.isFolder) {
                    DialogUtils.twoDialog(
                            activity,
                            vmConfig.name,
                            activity.getString(R.string.do_you_want_to_delete_this_folder),
                            activity.getString(R.string.remove),
                            activity.getString(R.string.cancel),
                            true,
                            R.drawable.delete_24px,
                            true,
                            () -> new Thread(() -> {
                                VmTree.deleteBranch(MainConfigs.currentBranch, vmConfig.id);
                                activity.runOnUiThread(() -> requestRefreshVmList(activity, vmConfig.id));
                            }).start(),
                            null,
                            null
                    );
                } else {
                    UniversalActions.requestDeleteVm(vmConfig.name, vmConfig.id, activity);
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
