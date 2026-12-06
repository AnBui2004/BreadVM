package hey.bread.vm.main.vms;

import com.anbui.elephant.ElephantConfigs;
import com.anbui.elephant.database.DataCoordinationCenter;
import com.anbui.elephant.database.bread.DataItem;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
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
import android.view.animation.OvershootInterpolator;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.ui.WindowUtils;
import com.google.android.material.transition.MaterialFadeThrough;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.databinding.FragmentHomeVmsBinding;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedData;
import hey.bread.vm.main.core.SharedViewModel;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.DatabaseCenter;
import com.anbui.elephant.database.DatabaseManager;
import hey.bread.vm.manager.database.VmListManager;
import com.anbui.elephant.database.DatabaseTree;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.JSONUtils;
import hey.bread.vm.utils.PermissionUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VmsFragment extends Fragment {
    private final String TAG = "VmsFragment";
    FragmentHomeVmsBinding binding;
    private final List<DataItem> data = new ArrayList<>();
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
        MainConfigs.currentBranch = DatabaseTree.MAIN_BRANCH;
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
            DataItem dataItem = new DataItem();
            dataItem.setName(getString(R.string.home));
            dataItem.setId(MainConfigs.currentBranch);
            MainConfigs.historyBranchLevel.add(dataItem);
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
                int result = DatabaseCenter.fix(MainConfigs.currentBranch);
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    progressDialog.reset();
                    DatabaseCenter.showFixedResult(requireActivity(), result);
                });
            });
        });

        binding.wrlRomlist.setOnRefreshListener(() -> {
            binding.liRefresh.getDrawable().setVisible(true, true, true);
            if (binding.liRefresh.getVisibility() == View.GONE || binding.liRefresh.getScaleX() < 1) {
                binding.liRefresh.setVisibility(View.VISIBLE);
                binding.liRefresh.animate().scaleX(1).scaleY(1).translationY(0).setDuration(ElephantConfigs.ANIMATION_DURATION).setInterpolator(new OvershootInterpolator(8f));

                ValueAnimator animator = ValueAnimator.ofInt(binding.rvRomlist.getPaddingTop(), binding.liRefresh.getHeight() + WindowUtils.dpToPx(binding.rvRomlist, 32));
                animator.setDuration(ElephantConfigs.ANIMATION_DURATION);
                animator.setInterpolator(new OvershootInterpolator(8f));
                animator.addUpdateListener(animator1 -> {
                    binding.rvRomlist.setPadding(0, (int) animator1.getAnimatedValue(), 0, binding.rvRomlist.getPaddingBottom());
                });
                animator.start();

                new Handler(Looper.getMainLooper()).postDelayed(this::checkAndLoad, ElephantConfigs.ANIMATION_DURATION);
            } else {
                checkAndLoad();
            }
        });

        binding.wrlRomlist.setOnPullListener(fraction -> {
            if (binding.wrlRomlist.isRefreshing()) return;
            if (fraction == 0) {
                binding.liRefresh.animate().scaleX(0).scaleY(0).translationY(0).setDuration(ElephantConfigs.ANIMATION_DURATION).setInterpolator(null).withEndAction(() -> {
                    if (binding.liRefresh.getScaleX() == 0) binding.liRefresh.setVisibility(View.GONE);
                });

                ValueAnimator animator = ValueAnimator.ofInt(binding.rvRomlist.getPaddingTop(), 0);
                animator.setDuration(ElephantConfigs.ANIMATION_DURATION);
                animator.setInterpolator(new FastOutSlowInInterpolator());
                animator.addUpdateListener(animator1 -> binding.rvRomlist.setPadding(0, Math.max(0, (int) animator1.getAnimatedValue()), 0, binding.rvRomlist.getPaddingBottom()));
                animator.addListener(new AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(Animator an) {
                        binding.rvRomlist.setPadding(0, 0, 0, binding.rvRomlist.getPaddingBottom());
                    }
                });
                animator.start();
            } else {
                binding.liRefresh.setVisibility(View.VISIBLE);
                binding.liRefresh.getDrawable().setVisible(true, false, false);
                binding.liRefresh.setRotation(-360 * fraction);
                binding.liRefresh.setScaleX(fraction);
                binding.liRefresh.setScaleY(fraction);
                binding.rvRomlist.setPadding(0, (int) (binding.liRefresh.getHeight() + WindowUtils.dpToPx(binding.rvRomlist, 32) * fraction), 0, binding.rvRomlist.getPaddingBottom());
            }
        });

        sharedViewModel.loadBranch.observe(requireActivity(), event -> {
            DataItem data = event.getIfNotHandled();
            if (data != null) {
                MainConfigs.currentBranch = data.getId().trim().isEmpty() ? DatabaseTree.MAIN_BRANCH : data.getId();
                MainConfigs.historyBranchLevel.add(data);
                checkAndLoad();
            }
        });

        //Loaded in onResume
        //checkAndLoad();
    }

    private void loadDataVbi() {
        if (!IOFileUtils.exists(AppConfig.databaseFile))
            IOFileUtils.writeString(AppConfig.databaseFile, "[]");

        if (!IOFileUtils.exists(DatabaseTree.getBranchPath(MainConfigs.currentBranch))) {
            String vmList = IOFileUtils.read(AppConfig.databaseFile);
            IOFileUtils.writeString(DatabaseTree.getBranchPath(MainConfigs.currentBranch), MainConfigs.currentBranch.equals(DatabaseTree.MAIN_BRANCH) && JSONUtils.isValidFromString(vmList) ? vmList : "[]");
        }

        executor.execute(() -> {
            List<DataItem> tempdata = new ArrayList<>();

            try {
                if (!isAdded()) return;

                tempdata = DatabaseTree.getList(MainConfigs.currentBranch);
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
            List<DataItem> finalTempdata = tempdata;
            requireActivity().runOnUiThread(() -> {
                binding.wrlRomlist.setRefreshing(false);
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
                        new AlertDialog()
                                .setIcon(R.drawable.swap_vert_24px)
                                .setTitle(R.string.switch_to_bread_vm)
                                .setMessage(R.string.switch_to_bread_vm_content)
                                .setOnPositiveButtonClicked(R.string.continuetext, () -> {
                                    if (!isAdded()) return;
                                    ProgressDialog progressDialog = new ProgressDialog(requireActivity());
                                    progressDialog.show();
                                    new Thread(() -> {
                                        String oldPath = new File(Environment.getExternalStorageDirectory(), "Documents/VectrasVM").getAbsolutePath() + "/";
                                        IOFileUtils.rename(oldPath, "BreadVM");

                                        String rawDatabase = IOFileUtils.read(AppConfig.databaseFile);
                                        if (rawDatabase == null || rawDatabase.isEmpty()) return;
                                        IOFileUtils.writeString(AppConfig.databaseFile, rawDatabase.replace(oldPath, AppConfig.mainDirectory).replace(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder));

                                        File[] vmFolders = new File(AppConfig.vmFolder).listFiles();
                                        if (vmFolders != null) {
                                            for (File f : vmFolders) {
                                                if (f.isDirectory() && IOFileUtils.exists(f.getAbsolutePath() + "/" + VmFileManager.OLD_CONFIG_FILE_NAME)) {
                                                    long lastModified = f.lastModified();

                                                    String rawConfig = IOFileUtils.read(f.getAbsolutePath() + "/" + VmFileManager.OLD_CONFIG_FILE_NAME);
                                                    if (rawConfig == null || rawConfig.isEmpty()) continue;

                                                    IOFileUtils.writeString(f.getAbsolutePath(), VmFileManager.CONFIG_FILE_NAME, rawConfig.replace(oldPath, AppConfig.mainDirectory).replace(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder));

                                                    rawConfig = IOFileUtils.read(f.getAbsolutePath() + "/cqcm.json");
                                                    if (rawConfig != null && !rawConfig.isEmpty())
                                                        IOFileUtils.writeString(f.getAbsolutePath(), "cqcm.json", rawConfig.replace(oldPath, AppConfig.mainDirectory).replace(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder));

                                                    IOFileUtils.delete(f.getAbsolutePath() + "/" + VmFileManager.OLD_CONFIG_FILE_NAME);

                                                    DataItem vmConfig = DatabaseManager.readItem(f.getAbsolutePath() + "/" + VmFileManager.CONFIG_FILE_NAME);
                                                    if (vmConfig != null) {
                                                        vmConfig.setEdited(lastModified);
                                                        DataCoordinationCenter.edit(MainConfigs.currentBranch, vmConfig);
                                                    }
                                                }
                                            }
                                        }

                                        IOFileUtils.move(new File(AppConfig.mainDirectory, "roms").getAbsolutePath(), AppConfig.vmFolder);
                                        IOFileUtils.move(new File(AppConfig.mainDirectory, "roms-data.json").getAbsolutePath(), AppConfig.databaseFile);

                                        new Handler(Looper.getMainLooper()).post(() -> {
                                            if (!isAdded()) return;
                                            progressDialog.reset();
                                            sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));
                                        });
                                    }).start();
                                })
                                .setOnNegativeButtonClicked(R.string.cancel)
                                .showDialog(requireActivity());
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
                    requireActivity().runOnUiThread(() -> DialogUtils.oopsDialog(requireActivity(), getResources().getString(R.string.very_low_available_storage_space_content)));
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
            MainConfigs.currentBranch = MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 1).getId();
            checkAndLoad();
            return true;
        } else {
            return false;
        }
    }

    void updateAddressBar() {
        if (!isAdded()) return;

        requireActivity().runOnUiThread(() -> {
            if (!isAdded()) return;
            if (requireActivity() instanceof MainActivity activity) {
                if (MainConfigs.historyBranchLevel.size() <= 1) {
                    activity.bindingContent.lnAddressBar.setVisibility(View.GONE);
                    activity.bindingContent.searchbar.setHint(getString(R.string.home));
                    return;
                }

                DataItem dataItem = MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 1);
                activity.bindingContent.searchbar.setHint(dataItem.getName().isEmpty() ? getString(dataItem.getId().equals(DatabaseTree.MAIN_BRANCH) ? R.string.home : R.string.unknow) : dataItem.getName());

                activity.bindingContent.lnAddressBar.setVisibility(View.VISIBLE);

                StringBuilder path = new StringBuilder();
                for (int i = 0; i < MainConfigs.historyBranchLevel.size(); i++) {
                    if (path.length() > 0) path.append("/");
                    String name = MainConfigs.historyBranchLevel.get(i).getName();
                    path.append(name != null && !name.isEmpty() ? name : getString(R.string.home));
                }

                activity.bindingContent.tvAddressBar.setText(path);
                activity.bindingContent.dvAddressBar.setVisibility(binding.rvRomlist.canScrollVertically(-1) ? View.VISIBLE : View.GONE);
            }

            if (
                    MainConfigs.historyBranchLevel.size() > 1 &&
                            MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 1).getId().equals(MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 2).getId())
            ) {
                backBranchLevel();
            }
        });
    }
}