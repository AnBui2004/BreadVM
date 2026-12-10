package com.anbui.elephant.database;

import android.content.Context;
import android.content.SharedPreferences;

public class DatabaseSettingsData {
    Context context;
    SharedPreferences sharedPreferences;

    public DatabaseSettingsData(Context context) {
        this.context = context;
        sharedPreferences = context.getSharedPreferences("elephant_database_settings", Context.MODE_PRIVATE);
    }

    public int sortBy() {
        return sharedPreferences.getInt("sort", 0);
    }

    public void sortBy(int value) {
        sharedPreferences.edit().putInt("sort", value).apply();
    }
}
