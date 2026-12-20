package hey.bread.vm.creator.configs;

import android.content.Context;

import com.anbui.elephant.picker.PickerDialogListBuilder;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.hardware.CpuUtils;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.R;

import java.util.ArrayList;
import java.util.HashMap;

public class ListManager {
    public static String NONE_VALUE = "-1";

    public static ArrayList<HashMap<String, Object>> bootFrom(Context context) {
        PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "");
        pickerDialogListBuilder.add(context.getString(R.string.hard_disk), "c");
        pickerDialogListBuilder.add(context.getString(R.string.cdrom), "d");
        pickerDialogListBuilder.add(context.getString(R.string.floppy_disk), "a");
        pickerDialogListBuilder.add(context.getString(R.string.network), "n");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> cpus(Context context, String arch) {
        return switch (arch) {
            case MainSettingsManager.ARM64_ARCH -> cpusArm64(context);
            case MainSettingsManager.PPC_ARCH -> cpusPpc(context);
            default -> cpusX8664(context);
        };
    }

    public static ArrayList<HashMap<String, Object>> cpusX8664(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "");
        pickerDialogListBuilder.add(context.getString(R.string.qemu64), "qemu64");
        pickerDialogListBuilder.add(context.getString(R.string.qemu32), "qemu32");
        pickerDialogListBuilder.add(context.getString(R.string.base_cpu), "base");
        pickerDialogListBuilder.add(context.getString(R.string.max_cpu), "max");
        //pickerDialogListBuilder.add(context.getString(R.string.kvm64), "kvm64");
        //pickerDialogListBuilder.add(context.getString(R.string.kvm32), "kvm32");
        //pickerDialogListBuilder.add(context.getString(R.string.host_cpu), "host");
        pickerDialogListBuilder.add(context.getString(R.string.intel_snow_ridge), "Snowridge");
        pickerDialogListBuilder.add(context.getString(R.string.intel_cooper_lake), "Cooperlake");
        pickerDialogListBuilder.add(context.getString(R.string.intel_cascade_lake_server), "Cascadelake-Server");
        pickerDialogListBuilder.add(context.getString(R.string.intel_knights_mill), "KnightsMill");
        pickerDialogListBuilder.add(context.getString(R.string.intel_denverton), "Denverton");
        pickerDialogListBuilder.add(context.getString(R.string.intel_skylake_server), "Skylake-Server");
        pickerDialogListBuilder.add(context.getString(R.string.intel_skylake_client), "Skylake-Client");
        pickerDialogListBuilder.add(context.getString(R.string.intel_broadwell), "Broadwell");
        pickerDialogListBuilder.add(context.getString(R.string.intel_haswell), "Haswell");
        pickerDialogListBuilder.add(context.getString(R.string.intel_ivy_bridge), "IvyBridge");
        pickerDialogListBuilder.add(context.getString(R.string.intel_sandy_bridge), "SandyBridge");
        pickerDialogListBuilder.add(context.getString(R.string.intel_westmere), "Westmere");
        pickerDialogListBuilder.add(context.getString(R.string.intel_nehalem), "Nehalem");
        pickerDialogListBuilder.add(context.getString(R.string.intel_altom_n270), "n270");
        pickerDialogListBuilder.add(context.getString(R.string.intel_penryn), "Penryn");
        pickerDialogListBuilder.add(context.getString(R.string.intel_core_2_duo), "core2duo");
        pickerDialogListBuilder.add(context.getString(R.string.intel_core_duo), "coreduo");
        pickerDialogListBuilder.add(context.getString(R.string.intel_conroe), "Conroe");
        pickerDialogListBuilder.add(context.getString(R.string.intel_pentium_iii), "pentium3");
        pickerDialogListBuilder.add(context.getString(R.string.intel_pentium_ii), "pentium2");
        pickerDialogListBuilder.add(context.getString(R.string.intel_pentium), "pentium");
        pickerDialogListBuilder.add(context.getString(R.string.intel_486), "486");
        pickerDialogListBuilder.add(context.getString(R.string.amd_epyc_milan), "EPYC-Milan");
        pickerDialogListBuilder.add(context.getString(R.string.amd_epyc_rome), "EPYC-Rome");
        pickerDialogListBuilder.add(context.getString(R.string.amd_epyc), "EPYC");
        pickerDialogListBuilder.add(context.getString(R.string.amd_opteron_g5), "Opteron_G5");
        pickerDialogListBuilder.add(context.getString(R.string.amd_opteron_g4), "Opteron_G4");
        pickerDialogListBuilder.add(context.getString(R.string.amd_phenom), "phenom");
        pickerDialogListBuilder.add(context.getString(R.string.amd_opteron_g3), "Opteron_G3");
        pickerDialogListBuilder.add(context.getString(R.string.amd_opteron_g2), "Opteron_G2");
        pickerDialogListBuilder.add(context.getString(R.string.amd_opteron_g1), "Opteron_G1");
        pickerDialogListBuilder.add(context.getString(R.string.amd_athlon), "athlon");
        pickerDialogListBuilder.add(context.getString(R.string.hygon_dhyana), "Dhyana");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> cpusArm64(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "max");
        pickerDialogListBuilder.add(context.getString(R.string.max_cpu), "max");
        //pickerDialogListBuilder.add(context.getString(R.string.host_cpu), "host");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a76), "cortex-a76");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a72), "cortex-a72");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a57), "cortex-a57");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a55), "cortex-a55");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a53), "cortex-a53");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a35), "cortex-a35");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a15), "cortex-a15");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a9), "cortex-a9");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a8), "cortex-a8");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_a7), "cortex-a7");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_m55), "cortex-m55");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_m33), "cortex-m33");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_m7), "cortex-m7");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_m4), "cortex-m4");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_m3), "cortex-m3");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_m0), "cortex-m0");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_r52), "cortex-r52");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_r5f), "cortex-r5f");
        pickerDialogListBuilder.add(context.getString(R.string.cortex_r5), "cortex-r5");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> cpusPpc(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "g3");
        pickerDialogListBuilder.add(context.getString(R.string.cpu_460ex), "460ex");
        pickerDialogListBuilder.add(context.getString(R.string.e500v2_cpu), "e500v2");
        pickerDialogListBuilder.add(context.getString(R.string.g4_cpu_turbo), "7457");
        pickerDialogListBuilder.add(context.getString(R.string.g4_cpu_basic), "g4");
        pickerDialogListBuilder.add(context.getString(R.string.g3_cpu), "g3");
        pickerDialogListBuilder.add(context.getString(R.string.g2_cpu_workstation), "604e");
        pickerDialogListBuilder.add(context.getString(R.string.g2_cpu_low_power), "603e");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> cores(String arch) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();

