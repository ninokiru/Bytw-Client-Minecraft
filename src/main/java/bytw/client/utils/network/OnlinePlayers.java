/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.utils.network;

public class OnlinePlayers {
    private static long lastPingTime;

    private OnlinePlayers() {
    }

    public static void update() {
        long time = System.currentTimeMillis();

        if (time - lastPingTime > 5 * 60 * 1000) {
            BytwExecutor.execute(() -> Http.post("https://github.com/ninokiru/Bytw-Client-Minecraft/api/online/ping").ignoreExceptions().send());

            lastPingTime = time;
        }
    }

    public static void leave() {
        BytwExecutor.execute(() -> Http.post("https://github.com/ninokiru/Bytw-Client-Minecraft/api/online/leave").ignoreExceptions().send());
    }
}
