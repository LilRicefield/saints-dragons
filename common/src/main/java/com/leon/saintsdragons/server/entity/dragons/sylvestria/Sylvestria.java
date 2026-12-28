package com.leon.saintsdragons.server.entity.dragons.sylvestria;

import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.world.DragonBiomeMatcher;
import com.leon.saintsdragons.server.world.DragonSpawnRules;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile;
import com.leon.saintsdragons.common.item.dragonfood.HeartyDragonMealItem;
import com.leon.saintsdragons.common.item.CreativeDragonToolItem;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.common.registry.ModBlocks;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.network.DragonRiderAction;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrain;
import com.leon.saintsdragons.server.ai.dragonbrain.impression.DragonImpressionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.profiles.SylvestriaBrain;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.controller.DragonRiderControllerHelper;
import com.leon.saintsdragons.server.entity.dragons.handlers.DragonBreedingInteractionHelper;
import com.leon.saintsdragons.server.entity.dragons.handlers.DragonSaddleInteractionHelper;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers.SylvestriaAnimationHandler;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers.SylvestriaHarvestHandler;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers.SylvestriaSoundProfile;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers.SylvestriaWildHandler;
import com.leon.saintsdragons.server.entity.component.DragonBabyComponent;
import com.leon.saintsdragons.server.entity.component.DragonBannerInventory;
import com.leon.saintsdragons.server.entity.interfaces.DragonChestCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonBannerCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonSaddleCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.server.entity.part.MultipartDragon;
import com.leon.saintsdragons.server.entity.part.SylvestriaCollisionState;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightWakeProfile;
import com.leon.saintsdragons.server.flight.DragonTravelFlight;
import com.leon.saintsdragons.server.flight.DragonRiderFlight;
import com.leon.saintsdragons.server.flight.DragonRiderFlightController;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import com.leon.saintsdragons.server.loot.DragonLootTables;
import com.leon.saintsdragons.server.menu.DragonInventoryMenu;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.chimera.ChimeraFlightController;
import com.leon.saintsdragons.util.animation.EntityAnimationController;
import com.leon.saintsdragons.util.animation.chimera.ChimeraGroundController;
import com.leon.saintsdragons.util.version.ItemData;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class Sylvestria extends RideableFlyingDragon implements DragonSaddleCarrier, DragonBannerCarrier, DragonChestCarrier, MultipartDragon {
    private static final Map<String, VocalEntry> VOCAL_ENTRIES = new VocalEntryBuilder()
            .add("grumble1", AnimationHelper.VOCAL_CONTROLLER, "animation.sylvestria.grumble1",
                    ModSounds.SYLVESTRIA_GRUMBLE_1, 1.0F, 1.0F, 0.0F, false, false, false)
            .add("eat", AnimationHelper.INTERACTION_CONTROLLER, "animation.sylvestria.eat",
                    ModSounds.SYLVESTRIA_EAT, 1.0F, 1.0F, 0.0F, true, false, false)
            .add("sylvestria_die", AnimationHelper.INTERACTION_CONTROLLER, "animation.sylvestria.die",
                    ModSounds.SYLVESTRIA_DIE, 1.5F, 1.0F, 0.0F, false, false, false)
            .build();
    private static final byte FEATHER_FLARE_REVEAL_EVENT = 109;
    private int featherFlareVisualStartTick = Integer.MIN_VALUE;
    private static final SylvestriaBrain DRAGON_BRAIN = new SylvestriaBrain();
    private static final EntityDataAccessor<Float> DATA_FLIGHT_PITCH =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ACCUMULATED_ROLL =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_PITCH_KEY_MODE =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GROUND_FEATHER_FLARE =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_PROWLING =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_HORNS =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_MOSS =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_DRAGON_BANNER =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.ITEM_STACK);
    private final DragonBannerInventory bannerInventory = new DragonBannerInventory(this, DATA_DRAGON_BANNER, "SylvestriaBanner");
    private static final EntityDataAccessor<Boolean> DATA_SADDLED =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_CHEST =
            SynchedEntityData.defineId(Sylvestria.class, EntityDataSerializers.BOOLEAN);
    private static final int CHEST_SLOTS = 15;
    private static final String PREFIX = "entity.saintsdragons.sylvestria";
    private static final String LANG = PREFIX + ".";

    private final AnimatableInstanceCache dragonCache = GeckoLibUtil.createInstanceCache(this);
    private final SylvestriaAnimationHandler animationHandler = new SylvestriaAnimationHandler(this);
    private final SylvestriaCollisionState collisionState = new SylvestriaCollisionState(this);
    private final SylvestriaWildHandler wildHandler = new SylvestriaWildHandler(this);
    private final SylvestriaHarvestHandler harvestHandler = new SylvestriaHarvestHandler(this);
    private final SimpleContainer chestInventory = new SimpleContainer(CHEST_SLOTS);
    private final AnimationController<Sylvestria> movementController;
    private final AnimationController<Sylvestria> flightController;
    private final AnimationController<Sylvestria> vocalController;
    private final AnimationController<Sylvestria> interactionController;
    private int eatingUntil;

    public Sylvestria(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        setMaxUpStep(SylvestriaStatProfile.Entity.STEP_HEIGHT);
        movementController = new ChimeraGroundController<>(this, 4, animationHandler::movementPredicate,
                SylvestriaAnimationHandler.GROUND_POSES);
        flightController = new ChimeraFlightController<>(this, getFlightAnimationTransitionTicks(),
                animationHandler::flightPredicate, SylvestriaStatProfile.FlightAnimation.MOMENTUM_BONES);
        vocalController = new EntityAnimationController<>(this, AnimationHelper.VOCAL_CONTROLLER,
                2, AnimationHelper::vocalIdle);
        interactionController = new EntityAnimationController<>(this, AnimationHelper.INTERACTION_CONTROLLER,
                1, AnimationHelper::interactionIdle);
        animationHandler.setupMovementController(movementController);
        animationHandler.setupFlightController(flightController);
        animationHandler.setupVocalController(vocalController);
        animationHandler.setupInteractionController(interactionController);
        seedAmbientSoundTimer(SylvestriaStatProfile.Sounds.AMBIENT_MIN_TICKS,
                SylvestriaStatProfile.Sounds.AMBIENT_MAX_TICKS, 80);
        refreshDimensions();
        if (!level.isClientSide) {
            applyConfiguredAttributes();
            setHealth(getMaxHealth());
        }
    }

    @Override
    public double getGroundForwardInput() {
        return 0.7D;
    }

    @Override
    public float getGroundSpeed(boolean running) {
        float speed = super.getGroundSpeed(running);
        return isProwling() ? speed * SylvestriaStatProfile.Entity.GROUND_PROWL_SPEED_MULTIPLIER : speed;
    }

    public boolean isProwling() {
        return entityData.get(DATA_PROWLING) && !isTame() && !isVehicle() && !isPassenger()
                && !isAerial() && !isInWaterOrBubble() && !isInLava() && !isSleepLocked() && !isDying();
    }

    @Override
    public boolean isStalkingPrey() {
        return isProwling();
    }

    public void setProwling(boolean prowling) {
        entityData.set(DATA_PROWLING, prowling);
    }

    @Override
    public Map<String, VocalEntry> getVocalEntries() {
        return VOCAL_ENTRIES;
    }

    @Override
    protected DragonAbilityType<?, ?> getHurtAbilityType() {
        return ModAbilities.SYLVESTRIA_HURT;
    }

    @Override
    public int getHurtAnimationDurationTicks() {
        return SylvestriaStatProfile.Entity.HURT_ANIMATION_TICKS;
    }

    @Override
    protected DragonAbilityType<?, ?> getDeathAbilityType() {
        return ModAbilities.SYLVESTRIA_DIE;
    }

    @Override
    public int getDeathAnimationDurationTicks() {
        return Math.max(SylvestriaStatProfile.Entity.DEATH_ANIMATION_TICKS, SylvestriaStatProfile.Sounds.DIE_TICKS);
    }

    @Override
    public void onDeathAbilityStarted() {
        getAIMovement().stopAndClearAllMovement();
        stopHitboxAnimation(AnimationHelper.VOCAL_CONTROLLER, null);
        stopHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, null);
        stopHitboxAnimation(AnimationHelper.FLIGHT_CONTROLLER, null);
    }

    private InteractionResult feed(Player player, ItemStack food) {
        if (tickCount < eatingUntil) {
            player.displayClientMessage(Component.translatable(LANG + "still_eating", getName()), true);
            return InteractionResult.CONSUME;
        }
        if (level().isClientSide) return InteractionResult.SUCCESS;
        boolean heartyMeal = food.is(ModItems.HEARTY_DRAGON_MEAL.get());
        if (!player.getAbilities().instabuild) food.shrink(1);
        playEatingFeedback();
        var baby = getBabyComponent();
        if (isBaby() && baby != null) {
            baby.applyBabyGrowth(player, heartyMeal, PREFIX, 2400, DragonBabyComponent.HEARTY_MEAL_GROWTH_TICKS);
            return InteractionResult.CONSUME;
        }
        boolean wasHungry = applyFeedingHunger(heartyMeal);
        heal(heartyMeal ? HeartyDragonMealItem.getDragonHealAmount(this) : SylvestriaStatProfile.Entity.FEED_HEAL);
        String key = getHealth() >= getMaxHealth()
                ? (wasHungry ? "entity.saintsdragons.dragon.feeding" : LANG + "fed")
                : LANG + "fed_partial";
        player.displayClientMessage(Component.translatable(key, getName()), true);
        return InteractionResult.CONSUME;
    }

    public boolean canFeed() {
        return tickCount >= eatingUntil;
    }

    public void playEatingFeedback() {
        if (level().isClientSide || isDeadOrDying() || tickCount < eatingUntil) return;
        eatingUntil = tickCount + (isBaby() ? SylvestriaStatProfile.Entity.BABY_EAT_ANIMATION_TICKS
                : SylvestriaStatProfile.Entity.EAT_ANIMATION_TICKS);
        stopHitboxAnimation(AnimationHelper.VOCAL_CONTROLLER, null);
        getSoundHandler().playVocal("eat");
    }

    @Override
    public DragonSoundProfile getSoundProfile() {
        return SylvestriaSoundProfile.INSTANCE;
    }

    @Override
    protected void defineRideableDragonData() {
        super.defineRideableDragonData();
        entityData.define(DATA_FLIGHT_PITCH, 0.0F);
        entityData.define(DATA_ACCUMULATED_ROLL, 0.0F);
        entityData.define(DATA_PITCH_KEY_MODE, false);
        entityData.define(DATA_GROUND_FEATHER_FLARE, false);
        entityData.define(DATA_PROWLING, false);
        entityData.define(DATA_HAS_HORNS, true);
        entityData.define(DATA_HAS_MOSS, true);
        entityData.define(DATA_SADDLED, false);
        entityData.define(DATA_DRAGON_BANNER, ItemStack.EMPTY);
        entityData.define(DATA_HAS_CHEST, false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        DragonAttributeConfig config = DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.SYLVESTRIA_ID);
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, config.maxHealth())
                .add(Attributes.ARMOR, config.armor())
                .add(Attributes.MOVEMENT_SPEED, config.groundWalkSpeed(SylvestriaStatProfile.Entity.GROUND_WALK_SPEED))
                .add(Attributes.FLYING_SPEED, config.flyingSpeed())
                .add(Attributes.FOLLOW_RANGE, SylvestriaStatProfile.Entity.FOLLOW_RANGE);
    }

    public static boolean canSpawnHere(EntityType<? extends Sylvestria> type, LevelAccessor level,
                                       MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return DragonSpawnRules.canSpawnHere(BiomeSpawnConfig.SYLVESTRIA, type, level, spawnType, pos, random);
    }

    public static boolean hasWildSpawnSpace(EntityType<?> type, LevelAccessor level, BlockPos pos) {
        return level instanceof ServerLevelAccessor serverLevel
                && serverLevel.getLevel().dimension().equals(Level.OVERWORLD)
                && DragonBiomeMatcher.isAllowed(level.getBiome(pos), ModTags.Biomes.HAS_SYLVESTRIA)
                && !level.getBiome(pos).value().coldEnoughToSnow(pos)
                && hasNaturalSpawnSpace(type, level, pos);
    }

    private static boolean hasNaturalSpawnSpace(EntityType<?> type, LevelAccessor level, BlockPos pos) {
        BlockPos below = pos.below();
        var support = level.getBlockState(below);
        boolean supported = support.is(BlockTags.LEAVES)
                || support.isFaceSturdy(level, below, Direction.UP) && support.isValidSpawn(level, below, type);
        if (!supported || !level.getFluidState(below).isEmpty()) return false;
        AABB bounds = type.getAABB(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D).deflate(1.0E-4D);
        return level.getWorldBorder().isWithinBounds(bounds)
                && !level.containsAnyLiquid(bounds) && level.noCollision(bounds);
    }

    public void applyConfiguredAttributes() {
        if (level().isClientSide) {
            return;
        }
        DragonAttributeConfig config = getConfiguredDragonAttributes();
        applyConfiguredFlyingHealthAndArmor(config,
                config.maxHealth() * SylvestriaStatProfile.Entity.BABY_HEALTH_MULTIPLIER,
                SylvestriaStatProfile.Entity.BABY_ARMOR);
        applyConfiguredGroundSpeeds(config, SylvestriaStatProfile.Entity.GROUND_WALK_SPEED, SylvestriaStatProfile.Entity.GROUND_RUN_SPEED);
        clampHealthToMax();
    }

    @Override
    public void ageBoundaryReached() {
        super.ageBoundaryReached();
        applyConfiguredAttributes();
        refreshDimensions();
    }

    @Override
    public @NotNull SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
            @NotNull MobSpawnType reason, @Nullable SpawnGroupData spawnData, @Nullable CompoundTag spawnTag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData, spawnTag);
        applyConfiguredAttributes();
        setHealth(getMaxHealth());
        return data;
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        combatManager.loadFromNBT(tag);
        applyConfiguredAttributes();
        wildHandler.load(tag);
        harvestHandler.load(tag);
        boolean restoredChest = tag.getBoolean("SylvestriaHasChest");
        setSaddle(restoredChest || tag.getBoolean("SylvestriaSaddled"));
        setAttachedChest(restoredChest);
        if (restoredChest && tag.contains("SylvestriaChestItems", Tag.TAG_LIST)) {
            ItemData.loadContainer(chestInventory, tag.getList("SylvestriaChestItems", Tag.TAG_COMPOUND), level().registryAccess());
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        combatManager.saveToNBT(tag);
        wildHandler.save(tag);
        harvestHandler.save(tag);
        tag.putBoolean("SylvestriaSaddled", hasSaddle());
        tag.putBoolean("SylvestriaHasChest", hasAttachedChest());
        if (hasAttachedChest()) {
            tag.put("SylvestriaChestItems", ItemData.saveContainer(chestInventory, level().registryAccess()));
        }
    }

    @Override
    protected Brain.Provider<Sylvestria> brainProvider() {
        return DRAGON_BRAIN.brainProvider();
    }

    @Override
    protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        return DragonBrain.makeBrain(DRAGON_BRAIN, dynamic);
    }

    @Override
    protected void customServerAiStep() {
        if (isTame() && isVehicle() && !hasSaddle()) ejectPassengers();
        if (!isGroundFeatherFlareLocked()) {
            DragonBrain.tick(DRAGON_BRAIN, this);
        }
        super.customServerAiStep();
    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        InteractionResult tool = CreativeDragonToolItem.tryHandle(this, player, hand);
        if (tool != InteractionResult.PASS) {
            return tool;
        }
        if (player.getItemInHand(hand).is(ModItems.SYLVESTRIA_BINDER.get())) return InteractionResult.PASS;
        if (!isDying() && ModItems.isDragonBrush(player.getItemInHand(hand))) {
            if (!level().isClientSide) tryBrush(player, player.getItemInHand(hand));
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        InteractionResult harvest = harvestHandler.interact(player, hand);
        if (harvest != InteractionResult.PASS) return harvest;
        InteractionResult taming = wildHandler.interact(player, hand);
        if (taming != InteractionResult.PASS) return taming;
        if (isTame() && !isOwnedBy(player) && isFood(player.getItemInHand(hand))) return InteractionResult.PASS;
        if (!isAlive() || isDying() || player.isSpectator() || !isTame() || !isOwnedBy(player)
                || hand != InteractionHand.MAIN_HAND || player.getItemInHand(hand).is(ModItems.DRACONIC_CODEX.get())
                || player.getItemInHand(hand).is(ModItems.DRAGONBLOOM.get())) {
            return super.mobInteract(player, hand);
        }
        boolean client = level().isClientSide;
        ItemStack food = player.getItemInHand(hand);
        if (isBaby() && !isSleepLocked() && getActiveAbility() == null && getBabyComponent() != null) {
            InteractionResult stunt = getBabyComponent().tryStuntGrowth(player, food, PREFIX,
                    tickCount >= eatingUntil, 0, this::playEatingFeedback, ticks -> {});
            if (stunt != InteractionResult.PASS) return stunt;
        }
        if (isFood(food)) {
            if (isSleepLocked() || getActiveAbility() != null) return InteractionResult.sidedSuccess(client);
            if (!isBaby() && player.isCrouching()) {
                return DragonBreedingInteractionHelper.handleBreeding(this, player, food, () -> tickCount >= eatingUntil,
                        LANG + "still_eating", 0, this::playEatingFeedback, ticks -> {});
            }
            return feed(player, food);
        }
        InteractionResult equipment = DragonSaddleInteractionHelper.handle(this, this, player, hand, food);
        if (equipment != InteractionResult.PASS) return equipment;
        if (canOwnerCommand(player)) {
            if (!client) {
                int command = getNextCommand();
                getAIMovement().stopAndClearAllMovement();
                setCommand(command);
                player.displayClientMessage(Component.translatable(
                        "entity.saintsdragons.all.command_" + command, getName()), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isBaby() || isVehicle() || player.isPassenger() || !canOwnerMount(player)) {
            return InteractionResult.sidedSuccess(client);
        }
        if (!client) {
            prepareForMounting();
            if (!player.startRiding(this)) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.sidedSuccess(client);
    }

    @Override
    protected boolean canAddPassenger(@NotNull Entity passenger) {
        return (!isTame() || hasSaddle()) && super.canAddPassenger(passenger);
    }

    @Override
    public DragonBannerInventory getDragonBannerInventory() {
        return bannerInventory;
    }

    @Override
    public boolean hasSaddle() {
        return entityData.get(DATA_SADDLED);
    }

    @Override
    public void setSaddle(boolean saddled) {
        if (!saddled && hasAttachedChest()) return;
        entityData.set(DATA_SADDLED, saddled);
        if (!saddled && isVehicle()) ejectPassengers();
    }

    @Override
    public boolean hasAttachedChest() {
        return entityData.get(DATA_HAS_CHEST);
    }

    @Override
    public void setAttachedChest(boolean value) {
        if (value && !hasSaddle()) return;
        entityData.set(DATA_HAS_CHEST, value);
        if (!value) chestInventory.clearContent();
    }

    @Override
    public Container getAttachedChestInventory() {
        return chestInventory;
    }

    @Override
    public void removeAttachedChestAndDropContents() {
        if (level().isClientSide || !hasAttachedChest()) return;
        for (int slot = 0; slot < chestInventory.getContainerSize(); slot++) {
            ItemStack stack = chestInventory.getItem(slot);
            if (!stack.isEmpty()) {
                spawnAtLocation(stack.copy());
                chestInventory.setItem(slot, ItemStack.EMPTY);
            }
        }
        setAttachedChest(false);
        playSound(SoundEvents.DONKEY_CHEST, 1.0F, 1.0F);
    }

    @Override
    public void openEquipmentInventory(ServerPlayer player) {
        if (!isAlive() || player.distanceToSqr(this) > 64.0D) return;
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, ignored) -> new DragonInventoryMenu(containerId, playerInventory, this),
                getDisplayName()));
    }

    @Override
    protected void onRiderOpenInventory(Player player) {
        if (player instanceof ServerPlayer serverPlayer) openEquipmentInventory(serverPlayer);
    }

    @Override
    protected float getBabyHitboxScale() {
        return SylvestriaStatProfile.Entity.BABY_HITBOX_SCALE;
    }

    @Override
    public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
        EntityDimensions dimensions = super.getDimensions(pose);
        return isFemale() ? dimensions : dimensions.scale(SylvestriaStatProfile.Entity.MALE_HITBOX_SCALE);
    }

    @Override
    public float getModelScale() {
        return isFemale() ? SylvestriaStatProfile.Entity.FEMALE_MODEL_SCALE
                : SylvestriaStatProfile.Entity.MALE_MODEL_SCALE;
    }

    @Override
    public List<DragonSeatDefinition> getRiderSeats() {
        return SylvestriaStatProfile.RiderController.SEATS;
    }

    @Override
    public boolean supportsRiderPitchLock() {
        return true;
    }

    @Override
    public boolean isRiderPitchKeyMode() {
        return entityData.get(DATA_PITCH_KEY_MODE);
    }

    @Override
    public void setRiderPitchKeyMode(boolean enabled) {
        entityData.set(DATA_PITCH_KEY_MODE, enabled);
    }

    @Override
    public @NotNull Vec3 getRiddenInput(@NotNull Player player, @NotNull Vec3 deltaIn) {
        Vec3 input = areRiderControlsLocked() ? Vec3.ZERO
                : DragonRiderControllerHelper.riddenInput(player, isFlying(), 0.4D, getGroundForwardInput(), 0.3D, 0.8D);
        if (!level().isClientSide && !isAerial()) {
            setLastRiderForward((float) input.z);
            setLastRiderStrafe((float) input.x);
            updateRiderGroundMoveState((float) input.z, (float) input.x);
        }
        return input;
    }

    @Override
    protected void tickRidden(@NotNull Player player, @NotNull Vec3 travelVector) {
        if (tickIncapacitatedRider(player)) return;
        super.tickRidden(player, travelVector);
        DragonRiderControllerHelper.clearRiderFallAndTarget(this, player);
        if (!areRiderControlsLocked()) {
            DragonRiderControllerHelper.syncYawToRider(this, player, 0.30F, 0.25F);
        }
    }

    @Override
    protected float getRiddenSpeed(@NotNull Player player) {
        if (isFlying()) {
            return getFlightSpeed();
        }
        return getGroundSpeed(isAccelerating());
    }

    @Override
    protected boolean isRiderInputLocked(Player player) {
        return areRiderControlsLocked();
    }

    public void broadcastFeatherFlareReveal() {
        if (!level().isClientSide) level().broadcastEntityEvent(this, FEATHER_FLARE_REVEAL_EVENT);
    }

    @Override
    public void handleEntityEvent(byte eventId) {
        if (eventId == FEATHER_FLARE_REVEAL_EVENT) {
            featherFlareVisualStartTick = tickCount;
            return;
        }
        super.handleEntityEvent(eventId);
    }

    public int getFeatherFlareVisualStartTick() {
        return featherFlareVisualStartTick;
    }

    public float getFeatherFlareVisualAge(float partialTick) {
        return featherFlareVisualStartTick == Integer.MIN_VALUE ? -1.0F
                : tickCount - featherFlareVisualStartTick + partialTick;
    }

    public boolean isGroundFeatherFlareLocked() {
        return entityData.get(DATA_GROUND_FEATHER_FLARE) && !isAerial();
    }

    public void setGroundFeatherFlareLocked(boolean locked) {
        entityData.set(DATA_GROUND_FEATHER_FLARE, locked);
        if (locked) {
            getAIMovement().stopAndClearAllMovement();
            getNavigation().stop();
            setAccelerating(false);
            setRunning(false);
            setGoingUp(false);
            setGoingDown(false);
            setLastRiderForward(0.0F);
            setLastRiderStrafe(0.0F);
            setXxa(0.0F);
            setYya(0.0F);
            setZza(0.0F);
            setJumping(false);
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
        }
    }

    @Override
    public boolean areRiderControlsLocked() {
        return isGroundFeatherFlareLocked() || super.areRiderControlsLocked();
    }

    @Override
    public void travel(@NotNull Vec3 motion) {
        if (isMovementInputRestricted()) {
            travelWithoutMovementInput();
            return;
        }

        if (isGroundFeatherFlareLocked()) {
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
            super.travel(Vec3.ZERO);
            return;
        }
        if (!(getControllingPassenger() instanceof Player player)) {
            if (!level().isClientSide && (isInWaterOrBubble() || isInLava())) {
                clearRiderFlightStateInWaterIfNeeded();
            }
            super.travel(motion);
            return;
        }
        if (areRiderControlsLocked()) {
            super.travel(Vec3.ZERO);
            return;
        }
        if (getNavigation().getPath() != null) {
            getNavigation().stop();
        }
        boolean inWater = isInWaterOrBubble() || isInLava();
        if (inWater && !level().isClientSide) {
            clearRiderFlightStateInWaterIfNeeded();
        }
        if (shouldUseRiderFlightMovementInWater() || isFlying() && !inWater) {
            DragonRiderFlightController.tick(this, player, motion,
                    DragonRiderControllerHelper.resolveRiderPitchRadians(this, player, getRiderKeyPitchDegrees()),
                    isRiderPitchKeyMode(), SylvestriaStatProfile.RiderController.flightSettings(getFlightSpeed()),
                    isTakeoff(), false, SylvestriaStatProfile.RiderController.TAKEOFF_LIFT);
        } else if (inWater) {
            handleRiderWaterSwimming(motion);
        } else {
            setSpeed(getRiddenSpeed(player));
            super.travel(motion);
        }
    }

    @Override
    protected DragonRiderFlight.Config getRiderFlightConfig() {
        return new DragonRiderFlight.Config(true, 0, SylvestriaStatProfile.RiderController.TAKEOFF_LIFT,
                SylvestriaStatProfile.Entity.TAKEOFF_ANIMATION_TICKS, SylvestriaStatProfile.RiderController.WATER_BREACH_LIFT,
                SylvestriaStatProfile.Entity.TAKEOFF_ANIMATION_TICKS);
    }

    @Override
    protected void afterFlightTick() {
        super.afterFlightTick();
        if (!level().isClientSide && isAlive() && !isDying()) harvestHandler.tick();
        if (!isAerial() && !isSleepLocked()) {
            tickSitTransition(SylvestriaStatProfile.Entity.SIT_DOWN_ANIMATION_TICKS,
                    SylvestriaStatProfile.Entity.SIT_UP_ANIMATION_TICKS,
                    () -> AnimationHelper.triggerRestAnimation(this, AnimationHelper.SIT_DOWN),
                    () -> AnimationHelper.triggerRestAnimation(this, AnimationHelper.SIT_UP));
        }
        if (!level().isClientSide && !isDeadOrDying() && !isSleepLocked() && !isInSitTransition()
                && getSleepAmbientCooldownTicks() == 0 && !areRiderControlsLocked() && !isVehicle()
                && !isTakeoff() && !isLanding() && getActiveAbility() == null && getTarget() == null
                && tickCount >= eatingUntil && (isTame() ? !wildHandler.hasTask() : wildHandler.canRest())) {
            tickAmbientVocalSounds(SylvestriaStatProfile.Sounds.AMBIENT_MIN_TICKS,
                    SylvestriaStatProfile.Sounds.AMBIENT_MAX_TICKS, () -> {
                        if (!isBaby()) return "grumble1";
                        if (!isInWaterOrBubble() && !isStayOrSitMuted()
                                && getDeltaMovement().horizontalDistanceSqr() < 0.0001D) {
                            triggerHitboxAnimation(AnimationHelper.VOCAL_CONTROLLER, SylvestriaAnimationHandler.TONGUE_FLICK_TRIGGER);
                        }
                        return null;
                    });
        }
    }

    @Override
    public float maxSitTicks() {
        return SylvestriaStatProfile.Entity.SIT_DOWN_ANIMATION_TICKS;
    }

    @Override
    public boolean supportsNaps() {
        return true;
    }

    @Override
    public boolean napsWhileWild() {
        return true;
    }

    @Override
    public boolean canFollowShotTo(Vec3 position) {
        return false;
    }

    @Override
    public double getProjectileAlarmRange() {
        return isTame() ? super.getProjectileAlarmRange() : SylvestriaStatProfile.Wild.PROJECTILE_ALARM_RANGE;
    }

    public SylvestriaWildHandler getWildHandler() {
        return wildHandler;
    }

    public boolean hasHorns() {
        return entityData.get(DATA_HAS_HORNS);
    }

    public void setHasHorns(boolean horns) {
        entityData.set(DATA_HAS_HORNS, horns);
    }

    public boolean hasMoss() {
        return entityData.get(DATA_HAS_MOSS);
    }

    public void setHasMoss(boolean moss) {
        entityData.set(DATA_HAS_MOSS, moss);
    }

    @Override
    public int getHornRegrowthPercent() {
        return harvestHandler.hornRegrowthPercent();
    }

    @Override
    public int getMossRegrowthPercent() {
        return harvestHandler.mossRegrowthPercent();
    }

    @Override
    protected DragonImpressionProfile getImpressionProfile() {
        return SylvestriaStatProfile.Impressions.PROFILE;
    }

    @Override
    public boolean isSafeImpressionPresence(LivingEntity entity) {
        return isTame() && (entity instanceof Player || isAlly(entity)
                || entity instanceof OwnableEntity companion && companion.getOwnerUUID() != null
                && (!(entity instanceof TamableAnimal tameable) || tameable.isTame()));
    }

    @Override
    protected boolean avoidsOneWayDrops() {
        return wildHandler.isAtEase();
    }

    @Override
    public boolean canNapNow() {
        return super.canNapNow() && (isTame() ? !wildHandler.hasTask() : wildHandler.canRest());
    }

    @Override
    public int getHungerDecayIntervalTicks() {
        return isTame() || isBaby() ? super.getHungerDecayIntervalTicks()
                : SylvestriaStatProfile.Wild.HUNGER_DECAY_INTERVAL_TICKS;
    }

    @Override
    public boolean canPursueHuntFood() {
        return wildHandler.canPursueFood();
    }

    @Override
    public boolean huntsOnLandOnly() {
        return true;
    }

    public boolean isWillingToFight(@Nullable LivingEntity target) {
        return isTame() || hasAssignedCombatTarget() || isPassiveHuntTarget(target);
    }

    @Override
    public boolean isAdditionalPassiveHuntAbility(DragonAbilityType<?, ?> abilityType) {
        return abilityType == ModAbilities.SYLVESTRIA_CLAW;
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return source.is(DamageTypes.SWEET_BERRY_BUSH) || super.isInvulnerableTo(source);
    }

    @Override
    protected void onSuccessfulDamage(DamageSource source, float amount) {
        super.onSuccessfulDamage(source, amount);
        wildHandler.onHurt(source);
    }

    @Override
    protected boolean useSleepSitDownTimer() {
        return true;
    }

    @Override
    protected int getSleepSitDownDuration() {
        return SylvestriaStatProfile.Entity.SIT_DOWN_ANIMATION_TICKS;
    }

    @Override
    protected int getSleepFallAsleepDuration() {
        return SylvestriaStatProfile.Entity.FALL_ASLEEP_ANIMATION_TICKS;
    }

    @Override
    protected int getSleepWakeUpDuration() {
        return SylvestriaStatProfile.Entity.WAKE_UP_ANIMATION_TICKS;
    }

    @Override
    protected int getSleepSitUpDuration() {
        return SylvestriaStatProfile.Entity.SIT_UP_ANIMATION_TICKS;
    }

    @Override
    protected void onSleepLockCommand(int snapshot) {
        clearSitTransitionState();
        super.onSleepLockCommand(snapshot);
        getAIMovement().stopAndClearAllMovement();
        setRunning(false);
        setGroundMoveStateFromAI(0);
    }

    @Override
    protected void onSleepUnlockCommand(int desired) {
        super.onSleepUnlockCommand(desired);
        setOrderedToSit(desired == 1);
        clearSitTransitionState();
        forceSitProgress(desired == 1 ? maxSitTicks() : 0);
    }

    @Override
    protected void onSleepSitDownAnimation() {
        AnimationHelper.triggerRestAnimation(this, AnimationHelper.SIT_DOWN);
    }

    @Override
    protected void onSleepFallAsleepAnimation() {
        forceSitProgress(maxSitTicks());
        AnimationHelper.triggerRestAnimation(this, AnimationHelper.FALL_ASLEEP);
    }

    @Override
    protected void onSleepLoopAnimation() {
        forceSitProgress(maxSitTicks());
    }

    @Override
    protected void onSleepWakeUpAnimation() {
        AnimationHelper.triggerRestAnimation(this, AnimationHelper.WAKE_UP);
    }

    @Override
    protected void onSleepSitUpAnimation() {
        setOrderedToSit(false);
        clearSitTransitionState();
        AnimationHelper.triggerRestAnimation(this, AnimationHelper.SIT_UP);
    }

    @Override
    protected void onSleepExitSeated() {
        super.onSleepExitSeated();
        forceSitProgress(maxSitTicks());
    }

    @Override
    protected void onSleepWakeUpImmediate() {
        super.onSleepWakeUpImmediate();
        stopHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, null);
        clearSitTransitionState();
    }

    @Override
    public DragonFlightAnimationProfile getFlightAnimationProfile() {
        return SylvestriaStatProfile.FlightAnimation.PROFILE;
    }

    @Override
    public DragonFlightWakeProfile getFlightWakeProfile() {
        return SylvestriaStatProfile.FlightAnimation.WATER_WAKE;
    }

    @Override
    public DragonTravelFlight getTravelFlight() {
        return SylvestriaStatProfile.TravelFlight.SETTINGS;
    }

    @Override
    protected int getFlightAnimationTransitionTicks() {
        return 1;
    }

    @Override
    protected EntityDataAccessor<Float> getFlightPitchAccessor() {
        return DATA_FLIGHT_PITCH;
    }

    @Override
    protected EntityDataAccessor<Float> getAccumulatedRollAccessor() {
        return DATA_ACCUMULATED_ROLL;
    }

    @Override
    public float getFlightSpeed() {
        if (isBaby()) return 0.0F;
        return getControllingPassenger() instanceof Player
                ? (float) getAttributeValue(Attributes.FLYING_SPEED)
                : (float) SylvestriaStatProfile.Entity.FLYING_SPEED;
    }

    @Override
    public double getPreferredFlightAltitude() {
        return SylvestriaStatProfile.Entity.PREFERRED_FLIGHT_ALTITUDE;
    }

    @Override
    public boolean canAiLandOnLeaves() {
        return true;
    }

    @Override
    public double getAiLeafLandingSupportFraction() {
        return isTame() ? 1.0D : SylvestriaStatProfile.Perching.CANOPY_MIN_SUPPORT_FRACTION;
    }

    @Override
    public int getAiLeafLandingSupportDepth() {
        return isTame() ? 0 : SylvestriaStatProfile.Perching.CANOPY_SUPPORT_DEPTH;
    }

    @Override
    protected int getRiderFallRecoveryTakeoffAnimationTicks() {
        return SylvestriaStatProfile.Entity.TAKEOFF_ANIMATION_TICKS;
    }

    @Override
    protected void onTakeoffStateStarted() {
        triggerHitboxAnimation(AnimationHelper.FLIGHT_CONTROLLER, AnimationHelper.TAKEOFF);
        getSoundHandler().playMovingEntitySound(ModSounds.SYLVESTRIA_TAKEOFF.get(),
                SylvestriaStatProfile.Sounds.TAKEOFF_VOLUME, 1.0F,
                SylvestriaStatProfile.Sounds.TAKEOFF_TICKS + SylvestriaStatProfile.Sounds.TAIL_TICKS);
    }

    @Override
    protected void onFlightGroundedWithoutLanding() {
        touchDown();
    }

    @Override
    protected LandedClip getLandedClip() {
        return new LandedClip(AnimationHelper.LANDED, ModSounds.SYLVESTRIA_LANDED.get(),
                SylvestriaStatProfile.Sounds.LANDED_VOLUME,
                SylvestriaStatProfile.Sounds.LANDED_TICKS + SylvestriaStatProfile.Sounds.TAIL_TICKS,
                SylvestriaStatProfile.Entity.LANDED_ANIMATION_TICKS);
    }

    @Override
    public SylvestriaCollisionState getCollisionState() {
        return collisionState;
    }

    @Override
    protected boolean updatesModelPoseOnServer() {
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationHelper.registerDragonControllers(this, controllers, vocalController,
                movementController, flightController, vocalController, interactionController);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return dragonCache;
    }

    @Override
    public @Nullable DragonAbilityType<?, ?> getPrimaryAttackAbility() {
        return ModAbilities.SYLVESTRIA_CLAW;
    }

    @Override
    public boolean hasSecondaryMelee() {
        return false;
    }

    @Override
    public RiderAbilityBinding getAttackRiderAbility() {
        return new RiderAbilityBinding(ModAbilities.SYLVESTRIA_CLAW.getName(), RiderAbilityBinding.Activation.PRESS);
    }

    @Override
    public RiderAbilityBinding getSecondaryRiderAbility() {
        return new RiderAbilityBinding(ModAbilities.SYLVESTRIA_FEATHER_FLARE.getName(), RiderAbilityBinding.Activation.PRESS);
    }

    @Override
    protected boolean supportsRiderAction(DragonRiderAction action) {
        return action == DragonRiderAction.ABILITY_USE || action == DragonRiderAction.OPEN_INVENTORY
                || super.supportsRiderAction(action);
    }

    @Override
    protected boolean isRidingAbilityAllowed(DragonAbilityType<?, ?> abilityType) {
        return abilityType == ModAbilities.SYLVESTRIA_CLAW || abilityType == ModAbilities.SYLVESTRIA_FEATHER_FLARE;
    }

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return stack.is(ModTags.Items.SYLVESTRIA_FOODS);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(@NotNull ServerLevel level, @NotNull AgeableMob partner) {
        return createBreedOffspring(level, partner, ModEntities.SYLVESTRIA.get(), Sylvestria::applyConfiguredAttributes);
    }

    @Override
    protected void dropAdditionalDeathLootAfterBase(@NotNull DamageSource source) {
        if (!level().isClientSide && isFemale()) {
            DragonLootTables.dropEntityLoot(this, DragonLootTables.SYLVESTRIA_FEMALE_DEATH, source);
        }
    }

    @Override
    protected Supplier<? extends Block> getEggBlock() {
        return ModBlocks.SYLVESTRIA_EGG;
    }
}
