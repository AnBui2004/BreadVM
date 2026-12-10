package hey.bread.vm.manager.param;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import com.anbui.elephant.file.FormatManager;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.hardware.CpuUtils;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AppConfig;
import hey.bread.vm.BreadVmApplication;
import hey.bread.vm.creator.configs.ListManager;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.FirmwareManager;
import hey.bread.vm.manager.FreezeManager;
import hey.bread.vm.manager.QemuManager;
import hey.bread.vm.manager.SafetyManager;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.device.virtual.BatteryEmulatorManager;
import hey.bread.vm.manager.device.UsbOtgDirectManager;
import hey.bread.vm.manager.device.virtual.WifiCardEmulatorManager;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.settings.ItemSettingsSelector;
import hey.bread.vm.settings.SettingsData;
import hey.bread.vm.utils.TextUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;

public class ParamGenerator {
    private static DataItem vmConfigs;

    public static String env(Activity activity, DataItem vmData) {
        if (RunManager.exist(vmData.getId())) return "";

        ListManager.refreshMark();
        String suffix = DatabaseCenter.generateId();

        vmConfigs = vmData;

        if (FreezeManager.exist(vmConfigs.getId()) && IOFileUtils.exists(VmFileManager.getSnapshotSh(vmConfigs.getId()))) {
            String snapshotParams = IOFileUtils.read(VmFileManager.getSnapshotSh(vmConfigs.getId()));
            if (snapshotParams != null && !snapshotParams.isEmpty()) {
                snapshotParams = snapshotParams.replace("\n", "");
                if (SafetyManager.checkCommand(snapshotParams) == SafetyManager.VALID) {
                    snapshotParams = removeQemuSystem(snapshotParams);
                    snapshotParams = removeQmpParams(snapshotParams);
                    snapshotParams = removeDisplayParams(snapshotParams);
                    snapshotParams = getQmpParams(vmData.getId()) + " " + snapshotParams;
                    snapshotParams = QemuManager.getQemuExecutableFile(activity) + " " + snapshotParams;
                    snapshotParams += " " + getDisplayParams(activity, vmConfigs.getId(), vmConfigs.getExtra());
                    if (!snapshotParams.contains("-incoming defer"))
                        snapshotParams += " -incoming defer";
                    Log.d("ParamGenerator.env", TextUtils.redactSecrets(snapshotParams));

                    IOFileUtils.copyFile(VmFileManager.getPath(vmConfigs.getId(), VmFileManager.COMPILED_BATERRY_ACPI_FILE_NAME), VmFileManager.getTempPath(activity, vmConfigs.getId()));
                    IOFileUtils.copyFile(VmFileManager.getPath(vmConfigs.getId(), VmFileManager.COMPILED_WIFI_CARD_ACPI_FILE_NAME), VmFileManager.getTempPath(activity, vmConfigs.getId()));

                    return snapshotParams;
                }
            }
        }

        String extraParams = vmData.getExtra();

        String machineParams = "";
        if (!ParamManager.hasMachine(extraParams)) {
            String machine = Objects.requireNonNull(VMCreatorSelector.getMachine(activity, MainSettingsManager.getArch(activity), vmData.getMachine()).get("value")).toString();
            if (!machine.isEmpty()) {
                machineParams += machine;
            }

            if (
                    !vmConfigs.isHpet() &&
                            (
                                    MainSettingsManager.getArch(activity).equals(MainSettingsManager.X86_64_ARCH) ||
                                            MainSettingsManager.getArch(activity).equals(MainSettingsManager.I386_ARCH)
                            )
            ) {
                if (!machineParams.isEmpty()) machineParams += ",";
                machineParams += "hpet=off";
            }

            if (
                    vmConfigs.isNvirt() &&
                            !MainSettingsManager.getArch(activity).equals(MainSettingsManager.PPC_ARCH) &&
                            MainSettingsManager.getArch(activity).equals(MainSettingsManager.ARM64_ARCH)
            ) {
                if (!machineParams.isEmpty()) machineParams += ",";
                machineParams += "virtualization=true";
            }

            if (!machineParams.isEmpty()) {
                machineParams = "-M " + machineParams + " ";
            }
        }

        String cpuParams = "";
        if (!ParamManager.hasCpu(extraParams)) {
            String cpu = Objects.requireNonNull(VMCreatorSelector.getCpu(activity, MainSettingsManager.getArch(activity), vmData.getCpu()).get("value")).toString();

            String flags = "";
            if (
                    vmConfigs.isNvirt() &&
                            (
                                    MainSettingsManager.getArch(activity).equals(MainSettingsManager.X86_64_ARCH) ||
                                            MainSettingsManager.getArch(activity).equals(MainSettingsManager.I386_ARCH)
                            )
            ) {
                flags += ",+vmx,+svm";
            }

            if (!flags.isEmpty() && cpu.isEmpty()) {
                if (MainSettingsManager.getArch(activity).equals(MainSettingsManager.X86_64_ARCH)) {
                    cpu = "qemu64";
                } else if (MainSettingsManager.getArch(activity).equals(MainSettingsManager.I386_ARCH)) {
                    cpu = "qemu32";
                }
            }

            if (!cpu.isEmpty()) {
                cpuParams = " -cpu " + cpu + flags;
            }
        }


        if (!ParamManager.hasSmp(extraParams)) {
            CpuUtils cpuUtils = new CpuUtils();

            int cores = Integer.parseInt(Objects.requireNonNull(VMCreatorSelector.getCpuCore(MainSettingsManager.getArch(activity), vmConfigs.getCores()).get("value")).toString());
            int threads = Math.max(1, vmConfigs.getThreads() + 1);

            if (cores * threads > cpuUtils.getCpuThreads()) {
                cpuParams += " -smp sockets=1,cores=" + cpuUtils.getCpuCores() + ",threads=1";
            } else {
                cpuParams += " -smp sockets=1,cores=" + cores + ",threads=" + threads;
            }
        }

        if (!cpuParams.isEmpty()) cpuParams += " ";


        String memoryParams = "";
        if (!ParamManager.hasMemory(extraParams)) {
            memoryParams = "-m ";
            if (vmConfigs.getMemory() > 0) {
                memoryParams += vmConfigs.getMemory();
            } else {
                memoryParams += String.valueOf(DeviceUtils.getAvailableMemoryCapacity(activity) / 100 * 80);
            }
        }

        String inputDevicesParams = "";
        String mouse = Objects.requireNonNull(VMCreatorSelector.getMouse(activity, MainSettingsManager.getArch(activity), vmData.getMouse()).get("value")).toString();
        if (!mouse.isEmpty()) {
            inputDevicesParams += " -device " + mouse;
        }
        String keyboard = Objects.requireNonNull(VMCreatorSelector.getKeyboard(activity, MainSettingsManager.getArch(activity), vmData.getKeyboard()).get("value")).toString();
        if (!keyboard.isEmpty()) {
            inputDevicesParams += " -device " + keyboard;
        }
        String usbController = Objects.requireNonNull(VMCreatorSelector.getUsbController(activity, vmData.getUsbController()).get("value")).toString();
        if (!usbController.equals(ListManager.NONE_VALUE)) {
            inputDevicesParams = (usbController.isEmpty() ? (" -usb -device usb-ehci,id="  + UsbOtgDirectManager.DEFAULT_CONTROLLER_ID) : (" -device " + usbController + " -device " + usbController + ",id=" + UsbOtgDirectManager.DEFAULT_CONTROLLER_ID)) + inputDevicesParams;
        } else if (!inputDevicesParams.isEmpty() && !ParamManager.hasUsb(extraParams)) {
            // This is a fallback case for when the USB controller might be removed from the extra params after the virtual machine generator has validated it.
            inputDevicesParams = " -usb -device usb-ehci,id=" + UsbOtgDirectManager.DEFAULT_CONTROLLER_ID + inputDevicesParams;
        }


        String graphicsParams = "";
        String graphics = Objects.requireNonNull(VMCreatorSelector.getGraphicsCard(activity, vmData.getGraphicCard()).get("value")).toString();
        if (!graphics.isEmpty()) {
            graphicsParams = graphics.equals(ListManager.NONE_VALUE) ? " -vga none" : " -device " + graphics;
        }

        String storageParams = "";
        String storage = Objects.requireNonNull(VMCreatorSelector.getDiskInterface(activity, vmData.getHdInterface()).get("value")).toString();
        if (!vmData.getHd0().isEmpty()) {
            storageParams += " " + storage.replace(ListManager.FILE_MARK, "'" + vmData.getHd0() + "'")
                    .replace(ListManager.DRIVE_ID_MARK, "drive0" + suffix)
                    .replace(ListManager.CONTROLLER_ID_MARK, "disk-interface0" + suffix);

            if (vmConfigs.getHdL2CacheSize() > 0 && FormatManager.isQcow2Format(vmConfigs.getHd0()))
                storageParams += ",l2-cache-size=" + vmConfigs.getHdL2CacheSize() + "M";
        }
        if (!vmData.getHd1().isEmpty()) {
            storageParams += " " + storage.replace(ListManager.FILE_MARK, "'" + vmData.getHd1() + "'")
                    .replace(ListManager.DRIVE_ID_MARK, "drive1" + suffix)
                    .replace(ListManager.CONTROLLER_ID_MARK, "disk-interface1" + suffix);

            if (vmConfigs.getHdL2CacheSize() > 0 && FormatManager.isQcow2Format(vmConfigs.getHd1()))
                storageParams += ",l2-cache-size=" + vmConfigs.getHdL2CacheSize() + "M";
        }

        String networkParams = "";
        String network = Objects.requireNonNull(VMCreatorSelector.getNetworkCard(activity, vmData.getNetworkCard()).get("value")).toString();
        if (!network.isEmpty()) {
            String netDevId = "netdev" + suffix;

            networkParams = " -device " + network + ",netdev=" + netDevId + " -netdev user,id=" + netDevId;
        }

        String soundParams = "";
        String sound = Objects.requireNonNull(VMCreatorSelector.getSoundCard(activity, vmData.getSoundCard()).get("value")).toString();
        if (!sound.isEmpty()) {
            String audioDevId = "audiodev" + suffix;

            soundParams = " -device " +
                    sound +
                    (
                            sound.contains("intel-hda") ?
                                    " -device hda-duplex" :
                                    ""
                    ) +
                    ",audiodev=" +
                    audioDevId +
                    " -audiodev wav,id=" +
                    audioDevId +
                    ",out.frequency=48000,path=" +
                    VmFileManager.getAudioRaw(BreadVmApplication.getContext(), vmConfigs.getId());
        }

        String bootFromParams = Objects.requireNonNull(VMCreatorSelector.getBootFrom(activity, vmData.getBootFrom()).get("value")).toString();
        String showBootMenuParams = vmData.isShowBootMenu() ? "menu=on" : "";
        String bootParams = "";
        if (!bootFromParams.isEmpty() || !showBootMenuParams.isEmpty()) {
            bootParams = " -boot " + bootFromParams + (!bootFromParams.isEmpty() && !showBootMenuParams.isEmpty() ? "," : "") + showBootMenuParams + " ";
        }

        String accelParams = "";
        String accel = Objects.requireNonNull(VMCreatorSelector.getAccel(activity, vmData.getAccel()).get("value")).toString();
        if (!accel.isEmpty()) {
            accelParams = " -accel " + ((vmData.getAccel() > 1 && !DeviceUtils.is64bit()) ? Objects.requireNonNull(VMCreatorSelector.getAccel(activity, 1).get("value")).toString() : accel);
            if (vmData.getAccelCacheSize() > 0) accelParams += ",tb-size=" + vmData.getAccelCacheSize();
        }

        extraParams = machineParams + inputDevicesParams + cpuParams + memoryParams + bootParams + storageParams + graphicsParams + networkParams + soundParams + accelParams + " " + extraParams;
        return env(activity, vmData.getId(), extraParams, false);
    }

