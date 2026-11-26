package com.anbui.elephant.database.bread;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

/** Data model for rom-data.json. JSON keys (including legacy ones)
are kept via @SerializedName for backward compatibility. **/

public class DataItem implements Serializable {
    public boolean isEnabled = true;
    public boolean pin;
    public boolean isFolder;

    public long edited;
    public long created;

    @SerializedName(value = "id", alternate = { "vmID" })
    public String id = "";
    @SerializedName(value = "arch", alternate = { "itemArch", "imgArch" })
    public String arch = "";

    @SerializedName(value = "thumbnail", alternate = { "icon", "imgIcon", "itemIcon" })
    public String thumbnail = "";
    @SerializedName(value = "name", alternate = { "title", "imgName", "itemName" })
    public String name = "";

    public int machine;
    public boolean hpet = true;
    public int cpu;
    public int cores;
    public int threads;
    public boolean nvirt;
    public int memory;

    public boolean battery;
    public boolean wifi;

    @SerializedName(value = "hd0", alternate = { "itemPath", "imgPath", "drive" })
    public String hd0 = "";
    public String hd1 = "";
    public int hdInterface;
    public int hdL2CacheSize;
    @SerializedName(value = "cdrom0", alternate = { "cdrom", "imgCdrom" })
    public String cdrom0 = "";
    public String cdrom1 = "";
    public String fda = "";
    public String fdb = "";
    public boolean sharedFolder;

    public int usbController;
    public int mouse;
    public int keyboard;

    public int graphicCard;

    public int networkCard;

    public int soundCard;

    public int bootFrom;
    public boolean isShowBootMenu;
    public boolean isUseLocalTime = true;
    public boolean isUseUefi;
    public boolean isUseDefaultBios = true;

    public int accel;
    public int accelCacheSize;

    @SerializedName(value = "extra", alternate = { "qemu", "imgExtra", "itemExtra" })
    public String extra = "";

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean enabled) {
        isEnabled = enabled;
    }

    public boolean isPin() {
        return pin;
    }

    public void setPin(boolean pin) {
        this.pin = pin;
    }

    public boolean isFolder() {
        return isFolder;
    }

    public void setFolder(boolean folder) {
        isFolder = folder;
    }

    public long getEdited() {
        return edited;
    }

    public void setEdited(long edited) {
        this.edited = edited;
    }

    public long getCreated() {
        return created;
    }

    public void setCreated(long created) {
        this.created = created;
    }

    public String getId() {
        return safeGet(id);
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getArch() {
        return safeGet(arch);
    }

    public void setArch(String arch) {
        this.arch = arch;
    }

    public String getThumbnail() {
        return safeGet(thumbnail);
    }

    public void setThumbnail(String thumbnail) {
        this.thumbnail = thumbnail;
    }

    public String getName() {
        return safeGet(name);
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getMachine() {
        return machine;
    }

    public void setMachine(int machine) {
        this.machine = machine;
    }

    public boolean isHpet() {
        return hpet;
    }

    public void setHpet(boolean hpet) {
        this.hpet = hpet;
    }

    public int getCpu() {
        return cpu;
    }

    public void setCpu(int cpu) {
        this.cpu = cpu;
    }

    public int getCores() {
        return cores;
    }

    public void setCores(int cores) {
        this.cores = cores;
    }

    public int getThreads() {
        return threads;
    }

    public void setThreads(int threads) {
        this.threads = threads;
    }

    public boolean isNvirt() {
        return nvirt;
    }

    public void setNvirt(boolean nvirt) {
        this.nvirt = nvirt;
    }

    public int getMemory() {
        return memory;
    }

    public void setMemory(int memory) {
        this.memory = memory;
    }

    public boolean isBattery() {
        return battery;
    }

    public void setBattery(boolean battery) {
        this.battery = battery;
    }

    public boolean isWifi() {
        return wifi;
    }

    public void setWifi(boolean wifi) {
        this.wifi = wifi;
    }

    public String getHd0() {
        return safeGet(hd0);
    }

    public void setHd0(String hd0) {
        this.hd0 = hd0;
    }

    public String getHd1() {
        return safeGet(hd1);
    }

    public void setHd1(String hd1) {
        this.hd1 = hd1;
    }

    public int getHdInterface() {
        return hdInterface;
    }

    public void setHdInterface(int hdInterface) {
        this.hdInterface = hdInterface;
    }

    public int getHdL2CacheSize() {
        return hdL2CacheSize;
    }

    public void setHdL2CacheSize(int hdL2CacheSize) {
        this.hdL2CacheSize = hdL2CacheSize;
    }

    public String getCdrom0() {
        return safeGet(cdrom0);
    }

    public void setCdrom0(String cdrom0) {
        this.cdrom0 = cdrom0;
    }

    public String getCdrom1() {
        return safeGet(cdrom1);
    }

    public void setCdrom1(String cdrom1) {
        this.cdrom1 = cdrom1;
    }

    public String getFda() {
        return safeGet(fda);
    }

    public void setFda(String fda) {
        this.fda = fda;
    }

    public String getFdb() {
        return safeGet(fdb);
    }

    public void setFdb(String fdb) {
        this.fdb = fdb;
    }

    public boolean isSharedFolder() {
        return sharedFolder;
    }

    public void setSharedFolder(boolean sharedFolder) {
        this.sharedFolder = sharedFolder;
    }

    public int getUsbController() {
        return usbController;
    }

    public void setUsbController(int usbController) {
        this.usbController = usbController;
    }

    public int getMouse() {
        return mouse;
    }

    public void setMouse(int mouse) {
        this.mouse = mouse;
    }

    public int getKeyboard() {
        return keyboard;
    }

    public void setKeyboard(int keyboard) {
        this.keyboard = keyboard;
    }

    public int getGraphicCard() {
        return graphicCard;
    }

    public void setGraphicCard(int graphicCard) {
        this.graphicCard = graphicCard;
    }

    public int getNetworkCard() {
        return networkCard;
    }

    public void setNetworkCard(int networkCard) {
        this.networkCard = networkCard;
    }

    public int getSoundCard() {
        return soundCard;
    }

    public void setSoundCard(int soundCard) {
        this.soundCard = soundCard;
    }

    public int getBootFrom() {
        return bootFrom;
    }

    public void setBootFrom(int bootFrom) {
        this.bootFrom = bootFrom;
    }

    public boolean isShowBootMenu() {
        return isShowBootMenu;
    }

    public void setShowBootMenu(boolean showBootMenu) {
        isShowBootMenu = showBootMenu;
    }

    public boolean isUseLocalTime() {
        return isUseLocalTime;
    }

    public void setUseLocalTime(boolean useLocalTime) {
        isUseLocalTime = useLocalTime;
    }

    public boolean isUseUefi() {
        return isUseUefi;
    }

    public void setUseUefi(boolean useUefi) {
        isUseUefi = useUefi;
    }

    public boolean isUseDefaultBios() {
        return isUseDefaultBios;
    }

    public void setUseDefaultBios(boolean useDefaultBios) {
        isUseDefaultBios = useDefaultBios;
    }

    public int getAccel() {
        return accel;
    }

    public void setAccel(int accel) {
        this.accel = accel;
    }

    public int getAccelCacheSize() {
        return accelCacheSize;
    }

    public void setAccelCacheSize(int accelCacheSize) {
        this.accelCacheSize = accelCacheSize;
    }

    public String getExtra() {
        return safeGet(extra);
    }

    public void setExtra(String extra) {
        this.extra = extra;
    }

    String safeGet(String value) {
        return value == null ? "" : value;
    }
}
