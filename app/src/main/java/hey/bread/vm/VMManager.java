package hey.bread.vm;

import android.app.Activity;

import androidx.annotation.NonNull;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.file.FormatManager;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.TextUtils;

import java.util.ArrayList;
import java.util.Random;

public class VMManager {

    public static final String TAG = "VMManager";

    public static String idGenerator() {
        String _result = startRamdomVMID();

        if (FileUtils.exists(AppConfig.maindirpath + "/roms/" + _result)) {
            _result = startRamdomVMID();
        }

        if (FileUtils.exists(AppConfig.maindirpath + "/roms/" + _result)) {
            _result = startRamdomVMID();
        }

        return _result;
    }

    @NonNull
    public static String startRamdomVMID() {
        Random random = new Random();
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < 10; i++) {
            result.append(random.nextInt(2) > 0 ? TextUtils.randomALetter() : String.valueOf(random.nextInt(10)));
        }

        long millis = System.currentTimeMillis();
        long days = millis / 1000 / 60 / 60 / 24;

        return result.toString() + days;
    }

    public static String quickScanDiskFileInFolder(@NonNull String _foderpath) {
        if (!_foderpath.isEmpty()) {
            int _startRepeat = 0;
            ArrayList<String> _filelist = new ArrayList<>();
            FileUtils.getAListOfAllFilesAndFoldersInADirectory(_foderpath, _filelist);
            if (!_filelist.isEmpty()) {
                for (int _repeat = 0; _repeat < _filelist.size(); _repeat++) {
                    if (_startRepeat < _filelist.size()) {
                        if (FormatManager.isHardDriveFileFormat(_filelist.get(_startRepeat))) {
                            return _filelist.get(_startRepeat);
                        }
                    }
                    _startRepeat++;
                }
            }
        }
        return "";
    }

    public static String quickScanISOFileInFolder(@NonNull String _foderpath) {
        if (!_foderpath.isEmpty()) {
            int _startRepeat = 0;
            ArrayList<String> _filelist = new ArrayList<>();
            FileUtils.getAListOfAllFilesAndFoldersInADirectory(_foderpath, _filelist);
            if (!_filelist.isEmpty()) {
                for (int _repeat = 0; _repeat < _filelist.size(); _repeat++) {
                    if (_startRepeat < _filelist.size()) {
                        if (FormatManager.isOpticalFileFormat(_filelist.get(_startRepeat))) {
                            return _filelist.get(_startRepeat);
                        }
                    }
                    _startRepeat++;
                }
            }
        }
        return "";
    }

    public static void setArch(@NonNull String _arch, Activity _activity) {
        switch (_arch) {
            // Rom store use "i386"
            case MainSettingsManager.I386_ARCH, "i386":
                MainSettingsManager.setArchI386(_activity);
                break;
            case MainSettingsManager.ARM64_ARCH:
                MainSettingsManager.setArchArm64(_activity);
                break;
            // Rom store use "PowerPC"
            case MainSettingsManager.PPC_ARCH, "PowerPC":
                MainSettingsManager.setArchPpc(_activity);
                break;
            default:
                MainSettingsManager.setArchX86_64(_activity);
                break;
        }
    }

    public static boolean isHaveADisk(String env) {
        return env.contains("-drive ") || env.contains("-hda ") || env.contains("-hdb ") || env.contains("-cdrom ") || env.contains("-fda ") || env.contains("-fdb ");
    }
}
