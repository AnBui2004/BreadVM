package hey.bread.vm.main;

import static android.content.Intent.ACTION_VIEW;

import android.animation.TimeInterpolator;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.view.GravityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.anbui.elephant.database.DatabaseSettingsData;
import com.anbui.elephant.database.DatabaseTree;
import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.file.FilePickerSettingsData;
import com.anbui.elephant.picker.PickerDialog;
import com.anbui.elephant.picker.PickerDialogListBuilder;
import com.anbui.elephant.retrofit2utils.Retrofit2Utils;
import com.anbui.elephant.utils.ColorUtils;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.PackageUtils;
import com.anbui.elephant.utils.ui.ThemeUtils;
import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.google.android.material.behavior.HideViewOnScrollBehavior;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.motion.MotionUtils;
import com.google.android.material.search.SearchView;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AboutActivity;
import hey.bread.vm.AppConfig;
import hey.bread.vm.creator.BranchCreator;
import hey.bread.vm.creator.VMCreatorActivity;
import hey.bread.vm.logger.LoggerDialog;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedViewModel;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.main.vms.VmsSearchAdapter;
import hey.bread.vm.manager.ProcessManager;
import hey.bread.vm.settings.Minitools;
import hey.bread.vm.R;
import hey.bread.vm.viewer.WebViewActivity;
import hey.bread.vm.databinding.ActivityMainBinding;
import hey.bread.vm.databinding.ActivityMainContentBinding;
import hey.bread.vm.databinding.UpdateBottomDialogLayoutBinding;
import hey.bread.vm.fcm.FCMManager;
import hey.bread.vm.main.romstore.RomStoreHomeAdpater;
import hey.bread.vm.main.softwarestore.SoftwareStoreFragment;
import hey.bread.vm.main.softwarestore.SoftwareStoreHomeAdapter;
import hey.bread.vm.main.romstore.DataRoms;
import hey.bread.vm.creator.SetArchActivity;
import hey.bread.vm.main.core.DisplaySystem;
import hey.bread.vm.main.core.PendingCommand;
import hey.bread.vm.main.core.SharedData;
import hey.bread.vm.main.monitor.SystemMonitorFragment;
import hey.bread.vm.main.romstore.RomStoreFragment;
import hey.bread.vm.main.vms.VmsFragment;
import hey.bread.vm.settings.Settings2Activity;
import hey.bread.vm.settings.UpdaterActivity;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.IntentUtils;
import hey.bread.vm.utils.LibraryChecker;
import hey.bread.vm.utils.NotificationUtils;
import hey.bread.terminal.TerminalManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class MainActivity extends AppCompatActivity {
    private final String TAG = "HomeActivity";
    private static final String TAG_VMS_FRAGMENT = "vms_fragment";
    private static final String TAG_ROM_STORE_FRAGMENT = "rom_store_fragment";
    private static final String TAG_SOFTWARE_STORE_FRAGMENT = "software_store_fragment";
    private static final String TAG_MONITOR_FRAGMENT = "monitor_fragment";
    private final int SEARCH_VM = 0;
    private final int SEARCH_ROM_STORE = 1;
    private final int SEARCH_SOFTWARE_STORE = 2;
    private int currentBottomBarSelectedItemId = 0;
    private int currentSearchMode = 0;
    public static boolean isActivate = false;
    public static boolean isNeedRecreate = false;
    public static boolean isOpenHome = false;
    public static boolean isOpenRomStore = false;
    public static String addTagToSearch;
    public ActivityMainBinding binding;
    public ActivityMainContentBinding bindingContent;
    private VmsSearchAdapter adapterVms;
    private RomStoreHomeAdpater adapterRomStore;
    private SoftwareStoreHomeAdapter adapterSoftwareStore;
    private final List<DataItem> listVmsSearchData = new ArrayList<>();
    private final List<DataRoms> listSearchData = new ArrayList<>();
    private LinearLayoutManager layoutManager;

    private VmsFragment vmsFragment() {
        VmsFragment fragment = (VmsFragment) getSupportFragmentManager()
                .findFragmentByTag(TAG_VMS_FRAGMENT);
        if (fragment == null) fragment = new VmsFragment();
        return fragment;
    }

    private Fragment currentFragment;
    private boolean isInVmsFragment = true;

    boolean forceDisableQuickLaunch;

    SharedViewModel sharedViewModel;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);

        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        bindingContent = binding.maincontent;
        setContentView(binding.getRoot());
        isActivate = true;

        WindowInsetsUtils.setOnApplyListenerHorizontal(bindingContent.main);
        WindowInsetsUtils.setOnApplyListenerBottomOnly(bindingContent.containerView);
        WindowInsetsUtils.setOnApplyListenerNavigationView(binding.navView);
        WindowInsetsUtils.setOnApplyListenerBottom(binding.rvSearch);
        WindowInsetsUtils.setOnApplyListenerBottom(binding.lnSearchSuggestionsContent);
        WindowInsetsUtils.setOnApplyListenerBottom(binding.lnSearchempty);

        initialize(bundle);
    }

    private void initialize(Bundle savedInstanceState) {
        forceDisableQuickLaunch = AppConfig.forceDisableQuickLaunch;
        AppConfig.forceDisableQuickLaunch = false;

        //Any view
        getWindow().setNavigationBarColor(MaterialColors.getColor(binding.drawerLayout, com.google.android.material.R.attr.colorSurfaceContainer));

        bindingContent.fabMenuContainer.setOnClickListener(view -> fabMenu());

        bindingContent.efabCreate.setOnClickListener(view -> fabMenu());

        bindingContent.btnCloseCreateOptions.setOnClickListener(view -> fabMenu());

        bindingContent.btnNewVm.setOnClickListener(view -> {
            startActivity(new Intent(this, SetArchActivity.class));
            fabMenu();
        });

        bindingContent.btnNewFolder.setOnClickListener(view -> {
            BranchCreator branchCreator = new BranchCreator(null);
            branchCreator.show(getSupportFragmentManager(), "new_folder_dialog");
            fabMenu();
        });

        bindingContent.tvAddressBar.setOnClickListener(view -> {
            PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
            for (DataItem item : MainConfigs.historyBranchLevel) {
                pickerDialogListBuilder.add(item.getName().isEmpty() ? getString(item.getId().equals(DatabaseTree.MAIN_BRANCH) ? R.string.home : R.string.unknow) : item.getName(), item.getId());
            }

            PickerDialog.show(this, pickerDialogListBuilder.getData(), MainConfigs.historyBranchLevel.size() - 1, ((position, name, value) -> {
                if (position == MainConfigs.historyBranchLevel.size() - 1) return;
                DataItem branchData = MainConfigs.historyBranchLevel.get(position);

                while (MainConfigs.historyBranchLevel.size() - 1 >= position) {
                    MainConfigs.historyBranchLevel.remove(MainConfigs.historyBranchLevel.size() - 1);
                }

                sharedViewModel.loadBranch.setValue(new Event<>(branchData));
            }), getString(R.string.go_to));
        });

        setSupportActionBar(bindingContent.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, binding.drawerLayout, bindingContent.toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(bindingContent.containerView.getId(),
                            new VmsFragment(), TAG_VMS_FRAGMENT)
                    .commit();
        }

        binding.searchview.setupWithSearchBar(bindingContent.searchbar);

        bindingContent.searchbar.inflateMenu(R.menu.searchbar_menu);
        bindingContent.searchbar.setOnMenuItemClickListener(
                menuItem -> {
                    if (menuItem.getItemId() == R.id.importrom) {
                        Intent intent = new Intent();
                        intent.setClass(getApplicationContext(), VMCreatorActivity.class);
                        intent.putExtra("importcvbinow", "");
                        startActivity(intent);
                    } else if (menuItem.getItemId() == R.id.backtothedisplay) {
                        DisplaySystem.launch(this, null);
                    }
                    return true;
                });

        layoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        binding.rvSearch.setLayoutManager(layoutManager);
        binding.rvSearch.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                int totalItemCount = layoutManager.getItemCount();
                int lastVisibleItem = layoutManager.findLastVisibleItemPosition();

                if (lastVisibleItem >= totalItemCount - 2) {
                    if (currentSearchMode == SEARCH_VM) {
                        adapterVms.loadMore();
                    } else if (currentSearchMode == SEARCH_ROM_STORE) {
                        adapterRomStore.loadMore();
                    } else {
                        adapterSoftwareStore.loadMore();
                    }
                }
            }
        });

        sharedViewModel = new ViewModelProvider(this).get(SharedViewModel.class);

        sharedViewModel.onVmsLoaded.observe(this, event -> {
            Boolean isLoaded = event.getIfNotHandled();
            if (currentSearchMode == SEARCH_VM && isLoaded != null) {
                bindingContent.searchbar.setEnabled(isLoaded);

                if (isLoaded) {
                    listVmsSearchData.clear();
                    listVmsSearchData.addAll(SharedData.dataVms);
                    adapterVms = new VmsSearchAdapter(this, listVmsSearchData, true);
                    binding.rvSearch.setAdapter(adapterVms);
//                    adapterVms.submitList(listVmsSearchData);
                }
            }
        });

        sharedViewModel.onRomStoreLoaded.observe(this, event -> {
            Boolean isLoaded = event.getIfNotHandled();
            if (currentSearchMode == SEARCH_ROM_STORE && isLoaded != null) {
                bindingContent.searchbar.setEnabled(isLoaded);
            }
        });

        sharedViewModel.onSoftwareStoreLoaded.observe(this, event -> {
            Boolean isLoaded = event.getIfNotHandled();
            if (currentSearchMode == SEARCH_SOFTWARE_STORE && isLoaded != null) {
                bindingContent.searchbar.setEnabled(isLoaded);
            }
        });

        sharedViewModel.openRomStore.observe(this, event -> {
            Boolean isOpen = event.getIfNotHandled();
            if (currentSearchMode != SEARCH_ROM_STORE && isOpen != null) {
                bindingContent.bottomNavigation.setSelectedItemId(R.id.item_romstore);
            }
        });

        sharedViewModel.requestRefreshVmList.observe(this, event -> {
            Boolean isHandle = event.getIfNotHandled();
            if (isHandle != null) {
                vmsFragment().refresh();
            }
        });

        bindingContent.bottomNavigation.setOnItemSelectedListener(item -> {
            FragmentManager fragmentManager = getSupportFragmentManager();
            FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
            VmsFragment vms = vmsFragment();
            String selectedTag;

            int id = item.getItemId();

            if (id == currentBottomBarSelectedItemId) {
                if (id == R.id.item_romstore || id == R.id.item_softwarestore) {
                    if (bindingContent.searchbar.isEnabled()) binding.searchview.show();
                }
                return true;
            }

            Menu menu = binding.navView.getMenu();
            MenuItem sortItem = menu.findItem(R.id.navigation_item_sort);
            if (sortItem != null) {
                sortItem.setVisible(id == R.id.item_home);
            }

            bindingContent.lnAddressBar.setVisibility(id == R.id.item_home && MainConfigs.historyBranchLevel.size() > 1 ? View.VISIBLE : View.GONE);

            if (id == R.id.item_home) {
                if (!vms.isAdded()) {
                    fragmentTransaction.add(bindingContent.containerView.getId(), vms, TAG_VMS_FRAGMENT);
                }

                fragmentTransaction.show(vms);
                if (!isInVmsFragment && currentFragment != null) {
                    fragmentTransaction.remove(currentFragment);
                }

                bindingContent.efabCreate.setVisibility(View.VISIBLE);

                bindingContent.searchbar.setEnabled(true);
                DataItem currentBranchInfo = MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 1);
                bindingContent.searchbar.setHint(currentBranchInfo.getName().isEmpty() ? getString(currentBranchInfo.getId().equals(DatabaseTree.MAIN_BRANCH) ? R.string.home : R.string.unknow) : currentBranchInfo.getName());

                currentSearchMode = SEARCH_VM;
                adapterVms = new VmsSearchAdapter(this, listVmsSearchData, true);
                binding.rvSearch.setAdapter(adapterVms);
            } else {
                fragmentTransaction.hide(vms);
                Fragment selectedFragment;

                if (id == R.id.item_romstore) {
                    selectedFragment = new RomStoreFragment();
                    selectedTag = TAG_ROM_STORE_FRAGMENT;
                    bindingContent.efabCreate.setVisibility(View.GONE);
                    bindingContent.searchbar.setEnabled(true);
                    bindingContent.searchbar.setHint(getText(R.string.search));
                    currentSearchMode = SEARCH_ROM_STORE;
                    adapterRomStore = new RomStoreHomeAdpater(this, listSearchData, true);
                    binding.rvSearch.setAdapter(adapterRomStore);
                    adapterRomStoreSearchSuggestions = new RomStoreHomeAdpater(this, getSearchSuggestionList(), true);
                    binding.rvSearchSuggestion.setAdapter(adapterRomStoreSearchSuggestions);
                } else if (id == R.id.item_softwarestore) {
                    selectedFragment = new SoftwareStoreFragment();
                    selectedTag = TAG_SOFTWARE_STORE_FRAGMENT;
                    bindingContent.efabCreate.setVisibility(View.GONE);
                    bindingContent.searchbar.setEnabled(true);
                    bindingContent.searchbar.setHint(getText(R.string.search));
                    currentSearchMode = SEARCH_SOFTWARE_STORE;
                    adapterSoftwareStore = new SoftwareStoreHomeAdapter(this, listSearchData, true);
                    binding.rvSearch.setAdapter(adapterSoftwareStore);
                    adapterSoftwareStoreSearchSuggestions = new SoftwareStoreHomeAdapter(this, getSearchSuggestionList(), true);
                    binding.rvSearchSuggestion.setAdapter(adapterSoftwareStoreSearchSuggestions);
                } else if (id == R.id.item_monitor) {
                    selectedFragment = new SystemMonitorFragment();
                    selectedTag = TAG_MONITOR_FRAGMENT;
                    bindingContent.efabCreate.setVisibility(View.GONE);
                    bindingContent.searchbar.setHint(getText(R.string.system_monitor));
                    bindingContent.searchbar.setEnabled(false);
                } else {
                    selectedFragment = new VmsFragment();
                    selectedTag = TAG_VMS_FRAGMENT;
                    bindingContent.efabCreate.setVisibility(View.VISIBLE);
                    bindingContent.searchbar.setEnabled(true);
                    bindingContent.searchbar.setHint(getText(R.string.home));
                    currentSearchMode = SEARCH_VM;
                    adapterVms = new VmsSearchAdapter(this, listVmsSearchData, true);
                    binding.rvSearch.setAdapter(adapterVms);
                }

                if (!isInVmsFragment && currentFragment != null)
                    fragmentTransaction.remove(currentFragment);
                fragmentTransaction.add(bindingContent.containerView.getId(), selectedFragment, selectedTag);

                currentFragment = selectedFragment;
            }

            if (!fragmentManager.isStateSaved()) {
                fragmentTransaction.commit();
            }

            isInVmsFragment = id == R.id.item_home;
            currentBottomBarSelectedItemId = id;
            return true;
        });

        currentBottomBarSelectedItemId = bindingContent.bottomNavigation.getSelectedItemId();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                } else if (binding.searchview.isShowing()) {
                    binding.searchview.hide();
                } else if (bindingContent.fabMenuContainer.getVisibility() == View.VISIBLE) {
                    fabMenu();
                } else if (bindingContent.bottomNavigation.getSelectedItemId() != R.id.item_home) {
                    bindingContent.bottomNavigation.setSelectedItemId(R.id.item_home);
                    showBottomBarAndFab();
                } else if (bindingContent.efabCreate.getTranslationX() != 0f) {
                    showBottomBarAndFab();
                } else if (vmsFragment().backBranchLevel()) {
                    return;
                } else if (!forceDisableQuickLaunch && MainSettingsManager.getQuickStart(MainActivity.this)) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_MAIN);
                        intent.addCategory(Intent.CATEGORY_HOME);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                    } catch (Exception e) {
                        finish();
                    }
                } else {
                    finish();
                }
            }
        });

        binding.searchview.getEditText().

                addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                        search(s.toString());
                    }

                    @Override
                    public void onTextChanged(CharSequence newText, int start, int before, int count) {
                    }
                });

        new LibraryChecker(this).
                checkMissingLibraries(this);

        setupDrawer();
        com.anbui.elephant.utils.NotificationUtils.clearAll(this);

        if (MainSettingsManager.getPromptUpdateVersion(this))
            updateApp();

        com.anbui.elephant.utils.NotificationUtils.requestPermission(this);

        if (MainSettingsManager.getSuggestionsAndTipsNotification(this))
            FCMManager.subscribe();

        setupSearch();
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);

        if (savedInstanceState != null) {
            restoreCurrentFragment();
        }
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        vmsFragment().refresh();
    }

    @Override
    public void onDestroy() {
        isActivate = false;
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.home_toolbar_menu, menu);
        return true;

    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {

        // Menu items
        int id = item.getItemId();
        if (id == R.id.shutdown) {
            ProcessManager.requestKillAllQemu(this, null);
        }

        return super.onOptionsItemSelected(item);
    }

    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");

        if (isNeedRecreate) {
            isNeedRecreate = false;
            recreate();
            return;
        }

        Config.ui = MainSettingsManager.getVmUi(this);
        Config.defaultVNCPort = Integer.parseInt(MainSettingsManager.getVncExternalDisplay(this));
        Config.forceRefeshVNCDisplay = MainSettingsManager.getForceRefeshVNCDisplay(this);

        if (!MainSettingsManager.getVncExternal(this))
            com.anbui.elephant.utils.NotificationUtils.clearAll(this);
        Config.ui = MainSettingsManager.getVmUi(this);

        DisplaySystem.reLaunchVNC(this);

        if (PendingCommand.command != null && !PendingCommand.command.isEmpty()) {
            PendingCommand.runNow(this);
        } else if (PendingCommand.rom != null && IOFileUtils.exists(PendingCommand.rom)) {
            Intent intent = new Intent();
            intent.setClass(this, VMCreatorActivity.class);
            intent.putExtra("addromnow", "");
            intent.putExtra("romfilename", ".cvbi");
            intent.putExtra("rompath", PendingCommand.rom);
            startActivity(intent);
            PendingCommand.rom = null;
        } else if (
                PendingCommand.vmId != null &&
                        PendingCommand.vmConfig != null &&
                        PendingCommand.paramsNotebookConfig != null
        ) {
            if (PendingCommand.addVm()) {
                Toast.makeText(this, getString(PendingCommand.forceCreate ? R.string.vm_has_been_created : R.string.vm_has_been_edited), Toast.LENGTH_LONG).show();
            } else {
                DialogUtils.oopsDialog(this, getString(PendingCommand.forceCreate ? R.string.an_error_occurred_and_vm_was_not_created : R.string.an_error_occurred_and_vm_was_not_modified));
            }

            PendingCommand.vmId = null;
            PendingCommand.vmConfig = null;
            PendingCommand.paramsNotebookConfig = null;
        }

        binding.lnSearchFilters.setVisibility(MainSettingsManager.getSearchFilters(this) ? View.VISIBLE : View.GONE);

        if (isOpenRomStore) {
            isOpenRomStore = false;
            bindingContent.bottomNavigation.setSelectedItemId(R.id.item_romstore);
        } else if (isOpenHome) {
            isOpenHome = false;
            if (binding.searchview.isShowing()) binding.searchview.hide();
            bindingContent.bottomNavigation.setSelectedItemId(R.id.item_home);
            showBottomBarAndFab();
        }

        if (addTagToSearch != null) {
            if (!binding.searchview.isShowing()) binding.searchview.show();
            binding.searchview.setText("@" + addTagToSearch + " " + binding.searchview.getText());
            binding.searchview.getEditText().setSelection(binding.searchview.getText().length());
            addTagToSearch = null;
        }

        new Handler(Looper.getMainLooper()).post(() -> DisplaySystem.startTermuxX11(this));
    }

    private void restoreCurrentFragment() {
        FragmentManager fm = getSupportFragmentManager();

        currentBottomBarSelectedItemId = bindingContent.bottomNavigation.getSelectedItemId();

        if (currentBottomBarSelectedItemId == R.id.item_romstore) {
            currentFragment = fm.findFragmentByTag(TAG_ROM_STORE_FRAGMENT);
        } else if (currentBottomBarSelectedItemId == R.id.item_softwarestore) {
            currentFragment = fm.findFragmentByTag(TAG_SOFTWARE_STORE_FRAGMENT);
        } else if (currentBottomBarSelectedItemId == R.id.item_monitor) {
            currentFragment = fm.findFragmentByTag(TAG_MONITOR_FRAGMENT);
        } else if (currentBottomBarSelectedItemId == R.id.item_home) {
            currentFragment = fm.findFragmentByTag(TAG_VMS_FRAGMENT);
        }

        if (currentBottomBarSelectedItemId != R.id.item_home) isInVmsFragment = false;
    }

    private void setupDrawer() {
        //Setting Navigation View Item Selected Listener to handle the item click of the navigation menu
        // This method will trigger on item Click of navigation menu
        binding.navView.setNavigationItemSelectedListener(menuItem -> {
            //Closing drawer on item click
            binding.drawerLayout.closeDrawers();

            //Check to see which item was being clicked and perform appropriate action
            int id = menuItem.getItemId();
            if (id == R.id.navigation_item_sort) {
                DatabaseTree.changeSortSetting(this, () -> sharedViewModel.requestRefreshVmList.setValue(new Event<>(true)));
            } else if (id == R.id.navigation_item_info) {
                startActivity(new Intent(this, AboutActivity.class));
            } else if (id == R.id.navigation_item_help) {
                IntentUtils.openUrl(this, AppConfig.communityUrl, true);
            } else if (id == R.id.navigation_item_desktop) {
                DisplaySystem.launch(this, null);
            } else if (id == R.id.navigation_item_terminal) {
                TerminalManager.openTerminal(this);
            } else if (id == R.id.navigation_item_view_logs) {
                new LoggerDialog().show(getSupportFragmentManager(), "logger_dialog");
            } else if (id == R.id.navigation_item_settings) {
                startActivity(new Intent(this, Settings2Activity.class));
            } else if (id == R.id.navigation_data_explorer) {
                if (new FilePickerSettingsData(this).enable()) {
                    FilePickerDialog filePickerDialog = new FilePickerDialog();
                    filePickerDialog.setHomeName(getString(R.string.app_name));
                    filePickerDialog.setLockHome(true);
                    filePickerDialog.browse(this, AppConfig.mainDirectory);
                } else {
                    FileUtils.openFolder(this, AppConfig.mainDirectory);
                }
            } else if (id == R.id.mini_tools) {
                Intent intent = new Intent();
                intent.setClass(this, Minitools.class);
                startActivity(intent);
            } else if (id == R.id.navigation_qemu_doc) {
                Intent intent = new Intent();
                if (IOFileUtils.exists(getFilesDir().getPath() + "/distro/usr/local/share/doc/qemu/index.html")) {
                    intent.putExtra("url", "file://" + getFilesDir().getPath() + "/distro/usr/local/share/doc/qemu/index.html");
                    intent.setClass(this, WebViewActivity.class);
                } else {
                    intent.setAction(ACTION_VIEW);
                    intent.setData(Uri.parse("https://www.qemu.org/docs/master/"));
                }
                startActivity(intent);
            }

            return false;
        });
    }

    private void showBottomBarAndFab() {
        bindingContent.bottomNavigation.post(() -> {
            CoordinatorLayout.LayoutParams lp =
                    (CoordinatorLayout.LayoutParams) bindingContent.bottomNavigation.getLayoutParams();

            HideViewOnScrollBehavior<BottomNavigationView> behavior = (HideViewOnScrollBehavior<BottomNavigationView>) lp.getBehavior();

            if (behavior != null) {
                behavior.slideIn(bindingContent.bottomNavigation);
            }
        });

        bindingContent.efabCreate.post(() -> {
            CoordinatorLayout.LayoutParams lpfab =
                    (CoordinatorLayout.LayoutParams) bindingContent.efabCreate.getLayoutParams();

            HideViewOnScrollBehavior<ExtendedFloatingActionButton> behaviorfab = (HideViewOnScrollBehavior<ExtendedFloatingActionButton>) lpfab.getBehavior();

            if (behaviorfab != null) {
                behaviorfab.slideIn(bindingContent.efabCreate);
            }
        });
    }

    private void updateApp() {
        long versionCode = PackageUtils.versionCode(getApplicationContext());
//        String versionName = PackageUtils.getThisVersionName(getApplicationContext());

        Retrofit2Utils.get(AppConfig.updateConfigUrl, ((isSuccess, body, status, error) -> {
            if (isSuccess) {
                if (!body.isEmpty()) {
                    try {
                        final JSONObject obj = new JSONObject(body);
                        String versionNameonUpdate;
                        int versionCodeonUpdate;
//                        String message;
//                        String size;

                        if (MainSettingsManager.getcheckforupdatesfromthebetachannel(MainActivity.this)) {
                            versionNameonUpdate = obj.getString("versionNameBeta");
                            versionCodeonUpdate = obj.getInt("versionCodeBeta");
//                            message = obj.getString("MessageBeta");
//                            size = obj.getString("sizeBeta");
                        } else {
                            versionNameonUpdate = obj.getString("versionName");
                            versionCodeonUpdate = obj.getInt("versionCode");
//                            message = obj.getString("Message");
//                            size = obj.getString("size");
                        }

                        if ((versionCode < versionCodeonUpdate &&
                                !MainSettingsManager.getSkipVersion(MainActivity.this).equals(versionNameonUpdate))) {

                            BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(MainActivity.this);
                            UpdateBottomDialogLayoutBinding updateBottomDialogLayoutBinding = UpdateBottomDialogLayoutBinding.inflate(getLayoutInflater());
                            bottomSheetDialog.setContentView(updateBottomDialogLayoutBinding.getRoot());

//                            TextView tvContent = v.findViewById(R.id.tv_content);

//                            tvContent.setMovementMethod(LinkMovementMethod.getInstance());
//                            tvContent.setText(Html.fromHtml(message + "<br><br>Update size:<br>" + size));

                            updateBottomDialogLayoutBinding.bnSkip.setOnClickListener(view -> {
                                MainSettingsManager.setSkipVersion(MainActivity.this, versionNameonUpdate);
                                bottomSheetDialog.dismiss();
                            });

                            updateBottomDialogLayoutBinding.bnLater.setOnClickListener(view -> bottomSheetDialog.dismiss());

                            updateBottomDialogLayoutBinding.bnUpdate.setOnClickListener(view -> {
                                startActivity(new Intent(MainActivity.this, UpdaterActivity.class));
                                bottomSheetDialog.dismiss();
                            });

                            bottomSheetDialog.show();
                        }
                    } catch (JSONException e) {
                        Log.e(TAG, "updateApp: ", e);
                    }
                }
            }
        }));
    }

    @SuppressLint("NotifyDataSetChanged")
    private void search(String keyword) {
        String finalKeyword = keyword.toLowerCase().trim();
        Set<String> creatorsTaged = new HashSet<>();

        Matcher matcher = Pattern.compile("(?<!\\S)@([\\w.,]+)(?=\\s|$)").matcher(keyword.toLowerCase());
        while (matcher.find()) {
            if (matcher.group(1) != null &&
                    !matcher.group(1).equals("@"))
                creatorsTaged.add(matcher.group(1));

            Log.d(TAG, "search: " + matcher.group(1));
        }

        if (finalKeyword.contains("@")) {
            if (finalKeyword.equals("@")) {
                finalKeyword = "";
            } else {
                for (String creator : creatorsTaged)
                    finalKeyword = finalKeyword.replace("@" + creator, "").trim();
            }
        }

        try {
            String finalKeyword2 = finalKeyword;

            // Extract data from JSON and store into ArrayList as class objects
            List<DataItem> filteredVmsData = new ArrayList<>();
            List<DataRoms> filteredData = new ArrayList<>();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                if (currentSearchMode == SEARCH_VM) {
                    filteredVmsData = (SharedData.dataVms.stream())
                            .filter(rom -> {
                                String romName = (rom.getName() != null) ? rom.getName() : "";
                                String romKernel = (rom.getArch() != null) ? rom.getArch() : "";

                                return (
                                        romName.toLowerCase().contains(finalKeyword2) ||
                                                romKernel.toLowerCase().contains(finalKeyword2)
                                ) && isCreatorTaged(rom.isFolder() ? SEARCH_FOLDER_TAG : rom.getArch(), creatorsTaged);
                            })
                            .collect(Collectors.toList());
                } else {
                    filteredData = (currentSearchMode == SEARCH_ROM_STORE ? SharedData.dataRomStore.stream() : SharedData.dataSoftwareStore.stream())
                            .filter(rom -> {
                                String romName = (rom.romName != null) ? rom.romName : "";
                                String romKernel = (rom.romKernel != null) ? rom.romKernel : "";

                                return (romName.toLowerCase().contains(finalKeyword2)
                                        || romKernel.toLowerCase().contains(finalKeyword2))
                                        && isCreatorTaged(rom.creator, creatorsTaged)
                                        && filterSearch(rom.romArch, rom.romKernel, rom.gui, rom.containsAds);
                            })
                            .collect(Collectors.toList());
                }

            } else {
                if (currentSearchMode == SEARCH_VM) {
                    for (DataItem rom : SharedData.dataVms) {
                        if (
                                (
                                        rom.getName().toLowerCase().contains(finalKeyword) ||
                                                rom.getArch().toLowerCase().contains(finalKeyword)
                                ) &&
                                        isCreatorTaged(rom.isFolder() ? SEARCH_FOLDER_TAG : rom.getArch(), creatorsTaged)
                        ) {
                            filteredVmsData.add(rom);
                        }
                    }
                } else {
                    for (DataRoms rom : (currentSearchMode == SEARCH_ROM_STORE ? SharedData.dataRomStore : SharedData.dataSoftwareStore)) {
                        if (rom.romName.toLowerCase().contains(finalKeyword) ||
                                rom.romKernel.toLowerCase().contains(finalKeyword)) {
                            if (isCreatorTaged(rom.creator, creatorsTaged) && filterSearch(rom.romArch, rom.romKernel, rom.gui, rom.containsAds))
                                filteredData.add(rom);
                        }
                    }
                }
            }

            if (currentSearchMode == SEARCH_VM) {
                listVmsSearchData.clear();
                listVmsSearchData.addAll(filteredVmsData);
            } else {
                listSearchData.clear();
                listSearchData.addAll(filteredData);
            }
        } catch (Exception e) {
            Log.e("RomManagerActivity", "Json parsing error: " + e.getMessage());
        }

        if (currentSearchMode == SEARCH_VM ? listVmsSearchData.isEmpty() : listSearchData.isEmpty()) {
            if (
                    currentSearchMode == SEARCH_VM || ((MainSettingsManager.getSearchFilters(this) ||
                            MainSettingsManager.getSearchRandomSuggestion(this)) &&
                            searchArchTags.isEmpty() &&
                            searchOsTags.isEmpty() &&
                            searchIsContainsAds == null &&
                            searchIsGui == null)
            ) {
                binding.lnSearchempty.setVisibility(View.VISIBLE);
                binding.lnSearchSuggestions.setVisibility(View.GONE);
            } else {
                binding.lnSearchempty.setVisibility(View.GONE);
                binding.lnSearchSuggestions.setVisibility(View.VISIBLE);
                binding.lnSearchSuggestionsSearchEmpty.setVisibility(View.VISIBLE);

//                if (currentSearchMode == SEARCH_ROM_STORE) {
//                    if (adapterRomStoreSearchSuggestions != null)
//                        adapterRomStoreSearchSuggestions.submitList(getSearchSuggestionList());
//                } else {
//                    if (adapterSoftwareStoreSearchSuggestions != null)
//                        adapterSoftwareStoreSearchSuggestions.submitList(getSearchSuggestionList());
//                }
            }
            binding.rvSearch.setVisibility(View.GONE);
        } else if (currentSearchMode != SEARCH_VM && binding.searchview.getEditText().getText().toString().isEmpty()) {
            binding.lnSearchempty.setVisibility(View.GONE);
            binding.lnSearchSuggestions.setVisibility(View.VISIBLE);
            binding.lnSearchSuggestionsSearchEmpty.setVisibility(View.GONE);
            binding.rvSearch.setVisibility(View.GONE);

            if (currentSearchMode == SEARCH_ROM_STORE) {
                if (adapterRomStoreSearchSuggestions != null)
                    adapterRomStoreSearchSuggestions.submitList(getSearchSuggestionList());
            } else {
                if (adapterSoftwareStoreSearchSuggestions != null)
                    adapterSoftwareStoreSearchSuggestions.submitList(getSearchSuggestionList());
            }
        } else {
            binding.lnSearchSuggestions.setVisibility(View.GONE);
            binding.rvSearch.setVisibility(View.VISIBLE);
        }

        if (currentSearchMode == SEARCH_VM) {
            if (adapterVms != null) {
                adapterVms.submitList(listVmsSearchData);
            }
        } else if (currentSearchMode == SEARCH_ROM_STORE) {
            if (adapterRomStore != null) {
                adapterRomStore.submitList(listSearchData);
            }
        } else {
            if (adapterSoftwareStore != null) {
                adapterSoftwareStore.submitList(listSearchData);
            }
        }
    }

    private static boolean isCreatorTaged(String creator, Set<String> creatorsTaged) {
        if (creatorsTaged.isEmpty()) return true;

        boolean isTaged = creatorsTaged.contains(creator.toLowerCase().replace(" ", ""));

        if (!isTaged) {
            for (String creatorTaged : creatorsTaged) {
                if (creator.toLowerCase().replace(" ", "").startsWith(creatorTaged)) {
                    isTaged = true;
                    break;
                }
            }
        }

        return isTaged;
    }

    private final String SEARCH_ARCH_X86_64_TAG = "X86_64";
    private final String SEARCH_ARCH_ARM64_TAG = "ARM64";
    private final String SEARCH_ARCH_I386_TAG = "I386";
    private final String SEARCH_ARCH_PPC_TAG = "PPC";

    private final String SEARCH_FOLDER_TAG = "folder";

    private String searchArchTags = "";

    private final String SEARCH_OS_LINUX_TAG = "linux";
    private final String SEARCH_OS_WINDOWS_TAG = "windows";
    private final String SEARCH_OS_MACOS_TAG = "apple";
    private final String SEARCH_OS_ANDROID_TAG = "android";
    private final String SEARCH_OS_BSD_TAG = "bsd";
    private final String SEARCH_OS_OTHER_TAG = "other";

    private String searchOsTags = "";

    private Boolean searchIsContainsAds;
    private Boolean searchIsGui;

    private RomStoreHomeAdpater adapterRomStoreSearchSuggestions;
    private SoftwareStoreHomeAdapter adapterSoftwareStoreSearchSuggestions;

    private void setupSearch() {
        binding.searchview.addTransitionListener((searchView, previousState, newState) -> {
            if (newState == SearchView.TransitionState.HIDDEN) {
                binding.chipGroupSearchFilterArch.clearCheck();
                binding.chipGroupSearchFilterOs.clearCheck();
                binding.chipGroupSearchFilterUi.clearCheck();
                binding.chipGroupSearchFilterOther.clearCheck();
            }
        });

        binding.rvSearchSuggestion.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));

        binding.chipGroupSearchFilterArch.setOnCheckedStateChangeListener((group, checkedIds) -> {
            searchArchTags = "";

            for (int id : checkedIds) {
                String checkedtag = "";

                if (id == R.id.chip_search_filter_arch_x86_64) {
                    checkedtag = SEARCH_ARCH_X86_64_TAG + ",";
                }

                if (id == R.id.chip_search_filter_arch_arm64) {
                    checkedtag = SEARCH_ARCH_ARM64_TAG + ",";
                }

                if (id == R.id.chip_search_filter_arch_i386) {
                    checkedtag = SEARCH_ARCH_I386_TAG + ",";
                }

                if (id == R.id.chip_search_filter_arch_ppc) {
                    checkedtag = SEARCH_ARCH_PPC_TAG + ",";
                }

                searchArchTags += checkedtag;
            }

            if (!binding.searchview.getEditText().getText().toString().isEmpty()) {
                search(binding.searchview.getEditText().getText().toString());
            }
        });

        binding.chipGroupSearchFilterOs.setOnCheckedStateChangeListener((group, checkedIds) -> {
            searchOsTags = "";

            for (int id : checkedIds) {
                String checkedtag = "";

                if (id == R.id.chip_search_filter_os_linux) {
                    checkedtag = SEARCH_OS_LINUX_TAG + ",";
                }

                if (id == R.id.chip_search_filter_os_windows) {
                    checkedtag = SEARCH_OS_WINDOWS_TAG + ",";
                }

                if (id == R.id.chip_search_filter_os_mac) {
                    checkedtag = SEARCH_OS_MACOS_TAG + ",";
                }

                if (id == R.id.chip_search_filter_os_android) {
                    checkedtag = SEARCH_OS_ANDROID_TAG + ",";
                }

                if (id == R.id.chip_search_filter_os_bsd) {
                    checkedtag = SEARCH_OS_BSD_TAG + ",";
                }

                if (id == R.id.chip_search_filter_os_other) {
                    checkedtag = SEARCH_OS_OTHER_TAG + ",";
                }

                searchOsTags += checkedtag;
            }

            if (!binding.searchview.getEditText().getText().toString().isEmpty()) {
                search(binding.searchview.getEditText().getText().toString());
            }
        });

        binding.chipGroupSearchFilterUi.setOnCheckedStateChangeListener((group, checkedIds) -> {
            searchIsContainsAds = null;
            for (int id : checkedIds) {
                Boolean isGui = null;

                if (id == R.id.chip_search_filter_ui_gui) {
                    isGui = true;
                }

                if (id == R.id.chip_search_filter_ui_no_gui) {
                    isGui = false;
                }

                searchIsGui = isGui;
            }

            if (!binding.searchview.getEditText().getText().toString().isEmpty()) {
                search(binding.searchview.getEditText().getText().toString());
            }
        });

        binding.chipGroupSearchFilterOther.setOnCheckedStateChangeListener((group, checkedIds) -> {
            searchIsContainsAds = null;
            for (int id : checkedIds) {
                Boolean isContainsAds = null;

                if (id == R.id.chip_search_filter_other_free_community) {
                    isContainsAds = false;
                }

                if (id == R.id.chip_search_filter_other_high_quality_contains_ads) {
                    isContainsAds = true;
                }

                searchIsContainsAds = isContainsAds;
            }

            if (!binding.searchview.getEditText().getText().toString().isEmpty()) {
                search(binding.searchview.getEditText().getText().toString());
            }
        });
    }

    private boolean filterSearch(String arch, String os, boolean gui, boolean isContainsAds) {
        // Store data and chips mix casing ("i386" vs "I386", "aarch64" vs
        // "ARM64"), so compare tags case-insensitively instead of with a
        // case-sensitive contains() that silently drops matches.
        return (searchArchTags.isEmpty() || searchArchTags.toLowerCase().contains(String.valueOf(arch).toLowerCase())) &&
                (searchOsTags.isEmpty() || searchOsTags.toLowerCase().contains(String.valueOf(os).toLowerCase())) &&
                (searchIsContainsAds == null || searchIsContainsAds == isContainsAds) &&
                (searchIsGui == null || searchIsGui == gui);
    }

    private List<DataRoms> getSearchSuggestionList() {
        if (!MainSettingsManager.getSearchRandomSuggestion(this)) {
            binding.lnSearchSuggestionList.setVisibility(View.GONE);
            return new ArrayList<>();
        }

        List<DataRoms> list = currentSearchMode == SEARCH_ROM_STORE ? SharedData.dataRomStore : SharedData.dataSoftwareStore;

        if (list.isEmpty()) {
            binding.lnSearchSuggestionList.setVisibility(View.GONE);
            return new ArrayList<>();
        } else {
            binding.lnSearchSuggestionList.setVisibility(View.VISIBLE);
        }

        List<DataRoms> suggestionList = new ArrayList<>();

        int addedCount = 0;
        Set<String> added = new HashSet<>();

        if (list.size() > 3) {
            while (addedCount < 3) {
                int position = new Random().nextInt(list.size());

                if (!added.contains(list.get(position).id.isEmpty() ? list.get(position).vecid : list.get(position).id)) {
                    suggestionList.add(list.get(position));
                    added.add(list.get(position).id.isEmpty() ? list.get(position).vecid : list.get(position).id);
                    addedCount++;
                }
            }
        } else {
            suggestionList.addAll(list);
        }

        return suggestionList;
    }

    void fabMenu() {
        TimeInterpolator interp = MotionUtils.resolveThemeInterpolator(
                this, com.google.android.material.R.attr.motionEasingEmphasizedInterpolator,
                new FastOutSlowInInterpolator());
        int duration = MotionUtils.resolveThemeDuration(
                this, com.google.android.material.R.attr.motionDurationMedium2, 300);

        if (bindingContent.fabMenuContainer.getVisibility() == View.GONE) {
            bindingContent.fabMenuContainer.setVisibility(View.VISIBLE);
            bindingContent.fabMenuContainer.setAlpha(0f);
            bindingContent.fabMenuContainer.animate().alpha(1).setDuration(duration).setInterpolator(interp).start();

            bindingContent.btnCloseCreateOptions.post(() -> {
                bindingContent.btnCloseCreateOptions.setTranslationX(bindingContent.btnCloseCreateOptions.getWidth() * 1.5f);
                bindingContent.btnNewFolder.setTranslationX(bindingContent.btnNewFolder.getWidth() * 1.5f);
                bindingContent.btnNewVm.setTranslationX(bindingContent.btnNewVm.getWidth() * 1.5f);
                bindingContent.btnCloseCreateOptions.animate().translationX(0).setDuration(duration).setInterpolator(interp).start();
                bindingContent.btnNewFolder.animate().translationX(0).setDuration(duration + 10).setInterpolator(interp).start();
                bindingContent.btnNewVm.animate().translationX(0).setDuration(duration + 20).setInterpolator(interp).start();
            });

            bindingContent.efabCreate.animate().translationX(bindingContent.efabCreate.getWidth() * 1.5f).setDuration(duration).setInterpolator(interp).start();
            bindingContent.bottomNavigation.animate().translationY(bindingContent.bottomNavigation.getHeight()).setDuration(duration).setInterpolator(interp).start();

            ThemeUtils.setLightStatusBar(this, false);
        } else {
            bindingContent.btnCloseCreateOptions.animate().translationX(bindingContent.btnCloseCreateOptions.getWidth() * 1.5f).setDuration(duration).setInterpolator(interp).start();
            bindingContent.btnNewFolder.animate().translationX(bindingContent.btnNewFolder.getWidth() * 1.5f).setDuration(duration + 10).setInterpolator(interp).start();
            bindingContent.btnNewVm.animate().translationX(bindingContent.btnNewVm.getWidth() * 1.5f).setDuration(duration + 20).setInterpolator(interp).start();

            bindingContent.fabMenuContainer.animate().alpha(0).setDuration(duration).setInterpolator(interp).withEndAction(() -> {
                bindingContent.fabMenuContainer.setVisibility(View.GONE);
            }).start();

            bindingContent.efabCreate.animate().translationX(0).setDuration(duration).setInterpolator(interp).start();
            bindingContent.bottomNavigation.animate().translationY(0).setDuration(duration).setInterpolator(interp).start();

            ThemeUtils.setLightStatusBar(this, ColorUtils.isLight(MaterialColors.getColor(binding.drawerLayout, com.google.android.material.R.attr.colorSurface)));
        }
    }
}