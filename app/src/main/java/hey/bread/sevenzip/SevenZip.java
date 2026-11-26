package hey.bread.sevenzip;

import android.content.Context;

import com.anbui.elephant.database.IdManager;
import com.anbui.elephant.utils.IOFileUtils;

import java.util.Arrays;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.anbui.elephant.proot.ProotRunner;

public class SevenZip extends ProotRunner {
    public interface SevenZipCallback {
        void onRunning(String newLine, int Progress);
        void onFinished(String log, int status);
        void onError(Exception exception);
    }

    public SevenZip(Context context) {
        super(context);
        this.context = context;
    }

    public void compress(String outputPath, String[] paths, SevenZipCallback callback) {
        String cacheId = IdManager.generate();
        String pathstr = "";
        for (String path : paths) {
            pathstr += path + "\n";
        }

        String cacheDir = context.getCacheDir().getAbsolutePath() + "/7zz" + cacheId;
        IOFileUtils.writeString(cacheDir, "paths.txt", pathstr);

        String[] command = {
                getNativeDir("lib7zz.so"),
                "a",
                outputPath,
                "@" + cacheDir + "/paths.txt",
                "-scsUTF-8",
                "-mx=5",
                "-mmt=on",
                "-bsp1",
                "-bso0",
                "-bpl"
        };

        coreRun(command, callback, cacheId);
    }

    public void extract(String filePath, String destDir, SevenZipCallback callback) {
        String[] command = {
                getNativeDir("lib7zz.so"),
                "x",
                filePath,
                "-o" + destDir,
                "-y",
                "-bsp1",
                "-bso0",
                "-bpl"
        };

        coreRun(command, callback, null);
    }

    public void view(String filePath, SevenZipCallback callback) {
        String[] command = {
                getNativeDir("lib7zz.so"),
                "l",
                "-slt",
                "-ba",
                "-sccUTF-8",
                filePath
        };

        coreRun(command, callback, null);
    }

    void coreRun(String[] command, SevenZipCallback callback, String id) {
        lastProgress = -1;

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        execute(Arrays.toString(command), processBuilder, new ProotRunner.ProotRunnerCallback() {
            @Override
            public void onRunning(String command, String newLine) {
                if (callback != null) callback.onRunning(newLine, getProgress(newLine));
            }

            @Override
            public void onFinished(String command, String log, int status) {
                if (id != null) IOFileUtils.delete(context.getCacheDir().getAbsolutePath() + "/7zz" + id);
                if (callback != null) callback.onFinished(log, status);
            }

            @Override
            public void onError(String command, Exception exception) {
                if (callback != null) callback.onError(exception);
            }
        }, true);
    }

    int lastProgress = -1;

    int getProgress(String outputLine) {
        Pattern pct = Pattern.compile("(\\d{1,3})%");
        try (Scanner sc = new Scanner(outputLine).useDelimiter("[\\r\\n]+")) {
            while (sc.hasNext()) {
                Matcher m = pct.matcher(sc.next());
                if (m.find()) {
                    int percent = Integer.parseInt(m.group(1));
                    if (percent != lastProgress) {
                        lastProgress = percent;
                        return percent;
                    }
                }
            }
        }

        return -1;
    }

    public void stop() {
        destroyProgress();
    }
}
