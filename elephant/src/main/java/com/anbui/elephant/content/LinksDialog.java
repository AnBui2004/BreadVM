package com.anbui.elephant.content;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;

import com.anbui.elephant.R;
import com.anbui.elephant.databinding.ElephantDialogLinksBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class LinksDialog extends BottomSheetDialogFragment {

    Activity activity;

    ElephantDialogLinksBinding binding;

    String title1;
    String link1;
    String title2;
    String link2;
    String title3;
    String link3;

    public void setLink1(String link) {
        setLink1(getLinkName(activity, link), link);
    }

    public void setLink1(String title, String link) {
        title1 = title;
        link1 = link;
    }

    public void setLink2(String link) {
        setLink2(getLinkName(activity, link), link);
    }

    public void setLink2(String title, String link) {
        title2 = title;
        link2 = link;
    }

    public void setLink3(String link) {
        setLink3(getLinkName(activity, link), link);
    }

    public void setLink3(String title, String link) {
        title3 = title;
        link3 = link;
    }

    public interface LinksDialogCallback {
        void onSelected(String url);
    }

    LinksDialogCallback callback;

    public LinksDialog(Activity activity, LinksDialogCallback callback) {
        this.activity = activity;
        this.callback = callback;
    }

    @NonNull
    @Override
    public BottomSheetDialog onCreateDialog(Bundle savedInstanceState) {
        if (title1 == null || link1 == null || title2 == null || link2 == null) {
            dismiss();
            return getDummyDialog(requireActivity());
        }

        binding = ElephantDialogLinksBinding.inflate(getLayoutInflater());
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(binding.getRoot());

        dialog.setOnShowListener(d -> {
            BottomSheetBehavior<FrameLayout> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        });

        binding.tvTitle1.setText(title1);
        binding.tvUrl1.setText(getHostName(link1));
        binding.ivUrl1.setImageResource(getLinkFavicon(link1));
        binding.lnUrl1.setOnClickListener(v -> {
            if (callback != null) callback.onSelected(link1);
            dismiss();
        });

        binding.tvTitle2.setText(title2);
        binding.tvUrl2.setText(getHostName(link2));
        binding.ivUrl2.setImageResource(getLinkFavicon(link2));
        binding.lnUrl2.setOnClickListener(v -> {
            if (callback != null) callback.onSelected(link2);
            dismiss();
        });

        if (title3 == null || link3 == null) {
            binding.lnUrl3.setVisibility(View.GONE);
            binding.lnUrl2.setBackground(AppCompatResources.getDrawable(requireContext(),R.drawable.elephant_item_shape_bottom_high));
        } else {
            binding.tvTitle3.setText(title3);
            binding.tvUrl3.setText(getHostName(link3));
            binding.ivUrl3.setImageResource(getLinkFavicon(link3));
            binding.lnUrl3.setOnClickListener(v -> {
                if (callback != null) callback.onSelected(link3);
                dismiss();
            });
        }
        return dialog;
    }

    public String getHostName(String url) {
        String host = Uri.parse(url).getHost();
        return host == null ? activity.getString(R.string.unknown) : host;
    }

    String getLinkName(Context context, String url) {
        String host = Uri.parse(url).getHost();

        if (host != null && host.indexOf(".") != host.lastIndexOf("."))
            host = host.substring(host.indexOf(".") + 1);

        return switch (host) {
            case "anbui.ovh" -> context.getString(R.string.nguyen_bao_an_bui);
            case "archive.org" -> context.getString(R.string.internet_archive);
            case "pixeldrain.com" -> context.getString(R.string.pixeldrain);
            case "drive.google.com" -> context.getString(R.string.google_drive);
            case "gofile.io" -> context.getString(R.string.gofile);
            case "buzzheavier.com" -> context.getString(R.string.buzzheavier);
            case null, default -> context.getString(R.string.unknown);
        };
    }

    int getLinkFavicon(String url) {
        String host = Uri.parse(url).getHost();

        if (host != null && host.indexOf(".") != host.lastIndexOf("."))
            host = host.substring(host.indexOf(".") + 1);

        return switch (host) {
            case "anbui.ovh", "go.anbui.ovh" -> com.anbui.elephant.R.drawable.nguyen_bao_an_bui;
            case "archive.org" -> R.drawable.elephant_account_balance_24px;
            case "pixeldrain.com" -> R.drawable.elephant_circle_circle_24px;
            case "drive.google.com" -> R.drawable.elephant_drive_export_24px;
            case "gofile.io" -> R.drawable.elephant_folder_24px;
            case "buzzheavier.com" -> R.drawable.elephant_b_circle;
            case null, default -> R.drawable.elephant_language_24px;
        };
    }

    BottomSheetDialog getDummyDialog(Activity activity) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        if (dialog.getWindow() != null) {
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        return dialog;
    }
}
