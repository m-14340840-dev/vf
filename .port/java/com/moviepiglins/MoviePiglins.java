package com.moviepiglins;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MoviePiglins.MOD_ID)
public final class MoviePiglins {
    public static final String MOD_ID = "moviepiglins";
    public static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<MoviePiglinEntity>> MOVIE_PIGLIN =
            ENTITY_TYPES.registerEntityType("movie_piglin", MoviePiglinEntity::new, MobCategory.MONSTER,
                    builder -> builder.sized(0.6F, 1.9F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<TuskWarlordEntity>> TUSK_WARLORD =
            ENTITY_TYPES.registerEntityType("tusk_warlord", TuskWarlordEntity::new, MobCategory.MONSTER,
                    builder -> builder.sized(1.5F, 2.7F).clientTrackingRange(12));
    public static final DeferredHolder<EntityType<?>, EntityType<HogSovereignEntity>> HOG_SOVEREIGN =
            ENTITY_TYPES.registerEntityType("hog_sovereign", HogSovereignEntity::new, MobCategory.MONSTER,
                    builder -> builder.sized(2.2F, 3.5F).clientTrackingRange(12));
    public static final DeferredHolder<EntityType<?>, EntityType<GluttonSovereignEntity>> GLUTTON_SOVEREIGN =
            ENTITY_TYPES.registerEntityType("glutton_sovereign", GluttonSovereignEntity::new, MobCategory.MONSTER,
                    builder -> builder.sized(3.2F, 3.4F).clientTrackingRange(12));

    public static final DeferredItem<SpawnEggItem> MOVIE_PIGLIN_EGG = ITEMS.registerItem(
            "movie_piglin_spawn_egg", p -> new SpawnEggItem(p.spawnEgg(MOVIE_PIGLIN.get())));
    public static final DeferredItem<SpawnEggItem> TUSK_WARLORD_EGG = ITEMS.registerItem(
            "tusk_warlord_spawn_egg", p -> new SpawnEggItem(p.spawnEgg(TUSK_WARLORD.get())));
    public static final DeferredItem<SpawnEggItem> HOG_SOVEREIGN_EGG = ITEMS.registerItem(
            "hog_sovereign_spawn_egg", p -> new SpawnEggItem(p.spawnEgg(HOG_SOVEREIGN.get())));
    public static final DeferredItem<SpawnEggItem> GLUTTON_SOVEREIGN_EGG = ITEMS.registerItem(
            "glutton_sovereign_spawn_egg", p -> new SpawnEggItem(p.spawnEgg(GLUTTON_SOVEREIGN.get())));

    public MoviePiglins(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(MoviePiglins::registerAttributes);
        modBus.addListener(MoviePiglins::addSpawnEggs);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(MOVIE_PIGLIN.get(), AbstractMoviePiglinEntity.createAttributes(16, 4, 0.35, 0.0).build());
        event.put(TUSK_WARLORD.get(), AbstractMoviePiglinEntity.createAttributes(80, 8, 0.25, 0.6).build());
        event.put(HOG_SOVEREIGN.get(), AbstractMoviePiglinEntity.createAttributes(200, 14, 0.22, 1.0).build());
        event.put(GLUTTON_SOVEREIGN.get(), AbstractMoviePiglinEntity.createAttributes(300, 18, 0.18, 1.0).build());
    }

    private static void addSpawnEggs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(MOVIE_PIGLIN_EGG.get());
            event.accept(TUSK_WARLORD_EGG.get());
            event.accept(HOG_SOVEREIGN_EGG.get());
            event.accept(GLUTTON_SOVEREIGN_EGG.get());
        }
    }

    public abstract static class AbstractMoviePiglinEntity extends Monster {
        private static final Map<UUID, Long> KISS_COOLDOWNS = new ConcurrentHashMap<>();
        private final ServerBossEvent bossEvent;

        protected AbstractMoviePiglinEntity(EntityType<? extends Monster> type, Level level,
                                            String bossName, BossEvent.BossBarColor color) {
            super(type, level);
            this.bossEvent = bossName == null ? null : new ServerBossEvent(
                    getUUID(), Component.literal(bossName), color, BossEvent.BossBarOverlay.PROGRESS);
        }

