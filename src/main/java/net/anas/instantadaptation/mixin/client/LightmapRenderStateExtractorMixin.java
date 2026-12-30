package net.anas.instantadaptation.mixin.client;

import net.anas.instantadaptation.InstantAdaptation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
abstract class LightmapRenderStateExtractorMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    /** The eyes get used to the dark. */
    @Inject(method = "extract", at = @At("TAIL"))
    private void instantadaptation$seeInTheDark(LightmapRenderState light, float partialTicks, CallbackInfo info) {
        if (minecraft.player != null) {
            light.nightVisionEffectIntensity = Math.max(light.nightVisionEffectIntensity, InstantAdaptation.habit(minecraft.player, InstantAdaptation.DARK));
        }
    }
}
