package hey.bread.vm.manager;

import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import hey.bread.vm.R;
import hey.bread.vm.databinding.DialogFilePickerBinding;
import hey.bread.vm.databinding.ListFileBinding;
import hey.bread.vm.file.FilePickerSettings;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.database.DatabaseManager;
import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.manager.database.VmTree;

public class TreeBrowserDialog extends DialogFragment {
    DialogFilePickerBinding binding;
    LinearLayoutManager layoutmanager;
    RecyclerviewAdapter adapter;
    TreeBrowserDialogCallback callback;
    FilePickerSettings settings;

    String currentBranch;
    String homeBranch;
    String blockBranch;
    String blockSecondaryBranch;
    int pickType = -1;
    String chooseButtonText;

    boolean isShowHiddenFile;
    boolean isShowHiddenDiviers;

    boolean fixTextColor;

    int textColor;

    private final List<HistoryItem> history = new ArrayList<>();
    
    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        binding = DialogFilePickerBinding.inflate(getLayoutInflater());

        settings = new FilePickerSettings(requireActivity());

        isShowHiddenFile = settings.showHiddenFiles();
        isShowHiddenDiviers = settings.divider();

        if (fixTextColor) {
            textColor = binding.tvTitle.getCurrentTextColor();
            binding.tvFullPath.setTextColor(textColor);
            binding.tvNothingHere.setTextColor(textColor);
        }

        AlertDialog dialog = new AlertDialog.Builder(requireActivity()).create();
        dialog.setView(binding.getRoot());

        layoutmanager = new LinearLayoutManager(requireActivity());
        adapter = new RecyclerviewAdapter(requireActivity(), dialog, new ArrayList<>(), callback);
        binding.list.setAdapter(adapter);
        binding.list.setLayoutManager(layoutmanager);

        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                boolean canScrollUp = rv.canScrollVertically(-1);
                boolean canScrollDown = rv.canScrollVertically(1);

