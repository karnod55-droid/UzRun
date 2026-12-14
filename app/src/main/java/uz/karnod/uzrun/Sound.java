package uz.karnod.uzrun;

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

    public void crash() { tone(0, fx, 120, 160, 120, 90); }
    public void step() { tone(0, fx, 60, 110, 90, 110, 90); }

    /** A short melody per street, repeated while running. */
    public void startMusic(int level) {
        stopMusic();
        final float base = 196f * (float) Math.pow(2, (level % 7) / 12.0);
        loop = new Runnable() {
            public void run() {
                tone(0, music * 0.35f, 260, base, base * 1.25f, base * 1.5f, base * 1.335f);
                handler.postDelayed(this, 2100);
            }
        };
        handler.post(loop);
    }

    public void stopMusic() { if (loop != null) handler.removeCallbacks(loop); loop = null; }
}
