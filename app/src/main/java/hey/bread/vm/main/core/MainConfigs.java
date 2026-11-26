package hey.bread.vm.main.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.anbui.elephant.database.bread.DataItem;
import com.anbui.elephant.database.DatabaseTree;

public class MainConfigs {
    public static String currentBranch = DatabaseTree.MAIN_BRANCH;
    public static Set<String> refreshVmIds = new HashSet<>();
    public static List<DataItem> historyBranchLevel = new ArrayList<>();
}
