package net.anas.instantadaptation.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.anas.instantadaptation.InstantAdaptation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelExtractor.class)
abstract class LevelExtractorMixin {
    @ModifyExpressionValue(method = "extractPlayerState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
    private boolean instantadaptation$noFlamesInTheEyes(boolean burns) {
        return burns && !InstantAdaptation.usedTo(Minecraft.getInstance().player, InstantAdaptation.FIRE);
    }
}
