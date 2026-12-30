package net.anas.instantadaptation.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.instantadaptation.InstantAdaptation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hollow Star counts its infection by itself, so the rule for bad effects does not reach it. Without that mod this does nothing. */
@Pseudo
@Mixin(targets = "net.anas.hollowstar.infection.PlayerInfection")
abstract class HollowStarMixin {
    @Shadow
    public static float get(Player player) {
        throw new AssertionError();
    }

    @Shadow
    public static boolean cure(ServerPlayer player) {
        throw new AssertionError();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private static void instantadaptation$infectionComesOnce(ServerPlayer player, CallbackInfo info) {
        if (get(player) > 0) {
            InstantAdaptation.meet(player, InstantAdaptation.INFECTION, InstantAdaptation.MOMENT);
            if (InstantAdaptation.usedTo(player, InstantAdaptation.INFECTION)) {
                cure(player);
            }
        }
    }

    @ModifyReturnValue(method = "immune", at = @At("RETURN"))
    private static boolean instantadaptation$keepItOut(boolean immune, Player player) {
        return immune || InstantAdaptation.usedTo(player, InstantAdaptation.INFECTION);
    }
}
