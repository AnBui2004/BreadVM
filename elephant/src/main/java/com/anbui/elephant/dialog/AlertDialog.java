package com.anbui.elephant.dialog;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.anbui.elephant.databinding.ElephantDialogBinding;
import com.anbui.elephant.utils.TextUtils;
import com.anbui.elephant.utils.ui.ViewUtils;
import com.anbui.elephant.utils.ui.WindowUtils;
import com.google.android.material.color.MaterialColors;

import java.util.UUID;

public class AlertDialog extends DialogFragment {
    ElephantDialogBinding binding;

    String TAG = "elephant_dialog_" + UUID.randomUUID().toString();

    View.OnLayoutChangeListener layoutChangeListener;

    @NonNull
    @Override
    public androidx.appcompat.app.AlertDialog onCreateDialog(Bundle savedInstanceState) {
        binding = ElephantDialogBinding.inflate(getLayoutInflater());

        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(requireActivity()).create();
        dialog.setView(binding.getRoot());

        if (icon > -1) {
            binding.icon.setImageResource(icon);
            if (isError)
                binding.icon.setColorFilter(MaterialColors.getColor(binding.icon, androidx.appcompat.R.attr.colorError));
        } else {
            binding.icon.setVisibility(View.GONE);
        }

        if (title instanceof String text) {
            if (!text.isEmpty())
                binding.title.setText(text);
        } else if (title instanceof Integer textResourceId) {
            binding.title.setText(getText(textResourceId));
        }

        if (message instanceof String text) {
            if (!text.isEmpty())
                if (isHtml && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    Spannable sp = (Spannable) (TextUtils.isHTML(text) ?
                            Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY) :
                            new SpannableString(text));
                    Linkify.addLinks(sp,Linkify.WEB_URLS | Linkify.EMAIL_ADDRESSES | Linkify.PHONE_NUMBERS);
                    binding.message.setText(sp);
                    binding.message.setMovementMethod(LinkMovementMethod.getInstance());
                } else {
                    binding.message.setText(text);
                }

        } else if (message instanceof Integer textResourceId) {
            binding.message.setText(getText(textResourceId));
        }

        if (isNegativeBehavior) {
            ColorStateList errorColor = ColorStateList.valueOf(MaterialColors.getColor(binding.btnPositiveVertical, androidx.appcompat.R.attr.colorError));
            binding.btnPositive.setBackgroundTintList(errorColor);
            binding.btnPositiveVertical.setBackgroundTintList(errorColor);
            binding.btnPositiveSecondary.setBackgroundTintList(errorColor);
        }

        if (textPositiveButton instanceof String text) {
            if (!text.isEmpty()) {
                binding.btnPositive.setText(text);
                binding.btnPositiveVertical.setText(text);
                binding.btnPositiveSecondary.setText(text);
            }
        } else if (textPositiveButton instanceof Integer textResourceId) {
            binding.btnPositive.setText(getText(textResourceId));
            binding.btnPositiveVertical.setText(getText(textResourceId));
            binding.btnPositiveSecondary.setText(getText(textResourceId));
        }

        binding.btnPositive.setOnClickListener(v -> {
            if (onPositiveButtonClicked != null) onPositiveButtonClicked.run();
            DialogUtils.safeDismiss(this);
        });
        binding.btnPositiveVertical.setOnClickListener(v -> {
            if (onPositiveButtonClicked != null) onPositiveButtonClicked.run();
            DialogUtils.safeDismiss(this);
        });
        binding.btnPositiveSecondary.setOnClickListener(v -> {
            if (onPositiveButtonClicked != null) onPositiveButtonClicked.run();
            DialogUtils.safeDismiss(this);
        });

        if (onNegativeButtonClicked == null  && textNegativeButton == null && onNeutralButtonClicked == null && textNeutralButton == null) {
            ViewGroup.LayoutParams lp = binding.btnPositive.getLayoutParams();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            binding.btnPositive.setLayoutParams(lp);
        }

