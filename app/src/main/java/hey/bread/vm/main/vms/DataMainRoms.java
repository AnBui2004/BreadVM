package hey.bread.vm.main.vms;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

// Edit in ExportRomActivity and VmListManager.isSameVmConfig too.
public class DataMainRoms implements Serializable {
    // VM list only
    public boolean isEnabled = true;
    public boolean pin;
    public boolean isFolder;

    public long edited;
    public long created;

    @SerializedName(
            value = "id",
            alternate = { "vmID" }
    )
    public String id = "";

    @SerializedName(
            value = "arch",
            alternate = { "itemArch", "imgArch" }
    )
    public String arch = "";

    // Personalize

    @SerializedName(
            value = "thumbnail",
            alternate = { "icon", "imgIcon", "itemIcon" }
    )
    public String thumbnail = "";

    @SerializedName(
            value = "name",
            alternate = { "title", "imgName", "itemName" }
    )
    public String name = "";

    // Board
    public int machine;
    public boolean hpet = true;

    public int cpu;
    public int cores;
    public int threads;
    public boolean nvirt; // Nested virtualization

    public int memory;

    // Dummy devices

    public boolean battery;
    public boolean wifi;

    // Storage

    @SerializedName(
            value = "hd0",
            alternate = { "itemPath", "imgPath", "drive" }
    )
    public String hd0 = "";

    public String hd1 = "";
    public int hdInterface;
    public int hdL2CacheSize;


    @SerializedName(
            value = "cdrom0",
            alternate = { "cdrom", "imgCdrom" }
    )
    public String cdrom0 = "";

    public String cdrom1 = "";


    public String fda = "";

    public String fdb = "";


    public boolean sharedFolder;

    // Input devices
    public int usbController;

    public int mouse;

    public int keyboard;

    // Graphics

    public int graphicCard;

    // Network

    public int networkCard;

    // Sound

    public int soundCard;

    // Firmware

    public int bootFrom;

    public boolean isShowBootMenu;

    public boolean isUseLocalTime = true;

    public boolean isUseUefi;

    public boolean isUseDefaultBios = true;

    // Acceleration

    public int accel;
    public int accelCacheSize;

    // Advanced

    @SerializedName(
            value = "extra",
            alternate = { "qemu", "imgExtra", "itemExtra" }
    )
    public String extra = "";
}