    public static String env(Activity activity, String vmId, String extras, boolean isQuickRun) {
        if (isQuickRun) {
            vmConfigs = new DataItem();
            vmConfigs.setUseLocalTime(false);
        }

        String filesDir = activity.getFilesDir().getAbsolutePath();

        String[] qemu = new String[0];

        String bios = "";

        String finalextra = extras;

        ArrayList<String> params = new ArrayList<>(Arrays.asList(qemu));

        if (!isQuickRun) {
            if (MainSettingsManager.getArch(activity).equals("I386"))
                params.add("qemu-system-i386");
            else if (MainSettingsManager.getArch(activity).equals("X86_64"))
                params.add("qemu-system-x86_64");
            else if (MainSettingsManager.getArch(activity).equals("ARM64"))
                params.add("qemu-system-aarch64");
            else if (MainSettingsManager.getArch(activity).equals("PPC"))
                params.add("qemu-system-ppc");

            params.add(getQmpParams(vmId));

            if (!vmConfigs.getCdrom0().isEmpty() || !vmConfigs.getCdrom1().isEmpty()) {
                params.add("-device");
                params.add("nec-usb-xhci,id=usb-optical-drive");
            }

            String cdrom = "";
            if (!vmConfigs.getCdrom0().isEmpty()) {
                if (MainSettingsManager.getArch(activity).equals("ARM64")) {
                    cdrom += " -device";
                    cdrom += " usb-storage,bus=usb-optical-drive.0,drive=optical-drive0";
                    cdrom += " -drive";
                    cdrom += " if=none,id=optical-drive0,format=raw,media=cdrom,file='" + vmConfigs.getCdrom0() + "'";
                } else {
                    cdrom = "-drive";
                    cdrom += " id=optical-drive0,format=raw,media=cdrom";
                    cdrom += ",file='" + vmConfigs.getCdrom0() + "'";
                }
                params.add(cdrom);
            } else if (vmConfigs.isAlwaysUseCdrom()) {
                if (MainSettingsManager.getArch(activity).equals("ARM64")) {
                    cdrom += " -device usb-storage,bus=usb-optical-drive.0,drive=optical-drive0";
                    cdrom += " -drive if=none,id=optical-drive0,media=cdrom";
                } else {
                    cdrom = "-drive id=optical-drive0,media=cdrom";
                }
                params.add(cdrom);
            }

            if (!vmConfigs.getCdrom1().isEmpty()) {
                String cdromParams;

                if (MainSettingsManager.getArch(activity).equals("ARM64")) {
                    cdromParams = " -device";
                    cdromParams += " usb-storage,bus=usb-optical-drive.0,drive=optical-drive1";
                    cdromParams += " -drive";
                    cdromParams += " if=none,id=optical-drive1,format=raw,media=cdrom,file='" + vmConfigs.getCdrom1() + "'";
                } else {
                    cdromParams = "-drive";
                    cdromParams += " id=optical-drive1,format=raw,media=cdrom";
                    cdromParams += ",file='" + vmConfigs.getCdrom1() + "'";
                }
                params.add(cdromParams);
            }

//            File hdd1File = new File(filesDir + "/data/BreadVM/hdd1.qcow2");
//
//            if (hdd1File.exists()) {
//                hdd1 = "-drive";
//                hdd1 += " media=disk";
//                hdd1 += ",file='" + hdd1File.getPath() + "'";
//
//                params.add(hdd1);
//            }

            if (!vmConfigs.getFda().isEmpty() && !MainSettingsManager.getArch(activity).equals("ARM64")) {
                params.add("-drive if=floppy,file='" + vmConfigs.getFda() + "'");
            }

            if (!vmConfigs.getFdb().isEmpty() && !MainSettingsManager.getArch(activity).equals("ARM64")) {
                params.add("-drive if=floppy,file='" + vmConfigs.getFdb() + "'");
            }

            if (vmConfigs.isSharedFolder()) {
                String driveParams = "-drive ";
                driveParams += "file=fat:rw:'"; //Disk Drives are always Read/Write
                driveParams += AppConfig.sharedFolder + "',format=raw";
                params.add(driveParams);
            }

            if (vmConfigs.isUseDefaultBios()) {
                extractFirmware(activity);

                if (MainSettingsManager.getArch(activity).equals("PPC")) {
                    bios = "-L ";
                    bios += "pc-bios";
                } else if (MainSettingsManager.getArch(activity).equals("ARM64")) {
                    if (!IOFileUtils.exists(VmFileManager.getPath(vmConfigs.getId(), "QEMU_VARS.img")))
                        IOFileUtils.copyFile(AppConfig.firmwareDirectory + "QEMU_VARS.img", VmFileManager.getPath(vmConfigs.getId()));

                    bios = "-drive ";
                    bios += "file=" + AppConfig.firmwareDirectory + "QEMU_EFI.img,format=raw,readonly=on,if=pflash";
                    bios += " -drive ";
                    bios += "file=" + VmFileManager.getPath(vmConfigs.getId(), "QEMU_VARS.img") + ",format=raw,if=pflash";
                } else if (vmConfigs.isUseUefi()) {
                    String codeFile = "edk2-" + MainSettingsManager.getArch(activity).toLowerCase() + "-code.fd";
                    String varsFile = "edk2-" + MainSettingsManager.getArch(activity).toLowerCase() + "-vars.fd";

                    if (!IOFileUtils.exists(VmFileManager.getPath(vmConfigs.getId(), varsFile)))
                        IOFileUtils.copyFile(AppConfig.firmwareDirectory + varsFile, VmFileManager.getPath(vmConfigs.getId()));

                    bios = "-drive ";
                    bios += "file=" + AppConfig.firmwareDirectory + codeFile + ",format=raw,readonly=on,if=pflash";
                    bios += " -drive ";
                    bios += "file=" + VmFileManager.getPath(vmConfigs.getId(), varsFile) + ",format=raw,if=pflash";
                } else {
                    bios = "-bios ";
                    bios += AppConfig.firmwareDirectory + "bios-256k.bin";
                }
            }

            if (vmConfigs.isUseLocalTime()) {
                params.add("-rtc");
                params.add("base=localtime");
            }

            params.add(bios);
        }

        params.add(finalextra);

        if (isQuickRun) {
            params.add(getQmpParams(vmId));
        }

        params.add(getDisplayParams(activity, vmId, extras));

        if (FreezeManager.exist(vmConfigs.getId())) {
            params.add("-incoming");
            params.add("defer");
        }

        if (vmConfigs.isBattery()) {
            if (BatteryEmulatorManager.setup(activity, vmConfigs.getId()))
                params.add("-acpitable file=" + VmFileManager.getCompiledBatteryAcpi(activity, vmConfigs.getId()));
        }

        if (vmConfigs.isWifi()) {
            if (WifiCardEmulatorManager.setup(activity, vmConfigs.getId()))
                params.add("-acpitable file=" + VmFileManager.getCompiledWifiCardAcpi(activity, vmConfigs.getId()));
        }

        return String.join(" ", params);
    }