        if (onNegativeButtonClicked != null || textNegativeButton != null) {
            if (equalEmphasis) {
                binding.btnNegativeVertical.setVisibility(View.GONE);
                binding.btnNegativeSecondary.setVisibility(View.GONE);
                binding.btnNegativeVerticalFilled.setVisibility(View.VISIBLE);
                binding.btnNegativeSecondaryFilled.setVisibility(View.VISIBLE);
            }

            if (textNegativeButton instanceof String text) {
                if (!text.isEmpty()) {
                    if (equalEmphasis) {
                        binding.btnNegative.setText(text);
                        binding.btnNegativeVerticalFilled.setText(text);
                        binding.btnNegativeSecondaryFilled.setText(text);
                    } else {
                        binding.btnNegativeVertical.setText(text);
                        binding.btnNegativeSecondary.setText(text);
                    }
                }
            } else if (textNegativeButton instanceof Integer textResourceId) {
                if (equalEmphasis) {
                    binding.btnNegativeVerticalFilled.setText(getText(textResourceId));
                    binding.btnNegativeSecondaryFilled.setText(getText(textResourceId));
                } else {
                    binding.btnNegative.setText(getText(textResourceId));
                    binding.btnNegativeVertical.setText(getText(textResourceId));
                    binding.btnNegativeSecondary.setText(getText(textResourceId));
                }
            }

            if (equalEmphasis) {
                binding.btnNegativeVerticalFilled.setOnClickListener(v -> {
                    if (onNegativeButtonClicked != null) onNegativeButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
                binding.btnNegativeSecondaryFilled.setOnClickListener(v -> {
                    if (onNegativeButtonClicked != null) onNegativeButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
            } else {
                binding.btnNegative.setOnClickListener(v -> {
                    if (onNegativeButtonClicked != null) onNegativeButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
                binding.btnNegativeVertical.setOnClickListener(v -> {
                    if (onNegativeButtonClicked != null) onNegativeButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
                binding.btnNegativeSecondary.setOnClickListener(v -> {
                    if (onNegativeButtonClicked != null) onNegativeButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
            }
        } else {
            binding.btnNegative.setVisibility(View.GONE);
            binding.btnNegativeVertical.setVisibility(View.GONE);
            binding.btnNegativeSecondary.setVisibility(View.GONE);
        }

        String finalTextNegative = null;
        if (textNeutralButton instanceof String text) {
            if (!text.isEmpty())
                finalTextNegative = text;
        } else if (textNeutralButton instanceof Integer textResourceId) {
            finalTextNegative = getText(textResourceId).toString();
        }

        if (onNeutralButtonClicked != null || (finalTextNegative != null && !finalTextNegative.isEmpty())) {
            if (equalEmphasis) {
                binding.btnNeutralVertical.setVisibility(View.GONE);
                binding.btnNeutralSecondary.setVisibility(View.GONE);
                binding.btnNeutralVerticalFilled.setVisibility(View.VISIBLE);
                binding.btnNeutralSecondaryFilled.setVisibility(View.VISIBLE);
            }

            if (equalEmphasis) {
                binding.btnNeutralVerticalFilled.setText(finalTextNegative);
                binding.btnNeutralSecondaryFilled.setText(finalTextNegative);
            } else {
                binding.btnNeutral.setText(finalTextNegative);
                binding.btnNeutralVertical.setText(finalTextNegative);
                binding.btnNeutralSecondary.setText(finalTextNegative);
            }

            if (equalEmphasis) {
                binding.btnNeutralVerticalFilled.setOnClickListener(v -> {
                    if (onNeutralButtonClicked != null) onNeutralButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
                binding.btnNeutralSecondaryFilled.setOnClickListener(v -> {
                    if (onNeutralButtonClicked != null) onNeutralButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
            } else {
                binding.btnNeutral.setOnClickListener(v -> {
                    if (onNeutralButtonClicked != null) onNeutralButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
                binding.btnNeutralVertical.setOnClickListener(v -> {
                    if (onNeutralButtonClicked != null) onNeutralButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
                binding.btnNeutralSecondary.setOnClickListener(v -> {
                    if (onNeutralButtonClicked != null) onNeutralButtonClicked.run();
                    DialogUtils.safeDismiss(this);
                });
            }
        } else {
            binding.btnNeutral.setVisibility(View.GONE);
            binding.btnNeutralVertical.setVisibility(View.GONE);
            binding.btnNeutralSecondary.setVisibility(View.GONE);
        }

        updateLayout();

        layoutChangeListener = (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int height = bottom - top;

            int oldWidth = oldRight - oldLeft;
            int oldHeight = oldBottom - oldTop;

            if (width != oldWidth || height != oldHeight) {
                updateLayout();
            }
        };

        binding.getRoot().addOnLayoutChangeListener(layoutChangeListener);

        return dialog;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (onDismiss != null) onDismiss.run();
        binding.getRoot().removeOnLayoutChangeListener(layoutChangeListener);
        layoutChangeListener = null;
        binding = null;
    }

    int icon = -1;

    public AlertDialog setIcon(int icon) {
        this.icon = icon;
        return this;
    }

    Object title;

    public AlertDialog setTitle(String text) {
        title = text;
        return this;
    }

    public AlertDialog setTitle(int resourceId) {
        title = resourceId;
        return this;
    }

    Object message;

    public AlertDialog setMessage(String text) {
        message = text;
        return this;
    }

    public AlertDialog setMessage(int resourceId) {
        message = resourceId;
        return this;
    }

    Object textPositiveButton;
    Runnable onPositiveButtonClicked;

    public AlertDialog setOnPositiveButtonClicked(String text, Runnable runnable) {
        textPositiveButton = text;
        onPositiveButtonClicked = runnable;
        return this;
    }

    public AlertDialog setOnPositiveButtonClicked(int resourceId, Runnable runnable) {
        textPositiveButton = resourceId;
        onPositiveButtonClicked = runnable;
        return this;
    }

    public AlertDialog setOnPositiveButtonClicked(String text) {
        textPositiveButton = text;
        onPositiveButtonClicked = null;
        return this;
    }

    public AlertDialog setOnPositiveButtonClicked(int resourceId) {
        textPositiveButton = resourceId;
        onPositiveButtonClicked = null;
        return this;
    }

    boolean isNegativeBehavior;

    public AlertDialog setNegativeBehavior(boolean isNegativeBehavior) {
        this.isNegativeBehavior = isNegativeBehavior;
        return this;
    }

    Object textNegativeButton;
    Runnable onNegativeButtonClicked;

    public AlertDialog setOnNegativeButtonClicked(String text, Runnable runnable) {
        textNegativeButton = text;
        onNegativeButtonClicked = runnable;
        return this;
    }

    public AlertDialog setOnNegativeButtonClicked(int resourceId, Runnable runnable) {
        textNegativeButton = resourceId;
        onNegativeButtonClicked = runnable;
        return this;
    }

    public AlertDialog setOnNegativeButtonClicked(String text) {
        textNegativeButton = text;
        onNegativeButtonClicked = null;
        return this;
    }

    public AlertDialog setOnNegativeButtonClicked(int resourceId) {
        textNegativeButton = resourceId;
        onNegativeButtonClicked = null;
        return this;
    }

    Object textNeutralButton;
    Runnable onNeutralButtonClicked;

    public AlertDialog setOnNeutralButtonClicked(String text, Runnable runnable) {
        textNeutralButton = text;
        onNeutralButtonClicked = runnable;
        return this;
    }

    public AlertDialog setOnNeutralButtonClicked(int resourceId, Runnable runnable) {
        textNeutralButton = resourceId;
        onNeutralButtonClicked = runnable;
        return this;
    }

    public AlertDialog setOnNeutralButtonClicked(String text) {
        textNeutralButton = text;
        onNeutralButtonClicked = null;
        return this;
    }

    public AlertDialog setOnNeutralButtonClicked(int resourceId) {
        textNeutralButton = resourceId;
        onNeutralButtonClicked = null;
        return this;
    }

    Runnable onDismiss;

    public AlertDialog setOnDismiss(Runnable runnable) {
        onDismiss = runnable;
        return this;
    }

    boolean equalEmphasis = false;

    public AlertDialog setEqualButtons(boolean equal) {
        this.equalEmphasis = equal;
        return this;
    }

    boolean isError;

    public AlertDialog setError(boolean isError) {
        this.isError = isError;
        return this;
    }

    boolean isHtml;

    public AlertDialog setHtml(boolean isHtml) {
        this.isHtml = isHtml;
        return this;
    }

    boolean isPending;

    public void showDialog(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        FragmentActivity fragmentActivity = (FragmentActivity) activity;
        FragmentManager fragmentManager = fragmentActivity.getSupportFragmentManager();

        if (fragmentManager.isStateSaved()) {
            if (!isPending) {
                isPending = true;
                fragmentActivity.getLifecycle().addObserver(new DefaultLifecycleObserver() {
                    @Override
                    public void onResume(@NonNull LifecycleOwner owner) {
                        owner.getLifecycle().removeObserver(this);
                        showDialog(activity);
                    }

                    @Override
                    public void onDestroy(@NonNull LifecycleOwner owner) {
                        owner.getLifecycle().removeObserver(this);
                    }
                });
            }
            return;
        }

        isPending = false;

        if (fragmentManager.isStateSaved()) {
            fragmentActivity.getLifecycle().addObserver(new DefaultLifecycleObserver() {
                @Override
                public void onResume(@NonNull LifecycleOwner owner) {
                    owner.getLifecycle().removeObserver(this);
                    if (
                            !fragmentManager.isStateSaved()
                            && !fragmentManager.isDestroyed()
                            && fragmentManager.findFragmentByTag(TAG) == null
                    ) {
                        show(fragmentManager, TAG);
                    }
                }

                @Override
                public void onDestroy(@NonNull LifecycleOwner owner) {
                    owner.getLifecycle().removeObserver(this);
                }
            });
        } else {
            show(fragmentManager, TAG);
        }
    }

    boolean insufficientDisplayAreaForContent;
    long lastUpdateLayout = 0;

    void updateLayout() {
        if (!isAdded() || System.currentTimeMillis() - lastUpdateLayout <= 10) return;
        lastUpdateLayout = System.currentTimeMillis();

        if (!insufficientDisplayAreaForContent)
            insufficientDisplayAreaForContent = binding.scrollView.canScrollVertically(1) || binding.scrollView.canScrollVertically(-1);

        int activatedButton = 0;
        if (onPositiveButtonClicked != null) activatedButton++;
        if (onNegativeButtonClicked != null || textNegativeButton != null) activatedButton++;
        if (onNeutralButtonClicked != null || textNeutralButton != null) activatedButton++;

        boolean isUseSecondary = WindowUtils.isLarge(requireActivity()) && binding.getRoot().getHeight() >= WindowUtils.getHeight(requireActivity()) / 100 * 80 && insufficientDisplayAreaForContent;

        if (isUseSecondary && binding.lnSecondaryBtnContainer.getVisibility() == View.VISIBLE)
            return;

        if (activatedButton > 1) {
            ConstraintLayout.LayoutParams params =
                    (ConstraintLayout.LayoutParams) binding.lnMain.getLayoutParams();
            params.matchConstraintPercentWidth = isUseSecondary ? 0.5f : 1;
            binding.lnMain.setLayoutParams(params);

            binding.lnBtnContainer.setVisibility(isUseSecondary ? View.GONE : View.VISIBLE);
            binding.lnSecondaryBtnContainer.setVisibility(isUseSecondary ? View.VISIBLE : View.GONE);
        }

        if (!isUseSecondary) {
            boolean isLongText = ViewUtils.isTextClipped(binding.btnPositive) || ViewUtils.isTextClipped(binding.btnNegative) || ViewUtils.isTextClipped(binding.btnNeutral);
            if (equalEmphasis || (activatedButton > 1 && isLongText)) {
                binding.lnBtnContainerHorizonal.setVisibility(View.GONE);
                binding.lnBtnContainerVertical.setVisibility(View.VISIBLE);
            }
        }
    }
}