        protected static AttributeSupplier.Builder createAttributes(double health, double damage,
                                                                       double speed, double knockback) {
            return Monster.createMonsterAttributes()
                    .add(Attributes.MAX_HEALTH, health)
                    .add(Attributes.ATTACK_DAMAGE, damage)
                    .add(Attributes.MOVEMENT_SPEED, speed)
                    .add(Attributes.KNOCKBACK_RESISTANCE, knockback)
                    .add(Attributes.FOLLOW_RANGE, 24.0D);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
            goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0D));
            goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
            goalSelector.addGoal(7, new RandomLookAroundGoal(this));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            if (attacksPlayers()) targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }

        protected boolean attacksPlayers() { return true; }

        @Override
        public InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
                long now = level().getGameTime();
                long previous = KISS_COOLDOWNS.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
                if (now - previous >= 12) {
                    KISS_COOLDOWNS.put(player.getUUID(), now);
                    if (level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.HEART,
                                getX(), getY() + getBbHeight() * 0.72D, getZ(),
                                6, 0.32D, 0.22D, 0.32D, 0.02D);
                        serverLevel.playSound(null, blockPosition(), SoundEvents.VILLAGER_YES,
                                SoundSource.NEUTRAL, 0.6F, 1.4F);
                    }
                }
                return InteractionResult.SUCCESS;
            }
            return super.mobInteract(player, hand);
        }

        @Override
        public void die(DamageSource source) {
            // Replace the dying mob with a persistent, non-AI copy using its dead texture.
            if (!level().isClientSide() && !isMoviePiglinCorpse()) {
                Entity created = getType().create(level(), EntitySpawnReason.TRIGGERED);
                if (created instanceof AbstractMoviePiglinEntity corpse) {
                    corpse.setPos(getX(), getY(), getZ());
                    corpse.setYRot(getYRot());
                    corpse.setNoAi(true);
                    corpse.setInvulnerable(true);
                    corpse.setPersistenceRequired();
                    corpse.setCustomName(Component.literal(getName().getString() + " Corpse"));
                    corpse.setCustomNameVisible(false);
                    corpse.setHealth(corpse.getMaxHealth());
                    level().addFreshEntity(corpse);
                }
            }
            super.die(source);
        }

        public boolean isMoviePiglinCorpse() {
            return isNoAi() && isInvulnerable();
        }

        @Override
        public void startSeenByPlayer(ServerPlayer player) {
            super.startSeenByPlayer(player);
            if (bossEvent != null) bossEvent.addPlayer(player);
        }

        @Override
        public void stopSeenByPlayer(ServerPlayer player) {
            super.stopSeenByPlayer(player);
            if (bossEvent != null) bossEvent.removePlayer(player);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (bossEvent != null && !level().isClientSide()) {
                bossEvent.setProgress((float) (getHealth() / getMaxHealth()));
            }
        }
    }

    public static final class MoviePiglinEntity extends AbstractMoviePiglinEntity {
        @Override
        protected boolean attacksPlayers() { return false; }

        public MoviePiglinEntity(EntityType<? extends MoviePiglinEntity> type, Level level) {
            super(type, level, null, null);
        }
    }

    public static final class TuskWarlordEntity extends AbstractMoviePiglinEntity {
        public TuskWarlordEntity(EntityType<? extends TuskWarlordEntity> type, Level level) {
            super(type, level, "Tusk Warlord", BossEvent.BossBarColor.RED);
        }
    }

    public static final class HogSovereignEntity extends AbstractMoviePiglinEntity {
        public HogSovereignEntity(EntityType<? extends HogSovereignEntity> type, Level level) {
            super(type, level, "The Hog Sovereign", BossEvent.BossBarColor.PURPLE);
        }
    }

    public static final class GluttonSovereignEntity extends AbstractMoviePiglinEntity {
        public GluttonSovereignEntity(EntityType<? extends GluttonSovereignEntity> type, Level level) {
            super(type, level, "The Glutton Sovereign", BossEvent.BossBarColor.YELLOW);
        }
    }
}
