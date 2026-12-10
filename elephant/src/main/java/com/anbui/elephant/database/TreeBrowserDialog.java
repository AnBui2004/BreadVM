package com.anbui.elephant.database;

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

import com.anbui.elephant.databinding.ElephantDialogFilePickerBinding;
import com.anbui.elephant.databinding.ElephantDialogFilePickerItemBinding;
import com.anbui.elephant.file.FilePickerSettingsData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.anbui.elephant.R;
import com.anbui.elephant.database.bread.DataItem;

public class TreeBrowserDialog extends DialogFragment {
    ElephantDialogFilePickerBinding binding;
    LinearLayoutManager layoutmanager;
    RecyclerviewAdapter adapter;
    TreeBrowserDialogCallback callback;
    FilePickerSettingsData settings;

    String currentBranch;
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
        binding = ElephantDialogFilePickerBinding.inflate(getLayoutInflater());

        settings = new FilePickerSettingsData(requireActivity());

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

        if (history.isEmpty()) {
            adapter.load(DatabaseTree.MAIN_BRANCH);
        } else {
            DataItem dataItem = new DataItem();
            dataItem.setId(history.get(history.size() - 1).path);
            dataItem.setName(history.get(history.size() - 1).name);
            history.remove(history.size() - 1);
            adapter.load(dataItem);
        }

        binding.btnHome.setVisibility(View.VISIBLE);
        binding.btnHome.setOnClickListener(v -> {
            history.clear();
            adapter.load(DatabaseTree.MAIN_BRANCH);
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

    public void setHistory(List<DataItem> dataItems) {
        for (DataItem item : dataItems) {
            HistoryItem historyItem = new HistoryItem();
            historyItem.path = item.getId();
            historyItem.name = item.getName();
            history.add(historyItem);
        }
    }

    public void browse(Activity activity) {
        pickType = BROWSE_MODE;
        show(((FragmentActivity) activity).getSupportFragmentManager(), "file_picker");
    }

    public void pick(Activity activity, int type, TreeBrowserDialogCallback callback) {
        this.callback = callback;
        pickType = type;

        show(((FragmentActivity) activity).getSupportFragmentManager(), "file_picker");
    }

    public void setBlockBranch(String branchId) {
        blockBranch = branchId == null || branchId.isEmpty() ? DatabaseTree.MAIN_BRANCH : branchId;
    }

    public void setBlockSecondaryBranch(String branchId) {
        blockSecondaryBranch = branchId == null || branchId.isEmpty() ? DatabaseTree.MAIN_BRANCH : branchId;
    }

    public void setChooseButtonText(String text) {
        chooseButtonText = text == null || text.isEmpty() ? getString(R.string.choose_this_folder) : text;
    }

    boolean isLoading;

    private List<DataItem> loadFileList(String branchId, String name) {
        currentBranch = branchId;

        new Handler(Looper.getMainLooper()).post(() -> binding.btnUp.setVisibility(history.size() > 1 ? View.VISIBLE : View.GONE));

        String branchName = name == null || name.isEmpty() ? (getString(branchId == null || branchId.isEmpty() || branchId.equals(DatabaseTree.MAIN_BRANCH) ? R.string.home : R.string.unknown)) : name;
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
            path.append(i == 0 ? getString(R.string.home) : history.get(i).name);
        }
        binding.tvFullPath.setText(path);

        new Handler(Looper.getMainLooper()).post(() -> {
            binding.tvTitle.setText(branchName);
            binding.btnPick.setEnabled(!blockBranch.equals(branchId == null || branchId.isEmpty() ? DatabaseTree.MAIN_BRANCH : branchId));
        });

        List<DataItem> list = DatabaseManager.read(DatabaseTree.getBranchPath(branchId));

        if (list == null || list.isEmpty()) return new ArrayList<>();

        if (pickType == TYPE_BRANCH) {
            for (int i = 0; i < list.size(); i++) {
                if (!list.get(i).isFolder() || list.get(i).getId().equals(blockSecondaryBranch)) {
                    list.get(i).setEnabled(false);
                }
            }
        }

        Collections.sort(list, (o1, o2) -> {
            if (o1.isFolder() && !o2.isFolder()) return -1;
            if (!o1.isFolder() && o2.isFolder()) return 1;

            if (o1.getName() == null || o2.getName() == null) {
                return 0;
            }

            return o1.getName().compareToIgnoreCase(o2.getName());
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
        List<DataItem> data;
        AlertDialog dialog;
        TreeBrowserDialogCallback callback;

        public RecyclerviewAdapter(Activity activity, AlertDialog alertDialog, List<DataItem> arr, TreeBrowserDialogCallback callback) {
            this.activity = activity;
            data = arr;
            dialog = alertDialog;
            this.callback = callback;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = activity.getLayoutInflater();
            ElephantDialogFilePickerItemBinding binding1 = ElephantDialogFilePickerItemBinding.inflate(inflater, parent, false);
            return new ViewHolder(binding1.getRoot());
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, final int position) {
            View view = holder.itemView;
            TextView text = view.findViewById(R.id.text);
            ImageView icon = view.findViewById(R.id.icon);
            text.setText(data.get(position).getName());
            icon.setImageResource(data.get(position).isFolder() ? R.drawable.elephant_folder_24px : R.drawable.elephant_stack_24px);

            if (fixTextColor) text.setTextColor(textColor);

            LinearLayout main = view.findViewById(R.id.main);

            if (data.get(position).isEnabled()) {
                main.setEnabled(true);
                main.setAlpha(1f);
                main.setOnClickListener(v -> {
                    if (data.get(position).isFolder()) {
                        load(data.get(position));
                    } else {
                        if (activity.isFinishing() || activity.isDestroyed()) return;
                        if (pickType == BROWSE_MODE) {

                        } else {
                            if (callback != null) callback.onPicked(data.get(position).getId());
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
            DataItem config = new DataItem();
            config.setName(null);
            config.setId(folderId);
            load(config);
        }

        public void load(DataItem config) {
            isLoading = true;

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (isAdded() && isLoading) binding.lnLoading.setVisibility(View.VISIBLE);
            }, 200);

            new Thread(() -> {
                List<DataItem> data1 = loadFileList(config.getId(), config.getName());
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

            DataItem config = new DataItem();
            config.setName(history.get(history.size() - 1).name);
            config.setId(history.get(history.size() - 1).path);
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