    public static String removeQemuSystem(String params) {
        return params.replaceAll("^qemu-system-\\S+\\s*", "");
    }


    public static String getQmpParams(String vmId) {
        return "-qmp unix:" + Config.getLocalQMPSocketPath(vmId) + ",server,nowait";
    }

    public static String removeQmpParams(String params) {
        return params.replaceAll("(?<=\\s|^)-qmp\\s+(\"[^\"]+\"|\\S+)", "");
    }


    public static String getDisplayParams(Context context, String vmId, String mainParams) {
        String params = "";

        if (MainSettingsManager.getVmUi(context).equals("VNC")) {
            if (!MainSettingsManager.getVncExternalPassword(context).isEmpty()) {
                // The command runs through a shell and QEMU parses data= with
                // its own option parser, so both " (shell/quoting) and ,
                // (option separator) and \ (escape) in the password must be
                // escaped to keep them from breaking out of the secret value.
                String escapedPassword = MainSettingsManager.getVncExternalPassword(context)
                        .replace("\\", "\\\\")
                        .replace("\"", "\\\"")
                        .replace(",", "\\,");
                params += "-object secret,id=vncpass,data=\"" + escapedPassword + "\"";
            }

            params += (params.isEmpty() ? "" : " ") + "-vnc ";
            // Allow connections only from localhost using localsocket without a password
            if (MainSettingsManager.getVncExternal(context)) {
                String vncParams = Config.defaultVNCHost + ":" + Config.defaultVNCPort;

                if (!MainSettingsManager.getVncExternalPassword(context).isEmpty())
                    vncParams += ",password-secret=vncpass";

                params += vncParams;
            } else {
                params += "unix:" + Config.getLocalVNCSocketPath(vmId) + (MainSettingsManager.getVncLosslessQuality(context) ? ",lossy=off" : ",lossy=on");

                if (QemuManager.isSupportSetRefreshRate(context))
                    params += ",refresh-rate=" + ((context instanceof Activity activity) ? QemuManager.getAppropriateRefreshRate(activity, mainParams, DeviceUtils.getMaxRefreshRate(activity)) : Integer.parseInt(ItemSettingsSelector.getVncRefreshRateValue(MainSettingsManager.getVncRefreshRate(context))));
            }

            params += " -monitor vc";
        } else if (MainSettingsManager.getVmUi(context).equals("SPICE")) {
            params += "-spice port=6999,disable-ticketing=on";
        } else if (MainSettingsManager.getVmUi(context).equals("X11")) {
            params += "-display ";
            params += MainSettingsManager.getUseSdl(context) ? "sdl" : "gtk";
            if (SettingsData.opengl(context)) params += ",gl=on";
            params += " -monitor ";
            params += MainSettingsManager.getRunQemuWithXterm(context) ? "stdio" : "vc";
        }

        return params;
    }

    public static String removeDisplayParams(String params) {
        return params
                .replaceAll("(?<=\\s|^)-object\\s+secret,id=vncpass[^\\s]*", "")
                .replaceAll("(?<=\\s|^)-vnc\\b.*?(?=\\s+-monitor\\s+\\S+|$)", "")
                .replaceAll("(?<=\\s|^)-vnc\\b[^\\s]*", "")
                .replaceAll("(?<=\\s|^)-monitor\\s+\\S+", "")
                .replaceAll("(?<=\\s|^)-display\\b.*?(?=\\s+-monitor\\s+\\S+|$)", "")
                .replaceAll("(?<=\\s|^)-display\\s+\\S+", "")
                .replaceAll("(?<=\\s|^)-spice\\s+\\S+", "")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }

    public static void extractFirmware(Context context) {
        FirmwareManager.extract(context, vmConfigs.isUseUefi());
    }
}
