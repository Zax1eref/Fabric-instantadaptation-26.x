package net.anas.instantadaptation.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.instantadaptation.InstantAdaptation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Shadow
    protected abstract int increaseAirSupply(int air);

    @ModifyReturnValue(method = "canBeAffected", at = @At("RETURN"))
    private boolean instantadaptation$badEffectsComeOnce(boolean affected, MobEffectInstance effect) {
        return affected && !InstantAdaptation.usedTo(self(), effect.getDescriptionId());
    }

    @ModifyReturnValue(method = "decreaseAirSupply", at = @At("RETURN"))
    private int instantadaptation$breatheWater(int left, int air) {
        return InstantAdaptation.swims(self()) ? increaseAirSupply(air) : left;
    }

    @ModifyReturnValue(method = "canFreeze", at = @At("RETURN"))
    private boolean instantadaptation$neverFreeze(boolean freezes) {
        return freezes && !InstantAdaptation.usedTo(self(), InstantAdaptation.POWDER_SNOW);
    }

    /** Lava then carries the body like water does. */
    @ModifyExpressionValue(method = "travelInFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z"))
    private boolean instantadaptation$swimInLava(boolean water) {
        return water || InstantAdaptation.swims(self());
    }

    @ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
    private float instantadaptation$knowTheMonster(float damage, DamageSource source, float before) {
        return InstantAdaptation.strike(self(), source, damage);
    }

    @Unique
    private LivingEntity self() {
        return (LivingEntity) (Object) this;
    }
}
