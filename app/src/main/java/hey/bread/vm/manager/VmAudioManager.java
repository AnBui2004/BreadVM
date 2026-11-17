package hey.bread.vm.manager;

import android.util.Log;

import com.anbui.elephant.sound.AudioStreamer;
import com.anbui.elephant.utils.IOFileUtils;

import hey.bread.qemu.Config;
import hey.bread.vm.BreadVmApplication;

public class VmAudioManager {
    private static final String TAG = "VmAudioManager";
    public static final AudioStreamer audioStreamer = new AudioStreamer(BreadVmApplication.getContext());
    public static String currentVmId = "";

    public static void stream(String vmID) {
        if (currentVmId.equals(vmID) && audioStreamer.isPlaying()) return;

        currentVmId = vmID;

        if (audioStreamer.isPlaying()) audioStreamer.stop();

        audioStreamer.setFile(VmFileManager.findAudioRaw(BreadVmApplication.getContext(), vmID));
        audioStreamer.play();

        new Thread(() -> {
            while (audioStreamer.isPlaying() && IOFileUtils.exists(Config.getLocalQMPSocketPath(vmID))) {
                try { Thread.sleep(2000); } catch (InterruptedException ignored) { return; }
            }

            Log.d(TAG, "Stoped.");
            audioStreamer.stop();
        }).start();
    }

    public static void set(String vmID) {
        currentVmId = vmID;
        audioStreamer.setFile(VmFileManager.findAudioRaw(BreadVmApplication.getContext(), currentVmId));
    }
}
