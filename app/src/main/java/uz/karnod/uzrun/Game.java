package uz.karnod.uzrun;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Game rules only: no Android code, so it can be tested on any computer. */
public class Game {
    public static final int LOW = 0, HIGH = 1, TRAM = 2, BUS = 3, COIN = 4, NON = 5, MELON = 6, SOMSA = 7, POWER = 8;
    public static final int SPEED = 0, IMMORTAL = 1, MAGNET = 2, SHIELD = 3, DOUBLE = 4, FLY = 5;
    public static final int MAX_LIVES = 5, CONTINUE_PRICE = 50;

    public static class Item {
        public int type, lane, power;
        public float z;
        public boolean warned, done;
        Item(int type, int lane, float z) { this.type = type; this.lane = lane; this.z = z; }
    }

    public interface Listener {
        void warn(Item i);
        void collected(Item i);
        void crash(int livesLeft, boolean guardNear);
        void shieldUsed();
        void powerEnd(int power);
        void onRoof();
        void levelDone();
        void over();
    }

    public final List<Item> items = new ArrayList<>();
    public final float[] power = new float[6];
    public int lane = 1, lives = MAX_LIVES, coins, score, jumps;
    public float distance, jumpT, duckT, roofT, safeT, guardT;
    public boolean finished, dead;
    public final int level, difficulty;
    public final boolean endless;
    private final Random rnd;
    private float nextRow = 25;
    private int rows;
    private final Listener out;

    public Game(int level, int difficulty, boolean endless, long seed, Listener out) {
        this.level = level; this.difficulty = difficulty; this.endless = endless;
        this.rnd = new Random(seed); this.out = out;
    }

    public int goalDistance() { return 300 + level * 40; }
    public int goalCoins() { return 10 + level; }
    public float speed() {
        float s = 7f + Math.min(level, 15) * 0.45f + difficulty * 1.5f + Math.min(distance / 250f, 4f);
        return power[SPEED] > 0 ? s * 1.6f : s;
    }
    /** How far ahead the player is warned: about 2.6, 2.0 or 1.5 seconds. */
    public float warnDistance() { return speed() * (difficulty == 0 ? 2.6f : difficulty == 1 ? 2.0f : 1.5f); }

    public void move(int dir) { lane = Math.max(0, Math.min(2, lane + dir)); }
    public void jump() { if (jumpT <= 0) { jumpT = 0.9f; duckT = 0; jumps++; } }
    public void duck() { duckT = 0.9f; jumpT = 0; }

    public boolean revive() {
        if (!dead || coins < CONTINUE_PRICE) return false;
        coins -= CONTINUE_PRICE; lives = 1; dead = false; safeT = 3;
        return true;
    }

    public void update(float dt) {
        if (dead || finished) return;
        float step = speed() * dt;
        distance += step;
        jumpT -= dt; duckT -= dt; roofT -= dt; safeT -= dt; guardT -= dt;
        for (int p = 0; p < power.length; p++) {
            if (power[p] > 0) {
                power[p] -= dt;
                if (power[p] <= 0) { power[p] = 0; if (p == FLY) safeT = 1.5f; out.powerEnd(p); }
            }
        }
        nextRow -= step;
        if (nextRow <= 0) spawn();
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            it.z -= step;
            if (!it.warned && it.z <= warnDistance()) { it.warned = true; out.warn(it); }
            if (!it.done && it.z <= 0) { it.done = true; reach(it); }
            if (dead) return;
        }
        for (int i = items.size() - 1; i >= 0; i--) if (items.get(i).z < -4) items.remove(i);
        if (!endless && distance >= goalDistance() && coins >= goalCoins()) { finished = true; out.levelDone(); }
    }

    private void spawn() {
        rows++;
        // Rows are at least one jump apart, so every obstacle can be avoided.
        nextRow = speed() * (difficulty == 0 ? 2.8f : difficulty == 1 ? 2.2f : 1.7f);
        float z = Math.max(warnDistance() + 3, 40);
        int l = rnd.nextInt(3);
        items.add(new Item(rnd.nextInt(Math.min(4, 2 + level / 2 + 1)), l, z));
        int other = (l + 1 + rnd.nextInt(2)) % 3;
        if (rows % 9 == 0) {
            Item p = new Item(POWER, other, z); p.power = rnd.nextInt(6); items.add(p);
        } else {
            int r = rnd.nextInt(10);
            items.add(new Item(r < 7 ? COIN : r == 7 ? NON : r == 8 ? MELON : SOMSA, other, z));
        }
    }

    private void reach(Item it) {
        boolean same = it.lane == lane;
        if (it.type >= COIN) {
            if (!same && !(power[MAGNET] > 0 && it.type != POWER)) return;
            int mult = power[DOUBLE] > 0 ? 2 : 1;
            if (it.type == POWER) power[it.power] = it.power == SHIELD ? 20 : 8;
            else {
                int value = it.type == COIN ? 1 : 3;
                coins += value * mult; score += value * 10 * mult;
            }
            out.collected(it);
            return;
        }
        if (!same) return;
        if (power[FLY] > 0 || power[IMMORTAL] > 0 || power[SPEED] > 0 || safeT > 0 || roofT > 0) return;
        if (it.type == LOW && jumpT > 0) return;
        if (it.type == HIGH && duckT > 0) return;
        if (it.type == BUS && jumpT > 0) { roofT = 3; coins += 5; score += 50; out.onRoof(); return; }
        if (power[SHIELD] > 0) { power[SHIELD] = 0; safeT = 1; out.shieldUsed(); return; }
        boolean caught = guardT > 0;
        if (caught) coins = Math.max(0, coins - 10);
        lives--; guardT = 10; safeT = 1.5f;
        out.crash(lives, caught);
        if (lives <= 0) { dead = true; out.over(); }
    }

    public int total() { return score + (int) distance; }
}
