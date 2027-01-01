/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.services.ProfileResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ResourceLoadStateTracker;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.server.Services;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.concurrent.CompletableFuture;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Accessor("fps")
    static int bytw$getFps() {
        return 0;
    }

    @Mutable
    @Accessor("user")
    void bytw$setUser(User session);

    @Accessor("reloadStateTracker")
    ResourceLoadStateTracker bytw$getReloadStateTracker();

    @Accessor("missTime")
    int bytw$getMissTime();

    @Accessor("missTime")
    void bytw$setMissTime(int attackCooldown);

    @Invoker("startAttack")
    boolean bytw$leftClick();

    @Mutable
    @Accessor("profileKeyPairManager")
    void bytw$setProfileKeyPairManager(ProfileKeyPairManager keys);

    @Mutable
    @Accessor("userApiService")
    void bytw$setUserApiService(UserApiService apiService);

    @Mutable
    @Accessor("skinManager")
    void bytw$setSkinManager(SkinManager skinProvider);

    @Mutable
    @Accessor("playerSocialManager")
    void bytw$setPlayerSocialManager(PlayerSocialManager socialInteractionsManager);

    @Mutable
    @Accessor("reportingContext")
    void bytw$setReportingContext(ReportingContext abuseReportContext);

    @Mutable
    @Accessor("profileFuture")
    void bytw$setProfileFuture(CompletableFuture<ProfileResult> future);

    @Mutable
    @Accessor("services")
    void bytw$setServices(Services apiServices);

    @Invoker("handleKeybinds")
    void bytw$handleInputEvents();
}
