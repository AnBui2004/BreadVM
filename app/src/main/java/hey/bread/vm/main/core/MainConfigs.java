package hey.bread.vm.main.core;

import java.util.HashSet;
import java.util.Set;

import hey.bread.vm.manager.VmTree;

public class MainConfigs {
    public static String currentBranch = VmTree.MAIN_BRANCH;
    public static Set<String> refreshVmIds = new HashSet<>();
}
