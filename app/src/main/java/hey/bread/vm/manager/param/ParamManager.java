package hey.bread.vm.manager.param;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.BreadVmApplication;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.VmFileManager;

import java.util.regex.Pattern;

public class ParamManager {
    public static boolean hasMachine(String param) {
        return Pattern.compile("(?<![\\w-])--?(M|machine)\\s[a-zA-Z0-9._-]*(?![\\w=-])").matcher(param).find();
    }

    public static boolean hasCpu(String param) {
        return Pattern.compile("(?<![\\w-])--?cpu\\s[a-zA-Z0-9_-]*(?![\\w=-])").matcher(param).find();
    }

    public static boolean hasSmp(String param) {
        return Pattern.compile("(?<![\\w-])--?smp\\s[a-zA-Z0-9,=]*(?![\\w=-])").matcher(param).find();
    }

    public static boolean hasMemory(String param) {
        return Pattern.compile("(?<![\\w-])--?m\\s+(\\d+)([a-zA-Z]*)(?![\\w=-])").matcher(param).find();
    }

    public static boolean hasUsb(String param) {
        return Pattern.compile("(?<=^|\\s)-usb(?=$|\\s)(?![\\w=-])").matcher(param).find() ||
                Pattern.compile("(?<![\\w-])--?device\\s(usb-ehci|qemu-xhci|nec-usb-xhci)[a-zA-Z0-9,_-]*(?![\\w=-])").matcher(param).find();
    }

    public static boolean hasVga(String param) {
        return Pattern.compile("(?<![\\w-])--?vga\\s(std|cirrus|vmware|qxl|virtio)(?![\\w=-])").matcher(param).find() ||
                Pattern.compile("(?<![\\w-])--?device\\s(ati-vga|bochs-display|cirrus-vga|isa-cirrus-vga|isa-vga|qxl|qxl-vga|secondary-vga|svga|VGA|(virtio-gpu[a-z-]*)|(virtio-vga[a-z-]*)|vmware-svga)[a-zA-Z0-9,_]*(?![\\w=-])").matcher(param).find();
    }

    public static boolean isUsbControllerRequired(DataItem vmConfigs) {
        return (
                (
                        vmConfigs.getMouse() > 0 && vmConfigs.getMouse() <= (vmConfigs.getArch().equals(MainSettingsManager.ARM64_ARCH) ? 1 : 2))
                )
                || vmConfigs.getKeyboard() == (vmConfigs.getArch().equals(MainSettingsManager.ARM64_ARCH) ? 0 : 1)
                || vmConfigs.getSoundCard() == 8
                && !hasUsb(vmConfigs.getExtra());
    }

    public static boolean isNeedUseVirtualMouse(String param) {
        return param.contains("-vga qxl") ||
                param.contains("-vga virtio") ||
                param.contains("-device qxl-vga") ||
                param.contains("-device virtio-vga") ||
                param.contains("-device virtio-gpu");
    }

    public static String addAudioDevWav(String vmID, String param) {
        final long audioDevId = System.currentTimeMillis();
        final String audioDevParam = ",audiodev=audiodev" + audioDevId + " -audiodev wav,id=audiodev" + audioDevId + ",out.frequency=48000,path=" + VmFileManager.getAudioRaw(BreadVmApplication.getContext(), vmID);
        String result = param;
        if (param.startsWith("-device hda-duplex ") || param.contains(" -device hda-duplex ") || param.endsWith(" -device hda-duplex")) {
            result = result.replaceFirst(" -device hda-duplex", " -device hda-duplex" + audioDevParam);
        } else if (param.startsWith("-device cs4231a ") || param.contains(" -device cs4231a ") || param.endsWith(" -device cs4231a")) {
            result = result.replaceFirst(" -device cs4231a", " -device cs4231a" + audioDevParam);
        } else if (param.startsWith("-device ac97 ") || param.contains(" -device ac97 ") || param.endsWith(" -device ac97")) {
            result = result.replaceFirst(" -device ac97", " -device ac97" + audioDevParam);
        } else if (param.startsWith("-device es1370 ") || param.contains(" -device es1370 ") || param.endsWith(" -device es1370")) {
            result = result.replaceFirst(" -device es1370", " -device es1370" + audioDevParam);
        } else if (param.startsWith("-device sb16 ") || param.contains(" -device sb16 ") || param.endsWith(" -device sb16")) {
            result = result.replaceFirst(" -device sb16", " -device sb16" + audioDevParam);
        } else if (param.startsWith("-device adlib ") || param.contains(" -device adlib ") || param.endsWith(" -device adlib")) {
            result = result.replaceFirst(" -device adlib", " -device adlib" + audioDevParam);
        } else if (param.startsWith("-device usb-audio ") || param.contains(" -device usb-audio ") || param.endsWith(" -device usb-audio")) {
            result = result.replaceFirst(" -device usb-audio", " -device usb-audio" + audioDevParam);
        }
        return result;
    }

    public static boolean hasADrive(String param) {
        return Pattern.compile("(^|\\s)(?:-drive|-hda|-hdb|-cdrom|-fda|-fdb)\\s+[/\\p{L}\\p{N}_.-]").matcher(param).find();
    }
}
