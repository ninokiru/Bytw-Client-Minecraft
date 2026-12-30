/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import net.minecraft.world.entity.Entity;
import net.minecraft.commands.arguments.DoubleArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;

public class VClipCommand extends Command {
    public VClipCommand() {
        super("vclip", "Lets you clip through blocks vertically.");
    }

    @Override
    public void build(LiteralArgumentBuilder<SuggestionContext> builder) {
        builder.then(argument("blocks", DoubleArgument.doubleArg()).executes(context -> {

            double blocks = context.getArgument("blocks", Double.class);

            // Implementation of "PaperClip" aka "TPX" aka "VaultClip" into vclip
            // Allows you to teleport up to 200 blocks in one go (as you can send 20 move packets per tick)
            // Paper allows you to teleport 10 blocks for each move packet you send in that tick
            // Video explanation by LiveOverflow: https://www.youtube.com/watch?v=3HSnDsfkJT8
            int packetsRequired = (int) Math.ceil(Math.abs(blocks / 10));

            if (packetsRequired > 20) {
                // Wouldn't work on paper anyway.
                // Some servers don't have a vertical limit, so if it is more than 200 blocks, just use a "normal" tp
                // This makes it, so you don't get kicked for sending too many packets
                packetsRequired = 1;
            }

            if (player().isPassenger()) {
                // Vehicle version
                // For each 10 blocks, send a vehicle move packet with no delta
                Entity vehicle = player().getVehicle();
                if (vehicle != null) {
                    for (int packetNumber = 0; packetNumber < (packetsRequired - 1); packetNumber++) {
                        player().connection.send(ServerboundMoveVehiclePacket.fromEntity(vehicle));
                    }
                    // Now send the final vehicle move packet
                    vehicle.setPos(vehicle.getX(), vehicle.getY() + blocks, vehicle.getZ());
                    player().connection.send(ServerboundMoveVehiclePacket.fromEntity(vehicle));
                }
            } else {
                // No vehicle version
                // For each 10 blocks, send a player move packet with no delta
                for (int packetNumber = 0; packetNumber < (packetsRequired - 1); packetNumber++) {
                    player().connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, player().horizontalCollision));
                }
                // Now send the final player move packet
                player().connection.send(new ServerboundMovePlayerPacket.Pos(player().getX(), player().getY() + blocks, player().getZ(), true, player().horizontalCollision));
                player().setPos(player().getX(), player().getY() + blocks, player().getZ());
            }

            return SINGLE_SUCCESS;
        }));
    }
}
