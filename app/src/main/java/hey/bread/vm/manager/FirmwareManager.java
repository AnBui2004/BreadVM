package hey.bread.vm.manager;

import android.content.Context;

import com.anbui.elephant.utils.IOFileUtils;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AppConfig;
import hey.bread.vm.setupwizard.SetupFeatureCore;

public class FirmwareManager {
    public static boolean isExistOne() {
        return IOFileUtils.exists(AppConfig.firmwareDirectory + "bios-256k.bin") ||
                IOFileUtils.exists(AppConfig.firmwareDirectory + "QEMU_EFI.img") ||
                IOFileUtils.exists(AppConfig.firmwareDirectory + "QEMU_VARS.img") ||
                IOFileUtils.exists(AppConfig.firmwareDirectory + "RELEASEX64_OVMF.fd") ||
                IOFileUtils.exists(AppConfig.firmwareDirectory + "RELEASEX64_OVMF_VARS.fd");
    }

    public static void extract(Context context, boolean isUseUefi) {
        if (MainSettingsManager.useDefaultBios(context)) {
            String arch = MainSettingsManager.getArch(context);

            IOFileUtils.makeDirectory(AppConfig.firmwareDirectory);

            if (arch.equals("ARM64")) {
                if (!IOFileUtils.exists(AppConfig.firmwareDirectory + "QEMU_EFI.img"))
                    SetupFeatureCore.copyAssetToFile(context, "firmware/QEMU_EFI.img", AppConfig.firmwareDirectory + "QEMU_EFI.img");

                if (!IOFileUtils.exists(AppConfig.firmwareDirectory + "QEMU_VARS.img"))
                    SetupFeatureCore.copyAssetToFile(context, "firmware/QEMU_VARS.img", AppConfig.firmwareDirectory + "QEMU_VARS.img");
            } else if (arch.equals("X86_64") && (MainSettingsManager.getuseUEFI(context) || isUseUefi)) {
                if (!IOFileUtils.exists(AppConfig.firmwareDirectory + "edk2-x86_64-code.fd"))
                    SetupFeatureCore.copyAssetToFile(context, "firmware/edk2-x86_64-code.fd", AppConfig.firmwareDirectory + "edk2-x86_64-code.fd");

                if (!IOFileUtils.exists(AppConfig.firmwareDirectory + "edk2-x86_64-vars.fd"))
                    SetupFeatureCore.copyAssetToFile(context, "firmware/edk2-x86_64-vars.fd", AppConfig.firmwareDirectory + "edk2-x86_64-vars.fd");
            } else if (arch.equals(MainSettingsManager.I386_ARCH) && (MainSettingsManager.getuseUEFI(context) || isUseUefi)) {
                if (!IOFileUtils.exists(AppConfig.firmwareDirectory + "edk2-i386-code.fd"))
                    SetupFeatureCore.copyAssetToFile(context, "firmware/edk2-i386-code.fd", AppConfig.firmwareDirectory + "edk2-i386-code.fd");

                if (!IOFileUtils.exists(AppConfig.firmwareDirectory + "edk2-i386-vars.fd"))
                    SetupFeatureCore.copyAssetToFile(context, "firmware/edk2-i386-vars.fd", AppConfig.firmwareDirectory + "edk2-i386-vars.fd");
            } else {
                if (!IOFileUtils.exists(AppConfig.firmwareDirectory + "bios-256k.bin"))
                    SetupFeatureCore.copyAssetToFile(context, "firmware/bios-256k.bin", AppConfig.firmwareDirectory + "bios-256k.bin");
            }
        }
    }

    public static void erase() {
        IOFileUtils.delete(AppConfig.firmwareDirectory + "QEMU_VARS.img");
        IOFileUtils.delete(AppConfig.firmwareDirectory + "edk2-i386-vars.fd");
        IOFileUtils.delete(AppConfig.firmwareDirectory + "edk2-x86_64-vars.fd");
    }

    public static boolean isAVarFileExist(String folderPath) {
        return IOFileUtils.exists(folderPath + "QEMU_VARS.img") ||
                IOFileUtils.exists(folderPath + "edk2-i386-vars.fd") ||
                IOFileUtils.exists(folderPath + "edk2-x86_64-vars.fd");
    }

    public static void erase(String folderPath) {
        IOFileUtils.delete(folderPath + "QEMU_VARS.img");
        IOFileUtils.delete(folderPath + "edk2-i386-vars.fd");
        IOFileUtils.delete(folderPath + "edk2-x86_64-vars.fd");
    }
}
