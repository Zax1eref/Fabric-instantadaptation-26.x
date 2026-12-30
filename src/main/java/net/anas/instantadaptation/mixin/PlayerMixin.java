package net.anas.instantadaptation.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.instantadaptation.InstantAdaptation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerMixin {
    /** Cobwebs, powder snow and berry bushes. */
    @Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
    private void instantadaptation$nothingHoldsTwice(BlockState state, Vec3 speed, CallbackInfo info) {
        String block = state.getBlock().getDescriptionId();
        if (InstantAdaptation.usedTo((Player) (Object) this, block)) {
            info.cancel();
        } else if ((Object) this instanceof ServerPlayer player) {
            InstantAdaptation.meet(player, block, InstantAdaptation.MOMENT);
        }
    }

    @ModifyReturnValue(method = "isPushedByFluid", at = @At("RETURN"))
    private boolean instantadaptation$standInTheCurrent(boolean pushed) {
        return pushed && !InstantAdaptation.swims((Player) (Object) this);
    }
}
