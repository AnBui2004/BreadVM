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
}
