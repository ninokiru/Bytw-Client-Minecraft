/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public class Category {
    public final String name;
    public final Supplier<ItemStack> icon;
    private final int nameHash;

    public Category(String name, @Nullable Supplier<ItemStack> icon) {
        this.name = name;
        this.nameHash = name.hashCode();
        this.icon = icon == null ? () -> ItemStack.EMPTY : icon;
    }

    public Category(String name) {
        this(name, null);
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    @SuppressWarnings({"ReferenceEquality", "EqualsGetClass"}) // Registry singletons / value-based equals: identity or instanceof-safe comparison is intentional here
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Category category = (Category) o;
        return nameHash == category.nameHash;
    }

    @Override
    public int hashCode() {
        return nameHash;
    }
}
