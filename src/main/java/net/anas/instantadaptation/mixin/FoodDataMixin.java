package net.anas.instantadaptation.mixin;

import net.anas.instantadaptation.InstantAdaptation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodData.class)
abstract class FoodDataMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void instantadaptation$neverHungry(ServerPlayer player, CallbackInfo info) {
        if (InstantAdaptation.digest(player, (FoodData) (Object) this)) {
            info.cancel();
        }
    }
}
