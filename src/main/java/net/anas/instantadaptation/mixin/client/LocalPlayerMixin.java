package net.anas.instantadaptation.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.instantadaptation.InstantAdaptation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @ModifyReturnValue(method = "getWaterVision", at = @At("RETURN"))
    private float instantadaptation$seeUnderWater(float vision) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        return player.isEyeInFluid(FluidTags.WATER) ? Math.max(vision, InstantAdaptation.habit(player, InstantAdaptation.WATER)) : vision;
    }
}
