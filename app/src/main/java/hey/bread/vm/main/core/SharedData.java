package hey.bread.vm.main.core;

import hey.bread.vm.main.romstore.DataRoms;
import com.anbui.elephant.database.bread.DataItem;

import java.util.ArrayList;
import java.util.List;

public class SharedData {
    public static List<DataItem> dataVms = new ArrayList<>();
    public static List<DataRoms> dataRomStore = new ArrayList<>();
    public static List<DataRoms> dataSoftwareStore = new ArrayList<>();
}
