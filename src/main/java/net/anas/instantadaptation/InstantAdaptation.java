package net.anas.instantadaptation;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Whatever hurts or hinders a player does so once. Nothing on the screen says so. */
public final class InstantAdaptation implements ModInitializer {
    /** Hunger begins here. It is the lowest food level at which the game still lets a player sprint. */
    private static final int HUNGRY = 7;
    /** So many times it hurts, once a second, before the body needs no food any more. */
    private static final int PANGS = 5;
    /** The body needs so many ticks to get used to bad effects and to its surroundings. */
    public static final int MOMENT = 60;
    /** Nights are this dark on the surface. */
    private static final int DARKNESS = 4;
    /** Monsters with more health than this count as bosses. */
    private static final int BOSS = 100;

    public static final String WATER = "water", LAVA = "lava", FIRE = "fire", DARK = "dark", SLOW_GROUND = "slow ground", INFECTION = "infection";
    public static final String POWDER_SNOW = "block.minecraft.powder_snow";

    /** The damage types that have already hurt. */
    private static final AttachmentType<Set<ResourceKey<DamageType>>> KNOWN = AttachmentRegistry.create(id("known"), builder -> builder
            .persistent(ResourceKey.codec(Registries.DAMAGE_TYPE).listOf().xmap(Set::copyOf, List::copyOf)).copyOnDeath());
    /** How often hunger has hurt. */
    private static final AttachmentType<Integer> STARVED = AttachmentRegistry.create(id("starved"), builder -> builder.persistent(Codec.INT).copyOnDeath());

    /**
     * The game time from which on the body is used to something: one of the names above, or the translation key of an effect,
     * of a block that holds players back, or of a monster. The client needs it because it moves the player and draws the view.
     */
    private static final AttachmentType<Map<String, Long>> USED_TO = AttachmentRegistry.create(id("used_to"), builder -> builder
            .persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).copyOnDeath()
            .syncWith(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_LONG), AttachmentSyncPredicate.targetOnly()));

    @Override
    public void onInitialize() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, damage) ->
                !source.typeHolder().unwrapKey().map(entity.getAttachedOrElse(KNOWN, Set.of())::contains).orElse(false));
        // what is new to the body never kills
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, damage) -> {
            boolean learns = lesson(entity, source).isPresent();
            if (learns) {
                entity.setHealth(1);
            }
            return !learns;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, before, damage, blocked) -> {
            if (damage > 0) {
                lesson(entity, source).ifPresent(type -> {
                    Set<ResourceKey<DamageType>> known = new HashSet<>(entity.getAttachedOrElse(KNOWN, Set.of()));
                    known.add(type);
                    entity.setAttached(KNOWN, known);
                });
                if (entity instanceof Enemy && source.getEntity() instanceof ServerPlayer player) {
                    meet(player, entity.getType().getDescriptionId(), 0);
                }
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(InstantAdaptation::live));
    }

    /** What a player learns from being hurt. Nobody gets used to the void and to /kill, and hunger has a rule of its own. */
    private static Optional<ResourceKey<DamageType>> lesson(LivingEntity entity, DamageSource source) {
        return entity instanceof ServerPlayer && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypes.STARVE)
                ? source.typeHolder().unwrapKey() : Optional.empty();
    }

    private static void live(ServerPlayer player) {
        if (player.isSpectator()) {
            return;
        }
        if (player.isInWater()) {
            meet(player, WATER, MOMENT);
        }
        if (player.isInLava()) {
            meet(player, LAVA, MOMENT);
        }
        if (player.isOnFire()) {
            meet(player, FIRE, MOMENT);
        }
        if (player.level().getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition())) <= DARKNESS) {
            meet(player, DARK, MOMENT);
        }
        if (player.getBlockStateOn().getBlock().getSpeedFactor() < 1) {
            meet(player, SLOW_GROUND, MOMENT);
        }
        // the game sends these two to the client by itself
        grant(player, Attributes.WATER_MOVEMENT_EFFICIENCY, swims(player));
        grant(player, Attributes.MOVEMENT_EFFICIENCY, usedTo(player, SLOW_GROUND));
        for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                meet(player, effect.getDescriptionId(), MOMENT);
                if (usedTo(player, effect.getDescriptionId())) {
                    player.removeEffect(effect.getEffect());
                }
            }
        }
    }

    private static void grant(ServerPlayer player, Holder<Attribute> attribute, boolean deserved) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (deserved && !instance.hasModifier(id("used_to"))) {
            instance.addTransientModifier(new AttributeModifier(id("used_to"), 1, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** Only the first meeting counts. */
    public static void meet(ServerPlayer player, String what, int ticks) {
        Map<String, Long> known = player.getAttachedOrElse(USED_TO, Map.of());
        if (!known.containsKey(what)) {
            known = new HashMap<>(known);
            known.put(what, player.level().getGameTime() + ticks);
            player.setAttached(USED_TO, known);
        }
    }

    /** From 0 for what the body does not know, to 1 for what it is used to. */
    public static float habit(Entity entity, String what) {
        Long time = entity.getAttachedOrElse(USED_TO, Map.of()).get(what);
        return time == null ? 0 : Mth.clamp(1 - (time - entity.level().getGameTime()) / (float) MOMENT, 0, 1);
    }

    public static boolean usedTo(Entity entity, String what) {
        return habit(entity, what) == 1;
    }

    /** Water and lava are the same to the body once it knows one of them. */
    public static boolean swims(Entity entity) {
        return usedTo(entity, WATER) || usedTo(entity, LAVA);
    }

    /** A monster that has survived a hit of a player falls to that player's next three, a boss to the next ten. */
    public static float strike(LivingEntity victim, DamageSource source, float damage) {
        return damage > 0 && victim instanceof Enemy && source.getEntity() instanceof ServerPlayer player && usedTo(player, victim.getType().getDescriptionId())
                ? Math.max(damage, Mth.ceil(victim.getMaxHealth() / (victim.getMaxHealth() > BOSS ? 10 : 3))) : damage;
    }

    /** Runs every tick. True once the body needs no food: then the game leaves the food level alone. */
    public static boolean digest(ServerPlayer player, FoodData food) {
        long time = player.level().getGameTime();
        int starved = player.getAttachedOrElse(STARVED, 0);
        if (starved >= PANGS) {
            // heals like a full stomach, whatever the bar shows
            if (time % 10 == 0 && player.isHurt() && player.level().getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION)) {
                player.heal(1);
            }
            return true;
        }
        if (food.getFoodLevel() <= HUNGRY && time % 20 == 0 && (player.getHealth() <= 1 || player.hurtServer(player.level(), player.damageSources().starve(), 1))) {
            player.setAttached(STARVED, ++starved);
            if (starved == PANGS) {
                food.setFoodLevel(Math.max(food.getFoodLevel(), HUNGRY));
                food.setSaturation(Math.max(food.getSaturationLevel(), 1)); // the bar shakes at 0
            }
        }
        return false;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("instant-adaptation", path);
    }
}
