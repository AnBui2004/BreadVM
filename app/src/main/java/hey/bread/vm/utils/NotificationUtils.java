package hey.bread.vm.utils;

import static android.os.Build.VERSION.SDK_INT;
import static com.anbui.elephant.utils.NotificationUtils.createChannel;

import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

public class NotificationUtils {
    public static String generalChannelId = "general";
    public static String downloadChannelId = "download";

    public static void createAllChannel(Context context) {
        if (SDK_INT < Build.VERSION_CODES.N) return;
        createChannel("General", "Receive new notifications.",
                generalChannelId, NotificationManager.IMPORTANCE_DEFAULT, context);

        createChannel("Download", "View the file download process.",
                downloadChannelId, NotificationManager.IMPORTANCE_DEFAULT, context);
    }
}
