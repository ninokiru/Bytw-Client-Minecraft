/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.events.entity;

import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

@SuppressWarnings("NullAway") // Fields are assigned in the static get() factory before the event is posted
public class BoatMoveEvent {
    private static final BoatMoveEvent INSTANCE = new BoatMoveEvent();

    public AbstractBoat boat;

    public static BoatMoveEvent get(AbstractBoat entity) {
        INSTANCE.boat = entity;
        return INSTANCE;
    }
}
