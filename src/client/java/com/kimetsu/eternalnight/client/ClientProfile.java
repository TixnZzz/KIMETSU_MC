package com.kimetsu.eternalnight.client;

import com.kimetsu.eternalnight.progression.ProfileSyncPayload;

/** Client copy of the player's own character sheet, display only. */
public final class ClientProfile {

    private static ProfileSyncPayload current = ProfileSyncPayload.NONE;
    private static boolean received;

    private ClientProfile() {
    }

    public static void update(ProfileSyncPayload payload) {
        current = payload;
        received = true;
    }

    public static void clear() {
        current = ProfileSyncPayload.NONE;
        received = false;
    }

    public static ProfileSyncPayload get() {
        return current;
    }

    /** False until the server answered at least once this session. */
    public static boolean received() {
        return received;
    }
}
