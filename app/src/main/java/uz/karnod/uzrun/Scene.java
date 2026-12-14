package uz.karnod.uzrun;

/** A copy of what must be drawn, so the drawing thread never touches the live game. */
public class Scene {
    int level, skin, count;
    boolean contrast, shield, roof;
    float distance, x, lift, squash, guard, time;
    float[] items = new float[0]; // type, lane, distance ahead
}
