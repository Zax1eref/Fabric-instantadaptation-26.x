package net.anas.instantadaptation.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;

public class InstantAdaptationTest {
    @GameTest
    public void everythingHurtsOnce(GameTestHelper helper) {
        ServerPlayer player = ready(helper.makeMockServerPlayerInLevel());
        LivingEntity zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
        LivingEntity spider = helper.spawn(EntityTypes.SPIDER, new BlockPos(1, 2, 1));
        hit(helper, player, player.damageSources().mobAttack(zombie), true);
        hit(helper, player, player.damageSources().mobAttack(zombie), false);
        hit(helper, player, player.damageSources().mobAttack(spider), false);
        hit(helper, player, player.damageSources().fall(), true);
        hit(helper, player, player.damageSources().fall(), false);
        // others do not adapt
        hit(helper, zombie, player.damageSources().fall(), true);
        hit(helper, zombie, player.damageSources().fall(), true);

        // what is new does not kill
        player.damageCooldownTime = 0;
        player.hurtServer(helper.getLevel(), player.damageSources().lava(), 1000);
        equal(helper, player.getHealth(), 1F);
        player.hurtTime = 0;
        hit(helper, player, player.damageSources().lava(), false);
        // the void and /kill do, every time, and death takes nothing
        player.hurtServer(helper.getLevel(), player.damageSources().fellOutOfWorld(), 1000);
        equal(helper, player.isDeadOrDying(), true);
        player = respawn(player);
        hit(helper, player, player.damageSources().lava(), false);
        hit(helper, player, player.damageSources().cactus(), true);
        hit(helper, player, player.damageSources().fall(), false);
        player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
        player = respawn(player);
        hit(helper, player, player.damageSources().genericKill(), true);
        done(helper, player);
    }

    @GameTest(maxTicks = 300)
    public void hungerHurtsForAMoment(GameTestHelper helper) {
        ServerPlayer player = ready(helper.makeMockServerPlayerInLevel());
        player.getFoodData().setFoodLevel(7);
        player.getFoodData().setSaturation(0);
        // nobody plays this player, so nothing else calls these two
        helper.onEachTick(() -> {
            player.damageCooldownTime = Math.max(0, player.damageCooldownTime - 1);
            player.getFoodData().tick(player);
        });
        float[] least = {20};
        helper.onEachTick(() -> least[0] = Math.min(least[0], player.getHealth()));
        helper.runAfterDelay(110, () -> {
            equal(helper, least[0], 15F);
            player.setHealth(10);
            player.getFoodData().addExhaustion(40);
        });
        helper.runAfterDelay(250, () -> {
            equal(helper, least[0] >= 10, true); // it may heal in the same tick
            equal(helper, player.getHealth(), 20F);
            equal(helper, player.getFoodData().getFoodLevel(), 7);
            equal(helper, player.getFoodData().getSaturationLevel() > 0, true);
            equal(helper, player.getFoodData().hasEnoughFood(), true);
            // food still fills the bar, and it stays full
            player.getFoodData().eat(20, 1);
            player.getFoodData().addExhaustion(40);
        });
        helper.runAfterDelay(280, () -> {
            equal(helper, player.getFoodData().getFoodLevel(), 20);
            done(helper, player);
        });
    }

