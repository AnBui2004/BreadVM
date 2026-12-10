package com.anbui.elephant.database.bread;

public class DataItemUtils {
    public static boolean isSameOnUi(DataItem config1, DataItem config2) {
        if (config1 == null || config2 == null) return config1 == config2;
        if (config1.isEnabled() != config2.isEnabled()) return false;
        if (config1.isPin() != config2.isPin()) return false;
        if (config1.isFolder() != config2.isFolder()) return false;
        return isSameItem(config1, config2);
    }

    public static boolean isSameItem(DataItem item, DataItem targetItem) {
        if (item == null || targetItem == null) return item == targetItem;
        if (item.getEdited() != targetItem.getEdited()) return false;
        if (item.getCreated() != targetItem.getCreated()) return false;

        if (!item.getId().equals(targetItem.getId())) return false;
        if (!item.getArch().equals(targetItem.getArch())) return false;
        if (!item.getThumbnail().equals(targetItem.getThumbnail())) return false;
        if (!item.getName().equals(targetItem.getName())) return false;

        if (item.getMachine() != targetItem.getMachine()) return false;
        if (item.isHpet() != targetItem.isHpet()) return false;

        if (item.getCpu() != targetItem.getCpu()) return false;
        if (item.getCores() != targetItem.getCores()) return false;
        if (item.getThreads() != targetItem.getThreads()) return false;
        if (item.isNvirt() != targetItem.isNvirt()) return false;

        if (item.getMemory() != targetItem.getMemory()) return false;

        if (item.isBattery() != targetItem.isBattery()) return false;
        if (item.isWifi() != targetItem.isWifi()) return false;

        if (!item.getHd0().equals(targetItem.getHd0())) return false;
        if (!item.getHd1().equals(targetItem.getHd1())) return false;
        if (item.getHdInterface() != targetItem.getHdInterface()) return false;
        if (item.getHdL2CacheSize() != targetItem.getHdL2CacheSize()) return false;

        if (!item.getCdrom0().equals(targetItem.getCdrom0())) return false;
        if (!item.getCdrom1().equals(targetItem.getCdrom1())) return false;

        if (!item.getFda().equals(targetItem.getFda())) return false;
        if (!item.getFdb().equals(targetItem.getFdb())) return false;

        if (item.isSharedFolder() != targetItem.isSharedFolder()) return false;

        if (item.getUsbController() != targetItem.getUsbController()) return false;
        if (item.getMouse() != targetItem.getMouse()) return false;
        if (item.getKeyboard() != targetItem.getKeyboard()) return false;

        if (item.getGraphicCard() != targetItem.getGraphicCard()) return false;

        if (item.getNetworkCard() != targetItem.getNetworkCard()) return false;

        if (item.getSoundCard() != targetItem.getSoundCard()) return false;

        if (item.getBootFrom() != targetItem.getBootFrom()) return false;
        if (item.isShowBootMenu() != targetItem.isShowBootMenu()) return false;
        if (item.isUseLocalTime() != targetItem.isUseLocalTime()) return false;
        if (item.isUseUefi() != targetItem.isUseUefi()) return false;
        if (item.isUseDefaultBios() != targetItem.isUseDefaultBios()) return false;

        if (item.getAccel() != targetItem.getAccel()) return false;
        if (item.getAccelCacheSize() != targetItem.getAccelCacheSize()) return false;

        if (!item.getExtra().equals(targetItem.getExtra())) return false;

        return true;
    }
}
