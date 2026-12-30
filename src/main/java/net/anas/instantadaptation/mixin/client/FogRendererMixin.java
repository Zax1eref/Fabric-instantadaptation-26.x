package net.anas.instantadaptation.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.instantadaptation.InstantAdaptation;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    /** The view clears up while the body gets used to what it is in. */
    @ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
    private FogData instantadaptation$seeThrough(FogData fog, Camera camera) {
        float clear = switch (camera.getFluidInCamera()) {
            case WATER -> InstantAdaptation.habit(camera.entity(), InstantAdaptation.WATER);
            case LAVA -> InstantAdaptation.habit(camera.entity(), InstantAdaptation.LAVA);
            case POWDER_SNOW -> InstantAdaptation.habit(camera.entity(), InstantAdaptation.POWDER_SNOW);
            default -> 0;
        };
        fog.environmentalEnd = Mth.lerp(clear, fog.environmentalEnd, fog.renderDistanceEnd);
        fog.skyEnd = Mth.lerp(clear, fog.skyEnd, fog.renderDistanceEnd);
        fog.cloudEnd = Mth.lerp(clear, fog.cloudEnd, fog.renderDistanceEnd);
        return fog;
    }
}
