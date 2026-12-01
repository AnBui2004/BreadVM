package hey.bread.vm.setupwizard;

import com.anbui.elephant.utils.DeviceUtils;

public class SetupConfigs {
    public static final int standardSetupVersion = 202609;
    public static final int coreSetupVersion = 0;

    public static String requiredPackages() {
        return "sudo bash aria2 tar libslirp pixman" +
                " spice libusbredirparser sndio-libs sdl2 sdl2_image-dev libepoxy-dev virglrenderer rdma-core" +
                " libusb libaio ncurses-libs curl libnfs gtk+3.0 libseccomp jack liburing pulseaudio" +
                " capstone libcbor snappy lzo ndctl keyutils-libs vde2-libs libbpf linux-pam fuse3-libs libssh vte3 numactl iasl cdrkit" +
                ((!DeviceUtils.isArm() && !DeviceUtils.is64bit()) ? " libatomic" : "");
    }
    public static String requiredX11Packages() {
        return "fluxbox dwm xterm virglrenderer mesa-dri-gallium mesa-vulkan-swrast vulkan-loader mesa-egl" + (DeviceUtils.is64bit() && DeviceUtils.isArm() ? " mesa-gbm mesa-vulkan-ati mesa-vulkan-broadcom mesa-vulkan-freedreno mesa-vulkan-panfrost" : "");
    }
}