        if (arch.equals(MainSettingsManager.PPC_ARCH)) {
            pickerDialogListBuilder.add("1", "1");
            pickerDialogListBuilder.add("2", "2");
        } else {
            CpuUtils cpuUtils = new CpuUtils();
            int cores = cpuUtils.getCpuCores();
            int addedCore = 1;
            while (addedCore < cores + 1 && addedCore <= 8) {
                if (addedCore == 1 || addedCore % 2 == 0)
                    pickerDialogListBuilder.add(String.valueOf(addedCore), String.valueOf(addedCore));
                addedCore++;
            }
        }

        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> threads(String arch) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add("1", "1");

        if (!(arch.equals(MainSettingsManager.ARM64_ARCH)
                || arch.equals(MainSettingsManager.PPC_ARCH)))
            pickerDialogListBuilder.add("2", "2");

        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> machines(Context context, String arch) {
        return switch (arch) {
            case MainSettingsManager.ARM64_ARCH -> machinesArm64(context);
            case MainSettingsManager.PPC_ARCH -> machinesPpc(context);
            default -> machinesX8664(context);
        };
    }

    public static ArrayList<HashMap<String, Object>> machinesX8664(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "");
        pickerDialogListBuilder.add(context.getString(R.string.i440fx), "pc");
        pickerDialogListBuilder.add(context.getString(R.string.q35), "q35");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> machinesArm64(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.virt), "virt");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> machinesPpc(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "");
        pickerDialogListBuilder.add(context.getString(R.string.mac99), "mac99");
        pickerDialogListBuilder.add(context.getString(R.string.g3beige), "g3beige");
        pickerDialogListBuilder.add(context.getString(R.string.pegasos2), "pegasos2");
        pickerDialogListBuilder.add(context.getString(R.string.amigaone), "amigaone");
        pickerDialogListBuilder.add(context.getString(R.string.sam460ex), "sam460ex");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> networkCards(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.none), "");
        pickerDialogListBuilder.add(context.getString(R.string.intel_e1000e_82574l), "e1000e");
        pickerDialogListBuilder.add(context.getString(R.string.intel_igb_82576), "igb");
        pickerDialogListBuilder.add(context.getString(R.string.intel_e1000_82540em), "e1000");
        pickerDialogListBuilder.add(context.getString(R.string.intel_e1000_82545em), "e1000-82545em");
        pickerDialogListBuilder.add(context.getString(R.string.intel_e1000_82544gc), "e1000-82544gc");
        pickerDialogListBuilder.add(context.getString(R.string.intel_i82801), "i82801");
        pickerDialogListBuilder.add(context.getString(R.string.intel_i82562), "i82562");
        pickerDialogListBuilder.add(context.getString(R.string.intel_i82559er), "i82559er");
        pickerDialogListBuilder.add(context.getString(R.string.intel_i82558b), "i82558b");
        pickerDialogListBuilder.add(context.getString(R.string.intel_i82557c), "i82557c");
        pickerDialogListBuilder.add(context.getString(R.string.intel_i82551), "i82551");
        pickerDialogListBuilder.add(context.getString(R.string.intel_i82550), "i82550");
        pickerDialogListBuilder.add(context.getString(R.string.realtek_rtl8139), "rtl8139");
        pickerDialogListBuilder.add(context.getString(R.string.amd_pcnet), "pcnet");
        pickerDialogListBuilder.add(context.getString(R.string.novell_ne2000), "ne2k_pci");
        pickerDialogListBuilder.add(context.getString(R.string.vmware_vmxnet3), "vmxnet3");
        pickerDialogListBuilder.add(context.getString(R.string.virtio_net), "virtio-net-pci");
        pickerDialogListBuilder.add(context.getString(R.string.virtio_net_transitional), "virtio-net-pci-transitional");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> memoryCapacity(Context context, String arch, boolean limit32bit) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(1);
        pickerDialogListBuilder.add(2);
        pickerDialogListBuilder.add(4);
        pickerDialogListBuilder.add(8);
        pickerDialogListBuilder.add(16);
        pickerDialogListBuilder.add(32);
        pickerDialogListBuilder.add(64);
        pickerDialogListBuilder.add(128);
        pickerDialogListBuilder.add(256);
        pickerDialogListBuilder.add(512);
        pickerDialogListBuilder.add(768);
        pickerDialogListBuilder.add(1024);
        pickerDialogListBuilder.add(1280);
        pickerDialogListBuilder.add(1536);
        pickerDialogListBuilder.add(1792);
        pickerDialogListBuilder.add(2048);
        pickerDialogListBuilder.add(2304);
        pickerDialogListBuilder.add(2560);
        pickerDialogListBuilder.add(2816);
        pickerDialogListBuilder.add(3072);
        pickerDialogListBuilder.add(3328);
        pickerDialogListBuilder.add(3584);
        pickerDialogListBuilder.add(3840);
        pickerDialogListBuilder.add(4096);

        if (limit32bit || (!arch.equals(MainSettingsManager.X86_64_ARCH) && !arch.equals(MainSettingsManager.ARM64_ARCH)))
            return pickerDialogListBuilder.getData();

        pickerDialogListBuilder.add(4352);
        pickerDialogListBuilder.add(4608);
        pickerDialogListBuilder.add(4864);
        pickerDialogListBuilder.add(5120);
        pickerDialogListBuilder.add(5376);
        pickerDialogListBuilder.add(5632);
        pickerDialogListBuilder.add(5888);
        pickerDialogListBuilder.add(6144);
        pickerDialogListBuilder.add(6400);
        pickerDialogListBuilder.add(6656);
        pickerDialogListBuilder.add(6912);
        pickerDialogListBuilder.add(7168);
        pickerDialogListBuilder.add(7424);
        pickerDialogListBuilder.add(7680);
        pickerDialogListBuilder.add(7936);
        pickerDialogListBuilder.add(8192);
        return pickerDialogListBuilder.getData();
    }

    public static String FILE_MARK = "${file}";
    public static String DRIVE_ID_MARK = "${drive_id}";
    public static String CONTROLLER_ID_MARK = "${controller_id}";

    public static ArrayList<HashMap<String, Object>> diskInterfaceTypes(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "-drive media=disk,discard=unmap,file=" + FILE_MARK);
        pickerDialogListBuilder.add(context.getString(R.string.nvme), "-device nvme,serial=deadbeef,drive=" + DRIVE_ID_MARK + " -drive file=" + FILE_MARK + ",if=none,id=" + DRIVE_ID_MARK);
        pickerDialogListBuilder.add(context.getString(R.string.sata),  "-device ahci,id=" + CONTROLLER_ID_MARK + " -device ide-hd,drive=" + DRIVE_ID_MARK + ",bus=" + CONTROLLER_ID_MARK + ".0 -drive file=" + FILE_MARK + ",discard=unmap,if=none,id=" + DRIVE_ID_MARK);
        pickerDialogListBuilder.add(context.getString(R.string.ide),  "-device piix4-ide,id=" + CONTROLLER_ID_MARK + " -device ide-hd,drive=" + DRIVE_ID_MARK + ",bus=" + CONTROLLER_ID_MARK + ".0 -drive file=" + FILE_MARK + ",discard=unmap,if=none,id=" + DRIVE_ID_MARK);
        pickerDialogListBuilder.add(context.getString(R.string.virtio_blk), "-device virtio-blk-pci,drive=" + DRIVE_ID_MARK + " -drive file=" + FILE_MARK + ",discard=unmap,if=none,id=" + DRIVE_ID_MARK);
        pickerDialogListBuilder.add(context.getString(R.string.virtio_scsi), "-device virtio-scsi-pci,drive=" + CONTROLLER_ID_MARK + " -device scsi-hd,drive=" + DRIVE_ID_MARK + ",bus=" + CONTROLLER_ID_MARK + ".0 -drive file=" + FILE_MARK + ",discard=unmap,if=none,id=" + DRIVE_ID_MARK);
        pickerDialogListBuilder.add(context.getString(R.string.vmware_scsi), "-device pvscsi,id=" + CONTROLLER_ID_MARK + " -device scsi-hd,drive=" + DRIVE_ID_MARK + ",bus=" + CONTROLLER_ID_MARK + ".0 -drive file=" + FILE_MARK + ",discard=unmap,if=none,id=" + DRIVE_ID_MARK);
        return pickerDialogListBuilder.getData();
    }

    public static void refreshMark() {
        long suffix = System.currentTimeMillis();
        FILE_MARK = "${file_" + suffix + "}";
        DRIVE_ID_MARK = "${drive_id_" + suffix + "}";
        CONTROLLER_ID_MARK = "${controller_id_" + suffix + "}";
    }

    public static ArrayList<HashMap<String, Object>> soundCards(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.none), "");
        pickerDialogListBuilder.add(context.getString(R.string.intel_hd_audio_controller_ich9), "ich9-intel-hda");
        pickerDialogListBuilder.add(context.getString(R.string.intel_hd_audio_controller_ich6), "intel-hda");
        pickerDialogListBuilder.add(context.getString(R.string.crystal_semiconductor_cs4231a), "cs4231a");
        pickerDialogListBuilder.add(context.getString(R.string.intel_82801aa_ac97_audio), "ac97");
        pickerDialogListBuilder.add(context.getString(R.string.ensoniq_audiopci_es1370), "ES1370");
        pickerDialogListBuilder.add(context.getString(R.string.creative_sound_blaster_16), "sb16");
        pickerDialogListBuilder.add(context.getString(R.string.yamaha_ym3812_opl2), "adlib");
        pickerDialogListBuilder.add(context.getString(R.string.usb_audio), "usb-audio");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> graphicCards(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.none), NONE_VALUE);
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "");
        pickerDialogListBuilder.add(context.getString(R.string.standard_vga), "VGA");
        pickerDialogListBuilder.add(context.getString(R.string.vmware_svga), "vmware-svga");
        pickerDialogListBuilder.add(context.getString(R.string.cirrus_vga), "cirrus-vga");
        pickerDialogListBuilder.add(context.getString(R.string.qxl_vga), "qxl-vga");
        pickerDialogListBuilder.add(context.getString(R.string.virtio_vga), "virtio-vga");
        pickerDialogListBuilder.add(context.getString(R.string.bochs), "bochs-display");
        pickerDialogListBuilder.add(context.getString(R.string.ati), "ati-vga");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> usbControllers(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.none), NONE_VALUE);
        pickerDialogListBuilder.add(context.getString(R.string.defaulttext), "");
        pickerDialogListBuilder.add(context.getString(R.string.ehci), "usb-ehci");
        pickerDialogListBuilder.add(context.getString(R.string.qemu_xhci), "qemu-xhci");
        pickerDialogListBuilder.add(context.getString(R.string.nec_xhci), "nec-usb-xhci");
        return pickerDialogListBuilder.getData();
    }

    // Please pay attention to ParamManager.isUsbControllerRequired when making changes here.
    public static ArrayList<HashMap<String, Object>> mouseTypes(Context context, String arch) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(arch.equals(MainSettingsManager.ARM64_ARCH) ? context.getString(R.string.none) : context.getString(R.string.ps_2), "");
        pickerDialogListBuilder.add(context.getString(R.string.usb), "usb-mouse");
        pickerDialogListBuilder.add(context.getString(R.string.usb_tablet), "usb-tablet");
        pickerDialogListBuilder.add(context.getString(R.string.virtio), "virtio-mouse-pci");
        pickerDialogListBuilder.add(context.getString(R.string.virtio_tablet), "virtio-tablet-pci");
        return pickerDialogListBuilder.getData();
    }

    // Please pay attention to ParamManager.isUsbControllerRequired when making changes here.
    public static ArrayList<HashMap<String, Object>> keyboardTypes(Context context, String arch) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(arch.equals(MainSettingsManager.ARM64_ARCH) ? context.getString(R.string.none) : context.getString(R.string.ps_2), "");
        pickerDialogListBuilder.add(context.getString(R.string.usb), "usb-kbd");
        pickerDialogListBuilder.add(context.getString(R.string.virtio), "virtio-keyboard-pci");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> accelTypes(Context context) {
         PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.none), "");
        pickerDialogListBuilder.add(context.getString(R.string.tcg_single_thread), "tcg,thread=single");
        if (DeviceUtils.is64bit()) pickerDialogListBuilder.add(context.getString(R.string.tcg_multi_thread), "tcg,thread=multi");
        return pickerDialogListBuilder.getData();
    }
}
