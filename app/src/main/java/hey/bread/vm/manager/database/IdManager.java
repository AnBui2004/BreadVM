package hey.bread.vm.manager.database;

import androidx.annotation.NonNull;

import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.TextUtils;

import java.util.Random;

import hey.bread.vm.AppConfig;

public class IdManager {
    public static String generateVmId() {
        String result;

        do result = generate();
        while (IOFileUtils.exists(AppConfig.vmFolder + result));

        return result;
    }

    @NonNull
    public static String generate() {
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
