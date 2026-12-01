package hey.bread.vm.utils;

import android.util.Log;

import com.anbui.elephant.utils.IOFileUtils;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import hey.bread.vm.AppConfig;
import com.anbui.elephant.database.bread.DataItem;

import java.util.ArrayList;
import java.util.HashMap;

public class JSONUtils {
    private static final String TAG = "JSONUtils";

    public static boolean isValidFromString(String _content) {
        try {
            JsonElement element = JsonParser.parseString(_content);
            return element != null;
        } catch (Exception e) {
            Log.e(TAG, "isValidFromString: " + e.getMessage());
            return false;
        }
    }

    public static boolean isValidFromFile(String _filepath) {
        if (IOFileUtils.exists(_filepath)) {
            return isValidFromString(IOFileUtils.read(_filepath));
        } else {
            return false;
        }
    }

    public static boolean isValidArray(String content) {
        if (content == null || content.trim().isEmpty()) {
            return false;
        }

        try {
            return JsonParser.parseString(content).isJsonArray();
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isValidVmList() {
        try {
            String jsonRaw = IOFileUtils.read(AppConfig.databaseFile);
            return isValidVmList(jsonRaw);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isValidVmList(String content) {
        try {
            ArrayList<DataItem> vmList = new Gson().fromJson(content, new TypeToken<ArrayList<HashMap<String, Object>>>() {
            }.getType());
            return isValidArray(content);
        } catch (Exception e) {
            return false;
        }
    }
}
