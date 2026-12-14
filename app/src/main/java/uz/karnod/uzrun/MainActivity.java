package uz.karnod.uzrun;

import static uz.karnod.uzrun.Texts.t;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public class MainActivity extends Activity implements GameView.Controls, Game.Listener {
    private SharedPreferences prefs;
    private Speaker speaker;
    private final Sound sound = new Sound();
    private LinearLayout list;
    private Game game;
    private GameView view;
    private Runnable back;
    private long backAt;
    private ReaderLayout reader;
    private String shown = "";
    private int player, level, stepCount;
    private final int[] results = new int[2];
    private boolean duel, paused;
    private float stepTimer;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        prefs = getSharedPreferences("uzrun", MODE_PRIVATE);
        speaker = new Speaker(this);
        sound.init(this);
        applySettings();
        startMenu();
    }

    private int num(String key, int def) { return prefs.getInt(key, def); }
    private void put(String key, int v) { prefs.edit().putInt(key, v).apply(); }

    private void applySettings() {
        Texts.lang = prefs.getString("lang", "ru");
        speaker.enabled = num("reader", 1) == 1;
        sound.fx = num("fx", 3) / 3f;
        sound.music = num("music", 2) / 3f;
        speaker.setup(Texts.lang, prefs.getString("engine_" + Texts.lang, ""), 0.7f + num("rate", 2) * 0.2f);
    }

    // ---------- menus ----------

    private void screen(String title, Runnable goBack) {
        sound.stopMusic();
        view = null; game = null;
        // Redrawing the same screen keeps the reader on the same item.
        int keep = title.equals(shown) && reader != null ? reader.index : -1;
        shown = title;
        back = goBack;
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(32, 48, 32, 48);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                num("contrast", 0) == 1 ? new int[]{0xff000000, 0xff000000} : new int[]{0xff1e88e5, 0xff0d3b66}));
        scroll.addView(list);
        reader = new ReaderLayout(this, scroll, speaker.enabled, new ReaderLayout.Focus() {
            private View lit;
            public void focused(int index, View v) {
                if (lit != null) lit.setAlpha(1f);
                if (lit != null) lit.setScaleX(1f);
                lit = v; v.setAlpha(0.65f); v.setScaleX(1.04f);
                speaker.say(((TextView) v).getText().toString());
            }
            public void open(View v) { v.performClick(); }
        });
        setContentView(reader);
        label(title, 28);
        if (keep < 0) speaker.say(title);
        else reader.index = keep;
        if (goBack != null) button(t("Orqaga", "Назад"), goBack);
    }

    private void label(String text, int size) {
        TextView v = new TextView(this);
        v.setText(text); v.setTextSize(size); v.setTextColor(0xffffffff); v.setPadding(8, 8, 8, 24);
        v.setShadowLayer(8, 0, 2, 0xff000000);
        list.addView(v);
        reader.register(v);
    }

    private void button(String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text); b.setTextSize(20); b.setAllCaps(false);
        boolean high = num("contrast", 0) == 1;
        b.setTextColor(high ? 0xff000000 : 0xff0d3b66);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(high ? 0xffffff00 : 0xffffd54f); bg.setCornerRadius(36);
        b.setBackground(bg);
        b.setPadding(24, 32, 24, 32);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 10, 0, 10);
        b.setOnClickListener(v -> action.run());
        list.addView(b, lp);
        reader.register(b);
    }

    /** Decoration only, so the screen reader does not stop on it. */
    private ImageView picture(String path, ImageView.ScaleType scale) {
        ImageView v = new ImageView(this);
        try (InputStream in = getAssets().open(path)) {
            v.setImageBitmap(BitmapFactory.decodeStream(in));
        } catch (IOException ignored) {
            // The menu works without the picture.
        }
        v.setScaleType(scale);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    private void heroes() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String name : new String[]{"img/hero_front.png", "img/guard_front.png"})
            row.addView(picture(name, ImageView.ScaleType.FIT_CENTER), new LinearLayout.LayoutParams(0, -1, 1));
        list.addView(row, new LinearLayout.LayoutParams(-1, (int) (210 * getResources().getDisplayMetrics().density)));
    }

    /** Street behind the menu; the contrast mode keeps a plain background. */
    private void decorate() {
        heroes();
        if (num("contrast", 0) == 0) {
            ScrollView scroll = (ScrollView) list.getParent();
            scroll.setBackgroundColor(0x44000000);
            reader.addView(picture("img/menu_bg.jpg", ImageView.ScaleType.CENTER_CROP), 0);
        }
    }

    /** First screen. It always speaks, so a blind player can choose. */
    private void startMenu() {
        speaker.enabled = true;
        screen("UzRun", null);
        decorate();
        button(t("Oddiy o'yin", "Обычная игра"), () -> choose(false));
        button(t("Ovozli o'yin", "Игра с голосом"), () -> choose(true));
        button(t("Dasturchi: Карнод", "Разработчик: Карнод"), this::about);
        label(t("Tanlash uchun tugmani ikki marta bosing.", "Чтобы выбрать, нажмите на кнопку дважды."), 18);
        speaker.add(t("Oddiy o'yin yoki ovozli o'yinni tanlang. O'ngga suring, keyin ikki marta bosing. TolkBekni o'chirishni tavsiya qilamiz.",
                "Выберите обычную игру или игру с голосом. Смахните вправо, затем нажмите дважды. Рекомендуем выключить TalkBack."));
    }

    private void choose(boolean voice) {
        put("reader", voice ? 1 : 0);
        speaker.enabled = voice;
        mainMenu();
    }

    private void about() {
        screen(t("Dasturchi: Карнод", "Разработчик: Карнод"), this::startMenu);
        label("UzRun", 24);
    }

    /** Shown as well as spoken, for players without the voice. */
    private void tell(String s) {
        speaker.say(s);
        if (!speaker.enabled) Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void mainMenu() {
        screen("UzRun", this::startMenu);
        decorate();
        button(t("Darajalar", "Уровни"), this::levels);
        button(t("Ikki o'yinchi", "Два игрока"), () -> { duel = true; player = 0; startLevel(Math.min(num("open", 1), Texts.LEVELS) - 1); });
        button(t("Qahramonlar do'koni", "Магазин героев"), this::shop);
        button(t("Kunlik topshiriqlar va rekord", "Задания дня и рекорд"), this::tasks);
        button(t("Tovushlarni o'rganish", "Изучить звуки"), this::learn);
        button(t("Qanday o'ynaladi", "Как играть"), this::help);
        button(t("Sozlamalar", "Настройки"), this::settings);
        label(t("Dasturchi: Карнод", "Разработчик: Карнод"), 16);
    }

    private void levels() {
        screen(t("Ko'chani tanlang", "Выберите улицу"), this::mainMenu);
        label(t("O'zbekiston ko'chalari", "Улицы Узбекистана"), 22);
        for (int i = 0; i < Texts.LEVELS; i++) {
            if (i == Texts.UZ_LEVELS) label(t("Dunyo ko'chalari", "Улицы мира"), 22);
            final int n = i;
            boolean open = i < num("open", 1);
            button((i + 1) + ". " + Texts.street(i) + (open ? "" : t(", yopiq", ", закрыто")), () -> {
                if (n < num("open", 1)) { duel = false; startLevel(n); }
                else tell(t("Avval oldingi darajani tugating", "Сначала пройдите предыдущий уровень"));
            });
        }
    }

    private void shop() {
        screen(t("Do'kon. Tangalar: ", "Магазин. Монеты: ") + num("bank", 0), this::mainMenu);
        String[] names = {t("Jasur, ko'k ko'ylak", "Жасур, синяя футболка"), t("Sardor, qizil ko'ylak", "Сардор, красная футболка"),
                t("Bobur, binafsha ko'ylak", "Бобур, фиолетовая футболка"), t("Temur, sariq ko'ylak", "Темур, оранжевая футболка")};
        for (int i = 0; i < names.length; i++) {
            final int n = i, price = i * 200;
            boolean own = i == 0 || num("own" + i, 0) == 1;
            String state = num("skin", 0) == i ? t("tanlangan", "выбран") : own ? t("sizniki", "куплен") : price + t(" tanga", " монет");
            button(names[i] + ", " + state, () -> {
                if (n != 0 && num("own" + n, 0) == 0) {
                    if (num("bank", 0) < price) { tell(t("Tanga yetmaydi", "Не хватает монет")); return; }
                    put("bank", num("bank", 0) - price); put("own" + n, 1);
                }
                put("skin", n); shop();
            });
        }
    }

    private void today() {
        int day = (int) ((System.currentTimeMillis() + 5 * 3600000L) / 86400000L);
        if (num("day", 0) != day)
            prefs.edit().putInt("day", day).putInt("dCoins", 0).putInt("dDist", 0).putInt("dJumps", 0).putInt("dPaid", 0).apply();
    }

    private void tasks() {
        today();
        screen(t("Kunlik topshiriqlar", "Задания дня"), this::mainMenu);
        button(t("50 tanga yig'ing: ", "Соберите 50 монет: ") + Math.min(50, num("dCoins", 0)) + " / 50", () -> {});
        button(t("1000 metr yuguring: ", "Пробегите 1000 метров: ") + Math.min(1000, num("dDist", 0)) + " / 1000", () -> {});
        button(t("20 marta sakrang: ", "Прыгните 20 раз: ") + Math.min(20, num("dJumps", 0)) + " / 20", () -> {});
        label(t("Uchalasi bajarilsa 100 tanga beriladi.", "За все три задания дают 100 монет."), 18);
        button(t("Eng yaxshi natija: ", "Лучший результат: ") + num("best", 0), () -> {});
    }

    private void learn() {
        screen(t("Tovushlar", "Звуки"), this::mainMenu);
        for (int type = 0; type <= Game.POWER; type++) {
            final int k = type;
            button(Texts.item(k), () -> {
                speaker.say(Texts.item(k));
                list.postDelayed(() -> sound.effect(k, 1), 1800);
            });
        }
        for (int l = 0; l < 3; l++) {
            final int n = l;
            button(t("Yo'nalish: ", "Направление: ") + Texts.lane(n), () -> sound.effect(Game.TRAM, n));
        }
    }

    private void help() {
        screen(t("Qanday o'ynaladi", "Как играть"), this::mainMenu);
        String text = t("Menyuda o'ngga yoki chapga suring, ikki marta bosib oching. Yugurishda: Chapga yoki o'ngga suring: yo'lakni almashtirish. Tepaga suring: sakrash. Pastga suring: engashish. Ikki barmoq bilan bosing: pauza. Bosib turing: oxirgi xabarni takrorlash. Bir marta bosing: jon, tanga va masofa. Quloqchin taqing.",
                "В меню смахивайте вправо или влево и открывайте двойным нажатием. Во время бега: смахните влево или вправо: сменить дорожку. Вверх: прыжок. Вниз: пригнуться. Нажатие двумя пальцами: пауза. Долгое нажатие: повторить сообщение. Одно нажатие: жизни, монеты и расстояние. Наденьте наушники.");
        button(text, () -> speaker.say(text));
    }

    private void option(String name, String key, int def, String[] values, Runnable after) {
        int v = num(key, def) % values.length;
        button(name + ": " + values[v], () -> {
            put(key, (v + 1) % values.length);
            applySettings();
            after.run();
            speaker.add(name + ": " + values[(v + 1) % values.length]);
        });
    }

    private void settings() {
        screen(t("Sozlamalar", "Настройки"), this::mainMenu);
        String[] onOff = {t("o'chiq", "выкл"), t("yoniq", "вкл")};
        String[] volume = {"0", "1", "2", "3"};
        option(t("Ichki skrin rider", "Встроенный диктор"), "reader", 1, onOff, this::settings);
        button(t("Til: o'zbekcha", "Язык: русский"), () -> {
            prefs.edit().putString("lang", Texts.lang.equals("uz") ? "ru" : "uz").apply();
            applySettings(); settings();
        });
        button(t("O'zbekcha ovoz sintezatori", "Синтезатор для узбекского"), () -> engines("uz"));
        button(t("Ruscha ovoz sintezatori", "Синтезатор для русского"), () -> engines("ru"));
        option(t("Ovoz tezligi", "Скорость речи"), "rate", 2, new String[]{"1", "2", "3", "4", "5", "6"}, this::settings);
        option(t("Ko'cha shovqini va musiqa", "Шум улицы и музыка"), "music", 2, volume, this::settings);
        option(t("Effektlar", "Эффекты"), "fx", 3, volume, this::settings);
        option(t("Tebranish", "Вибрация"), "vibro", 1, onOff, this::settings);
        option(t("Ogohlantirish", "Предупреждения"), "warn", 2,
                new String[]{t("tovush", "звук"), t("ovoz", "голос"), t("tovush va ovoz", "звук и голос")}, this::settings);
        option(t("Qiyinlik", "Сложность"), "diff", 0,
                new String[]{t("oson", "лёгкая"), t("o'rta", "средняя"), t("qiyin", "трудная")}, this::settings);
        option(t("Surish sezgirligi", "Чувствительность свайпа"), "sens", 1,
                new String[]{t("past", "низкая"), t("o'rta", "средняя"), t("yuqori", "высокая")}, this::settings);
        option(t("Yuqori kontrast", "Высокий контраст"), "contrast", 0, onOff, this::settings);
    }

    private void engines(String lang) {
        screen(t("Sintezatorni tanlang", "Выберите синтезатор"), this::settings);
        TextToSpeech tts = speaker.engine();
        if (tts == null) return;
        List<TextToSpeech.EngineInfo> found = tts.getEngines();
        for (TextToSpeech.EngineInfo e : found) {
            boolean chosen = e.name.equals(prefs.getString("engine_" + lang, ""));
            button(e.label + (chosen ? t(", tanlangan", ", выбран") : ""), () -> {
                prefs.edit().putString("engine_" + lang, e.name).apply();
                applySettings(); settings();
                speaker.add(t("Tanlandi: ", "Выбран: ") + e.label);
            });
        }
    }

    // ---------- running ----------

    private void startLevel(int n) {
        level = n; paused = false; stepTimer = 0;
        today();
        // Both players of a duel get the same obstacles.
        long seed = duel ? 100 + n : System.nanoTime();
        game = new Game(n, num("diff", 0), duel, seed, this);
        view = new GameView(this, game, this, num("contrast", 0) == 1, num("skin", 0), num("sens", 1), !speaker.enabled);
        back = this::pause;
        setContentView(view);
        String start = (duel ? (player + 1) + t("-o'yinchi. ", "-й игрок. ") : "") + Texts.street(n) + ". "
                + (duel ? "" : t("Maqsad: ", "Цель: ") + game.goalDistance() + t(" metr va ", " метров и ")
                + game.goalCoins() + t(" tanga.", " монет."));
        speaker.say(start);
        sound.startMusic(n);
    }

    private void announce(String s) { if (num("warn", 2) > 0) speaker.say(s); }

    private void buzz(int ms) {
        Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (v != null && num("vibro", 1) == 1) v.vibrate(ms);
    }

    @Override public void frame(float dt) {
        if (game == null || paused) return;
        stepTimer -= dt;
        if (game.guardT > 0 && stepTimer <= 0) { sound.step(); stepTimer = 1.2f; }
        game.update(dt);
    }

    @Override public void left() { if (game != null && !paused) { game.move(-1); sound.tone(game.lane - 1, sound.fx * 0.5f, 50, 440); } }
    @Override public void right() { if (game != null && !paused) { game.move(1); sound.tone(game.lane - 1, sound.fx * 0.5f, 50, 440); } }
    @Override public void up() { if (game != null && !paused) { game.jump(); sound.tone(0, sound.fx * 0.5f, 60, 400, 600); } }
    @Override public void down() { if (game != null && !paused) { game.duck(); sound.tone(0, sound.fx * 0.5f, 60, 500, 300); } }
    @Override public void repeat() { speaker.say(speaker.last); }
    @Override public void tap() {
        if (game != null) speaker.say(t("Jon ", "Жизни ") + game.lives + t(", tanga ", ", монеты ") + game.coins
                + t(", masofa ", ", расстояние ") + (int) game.distance);
    }

    @Override public void pause() {
        if (game == null || game.dead || game.finished) return;
        paused = true; view.running = false;
        final Game g = game; final GameView v = view;
        screen(t("Pauza", "Пауза"), null);
        game = g; view = v;
        button(t("Davom etish", "Продолжить"), () -> resumeRun());
        button(t("Menyuga chiqish", "Выйти в меню"), () -> { save(); mainMenu(); });
        back = this::resumeRun;
    }

    private void resumeRun() {
        paused = false; back = this::pause;
        setContentView(view);
        view.resume();
        sound.startMusic(level);
        speaker.say(t("Davom etamiz", "Продолжаем"));
    }

    @Override public void warn(Game.Item i) {
        int mode = num("warn", 2);
        boolean obstacle = i.type < Game.COIN;
        if (mode != 1 || !obstacle) sound.effect(i.type, i.lane);
        if (mode > 0 && obstacle) speaker.say(Texts.lane(i.lane) + ". " + Texts.item(i.type));
        else if (mode > 0 && i.type == Game.POWER) speaker.say(Texts.lane(i.lane) + ". " + Texts.power(i.power));
    }

    @Override public void collected(Game.Item i) {
        sound.effect(i.type, game.lane);
        if (i.type == Game.POWER) announce(Texts.power(i.power) + t(" yoqildi", " включено"));
    }

    @Override public void crash(int lives, boolean guardNear) {
        sound.crash(); buzz(350);
        speaker.say(t("Qoqildingiz. Jon: ", "Удар. Жизни: ") + lives + (guardNear
                ? t(". Qorovul yetib oldi, 10 tanga oldi", ". Сторож догнал и забрал 10 монет")
                : t(". Qorovul quvmoqda", ". За вами бежит сторож")));
    }

    @Override public void shieldUsed() { sound.tone(0, sound.fx, 100, 800, 400); announce(t("Qalqon sizni saqladi", "Щит спас вас")); }
    @Override public void powerEnd(int p) { announce(Texts.power(p) + t(" tugadi", " закончилось")); }
    @Override public void onRoof() { sound.tone(0, sound.fx, 80, 500, 700, 900); announce(t("Avtobus tomidasiz", "Вы на крыше автобуса")); }

    private void save() {
        if (game == null) return;
        put("bank", num("bank", 0) + game.coins);
        put("dCoins", num("dCoins", 0) + game.coins);
        put("dDist", num("dDist", 0) + (int) game.distance);
        put("dJumps", num("dJumps", 0) + game.jumps);
        if (game.total() > num("best", 0)) put("best", game.total());
        if (num("dPaid", 0) == 0 && num("dCoins", 0) >= 50 && num("dDist", 0) >= 1000 && num("dJumps", 0) >= 20) {
            put("dPaid", 1); put("bank", num("bank", 0) + 100);
        }
        game = null;
    }

    // These two are called from inside Game.update, so the screen is changed afterwards.
    @Override public void over() { view.running = false; view.post(this::showOver); }
    @Override public void levelDone() { view.running = false; view.post(this::showDone); }

    private void showOver() {
        final Game g = game;
        if (duel) { finishTurn(g.total()); return; }
        screen(t("O'yin tugadi. Ball: ", "Игра окончена. Очки: ") + g.total(), null);
        game = g;
        if (g.coins >= Game.CONTINUE_PRICE)
            button(t("50 tangaga davom etish", "Продолжить за 50 монет"), () -> {
                if (!g.revive()) return;
                game = g;
                view = new GameView(this, g, this, num("contrast", 0) == 1, num("skin", 0), num("sens", 1), !speaker.enabled);
                resumeRun();
            });
        button(t("Qayta boshlash", "Заново"), () -> { save(); startLevel(level); });
        button(t("Menyu", "Меню"), () -> { save(); mainMenu(); });
        back = () -> { save(); mainMenu(); };
    }

    private void finishTurn(int total) {
        results[player] = total;
        save();
        if (player == 0) {
            screen(t("Birinchi o'yinchi bali: ", "Очки первого игрока: ") + total + t(". Telefonni ikkinchi o'yinchiga bering.", ". Передайте телефон второму игроку."), null);
            button(t("Ikkinchi o'yinchi: boshlash", "Второй игрок: начать"), () -> { player = 1; startLevel(level); });
            return;
        }
        String winner = results[0] == results[1] ? t("Durang", "Ничья")
                : (results[0] > results[1] ? 1 : 2) + t("-o'yinchi yutdi", "-й игрок победил");
        screen(winner + ". " + results[0] + " : " + results[1], null);
        button(t("Menyu", "Меню"), this::mainMenu);
    }

    private void showDone() {
        if (level + 2 > num("open", 1)) put("open", Math.min(Texts.LEVELS, level + 2));
        save();
        sound.stopMusic();
        screen(t("Daraja tugadi! Savol: ", "Уровень пройден! Вопрос: ") + Texts.question(level), null);
        int shift = (int) (System.nanoTime() % 3);
        for (int i = 0; i < 3; i++) {
            final int a = (i + shift) % 3;
            button(Texts.answer(level, a), () -> {
                if (a == 0) put("bank", num("bank", 0) + 20);
                String result = a == 0 ? t("To'g'ri! 20 tanga.", "Верно! 20 монет.")
                        : t("Noto'g'ri. To'g'ri javob: ", "Неверно. Правильный ответ: ") + Texts.answer(level, 0);
                screen(result, null);
                if (level + 1 < Texts.LEVELS) button(t("Keyingi daraja", "Следующий уровень"), () -> startLevel(level + 1));
                button(t("Menyu", "Меню"), this::mainMenu);
            });
        }
    }

    /** In menus one press only says what will happen; a second press does it. */
    @Override public void onBackPressed() {
        if (view != null && !paused && game != null) { pause(); return; }
        long now = System.currentTimeMillis();
        if (now - backAt > 3000) {
            backAt = now;
            String hint = back != null ? t("Orqaga qaytish uchun yana bir marta bosing", "Нажмите ещё раз, чтобы вернуться")
                    : t("O'yindan chiqish uchun yana bir marta bosing", "Нажмите ещё раз, чтобы выйти из игры");
            speaker.say(hint);
            Toast.makeText(this, hint, Toast.LENGTH_SHORT).show();
            return;
        }
        backAt = 0;
        if (back != null) back.run(); else super.onBackPressed();
    }

    @Override protected void onPause() {
        super.onPause();
        sound.stopMusic();
        if (view != null && !paused) pause();
    }

    @Override protected void onDestroy() { speaker.shutdown(); sound.release(); super.onDestroy(); }
}
