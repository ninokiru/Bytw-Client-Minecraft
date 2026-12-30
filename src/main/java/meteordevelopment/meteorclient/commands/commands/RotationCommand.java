/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import net.minecraft.commands.arguments.FloatArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.commands.arguments.DirectionArgumentType;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

public class RotationCommand extends Command {
    public RotationCommand() {
        super("rotation", "Modifies your rotation.");
    }

    @Override
    public void build(LiteralArgumentBuilder<SuggestionContext> builder) {
        builder
            .then(literal("set")
                .then(argument("direction", DirectionArgumentType.create())
                    .executes(context -> {
                        player().setXRot(context.getArgument("direction", Direction.class).getUnitVec3i().getY() * -90);
                        player().setYRot(context.getArgument("direction", Direction.class).toYRot());

                        return SINGLE_SUCCESS;
                    }))
                .then(argument("pitch", FloatArgument.floatArg(-90, 90))
                    .executes(context -> {
                        player().setXRot(context.getArgument("pitch", Float.class));

                        return SINGLE_SUCCESS;
                    })
                    .then(argument("yaw", FloatArgument.floatArg(-180, 180))
                        .executes(context -> {
                            player().setXRot(context.getArgument("pitch", Float.class));
                            player().setYRot(context.getArgument("yaw", Float.class));

                            return SINGLE_SUCCESS;
                        })
                    )
                )
            )
            .then(literal("add")
                .then(argument("pitch", FloatArgument.floatArg(-90, 90))
                    .executes(context -> {
                        float pitch = player().getXRot() + context.getArgument("pitch", Float.class);
                        player().setXRot(pitch >= 0 ? Math.min(pitch, 90) : Math.max(pitch, -90));

                        return SINGLE_SUCCESS;
                    })
                    .then(argument("yaw", FloatArgument.floatArg(-180, 180))
                        .executes(context -> {
                            float pitch = player().getXRot() + context.getArgument("pitch", Float.class);
                            player().setXRot(pitch >= 0 ? Math.min(pitch, 90) : Math.max(pitch, -90));

                            float yaw = player().getYRot() + context.getArgument("yaw", Float.class);
                            player().setYRot(Mth.wrapDegrees(yaw));

                            return SINGLE_SUCCESS;
                        })
                    )
                )
            );
    }
}
