/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.settings;

import org.jspecify.annotations.Nullable;

import meteordevelopment.meteorclient.gui.utils.CharFilter;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import net.minecraft.nbt.CompoundTag;

import java.util.function.Consumer;

public class StringSetting extends Setting<String> {
    public final @Nullable String placeholder;
    public final @Nullable Class<? extends WTextBox.Renderer> renderer;
    public final @Nullable CharFilter filter;
    public final boolean wide;

    public StringSetting(String name, String description, String defaultValue, @Nullable Consumer<String> onChanged, @Nullable Consumer<Setting<String>> onModuleActivated, @Nullable IVisible visible, @Nullable String placeholder, @Nullable Class<? extends WTextBox.Renderer> renderer, @Nullable CharFilter filter, boolean wide) {
        super(name, description, defaultValue, onChanged, onModuleActivated, visible);

        this.placeholder = placeholder;
        this.renderer = renderer;
        this.filter = filter;
        this.wide = wide;
    }

    @Override
    protected String parseImpl(String str) {
        return str;
    }

    @Override
    protected boolean isValueValid(String value) {
        if (filter == null) return true;
        for (int i = 0; i < value.length(); i++) {
            if (!filter.filter(value, value.charAt(i))) return false;
        }
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("value", get());

        return tag;
    }

    @Override
    public String load(CompoundTag tag) {
        set(tag.getStringOr("value", ""));

        return get();
    }

    public static class Builder extends SettingBuilder<Builder, String, StringSetting> {
        private String placeholder;
        private @Nullable Class<? extends WTextBox.Renderer> renderer;
        private @Nullable CharFilter filter;
        private boolean wide;

        public Builder() {
            super("");
        }

        public Builder placeholder(String placeholder) {
            this.placeholder = placeholder;
            return this;
        }

        public Builder renderer(Class<? extends WTextBox.Renderer> renderer) {
            this.renderer = renderer;
            return this;
        }

        public Builder filter(CharFilter filter) {
            this.filter = filter;
            return this;
        }

        public Builder wide() {
            wide = true;
            return this;
        }

        @Override
        public StringSetting build() {
            return new StringSetting(name, description, defaultValue, onChanged, onModuleActivated, visible, placeholder, renderer, filter, wide);
        }
    }
}
