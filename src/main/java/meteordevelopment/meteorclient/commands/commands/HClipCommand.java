/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import net.minecraft.commands.arguments.DoubleArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class HClipCommand extends Command {
    public HClipCommand() {
        super("hclip", "Lets you clip through blocks horizontally.");
    }

    @Override
    public void build(LiteralArgumentBuilder<SuggestionContext> builder) {
        builder.then(argument("blocks", DoubleArgument.doubleArg()).executes(context -> {
            double blocks = context.getArgument("blocks", Double.class);
            Vec3 forward = Vec3.directionFromRotation(0, player().getYRot()).normalize();

            if (player().isPassenger()) {
                Entity vehicle = player().getVehicle();
                if (vehicle != null) vehicle.setPos(vehicle.getX() + forward.x * blocks, vehicle.getY(), vehicle.getZ() + forward.z * blocks);
            }

            player().setPos(player().getX() + forward.x * blocks, player().getY(), player().getZ() + forward.z * blocks);

            return SINGLE_SUCCESS;
        }));
    }
}
