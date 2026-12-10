package com.anbui.elephant.picker;

import java.util.ArrayList;
import java.util.HashMap;

public class PickerDialogListBuilder {
    ArrayList<HashMap<String, Object>> data = new ArrayList<>();

    public ArrayList<HashMap<String, Object>> getData() {
        return data;
    }

    public int getSize() {
        return data.size();
    }

    public boolean isEmpty() {
        return data.isEmpty();
    }
    
    public void clear() {
        data.clear();
    }

    public void set(ArrayList<HashMap<String, Object>> data) {
        this.data = data;
    }

    public Object getName(int position) {
        return data.get(position).get("name");
    }

    public Object getValue(int position) {
        return data.get(position).get("value");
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
