package uz.karnod.uzrun;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;
import android.media.SoundPool;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;

/** All sounds are generated in code. pan: -1 left, 0 middle, 1 right. */
public class Sound {
    private static final int RATE = 22050;
    private final Handler handler = new Handler(Looper.getMainLooper());
    public float fx = 1f, music = 0.4f;
    private Runnable loop;

    // Recordings in assets/sounds replace the generated sounds when they are present.
    private static final String[] EFFECTS = {"low", "high", "tram", "bus", "coin", "food", "power", "crash", "step"};
    private final Map<String, Integer> recorded = new HashMap<>();
    private Context context;
    private SoundPool pool;
    private MediaPlayer player;
    private AudioTrack ambient;

    public void init(Context c) {
        context = c;
        pool = new SoundPool.Builder().setMaxStreams(6).build();
        for (String name : EFFECTS) {
            try (AssetFileDescriptor f = c.getAssets().openFd("sounds/" + name + ".mp3")) {
                recorded.put(name, pool.load(f, 1));
            } catch (IOException missing) {
                // No recording for this sound: the generated one is used.
            }
        }
    }

    private boolean play(String name, float pan, float volume) {
        Integer id = recorded.get(name);
        if (id == null) return false;
        pool.play(id, volume * Math.min(1f, 1f - pan), volume * Math.min(1f, 1f + pan), 1, 0, 1f);
        return true;
    }

    public void release() { stopMusic(); if (pool != null) pool.release(); }

    public void tone(float pan, float volume, int ms, float... freqs) {
        if (volume <= 0) return;
        int per = RATE * ms / 1000, n = per * freqs.length;
        short[] data = new short[n * 2];
        float left = volume * Math.min(1f, 1f - pan), right = volume * Math.min(1f, 1f + pan);
        for (int i = 0; i < n; i++) {
            int k = i % per;
            double env = Math.min(1.0, k / 200.0) * (1.0 - (double) k / per);
            double v = Math.sin(2 * Math.PI * freqs[i / per] * k / RATE) * env * 12000;
            data[i * 2] = (short) (v * left);
            data[i * 2 + 1] = (short) (v * right);
        }
        try {
            final AudioTrack t = new AudioTrack(
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build(),
                    new AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build(),
                    data.length * 2, AudioTrack.MODE_STATIC, 0);
            t.write(data, 0, data.length);
            t.play();
            handler.postDelayed(t::release, n * 1000L / RATE + 200);
        } catch (RuntimeException ignored) {
            // The phone ran out of audio tracks: skip this one sound.
        }
    }

    public void effect(int type, int lane) {
        float pan = lane - 1;
        String name = EFFECTS[type <= Game.COIN ? type : type < Game.POWER ? 5 : 6];
        if (play(name, pan, fx)) return;
        switch (type) {
            case Game.LOW: tone(pan, fx, 90, 220, 220); break;
            case Game.HIGH: tone(pan, fx, 90, 990, 990); break;
            case Game.TRAM: tone(pan, fx, 180, 370, 294); break;
            case Game.BUS: tone(pan, fx, 110, 150, 150, 300); break;
            case Game.COIN: tone(pan, fx * 0.7f, 60, 1320, 1760); break;
            case Game.NON: case Game.MELON: case Game.SOMSA: tone(pan, fx * 0.7f, 70, 660, 880, 1100); break;
            default: tone(pan, fx, 80, 523, 659, 784, 1047);
        }
    }

    public void crash() { if (!play("crash", 0, fx)) tone(0, fx, 120, 160, 120, 90); }
    public void step() { if (!play("step", 0, fx)) tone(0, fx, 60, 110, 90, 110, 90); }

    private static final String[] PLACES = {"traffic", "water", "crowd"};
    private static final int[] CROWD = {0, 2, 6, 8, 10, 11, 14, 19};

    private static int place(int level) {
        if (level == 4) return 1;
        for (int n : CROWD) if (n == level) return 2;
        return 0;
    }

    /** Street noise for this level, plus a short quiet melody. */
    public void startMusic(int level) {
        stopMusic();
        if (music <= 0) return;
        String name = PLACES[place(level)];
        if (!startRecording("sounds/street" + (level + 1) + ".mp3") && !startRecording("sounds/" + name + ".mp3"))
            startNoise(place(level));
        final float base = 196f * (float) Math.pow(2, (level % 7) / 12.0);
        loop = new Runnable() {
            public void run() {
                tone(0, music * 0.15f, 260, base, base * 1.25f, base * 1.5f, base * 1.335f);
                handler.postDelayed(this, 6000);
            }
        };
        handler.post(loop);
    }

    private boolean startRecording(String path) {
        try (AssetFileDescriptor f = context.getAssets().openFd(path)) {
            player = new MediaPlayer();
            player.setDataSource(f.getFileDescriptor(), f.getStartOffset(), f.getLength());
            player.setLooping(true);
            player.setVolume(music * 0.6f, music * 0.6f);
            player.prepare();
            player.start();
            return true;
        } catch (IOException missing) {
            if (player != null) { player.release(); player = null; }
            return false;
        }
    }

    /** Generated noise: 0 cars passing, 1 running water, 2 crowd. */
    private void startNoise(int kind) {
        int n = RATE * 6;
        short[] data = new short[n];
        Random r = new Random(kind);
        double low = 0, lower = 0;
        for (int i = 0; i < n; i++) {
            double white = r.nextDouble() * 2 - 1, v, at = (double) i / n;
            if (kind == 0) {
                low += 0.04 * (white - low);
                double pass = Math.pow(Math.sin(Math.PI * at * 2), 4);
                v = low * (0.5 + 2.5 * pass);
            } else if (kind == 1) {
                low += 0.35 * (white - low);
                lower += 0.08 * (white - lower);
                v = (low - lower) * (0.8 + 0.2 * Math.sin(2 * Math.PI * at * 23) * Math.sin(2 * Math.PI * at * 7));
            } else {
                low += 0.15 * (white - low);
                lower += 0.03 * (white - lower);
                v = (low - lower) * (0.6 + 0.4 * Math.sin(2 * Math.PI * at * 11) * Math.sin(2 * Math.PI * at * 29));
            }
            data[i] = (short) Math.max(-32000, Math.min(32000, v * 9000));
        }
        try {
            ambient = new AudioTrack(
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build(),
                    new AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                    n * 2, AudioTrack.MODE_STATIC, 0);
            ambient.write(data, 0, n);
            ambient.setLoopPoints(0, n, -1);
            ambient.setVolume(music * 0.6f);
            ambient.play();
        } catch (RuntimeException e) {
            ambient = null;
        }
    }

    public void stopMusic() {
        if (loop != null) handler.removeCallbacks(loop);
        loop = null;
        if (player != null) { player.release(); player = null; }
        if (ambient != null) { ambient.release(); ambient = null; }
    }
}
