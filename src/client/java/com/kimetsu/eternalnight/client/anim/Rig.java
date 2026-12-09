package com.kimetsu.eternalnight.client.anim;

/**
 * Bone slots of the player rig. The first six are real model parts; the rest
 * are virtual bones that exist only in Blockbench and are applied here:
 *
 * <ul>
 *   <li>{@code torso}: turns the upper body (body, head, both arms) around
 *       the waist, pivot (0, 12, 0) in Blockbench.</li>
 *   <li>{@code root}: turns and moves the whole character (legs too) around
 *       the same waist point. Used for flips, spins and leaps.</li>
 *   <li>{@code right_wrist} / {@code left_wrist}: turn the held item about the
 *       hand, in the arm's own space (Minecraft has no wrist; see
 *       {@code ItemInHandLayerAnimMixin}). Lets a sword point and turn its
 *       edge independently of the arm.</li>
 * </ul>
 */
public final class Rig {

    public static final int HEAD = 0;
    public static final int BODY = 1;
    public static final int RIGHT_ARM = 2;
    public static final int LEFT_ARM = 3;
    public static final int RIGHT_LEG = 4;
    public static final int LEFT_LEG = 5;
    public static final int TORSO = 6;
    public static final int ROOT = 7;
    public static final int RIGHT_WRIST = 8;
    public static final int LEFT_WRIST = 9;
    public static final int COUNT = 10;

    /** Waist height in model space (pixels below the neck). */
    public static final float WAIST_Y = 12.0F;

    private static final String[] NAMES = {
            "head", "body", "right_arm", "left_arm", "right_leg", "left_leg", "torso", "root",
            "right_wrist", "left_wrist"
    };

    private Rig() {
    }

    /** Slot of a Blockbench bone name, or -1 if the player rig does not use it. */
    public static int slot(String name) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    public static String name(int slot) {
        return NAMES[slot];
    }

    /** The same slot on the other side (arms, wrists and legs swap; others stay). */
    public static int mirror(int slot) {
        return switch (slot) {
            case RIGHT_ARM -> LEFT_ARM;
            case LEFT_ARM -> RIGHT_ARM;
            case RIGHT_LEG -> LEFT_LEG;
            case LEFT_LEG -> RIGHT_LEG;
            case RIGHT_WRIST -> LEFT_WRIST;
            case LEFT_WRIST -> RIGHT_WRIST;
            default -> slot;
        };
    }
}
