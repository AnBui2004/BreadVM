package hey.bread.vm.utils;

import android.content.Context;
import android.widget.Toast;

import hey.bread.vm.R;

public class ClipboardUltils {
    public static void copyToClipboard(Context context, String text) {
        copyToClipboard(context, text, true);
    }

    public static void copyToClipboard(Context context, String text, boolean showToast) {
        if (com.anbui.elephant.utils.ClipboardUtils.add(context, text) && showToast)
            Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show();
    }
}
