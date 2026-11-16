package hey.bread.vm;

import android.content.Context;

import com.anbui.elephant.utils.DeviceUtils;

import java.io.File;

/**
 * @author dev
 */
public class AppConfig {

    // App Config
    public static String appVersion;
    public static long appVersionCode;
    public static final int standardSetupVersion = 202609;
    public static final int coreSetupVersion = 0;
    public static String website = "https://anbui.ovh/";
    public static String websiteRaw = "https://gitlab.com/anbui62/bread-vm/-/raw/master/web/";
    public static String bootstrapfileslink = websiteRaw + "data/setupconfig.json?ref_type=heads";
    public static String community = website + "community";
    public static String dataRaw = websiteRaw + "data/";
    public static String updateJson = dataRaw + "updateconfig.json?ref_type=heads";

    public static String gitHub = "https://github.com/AnBui2004/BreadVM";
    public static String gitLab = "https://gitlab.com/anbui62/bread-vm";

    // App config
    public static String datadirpath(Context activity) {
        File f = new File(activity.getExternalFilesDir("data") + "/BreadVM");
        return activity.getExternalFilesDir("data") + "/BreadVM";
        //return FileUtils.getExternalFilesDirectory(activity).getPath();
    }
    public static String internalDataDirPath = "/data/data/hey.bread.vm/files/";
    public static String basefiledir = "/.qemu/";
    public static String maindirpath = "/sdcard/Documents/BreadVM/";
    public static String recyclebin = maindirpath + "recyclebin/";
    //public static String basefiledir = datadirpath(SplashActivity.activity) + "/.qemu/";
    //public static String maindirpath = FileUtils.getExternalFilesDirectory(SplashActivity.activity).getPath() + "/";
    public static String sharedFolder = "SharedFolder/";
    public static String romsdatajson = "roms-data.json";
    public static String vmTree = "tree/";
    public static String vmTreeThumbnail = "tree/.thumbnail/";
    public static String vmTreeBackup = "tree/.bak/";
    public static String vmFolder = "roms/";
    public static String lastCrashLogPath = "logs/lastcrash.txt";

    public static String neededPkgs() {
        if (DeviceUtils.isArm()) {
            return "sudo bash aria2 tar dwm xterm libslirp pixman" +
                    " spice libusbredirparser sndio-libs sdl2 sdl2_image-dev libepoxy-dev virglrenderer rdma-core fluxbox" +
                    " libusb libaio ncurses-libs curl libnfs gtk+3.0 libseccomp jack liburing pulseaudio" +
                    " mesa-dri-gallium mesa-vulkan-swrast vulkan-loader mesa-utils mesa-egl mesa-gbm mesa-vulkan-ati mesa-vulkan-broadcom mesa-vulkan-freedreno mesa-vulkan-panfrost" +
                    " capstone libcbor snappy lzo ndctl keyutils-libs vde2-libs libbpf linux-pam fuse3-libs libssh vte3 numactl iasl cdrkit";
        } else {
            return "sudo bash aria2 tar dwm xterm libslirp pixman" +
                    " spice libusbredirparser sndio-libs sdl2 sdl2_image-dev libepoxy-dev virglrenderer rdma-core fluxbox" +
                    " libusb libaio ncurses-libs curl libnfs gtk+3.0 libseccomp jack liburing pulseaudio" +
                    " mesa-dri-gallium mesa-vulkan-swrast vulkan-loader mesa-utils mesa-egl" +
                    " capstone libcbor snappy lzo ndctl keyutils-libs vde2-libs libbpf linux-pam fuse3-libs libssh vte3 numactl iasl cdrkit";
        }
    }

    public static String neededPkgs32bit() {
        if (DeviceUtils.isArm()) {
            return "sudo bash aria2 tar dwm xterm libslirp pixman" +
                    " spice libusbredirparser sndio-libs sdl2 sdl2_image-dev libepoxy-dev virglrenderer rdma-core fluxbox" +
                    " libusb libaio ncurses-libs curl libnfs gtk+3.0 libseccomp jack liburing pulseaudio" +
                    " mesa-dri-gallium mesa-vulkan-swrast vulkan-loader mesa-utils mesa-egl" +
                    " capstone libcbor snappy lzo ndctl keyutils-libs vde2-libs libbpf linux-pam fuse3-libs libssh vte3 numactl iasl cdrkit";
        } else {
            return "sudo bash aria2 tar dwm xterm libslirp pixman" +
                    " spice libusbredirparser sndio-libs sdl2 sdl2_image-dev libepoxy-dev virglrenderer rdma-core fluxbox" +
                    " libusb libaio ncurses-libs curl libnfs gtk+3.0 libseccomp jack liburing pulseaudio" +
                    " mesa-dri-gallium mesa-vulkan-swrast vulkan-loader mesa-utils mesa-egl" +
                    " capstone libcbor snappy lzo ndctl keyutils-libs vde2-libs libbpf linux-pam fuse3-libs libssh vte3 numactl libatomic iasl cdrkit";
        }
    }

    public static boolean needreinstallsystem = false;

    public static String virtIOWinUrl = "https://fedorapeople.org/groups/virt/virtio-win/direct-downloads/archive-virtio/virtio-win-0.1.285-1/virtio-win.iso";
    public static String virtIOWinUrlMd5 = "9e650d0e7c6e017a91ca299c8f7ed766";

    public static boolean isGmsAvailable = false;

    public static int SORT_BY_DEFAULT = 0;
    public static int SORT_BY_NAME = 1;
    public static int SORT_BY_LATEST = 2;

    public static boolean forceDisableQuickLaunch;
}