    @GameTest(maxTicks = 200)
    public void badEffectsComeOnce(GameTestHelper helper) {
        ServerPlayer player = ready(helper.makeMockServerPlayerInLevel());
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, MobEffectInstance.INFINITE_DURATION));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, MobEffectInstance.INFINITE_DURATION));
        helper.runAfterDelay(40, () -> equal(helper, player.hasEffect(MobEffects.SLOWNESS), true));
        helper.runAfterDelay(80, () -> {
            equal(helper, player.hasEffect(MobEffects.SLOWNESS), false);
            equal(helper, player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100)), false);
            equal(helper, player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100)), true);
            equal(helper, player.hasEffect(MobEffects.SPEED), true);
            equal(helper, player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1)), true);
            done(helper, player);
        });
    }

    @GameTest(maxTicks = 200)
    public void hollowStarInfectsOnce(GameTestHelper helper) throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("hollowstar")) {
            helper.succeed();
            return;
        }
        Method infection = Class.forName("net.anas.hollowstar.infection.PlayerInfection").getMethod("get", Player.class);
        ServerPlayer mock = ready(helper.makeMockServerPlayerInLevel());
        mock.hurtServer(helper.getLevel(), mock.damageSources().genericKill(), Float.MAX_VALUE);
        ServerPlayer player = respawn(mock); // a mock always says that it is in creative mode, where nobody gets infected
        player.setGameMode(GameType.SURVIVAL);
        Entity larva = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("hollowstar:larva")).create(helper.getLevel(), EntitySpawnReason.COMMAND);
        hit(helper, player, player.damageSources().source(DamageTypes.MOB_ATTACK, larva), true);
        helper.runAfterDelay(40, () -> equal(helper, infected(infection, player), true));
        helper.runAfterDelay(80, () -> {
            equal(helper, infected(infection, player), false);
            hit(helper, player, player.damageSources().source(DamageTypes.STING, larva), true);
            equal(helper, infected(infection, player), false);
            done(helper, player);
        });
    }

    private static boolean infected(Method infection, ServerPlayer player) {
        try {
            return (float) infection.invoke(null, player) > 0;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @GameTest(maxTicks = 200)
    public void waterBecomesLikeLand(GameTestHelper helper) {
        ServerPlayer player = ready(helper.makeMockServerPlayerInLevel());
        BlockPos.betweenClosed(0, 1, 0, 4, 5, 4).forEach(pos -> helper.setBlock(pos, Blocks.GLASS));
        BlockPos.betweenClosed(1, 2, 1, 3, 4, 3).forEach(pos -> helper.setBlock(pos, Blocks.WATER));
        Vec3 middle = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
        player.snapTo(middle.x, middle.y, middle.z);
        player.setAirSupply(100);
        helper.onEachTick(player::doTick);
        helper.runAfterDelay(40, () -> {
            equal(helper, player.getAirSupply() < 100, true);
            equal(helper, player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY), 0.0);
        });
        helper.runAfterDelay(150, () -> {
            equal(helper, player.getAirSupply(), player.getMaxAirSupply());
            equal(helper, player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY), 1.0);
            done(helper, player);
        });
    }

    @GameTest
    public void monstersAreStudied(GameTestHelper helper) {
        ServerPlayer player = ready(helper.makeMockServerPlayerInLevel());
        equal(helper, blows(helper, player, EntityTypes.ZOMBIE), 4);
        equal(helper, blows(helper, player, EntityTypes.ZOMBIE), 3);
        equal(helper, blows(helper, player, EntityTypes.WARDEN), 11);
        equal(helper, blows(helper, player, EntityTypes.WARDEN), 10);
        // nobody else
        equal(helper, blows(helper, player, EntityTypes.COW), 10);
        equal(helper, blows(helper, player, EntityTypes.COW), 10);
        done(helper, player);
    }

    /** So many weak hits it takes to kill one. */
    private static int blows(GameTestHelper helper, ServerPlayer player, EntityType<? extends LivingEntity> type) {
        LivingEntity target = helper.spawn(type, new BlockPos(1, 2, 1));
        target.getAttribute(Attributes.ARMOR).setBaseValue(0);
        int blows = 0;
        for (; target.isAlive() && blows < 50; blows++) {
            target.damageCooldownTime = 0;
            target.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 1);
        }
        return blows;
    }

    /** A new player cannot be hurt before the client says that it has loaded the world. */
    private static ServerPlayer ready(ServerPlayer player) {
        player.getAbilities().invulnerable = false;
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return player;
    }

    /** The button on the death screen. */
    private static ServerPlayer respawn(ServerPlayer dead) {
        dead.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        return ready(dead.connection.player);
    }

    private static void hit(GameTestHelper helper, LivingEntity who, DamageSource source, boolean hurts) {
        who.setHealth(who.getMaxHealth());
        who.damageCooldownTime = 0;
        boolean hit = who.hurtServer(helper.getLevel(), source, 4);
        String text = source.getMsgId() + " on " + who.getPlainTextName() + ": hit %s, wounded %s, flinches %s";
        equal(helper, text.formatted(hit, who.getHealth() < who.getMaxHealth(), who.hurtTime > 0), text.formatted(hurts, hurts, hurts));
        who.hurtTime = 0;
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    private static void equal(GameTestHelper helper, Object found, Object wanted) {
        if (!found.equals(wanted)) {
            throw helper.assertionException(Component.literal("found " + found + ", wanted " + wanted));
        }
    }
}
