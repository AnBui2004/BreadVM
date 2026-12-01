package hey.bread.vm;

import android.content.Context;
import android.os.Environment;

import com.anbui.elephant.ElephantConfigs;

import hey.bread.qemu.Config;

/**
 * @author dev
 */
public class AppConfig {
    public static final int standardSetupVersion = 202609;
    public static final int coreSetupVersion = 0;

    public static String website = "https://anbui.ovh/";
    public static String communityUrl = website + "community";

    public static String databaseUrl = "https://gitlab.com/anbui62/bread-vm/-/raw/master/web/data/";
    public static String setupConfigUrl = databaseUrl + "setupconfig.json?ref_type=heads";
    public static String updateConfigUrl = databaseUrl + "updateconfig.json?ref_type=heads";
    public static String romStoreUrl = databaseUrl + "vroms-store.json";
    public static String softwareUrl = databaseUrl + "software-store.json";

    public static String gitHub = "https://github.com/AnBui2004/BreadVM";
    public static String gitLab = "https://gitlab.com/anbui62/bread-vm";

    public static String internalDataDirPath;
    public static String firmwareDirectory;
    public static String mainDirectory;
    public static String recycleBinDirectory;
    public static String sharedFolder;
    public static String databaseFile;
    public static String vmTree;
    public static String vmTreeThumbnail;
    public static String vmTreeBackup;
    public static String vmFolder;
    public static String lastCrashLogPath;

    public static void initialize(Context context) {
        internalDataDirPath = context.getFilesDir().getPath() + "/";
        firmwareDirectory = context.getExternalFilesDir("data") + "/firmware/";
        mainDirectory = Environment.getExternalStorageDirectory() + "/" + Environment.DIRECTORY_DOCUMENTS + "/BreadVM/";
        sharedFolder = mainDirectory + "SharedFolder/";
        databaseFile = mainDirectory + "roms-data.json";
        vmTree = mainDirectory + "tree/";
        vmTreeThumbnail = mainDirectory + "tree/.thumbnail/";
        vmTreeBackup = mainDirectory + "tree/.bak/";
        vmFolder = mainDirectory + "roms/";
        recycleBinDirectory = mainDirectory + "recyclebin/";
        lastCrashLogPath = internalDataDirPath + "logs/lastcrash.txt";

        Config.cacheDir = context.getCacheDir().getAbsolutePath();
        Config.storagedir = Environment.getExternalStorageDirectory().toString();

        ElephantConfigs.setDatabaseFolder(mainDirectory);
        ElephantConfigs.setDatabaseFile(databaseFile);
    }

    public static boolean needreinstallsystem = false;

    public static String virtIOWinUrl = "https://fedorapeople.org/groups/virt/virtio-win/direct-downloads/archive-virtio/virtio-win-0.1.285-1/virtio-win.iso";
    public static String virtIOWinUrlMd5 = "9e650d0e7c6e017a91ca299c8f7ed766";

    public static boolean isGmsAvailable = false;

    public static boolean forceDisableQuickLaunch;
}
