/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.events.render;


import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.InteractionHand;

@SuppressWarnings("NullAway") // Fields are assigned in the static get() factory before the event is posted
public class ArmRenderEvent {
    public static ArmRenderEvent INSTANCE = new ArmRenderEvent();

    public PoseStack matrix;
    public InteractionHand hand;

    public static ArmRenderEvent get(InteractionHand hand, PoseStack matrices) {
        INSTANCE.matrix = matrices;
        INSTANCE.hand = hand;

        return INSTANCE;
    }
}
