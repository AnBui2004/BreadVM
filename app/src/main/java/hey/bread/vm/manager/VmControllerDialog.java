package hey.bread.vm.manager;

import android.androidVNC.ConnectionBean;
import android.androidVNC.VncCanvas;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.sound.AudioStreamer;
import com.anbui.elephant.utils.IOFileUtils;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.qemu.MainVNCActivity;
import hey.bread.qemu.VNCConfig;
import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.databinding.DialogChangeRemovableDevicesBinding;
import hey.bread.vm.main.core.DisplaySystem;
import com.anbui.elephant.database.bread.DataItem;

import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.manager.database.VmPicker;
import hey.bread.vm.manager.device.UsbOtgDirectManager;
import hey.bread.vm.manager.qmp.ChangeDeviceDialog;
import hey.bread.vm.manager.qmp.QemuConsoleDialog;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.settings.NearbyDevicesSettingsActivity;
import hey.bread.vm.settings.VNCSettingsActivity;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.PermissionUtils;
import hey.bread.vm.x11.X11Activity;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class VmControllerDialog extends DialogFragment {

    private DialogChangeRemovableDevicesBinding binding;
    private String infoBlock = "";
    DataItem vmConfig;
    public AudioStreamer audioStreamer;
    public VncCanvas vncCanvas;
    public View screenshotFrame;

    float lastVolume;

    public VmControllerDialog(DataItem vmConfig) {
        this.vmConfig = vmConfig;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        if (vmConfig == null || vmConfig.getId() == null) {
            Toast.makeText(requireContext(), getString(R.string.something_went_wrong_please_try_again_later), Toast.LENGTH_SHORT).show();

            AlertDialog dialog = new AlertDialog.Builder(requireActivity()).create();
            if (dialog.getWindow() != null) {
                dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }

            dismiss();

            return dialog;
        }


        binding = DialogChangeRemovableDevicesBinding.inflate(getLayoutInflater());

        AlertDialog dialog = new AlertDialog.Builder(requireActivity()).create();
        dialog.setView(binding.getRoot());

        AtomicBoolean isGotInfo = new AtomicBoolean(false);

        ProgressDialog progressDialog = new ProgressDialog(requireActivity());
        progressDialog.setText(getString(R.string.just_a_sec));
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (isGotInfo.get()) {
                progressDialog.reset();
            } else {
                progressDialog.show();
            }
        }, 1000);


        new Thread(() -> {
            try {
                ExecutorService executor = Executors.newSingleThreadExecutor();
                Future<String> getInfoBlock = executor.submit(() -> QmpSender.getAllDevice(vmConfig.getId()));
                infoBlock = getInfoBlock.get(3, TimeUnit.SECONDS);
            } catch (Exception e) {
                infoBlock = "";
            }

            if (!isAdded()) {
                progressDialog.reset();
                return;
            }

            long audioFileSize = IOFileUtils.getSize(VmFileManager.findAudioRaw(requireContext(), vmConfig.getId()));

            isGotInfo.set(true);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!isAdded()) return;
                progressDialog.reset();

                if (!(requireActivity() instanceof MainVNCActivity || requireActivity() instanceof X11Activity)) {
                    binding.lnConnect.setOnClickListener(v -> {
                        if (isAdded()) DisplaySystem.launch(requireActivity(), vmConfig.getId());
                        dismiss();
                    });

//                    binding.lnEdit.setOnClickListener(v -> {
//                        if (isAdded()) {
//                            DataItem vmConfig = VMManager.getVMConfig(position);
//                            startActivity(new Intent(requireActivity(), VMCreatorActivity.class).putExtra("POS", position).putExtra("MODIFY", true).putExtra("VMID", vmConfig.id));
//                        }
//                        dismiss();
//                    });

                    binding.lnRemove.setOnClickListener(v -> {
                        if (isAdded()) {
                            try {
                                UniversalActions.requestDeleteVm(vmConfig.getName(), vmConfig.getId(), requireActivity());
                            } catch (IllegalStateException | IndexOutOfBoundsException e) {
                                DialogUtils.oopsDialog(requireActivity(), getString(R.string.an_error_occurred_while_loading_vm_configs));
                            }
                        }
                        dismiss();
                    });

                    binding.lnSwitch.setVisibility(View.GONE);
                } else if (requireActivity() instanceof MainVNCActivity) {
                    ArrayList<HashMap<String, Object>> list = VmListManager.getAllVmForPickRunningVncSocketOnly();

                    if (list.isEmpty() || (list.size() == 1 && Objects.requireNonNull(list.get(0).get("value")).toString().equals(vmConfig.getId()))) {
                        binding.lnManage.setVisibility(View.GONE);
                    } else {
                        binding.lnSwitch.setOnClickListener(v -> {
                            if (isAdded()) {
                                VmPicker vmPicker = new VmPicker(requireActivity());
                                vmPicker.currentVmId = vmConfig.getId();
                                vmPicker.title = getString(R.string.switch_to);
                                vmPicker.listVm = list;
                                vmPicker.pick((position, name, value) -> {
                                    if (vmConfig.getId().equals(value)) return;

                                    if (position < 0) {
                                        DialogUtils.oopsDialog(requireActivity(), getString(R.string.no_vms_are_available));
                                        return;
                                    }

                                    Config.vmID = value;
                                    audioStreamer.setCross(null);
                                    audioStreamer.stop();
                                    requireActivity().recreate();

                                    dismiss();
                                });
                            }
                        });

                        binding.lnConnect.setVisibility(View.GONE);
//                        binding.lnEdit.setVisibility(View.GONE);
                        binding.lnRemove.setVisibility(View.GONE);
                    }
                } else {
                    binding.lnManage.setVisibility(View.GONE);
                }

                if (isAdded() && requireActivity() instanceof MainVNCActivity) {
                    binding.lnPower.setVisibility(View.GONE);
                } else {
                    binding.lnPower.setOnClickListener(v -> {
                        if (isAdded()) VmActions.showPowerOptions(requireActivity(), vmConfig.getId());
                        dismiss();
                    });
                }

                if (screenshotFrame != null && screenshotFrame.getVisibility() == View.VISIBLE) {
                    binding.lnTakeScreenshot.setVisibility(View.GONE);
                } else {
                    binding.lnTakeScreenshot.setOnClickListener(v -> takeScreenshot());
                }


                binding.lnConsole.setOnClickListener(v -> {
                    QemuConsoleDialog qemuConsoleDialog = new QemuConsoleDialog(vmConfig.getId());
                    qemuConsoleDialog.show(requireActivity().getSupportFragmentManager(), "QemuConsoleDialogFragment");
                    dismiss();
                });


                binding.lnPause.setOnClickListener(v -> {
                    FreezeManager.requestPause(requireActivity(), vmConfig.getId());
                    dismiss();
                });

                binding.lnFolderSharingServer.setOnClickListener(v -> {
                    HostSharedFolder.start(requireActivity());
                    dismiss();
                });

                if (isAdded() && (!(requireActivity() instanceof MainVNCActivity)) && (!(requireActivity() instanceof X11Activity))) {
                    if (audioStreamer == null)
                        audioStreamer = new AudioStreamer(requireActivity().getApplicationContext());
                    if (!audioStreamer.isPlaying()) {
                        binding.lnVolume.setVisibility(View.GONE);
                        VmAudioManager.set(vmConfig.getId());
                    }
                }

                if (audioStreamer == null || !isAdded() || audioFileSize == 0 || !(requireActivity() instanceof MainVNCActivity) && !(requireActivity() instanceof X11Activity) && !VmAudioManager.currentVmId.equals(vmConfig.getId())
                ) {
                    binding.lnMute.setVisibility(View.GONE);
                    binding.lnVolume.setVisibility(View.GONE);
                } else {
                    binding.sliderVolume.setValue(audioStreamer.getVolume());
                    binding.sliderVolume.addOnChangeListener((slider, value, fromUser) -> audioStreamer.setVolume(value));

                    if (isAdded() && requireActivity() instanceof X11Activity) {
                        if (!audioStreamer.getFile().equals(VmFileManager.findAudioRaw(getContext(), vmConfig.getId())) || !audioStreamer.isPlaying()) {
//                            binding.ivMute.setImageResource(R.drawable.volume_up_24px);
//                            binding.tvMute.setText(R.string.unmute);
                            binding.lnVolume.setVisibility(View.GONE);
                        } else {
                            updatedbFS();
                        }
                    } else if (!audioStreamer.isPlaying()) {
//                        binding.ivMute.setImageResource(R.drawable.volume_up_24px);
//                        binding.tvMute.setText(R.string.unmute);
                        binding.lnVolume.setVisibility(View.GONE);
                    } else {
                        updatedbFS();
                    }

                    if (binding.lnVolume.getVisibility() == View.VISIBLE) {
                        binding.lnMute.setVisibility(View.GONE);
                    } else {
                        binding.lnMute.setOnClickListener(v -> mute());
                    }
                }

                if (infoBlock != null && (infoBlock.contains(QmpSender.DEFAULT_OPTICAL_DISC_1_ID)
                        || infoBlock.contains(QmpSender.DEFAULT_OPTICAL_DISC_2_ID)
                        || infoBlock.contains(QmpSender.DEFAULT_FLOPPY_DISK_0_ID)
                        || infoBlock.contains(QmpSender.DEFAULT_FLOPPY_DISK_1_ID)
                        || infoBlock.contains(QmpSender.DEFAULT_MEMORY_CARD_ID))) {

                    if (isHavingOpticalDisc()) {
                        binding.lnCdrom.setOnClickListener(v -> {
                            if (new FilePickerSettingsData(requireContext()).enable()) {
                                FilePickerDialog filePickerDialog = new FilePickerDialog();
                                if (requireActivity() instanceof MainVNCActivity) filePickerDialog.setFixTextColor(true);
                                filePickerDialog.pick(requireActivity(), filePickerDialog.FIT_PICK_OPTICAL_FILE_MODE, (path -> handleIsoFile(Uri.fromFile(new File(path)))));
                            } else {
                                isoPicker.launch("*/*");
                            }

                        });

                        binding.ivEjectcdrom.setOnClickListener(v -> {
                            QmpSender.ejectOpticalDisc1(requireActivity(), vmConfig.getId());
                            dismiss();
                        });

                        if (!isHavingSecondaryOpticalDisc())
                            binding.tvCdrom.setText(R.string.cdrom);
                    } else {
                        binding.lnCdrom.setVisibility(View.GONE);
                    }

                    if (isHavingSecondaryOpticalDisc()) {
                        binding.lnSecondaryCdrom.setOnClickListener(v -> {
                            if (new FilePickerSettingsData(requireContext()).enable()) {
                                FilePickerDialog filePickerDialog = new FilePickerDialog();
                                if (requireActivity() instanceof MainVNCActivity) filePickerDialog.setFixTextColor(true);
                                filePickerDialog.pick(requireActivity(), filePickerDialog.FIT_PICK_OPTICAL_FILE_MODE, (path -> handleIsoFile2(Uri.fromFile(new File(path)))));
                            } else {
                                isoPickerSecondary.launch("*/*");
                            }
                        });

                        binding.ivSecondaryEjectcdrom.setOnClickListener(v -> {
                            QmpSender.ejectOpticalDisc2(requireActivity(), vmConfig.getId());
                            dismiss();
                        });

                        if (!isHavingOpticalDisc())
                            binding.tvSecondaryCdrom.setText(R.string.cdrom);
                    } else {
                        binding.lnSecondaryCdrom.setVisibility(View.GONE);
                    }

                    if (isHavingOpticalDisc() || isHavingSecondaryOpticalDisc()) {
                        if (!infoBlock.contains(AppConfig.firmwareDirectory + "3dfx-wrappers-i686.iso"))
                            binding.ivEject3dfx.setVisibility(View.GONE);

                        binding.ln3dfx.setOnClickListener(v -> {
                            if (infoBlock.contains(AppConfig.firmwareDirectory + "3dfx-wrappers-i686.iso")) {
                                QmpSender.ejectDynamicOpticalDisc(requireActivity(), vmConfig.getId(), infoBlock);
                            } else {
                                ToolsManager.mount3dfxWrappers(requireActivity(), vmConfig.getId());
                            }
                            dismiss();
                        });

                        if (!infoBlock.contains(AppConfig.firmwareDirectory + "virtio-win.iso"))
                            binding.ivEjectvirtio.setVisibility(View.GONE);

                        binding.lnVirtio.setOnClickListener(v -> {
                            if (infoBlock.contains(AppConfig.firmwareDirectory + "virtio-win.iso")) {
                                QmpSender.ejectDynamicOpticalDisc(requireActivity(), vmConfig.getId(), infoBlock);
                            } else {
                                ToolsManager.mountVirtIOWin(requireActivity(), vmConfig.getId());
                            }
                            dismiss();
                        });
                    } else {
                        binding.lnCdrom.setVisibility(View.GONE);
                        binding.lnTools.setVisibility(View.GONE);
                    }

                    if (infoBlock.contains(QmpSender.DEFAULT_FLOPPY_DISK_0_ID)) {
                        binding.lnFda.setOnClickListener(v -> {
                            if (new FilePickerSettingsData(requireContext()).enable()) {
                                FilePickerDialog filePickerDialog = new FilePickerDialog();
                                if (requireActivity() instanceof MainVNCActivity) filePickerDialog.setFixTextColor(true);
                                filePickerDialog.pick(requireActivity(), filePickerDialog.FIT_PICK_FLOPPY_FILE_MODE, (path -> handleFloppyAFile(Uri.fromFile(new File(path)))));
                            } else {
                                floppyAPicker.launch("*/*");
                            }
                        });

                        binding.ivEjectfda.setOnClickListener(v -> {
                            QmpSender.ejectFloppyDiskA(requireActivity(), vmConfig.getId());
                            dismiss();
                        });

                        if (!infoBlock.contains(QmpSender.DEFAULT_FLOPPY_DISK_1_ID)) {
                            binding.tvFda.setText(R.string.floppy_drive);
                        }
                    } else {
                        binding.lnFda.setVisibility(View.GONE);
                    }

                    if (infoBlock.contains(QmpSender.DEFAULT_FLOPPY_DISK_1_ID)) {
                        binding.lnFdb.setOnClickListener(v -> {
                            if (new FilePickerSettingsData(requireContext()).enable()) {
                                FilePickerDialog filePickerDialog = new FilePickerDialog();
                                if (requireActivity() instanceof MainVNCActivity) filePickerDialog.setFixTextColor(true);
                                filePickerDialog.pick(requireActivity(), filePickerDialog.FIT_PICK_FLOPPY_FILE_MODE, (path -> handleFloppyBFile(Uri.fromFile(new File(path)))));
                            } else {
                                floppyBPicker.launch("*/*");
                            }
                        });

                        binding.ivEjectfdb.setOnClickListener(v -> {
                            QmpSender.ejectFloppyDiskB(requireActivity(), vmConfig.getId());
                            dismiss();
                        });

                        if (!infoBlock.contains(QmpSender.DEFAULT_FLOPPY_DISK_0_ID)) {
                            binding.tvFdb.setText(R.string.floppy_drive);
                        }
                    } else {
                        binding.lnFdb.setVisibility(View.GONE);
                    }

                    if (infoBlock.contains(QmpSender.DEFAULT_MEMORY_CARD_ID)) {
                        binding.lnSd.setOnClickListener(v -> {
                            if (new FilePickerSettingsData(requireContext()).enable()) {
                                FilePickerDialog filePickerDialog = new FilePickerDialog();
                                if (requireActivity() instanceof MainVNCActivity) filePickerDialog.setFixTextColor(true);
                                filePickerDialog.pick(requireActivity(), filePickerDialog.DISK_FILE, (path -> handleMemoryCardFile(Uri.fromFile(new File(path)))));
                            } else {
                                memoryCardPicker.launch("*/*");
                            }
                        });

                        binding.ivEjectsd.setOnClickListener(v -> {
                            QmpSender.ejectMemoryCard(requireActivity(), vmConfig.getId());
                            dismiss();
                        });
                    } else {
                        binding.lnSd.setVisibility(View.GONE);
                    }
                } else {
                    binding.tvOtherdevice.setText(R.string.change_or_eject_a_device);

                    binding.lnCdrom.setVisibility(View.GONE);
                    binding.lnFda.setVisibility(View.GONE);
                    binding.lnFdb.setVisibility(View.GONE);
                    binding.lnSd.setVisibility(View.GONE);
                }

                binding.lnOtherdevice.setOnClickListener(v -> {
                    ChangeDeviceDialog changeDeviceDialog = new ChangeDeviceDialog(vmConfig.getId());
                    changeDeviceDialog.show(requireActivity().getSupportFragmentManager(), "ChangeDeviceDialog");
                    dismiss();
                });

                binding.lnUsbOtg.setOnClickListener(v -> {
                    if (!isAdded() || getActivity() == null) return;
                    UsbOtgDirectManager.pick(getActivity(), vmConfig.getId(), true);
                    dismiss();
                });

                binding.ivEjectUsbOtg.setOnClickListener(v -> {
                    if (!isAdded() || getActivity() == null) return;
                    UsbOtgDirectManager.pick(getActivity(), vmConfig.getId(), false);
                    dismiss();
                });

                if (isAdded() && requireActivity() instanceof MainVNCActivity mainVNCActivity && vncCanvas != null) {
                    binding.sliderBrightness.setValue(vncCanvas.getAlpha() * 100);
                    binding.sliderBrightness.addOnChangeListener((slider, value, fromUser) -> vncCanvas.setAlpha(value / 100));


                    binding.lnRefresh.setOnClickListener(v -> {
                        requireActivity().startActivity(new Intent(requireActivity(), MainVNCActivity.class));
                        requireActivity().overridePendingTransition(0, 0);
                        requireActivity().finish();
                        dismiss();
                    });

                    binding.swVirtualmouse.setChecked(ConnectionBean.useLocalCursor);

                    binding.swVirtualmouse.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        MainSettingsManager.setShowVirtualMouse(requireActivity(), isChecked);
                        ConnectionBean.useLocalCursor = isChecked;
                    });

                    binding.lnVirtualmouse.setOnClickListener(v -> binding.swVirtualmouse.toggle());

