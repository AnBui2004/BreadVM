package hey.bread.vm.main.vms;

import static hey.bread.vm.utils.FileUtils.isFileExists;

import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.transition.MaterialFadeThrough;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.VMManager;
import hey.bread.vm.databinding.FragmentHomeVmsBinding;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedData;
import hey.bread.vm.main.core.SharedViewModel;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.database.DatabaseManager;
import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.manager.database.VmTree;
import hey.bread.vm.utils.DeviceUtils;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.JSONUtils;
import hey.bread.vm.utils.PermissionUtils;
import hey.bread.vm.utils.ProgressDialog;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VmsFragment extends Fragment {
    private final String TAG = "VmsFragment";
    FragmentHomeVmsBinding binding;
    private final List<DataMainRoms> data = new ArrayList<>();
    private VmsHomeAdapter vmsHomeAdapter;
    private int spanCount = 0;
    ExecutorService executor = Executors.newSingleThreadExecutor();

    SharedViewModel sharedViewModel;

    boolean isAskedSwitch;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setEnterTransition(new MaterialFadeThrough());
        setReturnTransition(new MaterialFadeThrough());
        setExitTransition(new MaterialFadeThrough());
        setReenterTransition(new MaterialFadeThrough());
    }

    @Override
    public void onResume() {
        super.onResume();
        checkAndLoad();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        MainConfigs.currentBranch = VmTree.MAIN_BRANCH;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentHomeVmsBinding.inflate(inflater, container, false);
        spanCount = requireActivity().getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 3 : 2;
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (MainConfigs.historyBranchLevel.isEmpty()) {
            DataMainRoms dataMainRoms = new DataMainRoms();
            dataMainRoms.id = MainConfigs.currentBranch;
            MainConfigs.historyBranchLevel.add(dataMainRoms);
        }

        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        if (!isAdded()) return;
        binding.main.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (isAdded() && requireActivity() instanceof MainActivity activity) {
                activity.bindingContent.dvAddressBar.setVisibility(binding.rvRomlist.canScrollVertically(-1) ? View.VISIBLE : View.GONE);
            }
        });

        binding.rvRomlist.setLayoutManager(new GridLayoutManager(getContext(), spanCount));
        vmsHomeAdapter = new VmsHomeAdapter(requireActivity(), data);
        binding.rvRomlist.setAdapter(vmsHomeAdapter);

        binding.rvRomlist.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int _scrollState) {
                super.onScrollStateChanged(recyclerView, _scrollState);

            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int _offsetX, int _offsetY) {
                super.onScrolled(recyclerView, _offsetX, _offsetY);
                if (isAdded() && requireActivity() instanceof MainActivity activity) {
                    activity.bindingContent.dvAddressBar.setVisibility(binding.rvRomlist.canScrollVertically(-1) ? View.VISIBLE : View.GONE);
                }
            }
        });

        VmsDropCallback callback = new VmsDropCallback(requireActivity(), vmsHomeAdapter);
        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(callback);
        itemTouchHelper.attachToRecyclerView(binding.rvRomlist);
        vmsHomeAdapter.setItemTouchHelper(itemTouchHelper);

        binding.bnRomstore.setOnClickListener(v -> sharedViewModel.openRomStore.setValue(new Event<>(true)));

        binding.bnRepair.setOnClickListener(V -> {
            // The repair walk scans every VM folder and rewrites
            // roms-data.json; do it off the UI thread and report back when done.
            ProgressDialog progressDialog = new ProgressDialog(requireActivity());
            progressDialog.show();
            executor.execute(() -> {
                DatabaseCenter.fix(MainConfigs.currentBranch);
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    progressDialog.reset();
                    VMManager.fixRomsDataJsonResult(requireActivity());
                });
            });
        });

        binding.wrlRomlist.setOnRefreshListener(() -> {
            checkAndLoad();
            binding.wrlRomlist.setRefreshing(false);
        });

        sharedViewModel.loadBranch.observe(requireActivity(), event -> {
            DataMainRoms data = event.getIfNotHandled();
            if (data != null) {
                MainConfigs.currentBranch = data.id.trim().isEmpty() ? VmTree.MAIN_BRANCH : data.id;
                MainConfigs.historyBranchLevel.add(data);
                checkAndLoad();
            }
        });

        //Loaded in onResume
        //checkAndLoad();
    }

    private void loadDataVbi() {
        if (!FileUtils.isFileExists(AppConfig.romsdatajson))
            FileUtils.writeToFile(AppConfig.maindirpath, "roms-data.json", "[]");

        if (!FileUtils.isFileExists(VmTree.getBranchPath(MainConfigs.currentBranch))) {
            String vmList = FileUtils.read(AppConfig.romsdatajson);
            FileUtils.writeToFile(AppConfig.vmTree, MainConfigs.currentBranch + ".json", MainConfigs.currentBranch.equals(VmTree.MAIN_BRANCH) && JSONUtils.isValidFromString(vmList) ? vmList : "[]");
        }

        executor.execute(() -> {
            List<DataMainRoms> tempdata = new ArrayList<>();

            try {
                if (!isAdded()) return;

                tempdata = VmTree.getList(MainConfigs.currentBranch);
                SharedData.dataVms.clear();

                if (tempdata == null)
                    throw new Exception("Invalid data");

                SharedData.dataVms.addAll(tempdata);

                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.lnError.setVisibility(View.GONE);
                    sharedViewModel.onVmsLoaded.setValue(new Event<>(true));
                });

                updateAddressBar();
            } catch (Exception e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.lnError.setVisibility(View.VISIBLE);
                    sharedViewModel.onVmsLoaded.setValue(new Event<>(false));
                });
                Log.e(TAG, "loadDataVbi: ", e);
            }

            if (!isAdded()) return;
            List<DataMainRoms> finalTempdata = tempdata;
            requireActivity().runOnUiThread(() -> {
                binding.lnLoad.setVisibility(View.GONE);
                if (finalTempdata == null || finalTempdata.isEmpty()) {
                    binding.rvRomlist.setVisibility(View.GONE);
                    binding.lnNothinghere.setVisibility(View.VISIBLE);
                    sharedViewModel.onVmsLoaded.setValue(new Event<>(false));

                    if (
                            MainConfigs.historyBranchLevel.size() < 2 &&
                                    !isAskedSwitch &&
                                    VmListManager.isValid(new File(Environment.getExternalStorageDirectory(), "Documents/VectrasVM/roms-data.json").getAbsolutePath())
                    ) {
                        if (!isAdded()) return;
                        isAskedSwitch = true;
                        DialogUtils.twoDialog(
                                requireActivity(),
                                getString(R.string.switch_to_bread_vm),
                                getString(R.string.switch_to_bread_vm_content),
                                getString(R.string.continuetext),
                                getString(R.string.cancel),
                                true,
                                R.drawable.swap_vert_24px,
                                true,
                                () -> {
                                    if (!isAdded()) return;
                                    ProgressDialog progressDialog = new ProgressDialog(requireActivity());
                                    progressDialog.show();
                                    new Thread(() -> {
                                        String oldPath = new File(Environment.getExternalStorageDirectory(), "Documents/VectrasVM").getAbsolutePath() + "/";
                                        FileUtils.rename(oldPath, "BreadVM");

                                        String rawDatabase = FileUtils.read(AppConfig.romsdatajson);
                                        if (rawDatabase == null || rawDatabase.isEmpty()) return;
                                        FileUtils.writeToFile(AppConfig.maindirpath, "roms-data.json", rawDatabase.replace(oldPath, AppConfig.maindirpath));

                                        File[] vmFolders = new File(AppConfig.vmFolder).listFiles();
                                        if (vmFolders != null) {
                                            for (File f : vmFolders) {
                                                if (f.isDirectory() && isFileExists(f.getAbsolutePath() + "/" + VmFileManager.OLD_CONFIG_FILE_NAME)) {
                                                    long lastModified = f.lastModified();

                                                    String rawConfig = FileUtils.read(f.getAbsolutePath() + "/" + VmFileManager.OLD_CONFIG_FILE_NAME);
                                                    if (rawConfig == null || rawConfig.isEmpty()) continue;
                                                    FileUtils.writeToFile(f.getAbsolutePath(), VmFileManager.CONFIG_FILE_NAME, rawConfig.replace(oldPath, AppConfig.maindirpath));
                                                    FileUtils.delete(f.getAbsolutePath() + "/" + VmFileManager.OLD_CONFIG_FILE_NAME);

                                                    DataMainRoms vmConfig = DatabaseManager.readItem(f.getAbsolutePath() + "/" + VmFileManager.CONFIG_FILE_NAME);
                                                    if (vmConfig != null) {
                                                        vmConfig.created = lastModified;
                                                        DatabaseCenter.edit(vmConfig);
                                                    }
                                                }
                                            }
                                        }

                                        new Handler(Looper.getMainLooper()).post(() -> {
                                            if (!isAdded()) return;
                                            progressDialog.reset();
                                            sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));
                                        });
                                    }).start();
                                },
                                null,
                                null
                        );
                    }
                } else {
                    binding.rvRomlist.setVisibility(View.VISIBLE);
                    binding.lnNothinghere.setVisibility(View.GONE);
                    vmsHomeAdapter.updateData(finalTempdata);
                    isAskedSwitch = true;
                }
            });
        });
    }

    private void checkAndLoad() {
        if (!isAdded()) return;
        if (PermissionUtils.storagepermission(requireActivity(), true)) {
            loadDataVbi();
            executor.execute(() -> {
                if (!isAdded()) return;
                if (DeviceUtils.isStorageLow(requireActivity(), true)) {
                    if (!isAdded()) return;
                    requireActivity().runOnUiThread(() -> DialogUtils.oneDialog(requireActivity(),
                            getResources().getString(R.string.oops),
                            getResources().getString(R.string.very_low_available_storage_space_content),
                            getResources().getString(R.string.ok),
                            true,
                            R.drawable.warning_48px,
                            true,
                            null,
                            () -> {
                                if (DeviceUtils.isStorageLow(requireActivity(), true))
                                    requireActivity().finish();
                            }));
                }
            });
        }
    }

    public void refresh() {
        if (!isAdded()) return;

        int newSpanCount = requireActivity().getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 3 : 2;
        if (spanCount != newSpanCount) {
            spanCount = newSpanCount;
            binding.rvRomlist.setLayoutManager(new GridLayoutManager(getContext(), newSpanCount));
        }
        checkAndLoad();
    }

    public boolean backBranchLevel() {
        if (MainConfigs.historyBranchLevel.size() > 1) {
            MainConfigs.historyBranchLevel.remove(MainConfigs.historyBranchLevel.size() - 1);
            MainConfigs.currentBranch = MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 1).id;
            checkAndLoad();
            return true;
        } else {
            return false;
        }
    }

    void updateAddressBar() {
        if (!isAdded()) return;

        requireActivity().runOnUiThread(() -> {
            if (requireActivity() instanceof MainActivity activity) {
                if (MainConfigs.historyBranchLevel.size() <= 1) {
                    activity.bindingContent.lnAddressBar.setVisibility(View.GONE);
                    return;
                }

                activity.bindingContent.lnAddressBar.setVisibility(View.VISIBLE);

                StringBuilder path = new StringBuilder();
                for (int i = 0; i < MainConfigs.historyBranchLevel.size(); i++) {
                    if (path.length() > 0) path.append("/");
                    String name = MainConfigs.historyBranchLevel.get(i).name;
                    path.append(name != null && !name.isEmpty() ? name : getString(R.string.home));
                }

                activity.bindingContent.tvAddressBar.setText(path);
                activity.bindingContent.dvAddressBar.setVisibility(binding.rvRomlist.canScrollVertically(-1) ? View.VISIBLE : View.GONE);
            }

            if (
                    MainConfigs.historyBranchLevel.size() > 1 &&
                            MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 1).id.equals(MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 2).id)
            ) {
                backBranchLevel();
            }
        });
    }
}