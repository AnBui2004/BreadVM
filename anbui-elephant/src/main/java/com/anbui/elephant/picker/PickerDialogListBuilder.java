package com.anbui.elephant.picker;

import java.util.ArrayList;
import java.util.HashMap;

public class PickerDialogListBuilder {
    ArrayList<HashMap<String, Object>> data = new ArrayList<>();

    public ArrayList<HashMap<String, Object>> getData() {
        return data;
    }
    
    public void clear() {
        data.clear();
    }

    public void add
            (
                    String name,
                    Object value
            ) {
        HashMap<String, Object> thisItem = new HashMap<>();
        thisItem.put("name", name);
        thisItem.put("value", value);
        data.add(thisItem);
    }

    public void add
            (
                    String name,
                    String value
            ) {
        HashMap<String, Object> thisItem = new HashMap<>();
        thisItem.put("name", name);
        thisItem.put("value", value);
        data.add(thisItem);
    }

    public void add
            (
                    int value
            ) {
        HashMap<String, Object> thisItem = new HashMap<>();
        thisItem.put("name", value);
        thisItem.put("value", value);
        data.add(thisItem);
    }

    public void add
            (
                    String name
            ) {
        HashMap<String, Object> thisItem = new HashMap<>();
        thisItem.put("name", name);
        thisItem.put("value", null);
        data.add(thisItem);
    }
}
