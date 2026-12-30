/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.misc.swarm;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.world.level.block.Block;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.Socket;

public class SwarmWorker extends Thread {
    private Socket socket;
    public Block target;

    public SwarmWorker(String ip, int port) {
        try {
            socket = new Socket(ip, port);
        } catch (Exception e) {
            socket = null;
            ChatUtils.warningPrefix("Swarm", "Server not found at %s on port %s.", ip, port);
            MeteorClient.LOG.error("Swarm error", e);
        }

        if (socket != null) start();
    }

    @Override
    public void run() {
        MeteorClient.mc.execute(() -> ChatUtils.infoPrefix("Swarm", "Connected to Swarm host on at %s on port %s.", getIp(socket.getInetAddress().getHostAddress()), socket.getPort()));

        try {
            DataInputStream in = new DataInputStream(socket.getInputStream());

            while (!isInterrupted()) {
                String read = in.readUTF();

                if (read.startsWith("swarm")) {
                    // Commands touch the world/chat and must run on the game thread
                    MeteorClient.mc.execute(() -> {
                        ChatUtils.infoPrefix("Swarm", "Received command: (highlight)%s", read);

                        try {
                            Commands.dispatch(read);
                        } catch (Exception e) {
                            ChatUtils.error("Error fetching command.");
                            MeteorClient.LOG.error("Swarm error", e);
                        }
                    });
                }
            }

            in.close();
        } catch (IOException e) {
            if (isInterrupted()) return; // Socket closed while disconnecting, expected

            MeteorClient.mc.execute(() -> ChatUtils.errorPrefix("Swarm", "Error in connection to host."));
            MeteorClient.LOG.error("Swarm error", e);
            disconnect();
        }
    }

    public void disconnect() {
        if (socket == null) return;

        interrupt();

        try {
            socket.close();
        } catch (IOException e) {
            MeteorClient.LOG.error("Swarm error", e);
        }

        MeteorClient.mc.execute(() -> {
            PathManagers.get().stop();

            ChatUtils.infoPrefix("Swarm", "Disconnected from host.");
        });
    }

    public void tick() {
        if (target == null) return;

        PathManagers.get().stop();
        PathManagers.get().mine(target);

        target = null;
    }

    public String getConnection() {
        return getIp(socket.getInetAddress().getHostAddress()) + ":" + socket.getPort();
    }

    private String getIp(String ip) {
        return ip.equals("127.0.0.1") ? "localhost" : ip;
    }
}
