package uz.karnod.uzrun;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

/** Built-in screen reader voice. Each language can use its own speech engine. */
public class Speaker {
    private final Context context;
    private TextToSpeech tts;
    private boolean ready;
    private String pending;
    public boolean enabled = true;
    public String last = "";

    public Speaker(Context context) { this.context = context; }

    public void setup(String lang, String engine, float rate) {
        shutdown();
        final TextToSpeech[] made = new TextToSpeech[1];
        made[0] = new TextToSpeech(context, status -> {
            if (status != TextToSpeech.SUCCESS || tts != made[0]) return;
            Locale locale = lang.equals("uz") ? new Locale("uz", "UZ") : new Locale("ru", "RU");
            if (tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) tts.setLanguage(locale);
            tts.setSpeechRate(rate);
            ready = true;
            if (pending != null) { say(pending); pending = null; }
        }, engine == null || engine.isEmpty() ? null : engine);
        tts = made[0];
    }

    public TextToSpeech engine() { return tts; }

    public void say(String text) { speak(text, TextToSpeech.QUEUE_FLUSH); }
    public void add(String text) { speak(text, TextToSpeech.QUEUE_ADD); }

    private void speak(String text, int mode) {
        last = text;
        if (!enabled) return;
        if (!ready) { pending = text; return; }
        tts.speak(text, mode, null, "uzrun");
    }

    public void shutdown() {
        ready = false;
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
    }
}