                binding.dvTop.setVisibility(canScrollUp ? View.VISIBLE : View.INVISIBLE);
                binding.dvBottom.setVisibility(canScrollDown ? View.VISIBLE : View.INVISIBLE);
            }
        });

        adapter.load((homeBranch != null && !homeBranch.trim().isEmpty() ? VmTree.MAIN_BRANCH : homeBranch));

        binding.btnHome.setVisibility(View.VISIBLE);
        binding.btnHome.setOnClickListener(v -> {
            history.clear();
            adapter.load(VmTree.MAIN_BRANCH);
        });
        binding.btnUp.setOnClickListener(v -> upLevel());

        binding.btnOpenInOtherApp.setVisibility(View.GONE);

        if (pickType == TYPE_BRANCH) {
            binding.btnPick.setVisibility(View.VISIBLE);

            binding.btnPick.setOnClickListener(v -> {
                if (!isAdded()) return;

                if (callback != null) callback.onPicked(currentBranch);
                dismiss();
            });
        }

        if (chooseButtonText != null && !chooseButtonText.isEmpty())
            binding.btnPick.setText(chooseButtonText);

        binding.btnClose.setOnClickListener(v -> dismiss());
        
        return dialog;
    }

    public void setHomeBranch(String path) {
        homeBranch = new File(path).getAbsolutePath();
    }

    public void browse(Activity activity) {
        pickType = BROWSE_MODE;
        show(((FragmentActivity) activity).getSupportFragmentManager(), "file_picker");
    }

    public void browse(Activity activity, String path) {
        setHomeBranch(path);
        browse(activity);
    }

    public void pick(Activity activity, int type, TreeBrowserDialogCallback callback) {
        this.callback = callback;
        pickType = type;

        show(((FragmentActivity) activity).getSupportFragmentManager(), "file_picker");
    }

    public void setBlockBranch(String branchId) {
        blockBranch = branchId == null || branchId.isEmpty() ? VmTree.MAIN_BRANCH : branchId;
    }

    public void setBlockSecondaryBranch(String branchId) {
        blockSecondaryBranch = branchId == null || branchId.isEmpty() ? VmTree.MAIN_BRANCH : branchId;
    }

    public void setChooseButtonText(String text) {
        chooseButtonText = text == null || text.isEmpty() ? getString(R.string.choose_this_folder) : text;
    }

    boolean isLoading;

    private List<DataMainRoms> loadFileList(String branchId, String name) {
        currentBranch = branchId;

        new Handler(Looper.getMainLooper()).post(() -> binding.btnUp.setVisibility(history.size() > 1 ? View.VISIBLE : View.GONE));

        String branchName = name == null ? (getString(branchId == null || branchId.isEmpty() || branchId.equals(VmTree.MAIN_BRANCH) ? R.string.home : R.string.unknow)) : name;
        if (!isBacking) {
            HistoryItem historyItem = new HistoryItem();
            historyItem.path = branchId;
            historyItem.name = branchName;
            history.add(historyItem);
        } else {
            isBacking = false;
        }

        StringBuilder path = new StringBuilder();
        for (int i = 0; i < history.size(); i++) {
            if (path.length() > 0) path.append("/");
            path.append(history.get(i).name);
        }
        binding.tvFullPath.setText(path);

        new Handler(Looper.getMainLooper()).post(() -> {
            binding.tvTitle.setText(branchName);
            binding.btnPick.setEnabled(!blockBranch.equals(branchId == null || branchId.isEmpty() ? VmTree.MAIN_BRANCH : branchId));
        });

        List<DataMainRoms> list = DatabaseManager.read(VmTree.getBranchPath(branchId));

        if (list == null || list.isEmpty()) return new ArrayList<>();

        if (pickType == TYPE_BRANCH) {
            for (int i = 0; i < list.size(); i++) {
                if (!list.get(i).isFolder || list.get(i).vmID.equals(blockSecondaryBranch)) {
                    list.get(i).isEnabled = false;
                }
            }
        }

        Collections.sort(list, (o1, o2) -> {
            if (o1.isFolder && !o2.isFolder) return -1;
            if (!o1.isFolder && o2.isFolder) return 1;

            if (o1.itemName == null || o2.itemName == null) {
                return 0;
            }

            return o1.itemName.compareToIgnoreCase(o2.itemName);
        });

        return list;
    }

    public static final int BROWSE_MODE = -1;
    public static final int TYPE_VM = 0;
    public static final int TYPE_BRANCH = 1;
    
    public interface TreeBrowserDialogCallback {
        void onPicked(String Id);
    }

    private class RecyclerviewAdapter extends RecyclerView.Adapter<RecyclerviewAdapter.ViewHolder> {

        Activity activity;
        List<DataMainRoms> data;
        AlertDialog dialog;
        TreeBrowserDialogCallback callback;

        public RecyclerviewAdapter(Activity activity, AlertDialog alertDialog, List<DataMainRoms> arr, TreeBrowserDialogCallback callback) {
            this.activity = activity;
            data = arr;
            dialog = alertDialog;
            this.callback = callback;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = activity.getLayoutInflater();
            ListFileBinding binding1 = ListFileBinding.inflate(inflater, parent, false);
            return new ViewHolder(binding1.getRoot());
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, final int position) {
            View view = holder.itemView;
            TextView text = view.findViewById(R.id.text);
            ImageView icon = view.findViewById(R.id.icon);
            text.setText(data.get(position).itemName);
            icon.setImageResource(data.get(position).isFolder ? R.drawable.folder_24px : R.drawable.stack_24px);

            if (fixTextColor) text.setTextColor(textColor);

            LinearLayout main = view.findViewById(R.id.main);

            if (data.get(position).isEnabled) {
                main.setEnabled(true);
                main.setAlpha(1f);
                main.setOnClickListener(v -> {
                    if (data.get(position).isFolder) {
                        load(data.get(position));
                    } else {
                        if (activity.isFinishing() || activity.isDestroyed()) return;
                        if (pickType == BROWSE_MODE) {

                        } else {
                            if (callback != null) callback.onPicked(data.get(position).vmID);
                            dialog.dismiss();
                        }
                    }
                });
            } else {
                main.setAlpha(0.5f);
                main.setOnClickListener(null);
                main.setEnabled(false);
            }

            if (!isShowHiddenDiviers || position == data.size() - 1) {
                view.findViewById(R.id.md_inset_bottom).setVisibility(View.GONE);
            } else {
                view.findViewById(R.id.md_inset_bottom).setVisibility(View.VISIBLE);
            }
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        public void load(String folderId) {
            DataMainRoms config = new DataMainRoms();
            config.itemName = null;
            config.vmID = folderId;
            load(config);
        }

        public void load(DataMainRoms config) {
            isLoading = true;

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (isAdded() && isLoading) binding.lnLoading.setVisibility(View.VISIBLE);
            }, 200);

            new Thread(() -> {
                List<DataMainRoms> data1 = loadFileList(config.vmID, config.itemName);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (!isAdded()) return;

                    if (data1.isEmpty()) {
                        binding.lnEmpty.setVisibility(View.VISIBLE);
                        binding.lnBrowse.setVisibility(View.INVISIBLE);
                    } else {
                        binding.lnEmpty.setVisibility(View.INVISIBLE);
                        binding.lnBrowse.setVisibility(View.VISIBLE);
                        data.clear();
                        data.addAll(data1);
                        notifyDataSetChanged();
                    }

                    binding.lnLoading.setVisibility(View.GONE);
                    isLoading = false;
                });
            }).start();
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            public ViewHolder(View v) {
                super(v);
            }
        }
    }

    boolean isBacking;

    public boolean upLevel() {
        isBacking = true;

        if (history.size() > 1) {
            history.remove(history.size() - 1);

            DataMainRoms config = new DataMainRoms();
            config.itemName = history.get(history.size() - 1).name;
            config.vmID = history.get(history.size() - 1).path;
            adapter.load(config);
            return true;
        } else {
            return false;
        }
    }

    class HistoryItem {
        String path;
        String name;
    }
}
