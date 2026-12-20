package com.anbui.elephant.sound;

import android.app.Activity;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.util.Log;

import com.anbui.elephant.log.LogPrinter;
import com.anbui.elephant.utils.IOFileUtils;

import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class AudioStreamer {
    private final String TAG = "StreamAudio";
    private Context context;
    private boolean isPlay;
    private String filePath = "";
    private int sampleRate = 48000;
    public boolean isDestroyed;
    private AudioStreamer  cross;
    AudioTrack audioTrack;
    private SoundEffect soundEffect;

    public AudioStreamer(Context context) {
        this.context = context;
    }

    public boolean isPlaying() {
        return isPlay;
    }

    public void stop() {
        isPlay = false;
        if (audioTrack != null) audioTrack.stop();
    }

    public void play() {
        if (!filePath.isEmpty()) streamFromFile();
    }

    public void setFile(String path) {
        filePath = path;
    }

    public String getFile() {
        return filePath;
    }

    public void setCross(AudioStreamer audioStreamer ) {
        cross = audioStreamer ;
    }

    public void setMinimumSampleRate() {
        sampleRate = 44100;
    }

    public void setHighSampleRate() {
        sampleRate = 48000;
    }

    float volume = 1f;

    public void setVolume(float volume) {
        this.volume = volume / 100;
        if (audioTrack != null) audioTrack.setVolume(this.volume);
    }

    float nextPlayVolume = -1;

    public void setNextPlayVolume(float volume) {
        this.volume = volume / 100;
    }

    public float getVolume() {
        return volume * 100;
    }

    boolean needGetDbFS;

    double dbFS = -100;

    public double getDbFS() {
        needGetDbFS = true;
        return dbFS;
    }

    public void releaseGetDbFS() {
        needGetDbFS = false;
        dbFS = -100;
    }


    public void release() {
        isPlay = false;
        releaseGetDbFS();
        releaseSoundEffect();
        if (audioTrack != null) {
            audioTrack.stop();
            audioTrack.release();
        }
    }

    public void streamFromFile() {
        if (isPlay) return;

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            LogPrinter.print(TAG, "Not supported on this version of Android.");
            return;
        }

        release();
        isPlay = true;

        new Thread(() -> {
            LogPrinter.print(TAG, "Play: " + filePath);

            while (isPlay && !IOFileUtils.exists(filePath)) {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    isPlay = false;
                    LogPrinter.print(TAG, "Failed to wait for: " + filePath);
                    return;
                }
            }

            if (!isPlay) return;

            LogPrinter.print(TAG, "Preparing to play: " + filePath);

            int minBuf = AudioTrack.getMinBufferSize(sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT);

            if (minBuf <= 0) {
                isPlay = false;
                LogPrinter.print(TAG, "Failed to get min buffer size");
                return;
            }

            audioTrack = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build())
                    .setBufferSizeInBytes(minBuf * 4)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();

            audioTrack.setVolume(nextPlayVolume < 0 ? volume : nextPlayVolume);

            nextPlayVolume = -1;

            applyEffect(audioTrack);

            audioTrack.play();

            if (cross != null && !cross.isDestroyed && cross.isPlaying()) cross.stop();

            try (RandomAccessFile raf = new RandomAccessFile(filePath, "r")) {
                byte[] buffer = new byte[minBuf];
                long lastPos = raf.length();

                LogPrinter.print(TAG, "Playing: " + filePath);

                while (isPlay && !isContextDestroyed(context)) {
                    long fileSize = raf.length();
                    if (fileSize < 44) {
                        continue;
                    } else if (lastPos < 44) {
                        lastPos = 44;
                    }

                    if (fileSize > lastPos) {
                        raf.seek(lastPos);
                        int bytesRead = raf.read(buffer);
                        if (bytesRead > 0) {
                            if (needGetDbFS) {
                                int sampleCount = bytesRead / 2;
                                short[] pcmSamples = new short[sampleCount];
                                ByteBuffer.wrap(buffer, 0, bytesRead)
                                        .order(ByteOrder.LITTLE_ENDIAN)
                                        .asShortBuffer()
                                        .get(pcmSamples, 0, sampleCount);

                                dbFS = calculateDbFS(pcmSamples, sampleCount);
                            }

                            audioTrack.write(buffer, 0, bytesRead);
                            lastPos += bytesRead;
                        }
                    } else {
                        dbFS = -100;
                        Thread.sleep(10);
                    }
                }
            } catch (Exception e) {
                isPlay = false;
                LogPrinter.print(TAG, e.getMessage());
            }

            dbFS = -100;

            if (cross != null && !cross.isDestroyed && !cross.isPlaying()) cross.play();
        }).start();
    }

    public static double calculateDbFS(short[] pcmSamples, int length) {
        if (pcmSamples == null || length <= 0) return -100;

        double sumSquares = 0;
        for (int i = 0; i < length; i++) {
            double sample = pcmSamples[i];
            sumSquares += sample * sample;
        }

        double rms = Math.sqrt(sumSquares / length);
        if (rms <= 1e-6) return -100;

        double maxAmplitude = 32768;
        return 20 * Math.log10(rms / maxAmplitude);
    }

    float[] currentdBData = new float[5];

    public void applyEffect(AudioTrack audioTrack) {
        if (soundEffect != null && soundEffect.equalizer.getNumberOfBands() < 2) return;

        AudioSettingsData audioSettingsData = new AudioSettingsData(context);

        if (!audioSettingsData.isEqualizerEnabled()) {
            releaseSoundEffect();
            return;
        }

        if (soundEffect == null || soundEffect.session != audioTrack.getAudioSessionId())
            soundEffect = new SoundEffect(context, audioTrack.getAudioSessionId());

        if (soundEffect.equalizer.getNumberOfBands() < 2) return;

        float[] dBData = new float[5];

        //Bass -> Mid -> Treble
        dBData[0] = audioSettingsData.getLowBass();
        dBData[1] = audioSettingsData.getBass();
        dBData[2] = audioSettingsData.getMid();
        dBData[3] = audioSettingsData.getTreble();
        dBData[4] = audioSettingsData.getUpperTreble();

        if (
                currentdBData[0] == dBData[0] &&
                        currentdBData[1] == dBData[1] &&
                        currentdBData[2] == dBData[2] &&
                        currentdBData[3] == dBData[3] &&
                        currentdBData[4] == dBData[4]) {
            return;
        }

        this.currentdBData = dBData;

        // Convert dB to mB
        for (int i = 0; i < dBData.length; i++) {
            dBData[i] = dBData[i] * 100;
        }

        soundEffect.applyEffect(dBData);

        soundEffect.setEnabled(audioSettingsData.isEqualizerEnabled());

        LogPrinter.print(TAG, "Equalizer enabled: " + audioSettingsData.isEqualizerEnabled());
    }

    public void releaseSoundEffect() {
        if (soundEffect != null) {
            soundEffect.setEnabled(false);
            soundEffect.release();
            soundEffect = null;
        }
    }

    private boolean isContextDestroyed(Context context) {
        if (context instanceof Activity activity) {
            isDestroyed = activity.isDestroyed() || activity.isFinishing();
            return isDestroyed;
        }
        return false;
    }
}