//                    binding.lnMouse.setOnClickListener(v -> {
//                        MainVNCActivity.getContext.onMouseMode();
//                        dismiss();
//                    });

                    binding.lnSettings.setOnClickListener(v -> {
                        requireActivity().startActivity(new Intent(requireActivity(), VNCSettingsActivity.class));
                        dismiss();
                    });

                    TypedValue typedValue = new TypedValue();
                    requireActivity().getTheme().resolveAttribute(androidx.appcompat.R.attr.colorPrimary, typedValue, true);
                    int colorPrimary = typedValue.data;
                    int colorControlNormal = binding.tvMute.getCurrentTextColor();

                    if (MainSettingsManager.getVNCScaleMode(requireActivity()) == VNCConfig.oneToOne) {
                        binding.ivScreenOneToOne.setBackgroundResource(R.drawable.dialog_shape_single_button);
                        binding.ivScreenOneToOne.setColorFilter(colorPrimary);
                    } else if (MainSettingsManager.getVNCScaleMode(requireActivity()) == VNCConfig.scaleToFitScreen) {
                        binding.ivScreenScale.setBackgroundResource(R.drawable.dialog_shape_single_button);
                        binding.ivScreenScale.setColorFilter(colorPrimary);
                    } else {
                        binding.ivScreenFit.setBackgroundResource(R.drawable.dialog_shape_single_button);
                        binding.ivScreenFit.setColorFilter(colorPrimary);
                    }

                    binding.ivScreenOneToOne.setOnClickListener(v -> {
                        if (MainSettingsManager.getVNCScaleMode(requireActivity()) == VNCConfig.oneToOne)
                            return;

                        MainSettingsManager.setVNCScaleMode(requireActivity(), VNCConfig.oneToOne);
                        audioStreamer.setCross(null);
                        audioStreamer.stop();
                        requireActivity().recreate();
                        dismiss();
                    });

                    binding.ivScreenFit.setOnClickListener(v -> {
                        if (MainSettingsManager.getVNCScaleMode(requireActivity()) == VNCConfig.fitToScreen)
                            return;

                        MainSettingsManager.setVNCScaleMode(requireActivity(), VNCConfig.fitToScreen);
                        audioStreamer.setCross(null);
                        audioStreamer.stop();
                        requireActivity().recreate();
                        dismiss();
                    });

                    binding.ivScreenScale.setOnClickListener(v -> {
                        if (MainSettingsManager.getVNCScaleMode(requireActivity()) == VNCConfig.scaleToFitScreen)
                            return;

                        MainSettingsManager.setVNCScaleMode(requireActivity(), VNCConfig.scaleToFitScreen);
                        audioStreamer.setCross(null);
                        audioStreamer.stop();
                        requireActivity().recreate();
                        dismiss();
                    });

                    boolean isEdgeToEdge = MainSettingsManager.getEdgeToEdgeVnc(getContext());

                    binding.swEdgeToEdge.setChecked(isEdgeToEdge);

                    binding.lnEdgeToEdge.setOnClickListener(v -> {
                        MainSettingsManager.setEdgeToEdgeVnc(requireActivity(), !isEdgeToEdge);
                        audioStreamer.setCross(null);
                        audioStreamer.stop();
                        requireActivity().recreate();
                        dismiss();
                    });

                    binding.swPinchToZoom.setChecked(MainSettingsManager.getVncPinchToZoom(getContext()));

                    binding.swPinchToZoom.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        MainSettingsManager.setVncPinchToZoom(requireActivity(), isChecked);

                        if (!isChecked) {
                            vncCanvas.setScaleY(vncCanvas.scalingY);
                            vncCanvas.setScaleX(vncCanvas.scalingX);

                            vncCanvas.setTranslationY(0);
                            vncCanvas.setTranslationX(0);
                        }
                    });

                    binding.lnPinchToZoom.setOnClickListener(v -> binding.swPinchToZoom.toggle());

                    if (Config.mouseMode == Config.MouseMode.Trackpad) {
                        binding.ivTrackpadMode.setBackgroundResource(R.drawable.dialog_shape_single_button);
                        binding.ivTrackpadMode.setColorFilter(colorPrimary);
                    } else {
                        binding.ivExternalMouseMode.setBackgroundResource(R.drawable.dialog_shape_single_button);
                        binding.ivExternalMouseMode.setColorFilter(colorPrimary);
                    }

                    binding.ivTrackpadMode.setOnClickListener(v -> {
                        if (Config.mouseMode == Config.MouseMode.Trackpad) return;
                        mainVNCActivity.setUIModeMobile(false);
                        binding.ivTrackpadMode.setBackgroundResource(R.drawable.dialog_shape_single_button);
                        binding.ivTrackpadMode.setColorFilter(colorPrimary);
                        binding.ivExternalMouseMode.setBackgroundResource(R.drawable.dialog_shape_click_effect_button);
                        binding.ivExternalMouseMode.setColorFilter(colorControlNormal);
                    });

                    binding.ivExternalMouseMode.setOnClickListener(v -> {
                        if (Config.mouseMode == Config.MouseMode.External) return;
                        mainVNCActivity.setUIModeDesktop();
                        binding.ivTrackpadMode.setBackgroundResource(R.drawable.dialog_shape_click_effect_button);
                        binding.ivTrackpadMode.setColorFilter(colorControlNormal);
                        binding.ivExternalMouseMode.setBackgroundResource(R.drawable.dialog_shape_single_button);
                        binding.ivExternalMouseMode.setColorFilter(colorPrimary);
                    });
                } else {
                    binding.lnUserInterface.setVisibility(View.GONE);
                }

                if (audioStreamer != null) lastVolume = audioStreamer.getVolume();
            });
        }).start();

        if (PermissionUtils.accessLocalNetworkPermission(requireActivity())) {
            binding.mcvConnectionIsLimited.setVisibility(View.GONE);
        } else {
            binding.lnConnectionIsLimited.setOnClickListener(v -> startActivity(new Intent(requireActivity(), NearbyDevicesSettingsActivity.class)));
        }

        return dialog;
    }

    private Runnable onDismissCallback;

    public void setOnDismissCallback(Runnable callback) {
        this.onDismissCallback = callback;
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!isAdded()) return;

        if (PermissionUtils.accessLocalNetworkPermission(requireActivity())) {
            binding.mcvConnectionIsLimited.setVisibility(View.GONE);
        } else {
            binding.mcvConnectionIsLimited.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        if (onDismissCallback != null) {
            onDismissCallback.run();
        }

        if (audioStreamer != null) {
            audioStreamer.releaseGetDbFS();

            if (audioStreamer.getVolume() == 0) {
                if (lastVolume == 0) lastVolume = 1f;

                audioStreamer.stop();
                audioStreamer.setNextPlayVolume(lastVolume);
            }
        }
    }

    private void takeScreenshot() {
        ProgressDialog progressDialog;

        if (screenshotFrame == null) {
            progressDialog = new ProgressDialog(requireActivity());
            progressDialog.setText(getString(R.string.taking_a_screenshot));
            progressDialog.setFixTextColor(true);
            progressDialog.show();
        } else {
            progressDialog = null;

            screenshotFrame.setVisibility(View.VISIBLE);
            screenshotFrame.animate()
                    .alpha(1f)
                    .setDuration(300)
                    .start();
        }

        new Thread(() -> {
            boolean isSaved = VmActions.takeScreenshot(requireActivity(), vmConfig.getId(), true);

            new Handler(Looper.getMainLooper()).post(() -> {
                if (!isAdded()) return;

                if (progressDialog != null) progressDialog.reset();

                if (screenshotFrame != null) {
                    screenshotFrame.animate()
                            .alpha(0f)
                            .setDuration(300)
                            .start();

                    new Handler(Looper.getMainLooper()).postDelayed(() -> screenshotFrame.setVisibility(View.GONE), 300);
                }

                Toast.makeText(requireActivity().getApplicationContext(), getString(isSaved ? R.string.saved_to_the_gallery : R.string.unable_to_take_a_screenshot), Toast.LENGTH_SHORT).show();
                if (!isStateSaved()) {
                    dismiss();
                } else {
                    dismissAllowingStateLoss();
                }
            });
        }).start();
    }

    private void mute() {
        if (isAdded() && requireActivity() instanceof X11Activity) {
            if (audioStreamer.isPlaying() && audioStreamer.getFile().equals(VmFileManager.findAudioRaw(getContext(), vmConfig.getId()))) {
                audioStreamer.stop();
//                binding.ivMute.setImageResource(R.drawable.volume_up_24px);
//                binding.tvMute.setText(R.string.unmute);
            } else {
                if (!audioStreamer.getFile().equals(VmFileManager.findAudioRaw(getContext(), vmConfig.getId()))) {
                    audioStreamer.stop();
                    audioStreamer.setFile(VmFileManager.findAudioRaw(getContext(), vmConfig.getId()));
                }
                audioStreamer.play();
//                binding.ivMute.setImageResource(R.drawable.volume_off_24px);
//                binding.tvMute.setText(R.string.mute);
                binding.lnMute.setVisibility(View.GONE);
                binding.lnVolume.setVisibility(View.VISIBLE);

                updatedbFS();
            }
        } else if (audioStreamer.isPlaying()) {
            audioStreamer.stop();
//            binding.ivMute.setImageResource(R.drawable.volume_up_24px);
//            binding.tvMute.setText(R.string.unmute);
        } else {
            if (isAdded() && requireActivity() instanceof MainVNCActivity) {
                audioStreamer.play();
            } else {
                VmAudioManager.stream(vmConfig.getId());
            }
//            binding.ivMute.setImageResource(R.drawable.volume_off_24px);
//            binding.tvMute.setText(R.string.mute);

            binding.lnMute.setVisibility(View.GONE);
            binding.lnVolume.setVisibility(View.VISIBLE);

            updatedbFS();
        }
    }

    boolean isUpdatingdbFS;

    void updatedbFS() {
        if (isUpdatingdbFS) return;
        isUpdatingdbFS = true;

        new Thread(() -> {
            while (isAdded() && audioStreamer != null) {
                requireActivity().runOnUiThread(() -> {
                    double db = audioStreamer.getDbFS();
                    double normalized = db > 0 ? 1 : (db + 60) / 60;
                    int progress = (int) Math.clamp(normalized * 100, 0, 100);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        binding.lpiDbfs.setProgress(progress, true);
                    } else {
                        binding.lpiDbfs.setProgress(progress);
                    }
                });

                try {
                    Thread.sleep(50);
                } catch (InterruptedException ignored) {

                }
            }

            if (audioStreamer != null) audioStreamer.releaseGetDbFS();

            isUpdatingdbFS = false;
        }).start();
    }

    private boolean isHavingOpticalDisc() {
        return infoBlock.contains(QmpSender.DEFAULT_OPTICAL_DISC_1_ID);
    }

    private boolean isHavingSecondaryOpticalDisc() {
        return infoBlock.contains(QmpSender.DEFAULT_OPTICAL_DISC_2_ID);
    }

    private final ActivityResultLauncher<String> isoPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleIsoFile);

    public void handleIsoFile(Uri uri) {
        if (uri != null) {
            try {
                new Thread(() -> {
                    String path = FileUtils.getPath(getContext(), uri);

                    if (path == null) {
                        showErrorSelectedFileDialog();
                        dismiss();
                        return;
                    }

                    File selectedFilePath = new File(path);

                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            QmpSender.changeOpticalDisc1(requireActivity(), vmConfig.getId(), selectedFilePath.getAbsolutePath());
                            dismiss();
                        });
                    }
                }).start();
            } catch (Exception e) {
                showErrorSelectedFileDialog();
                dismiss();
            }
        }
    }

    private final ActivityResultLauncher<String> isoPickerSecondary =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleIsoFile2);

    public void handleIsoFile2(Uri uri) {
        if (uri != null) {
            try {
                new Thread(() -> {
                    File selectedFilePath = new File(Objects.requireNonNull(FileUtils.getPath(getContext(), uri)));

                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            QmpSender.changeOpticalDisc2(requireActivity(), vmConfig.getId(), selectedFilePath.getAbsolutePath());
                            dismiss();
                        });
                    }
                }).start();
            } catch (Exception e) {
                showErrorSelectedFileDialog();
                dismiss();
            }
        }
    }

    private final ActivityResultLauncher<String> floppyAPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleFloppyAFile);

    public void handleFloppyAFile(Uri uri) {
        if (uri != null) {
            try {
                new Thread(() -> {
                    String path = FileUtils.getPath(getContext(), uri);

                    if (path == null) {
                        showErrorSelectedFileDialog();
                        dismiss();
                        return;
                    }

                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            QmpSender.changeFloppyDiskA(requireActivity(), vmConfig.getId(), path);
                            dismiss();
                        });
                    }
                }).start();
            } catch (Exception e) {
                showErrorSelectedFileDialog();
                dismiss();
            }
        }
    }

    private final ActivityResultLauncher<String> floppyBPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleFloppyBFile);

    public void handleFloppyBFile(Uri uri) {
        if (uri != null) {
            try {
                new Thread(() -> {
                    File selectedFilePath = new File(Objects.requireNonNull(FileUtils.getPath(getContext(), uri)));

                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            QmpSender.changeFloppyDiskB(requireActivity(), vmConfig.getId(), selectedFilePath.getAbsolutePath());
                            dismiss();
                        });
                    }
                }).start();
            } catch (Exception e) {
                showErrorSelectedFileDialog();
                dismiss();
            }
        }
    }

    private final ActivityResultLauncher<String> memoryCardPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleMemoryCardFile);

    public void handleMemoryCardFile(Uri uri) {
        if (uri != null) {
            try {
                new Thread(() -> {
                    String filePath = FileUtils.getPath(getContext(), uri);

                    if (filePath == null) {
                        showErrorSelectedFileDialog();
                        return;
                    }

                    File selectedFilePath = new File(filePath);

                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            QmpSender.changeMemoryCard(requireActivity(), vmConfig.getId(), selectedFilePath.getAbsolutePath());
                            dismiss();
                        });
                    }
                }).start();
            } catch (Exception e) {
                showErrorSelectedFileDialog();
                dismiss();
            }
        }
    }

    private void showErrorSelectedFileDialog() {
        if (!isAdded()) return;

        requireActivity().runOnUiThread(() -> DialogUtils.oopsDialog(requireActivity(), getString(R.string.invalid_file_path_content)));
    }
}
