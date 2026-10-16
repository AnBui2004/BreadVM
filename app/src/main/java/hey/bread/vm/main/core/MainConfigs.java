package hey.bread.vm.main.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.database.VmTree;

public class MainConfigs {
    public static String currentBranch = VmTree.MAIN_BRANCH;
    public static Set<String> refreshVmIds = new HashSet<>();
    public static List<DataMainRoms> historyBranchLevel = new ArrayList<>();
}
