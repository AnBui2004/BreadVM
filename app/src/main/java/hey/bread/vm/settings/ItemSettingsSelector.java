package hey.bread.vm.settings;

import android.app.Activity;
import android.content.Context;

import com.anbui.elephant.picker.PickerDialog;
import com.anbui.elephant.picker.PickerDialogCallback;
import com.anbui.elephant.picker.PickerDialogListBuilder;
import com.anbui.elephant.utils.DeviceUtils;

import hey.bread.vm.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

public class ItemSettingsSelector {
    public static void vncRefreshRate(Activity activity, int position, PickerDialogCallback callback) {
        showDialog(activity, vncRefreshRate(activity), position, callback, activity.getString(R.string.refresh_rate));
    }

    public static HashMap<String, Object> getVncRefreshRate(int position) {
        return vncRefreshRate().get(position);
    }

    public static String getVncRefreshRateValue(int position) {
        return Objects.requireNonNull(vncRefreshRate().get(position).get("value")).toString();
    }

    public static void language(Activity activity, int position, PickerDialogCallback callback) {
        showDialog(activity, language(activity), position, callback, activity.getString(R.string.language));
    }

    public static void showDialog(Activity activity, ArrayList<HashMap<String, Object>> list, int position, PickerDialogCallback callback, String title) {
        PickerDialog.show(activity, list, position, callback, title);
    }

    public static ArrayList<HashMap<String, Object>> vncRefreshRate(Activity activity) {
        int max = DeviceUtils.getMaxRefreshRate(activity);
        PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add("20", "20");
        pickerDialogListBuilder.add("25", "25");
        pickerDialogListBuilder.add("30", "30");
        pickerDialogListBuilder.add("45", "45");
        pickerDialogListBuilder.add("60", "60");
        if (max >= 75) pickerDialogListBuilder.add("75", "75");
        if (max >= 90) pickerDialogListBuilder.add("90", "90");
        if (max >= 120) pickerDialogListBuilder.add("120", "120");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> vncRefreshRate() {
        PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add("20", "20");
        pickerDialogListBuilder.add("25", "25");
        pickerDialogListBuilder.add("30", "30");
        pickerDialogListBuilder.add("45", "45");
        pickerDialogListBuilder.add("60", "60");
        pickerDialogListBuilder.add("75", "75");
        pickerDialogListBuilder.add("90", "90");
        pickerDialogListBuilder.add("120", "120");
        return pickerDialogListBuilder.getData();
    }

    public static ArrayList<HashMap<String, Object>> language(Context context) {
        PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(context.getString(R.string.system), "");
        pickerDialogListBuilder.add("English", "en");
        pickerDialogListBuilder.add("中文", "zh");
        pickerDialogListBuilder.add("русский", "ru");
        pickerDialogListBuilder.add("Tiếng Việt", "vi");
        pickerDialogListBuilder.add("한국어", "ko");
        pickerDialogListBuilder.add("العربية", "ar");
        return pickerDialogListBuilder.getData();
    }

    public static int getLanguagePosition(Context context, String languageCode) {
        ArrayList<HashMap<String, Object>> list = language(context);
        for (int i = 0; i < list.size(); i++) {
            if (Objects.requireNonNull(list.get(i).get("value")).toString().equals(languageCode)) {
                return i;
            }
        }
        return 0;
    }
}
