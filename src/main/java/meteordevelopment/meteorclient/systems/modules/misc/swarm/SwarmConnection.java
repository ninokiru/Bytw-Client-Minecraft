/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.misc.swarm;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class SwarmConnection extends Thread {
    public final Socket socket;
    private final BlockingQueue<String> messagesToSend = new LinkedBlockingQueue<>();

    public SwarmConnection(Socket socket) {
        this.socket = socket;
        start();
    }

    public void sendMessage(String message) {
        messagesToSend.offer(message);
    }

    @Override
    public void run() {
        MeteorClient.mc.execute(() -> ChatUtils.infoPrefix("Swarm", "New worker connected on %s.", getIp(socket.getInetAddress().getHostAddress())));

        try {
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());

            try {
                // take() blocks until a message is available, so this thread does not burn CPU
                while (!isInterrupted()) {
                    String message = messagesToSend.take();

                    try {
                        out.writeUTF(message);
                        out.flush();
                    } catch (Exception e) {
                        MeteorClient.mc.execute(() -> ChatUtils.errorPrefix("Swarm", "Encountered error when sending command."));
                        MeteorClient.LOG.error("Swarm error", e);
                    }
                }
            } catch (InterruptedException _) {
                // Interrupted while waiting for messages, connection is closing
            }

            try {
                out.close();
            } catch (IOException _) {
                // Socket already closed on disconnect
            }
        } catch (IOException e) {
            MeteorClient.mc.execute(() -> ChatUtils.infoPrefix("Swarm", "Error creating a connection with %s.", getIp(socket.getInetAddress().getHostAddress())));
            MeteorClient.LOG.error("Swarm error", e);
        }
    }

    public void disconnect() {
        interrupt();

        try {
            socket.close();
        } catch (IOException e) {
            MeteorClient.LOG.error("Swarm error", e);
        }

        MeteorClient.mc.execute(() -> ChatUtils.infoPrefix("Swarm", "Worker disconnected on ip: %s.", socket.getInetAddress().getHostAddress()));
    }

    public String getConnection() {
        return getIp(socket.getInetAddress().getHostAddress()) + ":" + socket.getPort();
    }

    private String getIp(String ip) {
        return ip.equals("127.0.0.1") ? "localhost" : ip;
    }
}
