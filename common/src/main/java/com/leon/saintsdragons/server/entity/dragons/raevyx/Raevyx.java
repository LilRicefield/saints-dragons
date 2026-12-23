// zap van dink
package com.leon.saintsdragons.server.entity.dragons.raevyx;

import com.leon.saintsdragons.server.entity.ability.DragonAttack;
import com.leon.saintsdragons.server.entity.component.DragonBannerInventory;
import com.leon.saintsdragons.server.entity.component.DragonBreathPose;

import com.leon.saintsdragons.common.config.dragon.profile.RaevyxStatProfile;
import com.leon.saintsdragons.common.config.dragon.profile.RoarVfxProfile;
import com.leon.saintsdragons.common.config.dragon.profile.ScreenShakeProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.perception.DragonVisionProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonWaterCombatProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearner;
import com.leon.saintsdragons.server.ai.dragonbrain.learning.DragonCombatLearning;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import com.leon.saintsdragons.util.version.ItemData;
import com.leon.saintsdragons.util.version.Modifiers;
import com.mojang.serialization.Dynamic;
import com.leon.saintsdragons.server.entity.dragons.util.DragonDestructionManager;

import com.leon.saintsdragons.common.config.BiomeSpawnConfig;
import com.leon.saintsdragons.common.particle.raevyx.*;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfig;
import com.leon.saintsdragons.common.config.dragon.DragonElementalDamage;
import com.leon.saintsdragons.common.config.dragon.DragonAttributeConfigLoader;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.common.registry.ModBlocks;
import com.leon.saintsdragons.common.registry.ModTags;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettings;
import com.leon.saintsdragons.server.ai.DragonAirCombatSettingsProvider;
import com.leon.saintsdragons.server.ai.DragonTargetingHelper;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatFlightState;
import com.leon.saintsdragons.server.ai.dragonbrain.tactical.DragonCombatFlightProfile;
import com.leon.saintsdragons.server.ai.dragonbrain.DragonBrain;
import com.leon.saintsdragons.server.ai.dragonbrain.profiles.RaevyxBrain;
import com.leon.saintsdragons.server.ai.navigation.async.VoxelAabbSweeper;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.base.DragonGender;
import com.leon.saintsdragons.server.entity.base.DragonVariant;
import com.leon.saintsdragons.server.entity.base.DragonVariantSet;
import com.leon.saintsdragons.server.entity.base.RideableFlyingDragon;
import com.leon.saintsdragons.server.entity.variant.DragonVariantDefinition;
import com.leon.saintsdragons.server.entity.interfaces.*;
import com.leon.saintsdragons.server.entity.interfaces.DragonSoundProfile;
import com.leon.saintsdragons.server.entity.part.MultipartDragon;
import com.leon.saintsdragons.server.entity.part.RaevyxCollisionState;
import com.leon.saintsdragons.server.entity.dragons.raevyx.handlers.RaevyxInteractionHandler;
import com.leon.saintsdragons.server.entity.dragons.raevyx.handlers.RaevyxAnimationHandler;
import com.leon.saintsdragons.server.entity.dragons.raevyx.handlers.RaevyxSoundProfile;
import com.leon.saintsdragons.server.entity.dragons.raevyx.handlers.RaevyxTamingHandler;
import com.leon.saintsdragons.server.entity.controller.raevyx.RaevyxRiderController;
import com.leon.saintsdragons.server.flight.DragonFlightStateEvaluator;
import com.leon.saintsdragons.server.flight.DragonFlightAnimationProfile;
import com.leon.saintsdragons.server.flight.DragonFlightWakeProfile;
import com.leon.saintsdragons.server.flight.DragonTravelFlight;
import com.leon.saintsdragons.server.flight.DragonRiderFlight;
import com.leon.saintsdragons.server.entity.effect.LightningVisualEntity;
import com.leon.saintsdragons.server.entity.component.ScreenShakeComponent;
import com.leon.saintsdragons.server.entity.component.DragonScreenShakeEmitter;
import com.leon.saintsdragons.server.entity.ability.DragonAimHelper;
import com.leon.saintsdragons.server.entity.ability.DragonCombatAim;
import com.leon.saintsdragons.server.entity.ability.abilities.raevyx.RaevyxThunderfallAbility;
import com.leon.saintsdragons.server.entity.ability.abilities.raevyx.RaevyxThunderlanceAbility;
import com.leon.saintsdragons.server.entity.component.DragonMotionMath;
import com.leon.saintsdragons.server.entity.component.DragonForwardMovementComponent;
import com.leon.saintsdragons.server.entity.component.DragonSeatedIdleComponent;
import com.leon.saintsdragons.server.entity.component.DragonArmorInventory;
import com.leon.saintsdragons.server.entity.interfaces.DragonBannerCarrier;
import com.leon.saintsdragons.server.loot.DragonLootTables;
import com.leon.saintsdragons.server.menu.DragonInventoryMenu;
import com.leon.saintsdragons.server.entity.ability.DragonAbilityType;
import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.common.registry.ModSounds;
import com.leon.saintsdragons.common.network.DragonRiderAction;
import java.util.Map;
import com.leon.saintsdragons.server.world.DragonSpawnRules;
import com.leon.saintsdragons.util.animation.AnimationHelper;
import com.leon.saintsdragons.util.animation.EntityAnimationController;
import com.leon.saintsdragons.util.animation.chimera.ChimeraFlightController;
import com.leon.saintsdragons.util.animation.chimera.ChimeraGroundController;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.particles.ParticleTypes;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.util.GeckoLibUtil;
import javax.annotation.Nonnull;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class Raevyx extends RideableFlyingDragon implements ShakesScreen, DragonAirCombatSettingsProvider, DragonCombatLearner,
        PassiveTreeDestroyer, ScentAssessingDragon, DragonSaddleCarrier, DragonArmorCarrier, DragonBannerCarrier, MultipartDragon {
    private static final RaevyxBrain DRAGON_BRAIN = new RaevyxBrain();
    @Override
    protected ResourceLocation getDragonAttributesId() {
        return DragonAttributeConfigLoader.RAEVYX_ID;
    }

    private static final float TAMING_HEALTH_RATIO = RaevyxStatProfile.Entity.TAMING_HEALTH_RATIO;
    private static final float DEFAULT_DASH_DAMAGE = RaevyxStatProfile.FlashstepAbility.BASE_DAMAGE;
    private static final double GROUND_REND_BOLT_LINK_START_REACH = RaevyxStatProfile.EarthSplitterAbility.BOLT_LINK_START_REACH;
    private static final double GROUND_REND_MAX_LINK_DISTANCE_SQR = RaevyxStatProfile.EarthSplitterAbility.MAX_LINK_DISTANCE_SQR;
    private static final int GROUND_REND_BOLT_LIFETIME = RaevyxStatProfile.EarthSplitterAbility.BOLT_LIFETIME;
    public static final int VARIANT_DEFAULT = 0;
    public static final int VARIANT_NIGHT_GOLD = 1;
    private static final DragonVariantSet VARIANTS = DragonVariantSet.of(
            DragonVariant.of(VARIANT_DEFAULT, "default", 90),
            DragonVariant.of(VARIANT_NIGHT_GOLD, "night_gold", 10)
    );
    public static final int MIN_AMBIENT_DELAY = RaevyxStatProfile.Entity.MIN_AMBIENT_DELAY;
    public static final int MAX_AMBIENT_DELAY = RaevyxStatProfile.Entity.MAX_AMBIENT_DELAY;
    public static final float MODEL_SCALE = RaevyxStatProfile.Entity.MODEL_SCALE;
    public static final int TAKEOFF_ANIMATION_TICKS = RaevyxStatProfile.Entity.TAKEOFF_ANIMATION_TICKS;
    private static final int SCENT_ASSESSMENT_TICKS = RaevyxStatProfile.Entity.SCENT_ASSESSMENT_TICKS;

    @Override
    public int getScentAssessmentDurationTicks() {
        return SCENT_ASSESSMENT_TICKS;
    }

    public static final DragonAirCombatSettings AI_AIR_COMBAT_SETTINGS =
            new DragonAirCombatSettings(
                    TAKEOFF_ANIMATION_TICKS,
                    RaevyxStatProfile.Landing.APPROACH_SPEED,
                    0,
                    64.0D,
                    8.0D,
                    8.0D,
                    5.0D
            );
    private static final int LANDED_RECOVERY_TICKS = RaevyxStatProfile.Entity.LANDED_RECOVERY_TICKS;
    private static final int COMBAT_LANDED_RECOVERY_TICKS = RaevyxStatProfile.Entity.COMBAT_LANDED_RECOVERY_TICKS;
    public static final int AGGRO_TTL_TICKS = RaevyxStatProfile.Entity.AGGRO_TTL_TICKS;
    public static final double BREED_PARTNER_RANGE = RaevyxStatProfile.Entity.BREED_PARTNER_RANGE;
    public static final double BREED_DISTANCE_SQR = RaevyxStatProfile.Entity.BREED_DISTANCE_SQR;
    private static final int GROUND_DODGE_DURATION_TICKS = RaevyxStatProfile.Entity.GROUND_DODGE_DURATION_TICKS;
    private static final int GROUND_DODGE_MOVEMENT_TICKS = RaevyxStatProfile.Entity.GROUND_DODGE_MOVEMENT_TICKS;
    private static final int AIR_DODGE_DURATION_TICKS = RaevyxStatProfile.Entity.AIR_DODGE_DURATION_TICKS;
    private static final int DODGE_IFRAMES_TICKS = RaevyxStatProfile.Entity.DODGE_IFRAMES_TICKS;
    private static final int RIDER_DODGE_COOLDOWN_TICKS = RaevyxStatProfile.Entity.RIDER_DODGE_COOLDOWN_TICKS;
    private static final int FLEX_CONTROL_LOCK_TICKS = RaevyxStatProfile.Entity.FLEX_ANIMATION_TICKS;
    private static final int FLEX_COOLDOWN_TICKS = RaevyxStatProfile.Entity.FLEX_COOLDOWN_TICKS;
    private static final int AI_DODGE_COOLDOWN_TICKS = RaevyxStatProfile.Entity.AI_DODGE_COOLDOWN_TICKS;
    private static final double DODGE_DISTANCE_BLOCKS = RaevyxStatProfile.Entity.DODGE_DISTANCE_BLOCKS;
    private static final double GROUND_DODGE_DISTANCE_BLOCKS = RaevyxStatProfile.Entity.GROUND_DODGE_DISTANCE_BLOCKS;
    private static final double AIR_DODGE_DISTANCE_MULTIPLIER = RaevyxStatProfile.Entity.AIR_DODGE_DISTANCE_MULTIPLIER;
    private static final double DASH_NUDGE_DRAG = RaevyxStatProfile.Entity.DASH_NUDGE_DRAG;
    private static final double MOVE_CLIMB_BODY_SHARE = RaevyxStatProfile.Entity.MOVE_CLIMB_BODY_SHARE;
    private static final float REACTIVE_HIT_DODGE_CHANCE = RaevyxStatProfile.Entity.REACTIVE_HIT_DODGE_CHANCE;
    public static final EntityDataAccessor<Boolean> DATA_LANDED = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SADDLED = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_DRAGON_ARMOR = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_DRAGON_BANNER = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.ITEM_STACK);
    private final DragonBannerInventory bannerInventory = new DragonBannerInventory(this, DATA_DRAGON_BANNER, "RaevyxBanner");
    private final DragonArmorInventory armorInventory = new DragonArmorInventory(this, this::canEquipDragonArmor, armor -> {
        if (!ItemStack.matches(this.entityData.get(DATA_DRAGON_ARMOR), armor)) {
            this.entityData.set(DATA_DRAGON_ARMOR, armor.copy());
        }
    });
    public static final EntityDataAccessor<Float> DATA_SCREEN_SHAKE_AMOUNT = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> DATA_BEAMING = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_BEAM_GLOW = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_RIDER_LANDING_BLEND = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_BEAM_END_SET = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Float> DATA_BEAM_END_X = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> DATA_BEAM_END_Y = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> DATA_BEAM_END_Z = SynchedEntityData.defineId(Raevyx.class,EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> DATA_BEAM_START_SET = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Float> DATA_BEAM_START_X = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> DATA_BEAM_START_Y = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> DATA_BEAM_START_Z = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> DATA_DODGING = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_GROUND_DODGE_RECOVERY_TICKS = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Boolean> DATA_DASHING = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Integer> DATA_RIDER_NUDGE_TICKS = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Float> DATA_RIDER_NUDGE_X = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> DATA_RIDER_NUDGE_Z = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> DATA_RIDER_NUDGE_DRAG = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> DATA_RIDER_NUDGE_STEER_OFFSET = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> DATA_LAST_DASH_RIGHT = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> DATA_GROUND_RENDING = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> DATA_GROUND_REND_START = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.LONG);
    public static final EntityDataAccessor<Integer> DATA_FEEDING_COOLDOWN = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Boolean> DATA_TAMING_STUNNED = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Float> DATA_FLIGHT_PITCH = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> DATA_PITCH_KEY_MODE = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Float> DATA_BEAM_ENERGY = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> DATA_BEAM_DEPLETED = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Float> DATA_ACCUMULATED_ROLL = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> DATA_CUSTOM_DIVE_LOOP_ENABLED = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    public static final float MAX_BEAM_YAW_DEG = RaevyxStatProfile.ThunderlanceAbility.MAX_AIM_YAW_DEGREES;
    public static final float MAX_BEAM_PITCH_DEG = RaevyxStatProfile.ThunderlanceAbility.MAX_AIM_PITCH_DEGREES;
    private static final DragonCombatAim.Profile BEAM_AIM =
            new DragonCombatAim.Profile(MAX_BEAM_YAW_DEG, MAX_BEAM_PITCH_DEG,
                    RaevyxStatProfile.ThunderlanceAbility.AIM_TURN_DEGREES, RaevyxStatProfile.ThunderlanceAbility.AIM_LEAD_TICKS,
                    RaevyxStatProfile.ThunderlanceAbility.AI_AIR_AIM_TURN_DEGREES,
                    RaevyxStatProfile.ThunderlanceAbility.AI_AIR_BODY_TURN_DEGREES);
    public static final double BEAM_RANGE = RaevyxStatProfile.ThunderlanceAbility.RANGE;
    public static final float RIDER_KEY_PITCH_DEG = RaevyxStatProfile.Entity.RIDER_KEY_PITCH_DEG;
    private static final int RIDER_LANDING_BLEND_DURATION = RaevyxStatProfile.Entity.RIDER_LANDING_BLEND_DURATION; // ticks to keep landing blend active after triggering
    private static final double BABY_MAX_HEALTH = RaevyxStatProfile.Entity.BABY_MAX_HEALTH;
    private static final Map<String, VocalEntry> VOCAL_ENTRIES = new VocalEntryBuilder()
            .add("grumble1", AnimationHelper.VOCAL_CONTROLLER, "animation.raevyx.grumble1", ModSounds.RAEVYX_GRUMBLE_1, 0.8f, 0.95f, 0.1f, false, false, false)
            .add("grumble2", AnimationHelper.VOCAL_CONTROLLER, "animation.raevyx.grumble2", ModSounds.RAEVYX_GRUMBLE_2, 0.8f, 0.95f, 0.1f, false, false, false)
            .add("grumble3", AnimationHelper.VOCAL_CONTROLLER, "animation.raevyx.grumble3", ModSounds.RAEVYX_GRUMBLE_3, 0.8f, 0.95f, 0.1f, false, false, false)
            .add("roar", RaevyxAnimationHandler.FAST_ACTION_CONTROLLER, "animation.raevyx.roar", ModSounds.RAEVYX_ROAR, 1.4f, 0.9f, 0.15f, false, false, false)
            .add("flex", RaevyxAnimationHandler.MOVEMENT_CONTROLLER, "animation.raevyx.flex", ModSounds.RAEVYX_FLEX, 1.4f, 0.95f, 0.05f, false, false, false)
            .add("raevyx_hurt", AnimationHelper.INTERACTION_CONTROLLER, "animation.raevyx.hurt", ModSounds.RAEVYX_HURT, 1.2f, 0.95f, 0.1f, true, true, true)
            .add("raevyx_die", AnimationHelper.INTERACTION_CONTROLLER, "animation.raevyx.die", ModSounds.RAEVYX_DIE, 1.5f, 0.95f, 0.1f, false, true, true)
            .build();

    private final ScreenShakeComponent screenShakeComponent;
    private final DragonScreenShakeEmitter shakeEmitter = new DragonScreenShakeEmitter(this);
    private long flexShakeId;
    private final AnimatableInstanceCache dragonCache = GeckoLibUtil.createInstanceCache(this);
    private final DragonBreathPose breathPose = new DragonBreathPose(RaevyxStatProfile.BreathPose.PROFILE);
    private final RaevyxCollisionState collisionState = new RaevyxCollisionState(this);
    public boolean landingFlag = false;
    public boolean landedFlag = false;
    public int landingTimer = 0;
    public int landedTimer = 0;
    private static final float[] TAIL_COUNTER_BANK_DEGREES = {2.0F, 3.0F, 4.0F, 4.0F, 3.0F};
    private static final float TAIL_BANK_FOLLOW_BLEND = RaevyxStatProfile.Entity.TAIL_BANK_FOLLOW_BLEND;
    private final float[] tailBankFollow = new float[TAIL_COUNTER_BANK_DEGREES.length];
    private final float[] previousTailBankFollow = new float[TAIL_COUNTER_BANK_DEGREES.length];
    private final DragonForwardMovementComponent dashDodgeNudge = new DragonForwardMovementComponent(
            this,
            new DragonForwardMovementComponent.StateAccess() {
                @Override
                public void start(int ticks, Vec3 velocity, boolean dashing, boolean dodging, double horizontalDrag) {
                    setRaevyxNudgeState(ticks, velocity, dashing, dodging, horizontalDrag);
                }

                @Override
                public int ticks() {
                    return getRaevyxNudgeTicks();
                }

                @Override
                public void setTicks(int ticks) {
                    setRaevyxNudgeTicks(ticks);
                }

                @Override
                public Vec3 velocity() {
                    return getRaevyxNudgeVector();
                }

                @Override
                public void setVelocity(Vec3 velocity) {
                    setRaevyxNudgeVelocity(velocity);
                }

                @Override
                public double horizontalDrag() {
                    return getRaevyxNudgeDrag();
                }

                @Override
                public void clear() {
                    clearRaevyxNudgeState();
                }
            }
    );
    int dodgeCooldownTicks = 0;
    int aiDodgeCooldownTicks = 0;
    int dodgeIFramesTicks = 0;
    private boolean lastDashWasRight = false;
    private DragonAttack dashAttack = DragonAttack.NONE;
    private final Map<Integer, Integer> dashHitCooldowns = new HashMap<>();
    private boolean groundRending = false;
    @Nullable
    private Vec3 groundRendLeftTrailAnchor = null;
    @Nullable
    private Vec3 groundRendRightTrailAnchor = null;
    private boolean allowGroundBeamDuringStorm = false;
    private int postStandUnlockTicks = 0;
    private final RaevyxTamingHandler tamingController = new RaevyxTamingHandler(this);
    private final RaevyxInteractionHandler lightningInteractionHandler;
    private final RaevyxAnimationHandler animationHandler;
    private final RaevyxRiderController riderController;
    private final RaevyxThunderfallAbility diveImpactAbility;
    private final AnimationController<Raevyx> movementController;
    private final AnimationController<Raevyx> actionController;
    private final AnimationController<Raevyx> fastActionController;
    private final AnimationController<Raevyx> flightController;
    private final AnimationController<Raevyx> vocalController;
    private final AnimationController<Raevyx> interactionController;
    private int tempInvulnTicks = 0;
    private long lastLandingGameTime = Long.MIN_VALUE;
    private Vec3 prevClientBeamEnd = null;
    private Vec3 clientBeamEnd = null;
    private int clientBeamChargeStartTick = -1;
    private int clientBeamFireStartTick = -1;
    private boolean clientWasBeamCharging;
    private boolean clientWasBeaming;
    private boolean clientBeamIntroInitialized;
    private Vec3 beamLookLerp = null;
    private Vec3 beamAimDir = null;
    private float beamYawOffsetRad = 0.0f;
    private float beamPitchOffsetRad = 0.0f;
    private int beamTime = 0;
    private int beamAimRefreshTick = -1;
    private int beamPathRefreshTick = -1;
    private Vec3 beamServerTarget = null;
    private Vec3 aiBeamLockedDirection;
    private long nextAiBeamGameTime;
    private final DragonCombatFlightState combatFlightState = new DragonCombatFlightState(
            this, DragonCombatFlightProfile.raevyx(BEAM_RANGE), this::isAiAirBeamReady,
            () -> isExecutingCombatAction() || isTamingStunned());

    @Override
    public boolean isExecutingCombatAction() {
        return super.isExecutingCombatAction() || isDashing() || isDodging() || isGroundRending();
    }

    private final DragonCombatLearning combatLearning = new DragonCombatLearning(this, DragonCombatLearning.Profile.standard());

    @Override
    public DragonCombatLearning getCombatLearning() {
        return combatLearning;
    }

    @Override
    public boolean canLearnCombat() { return !isTamingStunned(); }

    private boolean aiBeamNeedsFollowup;
    private int aiBeamPursuitTicks;
    private String aiBeamDecision = "idle";
    private boolean aiBeamRetreatActive;
    private Vec3 aiBeamRetreatVelocity = Vec3.ZERO;

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return dragonCache;
    }

    private boolean getBooleanData(EntityDataAccessor<Boolean> accessor) {
        return this.entityData.get(accessor);
    }
    private void setBooleanData(EntityDataAccessor<Boolean> accessor, boolean value) {
        this.entityData.set(accessor, value);
    }
    private int getIntegerData(EntityDataAccessor<Integer> accessor) {
        return this.entityData.get(accessor);
    }

    private float getFloatData(EntityDataAccessor<Float> accessor) {
        return this.entityData.get(accessor);
    }

    public boolean isCustomDiveLoopEnabled() {
        return this.entityData.get(DATA_CUSTOM_DIVE_LOOP_ENABLED);
    }

    private void syncCustomDiveLoopEnabled() {
        boolean enabled = getConfiguredDragonAttributes().extraBoolean("dive_loop_enabled", true);
        if (this.entityData.get(DATA_CUSTOM_DIVE_LOOP_ENABLED) != enabled) {
            this.entityData.set(DATA_CUSTOM_DIVE_LOOP_ENABLED, enabled);
        }
    }

    @Override
    public boolean supportsRiderPitchLock() {
        return true;
    }

    @Override
    public boolean supportsRiderWaterBreach() {
        return true;
    }

    @Override
    public RiderDualAbilityBinding getSecondaryRiderDualAbility() {
        return RiderDualAbilityBinding.ticks(ModAbilities.RAEVYX_TEMPEST_ASCENDANT.getName(),
                new RiderAbilityBinding(ModAbilities.RAEVYX_EARTH_SPLITTER.getName(), RiderAbilityBinding.Activation.PRESS), 6);
    }

    @Override
    protected boolean supportsRiderAction(DragonRiderAction action) {
        if (isGroundRending()) {
            return false;
        }
        return switch (action) {
            case DOUBLE_TAP_A, DOUBLE_TAP_D, DOUBLE_TAP_W, DOUBLE_TAP_S,
                 ABILITY_USE, ABILITY_STOP, OPEN_INVENTORY -> true;
            default -> super.supportsRiderAction(action);
        };
    }

    @Override
    protected void onRiderOpenInventory(Player player) {
        if (player instanceof ServerPlayer serverPlayer) openEquipmentInventory(serverPlayer);
    }

    @Override
    public void openEquipmentInventory(ServerPlayer player) {
        if (!isAlive() || isBaby() || !isOwnedBy(player) || player.distanceToSqr(this) >= 64.0D) return;
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, ignored) -> new DragonInventoryMenu(containerId, inventory, this), getDisplayName()));
    }

    @Override
    public boolean hasSaddle() {
        return this.entityData.get(DATA_SADDLED);
    }

    @Override
    public void setSaddle(boolean saddled) {
        this.entityData.set(DATA_SADDLED, saddled);
        if (!saddled && !level().isClientSide && isVehicle()) ejectPassengers();
    }

    @Override
    public boolean canRemoveSaddle() {
        return !isVehicle() || onGround() && !isAerial() && !isInWaterOrBubble();
    }

    @Override
    protected boolean canAddPassenger(@NotNull Entity passenger) {
        return hasSaddle() && super.canAddPassenger(passenger);
    }

    @Override
    public boolean canBeControlledBy(Player player) {
        return hasSaddle() && super.canBeControlledBy(player);
    }

    @Override
    public Container getDragonArmorInventory() {
        return armorInventory;
    }

    @Override
    public DragonBannerInventory getDragonBannerInventory() {
        return bannerInventory;
    }

    @Override
    public boolean canEquipDragonArmor(ItemStack stack) {
        return stack.is(ModItems.RAEVYX_ARMOR_SET.get());
    }

    @Override
    public ItemStack getDragonArmor() {
        return level().isClientSide ? this.entityData.get(DATA_DRAGON_ARMOR) : armorInventory.getItem(0);
    }

    public boolean canFeed() {
        int cooldownTicks = this.entityData.get(DATA_FEEDING_COOLDOWN);
        return cooldownTicks <= 0;
    }

    public void setFeedingCooldown(int ticks) {
        this.entityData.set(DATA_FEEDING_COOLDOWN, ticks);
    }

    @Override
    protected DragonVariantSet getVariantSet() {
        return VARIANTS;
    }

    @Override
    public boolean isTamingStunned() {
        return this.entityData.get(DATA_TAMING_STUNNED);
    }

    public void enterTamingStun() {
        tamingController.enterStun();
    }

    public void setTamingRecoveryTarget(float targetHealth) {
        tamingController.setRecoveryTarget(targetHealth);
    }

    public void clearTamingRecovery() {
        tamingController.clearRecovery();
    }

    public void incrementTamingFailures() {
        tamingController.incrementFailures();
    }

    public void resetTamingFailures() {
        tamingController.resetFailures();
    }

    public boolean isReadyForTamingFeed() {
        return tamingController.isReadyForTamingFeed();
    }

    public boolean isBelowTamingThreshold() {
        return this.getHealth() <= getTamingThreshold();
    }

    public float getTamingThreshold() {
        double fallback = this.getMaxHealth() * TAMING_HEALTH_RATIO;
        double configured = DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.RAEVYX_ID)
                .extraDouble("taming_stun_health", fallback);
        double clamped = Math.max(0.0D, Math.min(configured, this.getMaxHealth()));
        return (float) clamped;
    }

    public long getLastLandingGameTime() {
        return lastLandingGameTime;
    }

    @Override
    protected boolean isRiderTakeoffLocked() {
        return isGroundRending() || isTakeoffLocked();
    }

    @Override
    protected void afterStandardLandingStateReset() {
        this.setLanded(true);
        this.landingTimer = 0;
    }

    @Override
    protected void resetTimeFlyingAfterLanding() {
        this.timeFlying = 0;
    }

    @Override
    protected void onStandardServerLanding() {
        this.lastLandingGameTime = level().getGameTime();
    }

    public void handleAiLandingComplete() {
        if (isInWaterOrBubble()) {
            suppressSleep(60);
            completeTouchdownLanding(LandingSource.AI);
            return;
        }
        if (!level().isClientSide) {
            triggerHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.LANDED);
            getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_LANDED.get(), 1.0f, 1.0f, 72);
            suppressSleep(60);
        }
        completeTouchdownLanding(LandingSource.AI);
        startStandardLandedRecovery(getTarget() != null && isTargetValid(getTarget())
                ? COMBAT_LANDED_RECOVERY_TICKS : LANDED_RECOVERY_TICKS);
    }

    @Override
    protected Brain.Provider<Raevyx> brainProvider() {
        return DRAGON_BRAIN.brainProvider();
    }

    @Override
    protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        return DragonBrain.makeBrain(DRAGON_BRAIN, dynamic);
    }

    @Override
    protected void customServerAiStep() {
        if (isVehicle() && !hasSaddle()) ejectPassengers();
        DragonBrain.tick(DRAGON_BRAIN, this);
        super.customServerAiStep();
    }

    @Override
    public DragonWaterCombatProfile getWaterCombatProfile() {
        return RaevyxStatProfile.WaterSurfaceCombat.PROFILE;
    }

    @Override
    public DragonAirCombatSettings getAiAirCombatSettings() {
        return AI_AIR_COMBAT_SETTINGS;
    }

    @Override
    public DragonCombatFlightState getCombatFlightState() {
        return combatFlightState;
    }

    @Override
    protected void completeGroundedAerialRecoveryLanding() {
        handleAiLandingComplete();
    }

    @Override
    public boolean isInSittingPose() {
        return super.isInSittingPose() && !(this.isVehicle() || this.isPassenger() || this.isFlying());
    }

    public Raevyx(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.screenShakeComponent = new ScreenShakeComponent(this, DATA_SCREEN_SHAKE_AMOUNT, 0.34F);
        this.setMaxUpStep(1.25F);
        this.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.WATER, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.WATER_BORDER, -1.0F);
        this.setPathfindingMalus(BlockPathTypes.FENCE, -1.0F);
        this.lightningInteractionHandler = new RaevyxInteractionHandler(this);
        this.animationHandler = new RaevyxAnimationHandler(this);
        this.riderController = new RaevyxRiderController(this);
        this.diveImpactAbility = new RaevyxThunderfallAbility(this);
        this.movementController = new ChimeraGroundController<>(this, 2, animationHandler::movementPredicate);
        this.actionController = new EntityAnimationController<>(this, RaevyxAnimationHandler.ACTION_CONTROLLER, 3, state -> {
            if (isTamingStunned()) {
                return PlayState.STOP;
            }
            return animationHandler.raevyxActionPredicate(state);
        });
        this.fastActionController = new EntityAnimationController<>(this, RaevyxAnimationHandler.FAST_ACTION_CONTROLLER, 1, animationHandler::raevyxFastActionPredicate);
        this.flightController = new ChimeraFlightController<>(this, getFlightAnimationTransitionTicks(),
                animationHandler::flightPredicate, RaevyxStatProfile.FlightAnimation.MOMENTUM_BONES);
        this.vocalController = new EntityAnimationController<>(this, AnimationHelper.VOCAL_CONTROLLER, 2, AnimationHelper::vocalIdle);
        this.interactionController = new EntityAnimationController<>(this, AnimationHelper.INTERACTION_CONTROLLER, 1, AnimationHelper::interactionIdle);
        setupAnimationControllers();
        seedAmbientSoundTimer(MIN_AMBIENT_DELAY, MAX_AMBIENT_DELAY, 80);

        if (!level.isClientSide) {
            applyConfiguredAttributes();
            setHealth(getMaxHealth());
        }
    }

    @Override
    protected DragonRiderFlight.Config getRiderFlightConfig() {
        return new DragonRiderFlight.Config(
                true,
                5,
                0.55D,
                TAKEOFF_ANIMATION_TICKS,
                0.45D,
                TAKEOFF_ANIMATION_TICKS
        );
    }

    @Override
    protected void onRiderDiveExited(Player rider, double diveIntensity) {
        DragonAdvancements.RAEVYX_DIVE_EXIT.award(rider);
    }

    @Override
    protected void onTakeoffStarted() {
        this.timeFlying = 0;
        this.landingFlag = false;
        this.landingTimer = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        DragonAttributeConfig config = DragonAttributeConfigLoader.getInstance().getConfig(DragonAttributeConfigLoader.RAEVYX_ID);
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, config.maxHealth())
                .add(Attributes.MOVEMENT_SPEED, config.groundWalkSpeed(RaevyxStatProfile.Entity.GROUND_WALK_SPEED))
                .add(Attributes.FOLLOW_RANGE, RaevyxStatProfile.Entity.ATTRIBUTE_FOLLOW_RANGE)
                .add(Attributes.FLYING_SPEED, config.flyingSpeed())
                .add(Attributes.KNOCKBACK_RESISTANCE, RaevyxStatProfile.Entity.ATTRIBUTE_KNOCKBACK_RESISTANCE)
                .add(Attributes.ARMOR, config.armor());
    }
    private int hurtSoundCooldown = 0;
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SADDLED, false);
        this.entityData.define(DATA_DRAGON_ARMOR, ItemStack.EMPTY);
        this.entityData.define(DATA_DRAGON_BANNER, ItemStack.EMPTY);
        this.entityData.define(DATA_STORM_AURA, false);
        this.entityData.define(DATA_STORMS_WRATH_ROAR, false);
        this.entityData.define(DATA_VFX_COLOR, RaevyxVfxColor.DEFAULT);
        this.entityData.define(DATA_GROUND_STORM_START, -1L);
        this.entityData.define(DATA_STORM_AIR_CAST, false);
        this.entityData.define(DATA_SCREEN_SHAKE_AMOUNT, 0.0F);
        this.entityData.define(DATA_BEAMING, false);
        this.entityData.define(DATA_BEAM_GLOW, false);
        this.entityData.define(DATA_RIDER_LANDING_BLEND, false);
        this.entityData.define(DATA_BEAM_END_SET, false);
        this.entityData.define(DATA_BEAM_END_X, 0f);
        this.entityData.define(DATA_BEAM_END_Y, 0f);
        this.entityData.define(DATA_BEAM_END_Z, 0f);
        this.entityData.define(DATA_BEAM_START_SET, false);
        this.entityData.define(DATA_BEAM_START_X, 0f);
        this.entityData.define(DATA_BEAM_START_Y, 0f);
        this.entityData.define(DATA_BEAM_START_Z, 0f);
        this.entityData.define(DATA_FEEDING_COOLDOWN, 0);
        this.entityData.define(DATA_TAMING_STUNNED, false);
        this.entityData.define(DATA_FLIGHT_PITCH, 0f);
        this.entityData.define(DATA_PITCH_KEY_MODE, false);
        this.entityData.define(DATA_BEAM_ENERGY, 1.0f); // Start with full energy
        this.entityData.define(DATA_BEAM_DEPLETED, false); // Start unlocked
        this.entityData.define(DATA_ACCUMULATED_ROLL, 0.0f); // Start upright
        this.entityData.define(DATA_CUSTOM_DIVE_LOOP_ENABLED, true);
    }

    @Override
    protected void defineRideableDragonData() {
        this.entityData.define(DATA_LANDED, false);
        this.entityData.define(DATA_DODGING, false);
        this.entityData.define(DATA_GROUND_DODGE_RECOVERY_TICKS, 0);
        this.entityData.define(DATA_DASHING, false);
        this.entityData.define(DATA_RIDER_NUDGE_TICKS, 0);
        this.entityData.define(DATA_RIDER_NUDGE_X, 0.0F);
        this.entityData.define(DATA_RIDER_NUDGE_Z, 0.0F);
        this.entityData.define(DATA_RIDER_NUDGE_DRAG, 1.0F);
        this.entityData.define(DATA_RIDER_NUDGE_STEER_OFFSET, 0.0F);
        this.entityData.define(DATA_LAST_DASH_RIGHT, false);
        this.entityData.define(DATA_GROUND_RENDING, false);
        this.entityData.define(DATA_GROUND_REND_START, -1L);
    }

    @Override
    protected boolean canUseResolvedRidingAbility(DragonAbilityType<?, ?> abilityType) {
        if (isBaby() || isGroundRending() || areRiderControlsLocked()) {
            return false;
        }
        return super.canUseResolvedRidingAbility(abilityType);
    }

    @Override
    protected boolean isRidingAbilityAllowed(DragonAbilityType<?, ?> abilityType) {
        return abilityType == ModAbilities.RAEVYX_VOLTFANG
            || abilityType == ModAbilities.RAEVYX_IMPALER
            || abilityType == ModAbilities.RAEVYX_THUNDERLANCE
            || abilityType == ModAbilities.RAEVYX_TEMPEST_ASCENDANT
            || abilityType == ModAbilities.RAEVYX_EARTH_SPLITTER
            || abilityType == ModAbilities.RAEVYX_STORMS_WRATH;
    }

    @Override
    public <T extends DragonEntity> void tryActivateAbility(DragonAbilityType<T, ?> abilityType) {
        if (isBaby()) {
            return;
        }
        super.tryActivateAbility(abilityType);
    }


    @Override
    protected boolean isRiderInputLocked(Player player) {
        return areRiderControlsLocked();
    }

    @Override
    protected boolean handleCustomRiderAction(ServerPlayer player, DragonRiderAction action,
                                              String abilityName, boolean locked) {
        if (isGroundRending()) {
            return false;
        }

        return switch (action) {
            case DOUBLE_TAP_W -> {
                onRiderDash(player);
                yield true;
            }
            case DOUBLE_TAP_A -> {
                onRiderDodge(player, true);
                yield true;
            }
            case DOUBLE_TAP_S -> {
                onRiderBackwardDodge(player);
                yield true;
            }
            case DOUBLE_TAP_D -> {
                onRiderDodge(player, false);
                yield true;
            }
            default -> false;
        };
    }

    @Override
    protected RiderFlexSpec getRiderFlexSpec() {
        return new RiderFlexSpec(FLEX_CONTROL_LOCK_TICKS, FLEX_COOLDOWN_TICKS);
    }

    @Override
    protected boolean canRiderFlex(ServerPlayer player, RiderFlexSpec spec) {
        return super.canRiderFlex(player, spec)
                && !isBaby()
                && onGround()
                && !isFlying()
                && !isTakeoff()
                && !isLanding()
                && !isInWaterOrBubble()
                && !isGroundRending()
                && !isBeaming();
    }

    @Override
    protected void playRiderFlex(ServerPlayer player, RiderFlexSpec spec) {
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        if (!entityData.get(DATA_STORMS_WRATH_ROAR) && !isSleeping() && !isSleepTransitioning() && !isStayOrSitMuted()) {
            setRoarVisualsActive(true);
        }
        getSoundHandler().playVocal("flex");
    }

    @Override
    public @Nullable RoarVfxProfile getRoarVfxProfile() {
        if (isBaby()) return null;
        return entityData.get(DATA_STORMS_WRATH_ROAR)
                ? RaevyxStatProfile.StormsWrathAbility.ROAR_VISUALS : RaevyxStatProfile.Entity.FLEX_ROAR_VISUALS;
    }

    public long startStormsWrathRoar() {
        if (level().isClientSide) return 0L;
        cancelBroadcastScreenShake(flexShakeId);
        flexShakeId = 0L;
        entityData.set(DATA_STORMS_WRATH_ROAR, true);
        setRoarVisualsActive(true);
        ScreenShakeProfile shake = RaevyxStatProfile.StormsWrathAbility.SCREEN_SHAKE;
        return broadcastScreenShake(shake, shake.durationTicks());
    }

    public void endStormsWrathRoar(long shakeId) {
        if (level().isClientSide || !entityData.get(DATA_STORMS_WRATH_ROAR)) return;
        cancelBroadcastScreenShake(shakeId);
        entityData.set(DATA_STORMS_WRATH_ROAR, false);
        setRoarVisualsActive(false);
    }

    @Override
    public void playEatMovingSound() {
        if (!level().isClientSide) {
            getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_EAT.get(), 1.0F, isBaby() ? 1.6F : 1.0F, 56);
        }
    }

    public Vec3 computeBeamStartFallback(float partialTicks) {
        double x = Mth.lerp(partialTicks, this.xo, this.getX());
        double y = Mth.lerp(partialTicks, this.yo, this.getY());
        double z = Mth.lerp(partialTicks, this.zo, this.getZ());
        float yawDeg = Mth.lerp(partialTicks, this.yHeadRotO, this.yHeadRot);
        float pitchDeg = Mth.lerp(partialTicks, this.xRotO, this.getXRot());
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        double R = (-0.5 / 16.0) * MODEL_SCALE;
        double U = (47.26875 / 16.0) * MODEL_SCALE;
        double F = (98.75 / 16.0) * MODEL_SCALE;
        double cp = Math.cos(pitch), sp = Math.sin(pitch);
        double up = U * cp - F * sp;
        double fwd = U * sp + F * cp;
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        double offX = R * cy - fwd * sy;
        double offZ = R * sy + fwd * cy;
        return new Vec3(x + offX, y + up, z + offZ);
    }

    public Vec3 getBeamStartAnchor(float partialTicks) {
        Vec3 clientBone = getClientLocatorPosition("beamBoneOrigin");
        if (clientBone != null) {
            return clientBone;
        }
        return computeBeamStartFallback(partialTicks);
    }

    public DragonBreathPose getBreathPose() { return breathPose; }

    @Override
    public RaevyxCollisionState getCollisionState() {
        return collisionState;
    }

    @Override
    protected boolean updatesModelPoseOnServer() {
        return true;
    }

    public boolean isBeaming() { return getBooleanData(DATA_BEAMING); }
    public void setBeaming(boolean beaming) {
        boolean wasBeaming = getBooleanData(DATA_BEAMING);
        setBooleanData(DATA_BEAMING, beaming);
        if (!beaming) {
            clearBeamPath();
            beamTime = 0;
            beamServerTarget = null;
        }
        if (!beaming || !wasBeaming) {
            resetBeamAim();
        }
        if (beaming && !wasBeaming) {
            beamTime = 0;
            beamServerTarget = createInitialBeamTarget();
        }
    }

    public boolean isBeamGlowActive() {
        return this.entityData.get(DATA_BEAM_GLOW);
    }

    public void setBeamGlowActive(boolean active) {
        this.entityData.set(DATA_BEAM_GLOW, active);
    }

    public float getBeamEnergy() {
        return this.entityData.get(DATA_BEAM_ENERGY);
    }

    public void setBeamEnergy(float energy) {
        float clampedEnergy = Math.max(0.0f, Math.min(1.0f, energy));
        this.entityData.set(DATA_BEAM_ENERGY, clampedEnergy);
        if (clampedEnergy >= 0.999f && isBeamDepleted()) {
            setBeamDepleted(false);
        }
    }

    public void consumeBeamEnergy(float amount) {
        setBeamEnergy(getBeamEnergy() - amount);
    }

    public void regenerateBeamEnergy(float amount) {
        setBeamEnergy(getBeamEnergy() + amount);
    }

    public boolean hasBeamEnergy() {
        return getBeamEnergy() > 0.01f;
    }

    public boolean isBeamDepleted() {
        return this.entityData.get(DATA_BEAM_DEPLETED);
    }

    public void setBeamDepleted(boolean depleted) {
        this.entityData.set(DATA_BEAM_DEPLETED, depleted);
    }

    public boolean canUseBeam() {
        return hasBeamEnergy() && !isBeamDepleted();
    }

    public boolean isAiBeamReady() {
        return canUseBeam() && !aiBeamNeedsFollowup && level().getGameTime() >= nextAiBeamGameTime;
    }

    public boolean isAiAirBeamReady() {
        LivingEntity target = getTarget();
        return canUseBeam() && getAiBeamCooldownTicks() == 0 && (isAerial() || !aiBeamNeedsFollowup)
                && getBeamEnergy() >= 0.6F && target != null && target.isAlive()
                && !DragonTargetingHelper.isBiteOnlyPreyTarget(this, target)
                && !RaevyxThunderlanceAbility.isAtAiBeamMercyThreshold(target)
                && combatManager.getAiStartBlockReason(ModAbilities.RAEVYX_THUNDERLANCE, !isAerial()) == null;
    }

    public boolean usesAiAirBeamPacing() {
        return isAerial() && getTarget() != null;
    }

    public int getAiBeamCooldownTicks() {
        return (int) Math.max(0L, nextAiBeamGameTime - level().getGameTime());
    }

    public void setAiBeamDecision(String decision) {
        aiBeamDecision = decision;
    }

    public String getAiBeamStatus() {
        return aiBeamDecision + (aiBeamNeedsFollowup ? ":awaiting-followup" : "");
    }

    public void finishAiBeam(boolean airCombatPacing, boolean fired) {
        int minCooldown = airCombatPacing ? RaevyxStatProfile.ThunderlanceAbility.AI_AIR_TARGET_COOLDOWN_MIN_TICKS
                : RaevyxStatProfile.ThunderlanceAbility.AI_POST_BEAM_COOLDOWN_MIN_TICKS;
        int maxCooldown = airCombatPacing ? RaevyxStatProfile.ThunderlanceAbility.AI_AIR_TARGET_COOLDOWN_MAX_TICKS
                : RaevyxStatProfile.ThunderlanceAbility.AI_POST_BEAM_COOLDOWN_MAX_TICKS;
        int cooldown = fired ? minCooldown + getRandom().nextInt(maxCooldown - minCooldown + 1)
                : RaevyxStatProfile.ThunderlanceAbility.AI_ABORTED_START_COOLDOWN_TICKS;
        nextAiBeamGameTime = level().getGameTime() + cooldown;
        aiBeamNeedsFollowup = fired && !airCombatPacing;
        aiBeamPursuitTicks = 0;
        getAiCombatPacing().setCadenceCooldownMin(10);
        clearAiBeamRetreat();
    }

    public void recordAiBeamFollowup() {
        aiBeamNeedsFollowup = false;
        aiBeamPursuitTicks = 0;
    }

    private void tickAiBeamPursuit() {
        if (!aiBeamNeedsFollowup) return;
        if (usesAiAirBeamPacing()) {
            recordAiBeamFollowup();
            return;
        }
        LivingEntity target = getTarget();
        Vec3 movement = position().subtract(new Vec3(xo, yo, zo));
        if (target != null && target.isAlive() && !isVehicle() && getActiveAbility() == null
                && movement.lengthSqr() > 0.0025D
                && movement.dot(target.position().subtract(position())) > 0.0D) {
            if (++aiBeamPursuitTicks >= 60) recordAiBeamFollowup();
        } else {
            aiBeamPursuitTicks = 0;
        }
    }

    public boolean hasAiBeamShot(LivingEntity target, double range) {
        return getAiBeamShot(target, range) == DragonCombatAim.Shot.ALIGNED;
    }

    public DragonCombatAim.Shot getAiBeamShot(LivingEntity target, double range) {
        Vec3 origin = getBeamStartAnchor(1.0F);
        if (origin == null || target == null) return DragonCombatAim.Shot.NO_TARGET;
        Vec3 direction = refreshBeamAimDirection(origin, true);
        origin = getBeamStartAnchor(1.0F);
        if (isBeaming() && updateBeamPathFromAim()) origin = getBeamStartPosition();
        if (origin == null) return DragonCombatAim.Shot.NO_TARGET;
        return getCombatAim().assess(origin, direction, target, range, 0.55D, null);
    }

    public void lockAiBeamDirection(Vec3 direction) {
        getCombatAim().clear();
        aiBeamLockedDirection = direction.normalize();
        beamAimRefreshTick = -1;
        beamPathRefreshTick = -1;
    }

    public void clearAiBeamRetreat() {
        aiBeamLockedDirection = null;
        beamAimRefreshTick = -1;
        beamPathRefreshTick = -1;
        if (aiBeamRetreatActive) {
            dashDodgeNudge.cancelActive();
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
        }
        aiBeamRetreatActive = false;
    }

    public boolean canRetreatWithAiBeam(Vec3 displacement) {
        if ((!aiBeamRetreatActive && !onGround()) || isAerial() || isInWaterOrBubble() || isInLava() || isVehicle()
                || (isTamingStunned() && !isTame())) return false;
        AABB body = getBoundingBox();
        AABB swept = body.expandTowards(displacement).inflate(0.1D);
        if (!level().hasChunksAt(BlockPos.containing(swept.minX, swept.minY - 1.0D, swept.minZ),
                BlockPos.containing(swept.maxX, swept.maxY, swept.maxZ))) return false;
        int steps = Math.max(1, (int) Math.ceil(displacement.length() / 0.5D));
        for (int i = 1; i <= steps; i++) {
            AABB moved = body.move(displacement.scale((double) i / steps));
            if (!level().getWorldBorder().isWithinBounds(moved)
                    || !level().noCollision(this, moved) || level().containsAnyLiquid(moved)) return false;
            // Check all four feet: a wide body overlapping one block is not safe footing.
            for (int corner = 0; corner < 4; corner++) {
                double x = (corner & 1) == 0 ? moved.minX + 0.2D : moved.maxX - 0.2D;
                double z = (corner & 2) == 0 ? moved.minZ + 0.2D : moved.maxZ - 0.2D;
                AABB foot = new AABB(x - 0.1D, moved.minY - 0.3D, z - 0.1D,
                        x + 0.1D, moved.minY + 0.01D, z + 0.1D);
                if (!level().getBlockCollisions(this, foot).iterator().hasNext()
                        || level().containsAnyLiquid(foot)) return false;
            }
        }
        return true;
    }

    public boolean beginAiBeamRetreat(Vec3 displacement, int ticks) {
        if (isInRestState() || dashDodgeNudge.isActive() || ticks <= 0 || !canRetreatWithAiBeam(displacement)) return false;
        aiBeamRetreatVelocity = displacement.scale(1.0D / ticks);
        dashDodgeNudge.startDodge(aiBeamRetreatVelocity, ticks);
        aiBeamRetreatActive = true;
        aiDodgeCooldownTicks = Math.max(aiDodgeCooldownTicks, ticks + 20);
        animationHandler.triggerDodgeBackwardAnimation();
        return true;
    }

    public boolean isRiderPitchKeyMode() {
        return this.entityData.get(DATA_PITCH_KEY_MODE);
    }

    public void setRiderPitchKeyMode(boolean enabled) {
        this.entityData.set(DATA_PITCH_KEY_MODE, enabled);
    }

    public void setBeamEndPosition(@Nullable Vec3 pos) {

        if (pos == null) {
            this.entityData.set(DATA_BEAM_END_SET, false);
        } else {
            this.entityData.set(DATA_BEAM_END_SET, true);
            this.entityData.set(DATA_BEAM_END_X, (float) pos.x);
            this.entityData.set(DATA_BEAM_END_Y, (float) pos.y);
            this.entityData.set(DATA_BEAM_END_Z, (float) pos.z);
        }
    }

    public Vec3 getBeamEndPosition() {
        if (!getBooleanData(DATA_BEAM_END_SET)) return null;
        return new Vec3(
                getFloatData(DATA_BEAM_END_X),
                getFloatData(DATA_BEAM_END_Y),
                getFloatData(DATA_BEAM_END_Z)
        );
    }

    public Vec3 getClientBeamEndPosition(float partialTicks) {
        if (clientBeamEnd != null && prevClientBeamEnd != null) {
            Vec3 d = clientBeamEnd.subtract(prevClientBeamEnd);
            return prevClientBeamEnd.add(d.scale(partialTicks));
        }
        Vec3 serverPos = getBeamEndPosition();
        return clientBeamEnd != null ? clientBeamEnd : (serverPos != null ? serverPos : Vec3.ZERO);
    }

    public void setBeamStartPosition(@Nullable Vec3 pos) {
        if (pos == null) {
            this.entityData.set(DATA_BEAM_START_SET, false);
        } else {
            this.entityData.set(DATA_BEAM_START_SET, true);
            this.entityData.set(DATA_BEAM_START_X, (float) pos.x);
            this.entityData.set(DATA_BEAM_START_Y, (float) pos.y);
            this.entityData.set(DATA_BEAM_START_Z, (float) pos.z);
        }
    }

    public Vec3 getBeamStartPosition() {
        if (!getBooleanData(DATA_BEAM_START_SET)) return null;
        return new Vec3(
                getFloatData(DATA_BEAM_START_X),
                getFloatData(DATA_BEAM_START_Y),
                getFloatData(DATA_BEAM_START_Z)
        );
    }

    public void syncBeamPath(@Nullable Vec3 start, @Nullable Vec3 end) {
        setBeamStartPosition(start);
        setBeamEndPosition(end);
    }

    public void clearBeamPath() {
        setBeamStartPosition(null);
        setBeamEndPosition(null);
    }

    public boolean updateBeamPathFromAim() {
        if (beamPathRefreshTick == tickCount && getBeamStartPosition() != null && getBeamEndPosition() != null) {
            return true;
        }

        Vec3 origin = getBeamStartAnchor(1.0f);
        if (origin == null) {
            clearBeamPath();
            return false;
        }

        boolean smoothAim = getControllingPassenger() == null;
        Vec3 aimDir = refreshBeamAimDirection(origin, smoothAim);
        if (aimDir == null || aimDir.lengthSqr() < 1.0E-6) {
            clearBeamPath();
            return false;
        }

        Vec3 alignedOrigin = getBeamStartAnchor(1.0F);
        if (alignedOrigin != null) origin = alignedOrigin;
        syncBeamPath(origin, traceBeamImpact(origin, aimDir));
        beamPathRefreshTick = tickCount;
        return true;
    }

    private Vec3 traceBeamImpact(Vec3 origin, Vec3 aimDir) {
        Vec3 reach = origin.add(aimDir.scale(BEAM_RANGE));
        var context = new ClipContext(origin, reach, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this);
        var hit = level().clip(context);
        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            return reach;
        }
        return hit.getLocation();
    }
    @Override
    protected boolean normalizeFlyingStateRequest(boolean flying) {
        return flying && !isBaby();
    }

    @Override
    protected boolean canApplyFlyingState(boolean flying) {
        return isAiWaterBreachTakeoffActive() || flying || !isVehicle() || isOrderedToSit() || onGround();
    }

    @Override
    protected double getRedirectedFlyingTakeoffVelocity() {
        return 0.11D;
    }

    @Override
    protected int getRedirectedFlyingTakeoffTicks() {
        return TAKEOFF_ANIMATION_TICKS;
    }

    @Override
    protected boolean normalizeTakeoffStateRequest(boolean takeoff) {
        return takeoff && !isBaby();
    }

    @Override
    protected void onTakeoffStateStarted() {
        setLanded(false);
        triggerHitboxAnimation(AnimationHelper.FLIGHT_CONTROLLER,
                getControllingPassenger() != null ? AnimationHelper.RIDER_TAKEOFF : AnimationHelper.TAKEOFF);
        float pitch = 0.94f + getRandom().nextFloat() * 0.12f;
        getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_TAKEOFF.get(), 1.2f, pitch, 56);
    }

    @Override
    protected void onFlyingStateChanged(boolean wasFlying, boolean flying) {
        if (flying) {
            setLanded(false);
        }
        super.onFlyingStateChanged(wasFlying, flying);
    }

    @Override
    protected boolean normalizeHoveringStateRequest(boolean hovering) {
        return hovering && !isBaby();
    }

    public boolean isActuallyRunning() {
        if (isFlying()) return false;
        int s = level().isClientSide ? getEffectiveGroundState() : this.entityData.get(DATA_GROUND_MOVE_STATE);
        return s == 2;
    }


    @Override
    protected boolean canApplyLandingState(boolean landing) {
        return !(landing && isVehicle()) && super.canApplyLandingState(landing);
    }

    @Override
    protected void onLandingDataSet(boolean landing) {
        if (landing) {
            landingTimer = 0;
            this.setTakeoff(false);
            this.setHovering(false);
            this.landingFlag = true;
        } else {
            this.landingFlag = false;
        }
    }

    public void setLanded(boolean landed) {
        this.entityData.set(DATA_LANDED, landed);
        if (landed) {
            landedTimer = 0;
            landedFlag = true;
        } else {
            landedFlag = false;
        }
    }

    public int getSyncedFlightMode() { return getIntegerData(DATA_FLIGHT_MODE); }

    public int getGroundMoveState() { return getIntegerData(DATA_GROUND_MOVE_STATE); }
    
    public DragonFlightStateEvaluator.VisualState getVisualFlightState(float partialTick) {
        return evaluateVisualFlightState(partialTick, getFlightPitchRadians(partialTick));
    }

    @Override
    public DragonFlightAnimationProfile getFlightAnimationProfile() {
        return RaevyxStatProfile.FlightAnimation.ANIMATION_PROFILE;
    }

    @Override
    public DragonFlightWakeProfile getFlightWakeProfile() {
        return RaevyxStatProfile.FlightAnimation.WATER_WAKE;
    }

    @Override
    public DragonTravelFlight getTravelFlight() {
        return RaevyxStatProfile.TravelFlight.SETTINGS;
    }

    @Override
    public boolean canStartTravelFlight() {
        return !hasNearbyAssignedBabies(Raevyx.class);
    }

    @Override
    protected float computeAiDivePoseTarget(Vec3 velocity) {
        float target = super.computeAiDivePoseTarget(velocity);
        if (isTame() || isVehicle()) return target;

        double descent = Mth.clampedMap(-velocity.y, RaevyxStatProfile.FlightAnimation.WILD_DIVE_START_DESCENT,
                RaevyxStatProfile.FlightAnimation.WILD_DIVE_FULL_DESCENT, 0.0D, 1.0D);
        target *= (float) Mth.smoothstep(descent);
        // Ease into the tuck on a sustained dive. Braking can open the wings at the normal blend rate.
        float current = getDivePose(1.0F);
        return target > current ? Mth.lerp(RaevyxStatProfile.FlightAnimation.WILD_DIVE_ENTRY_RESPONSE, current, target) : target;
    }

    @Override
    protected float computeAiFlightPitchTarget(Vec3 velocity) {
        float pitch = super.computeAiFlightPitchTarget(velocity);
        if (isTame() || isVehicle() || pitch >= 0.0F) return pitch;
        float maxNoseDown = Mth.lerp(getDivePose(1.0F),
                RaevyxStatProfile.FlightAnimation.WILD_DESCENT_PITCH_DEGREES * Mth.DEG_TO_RAD, Mth.HALF_PI);
        return Math.max(pitch, -maxNoseDown);
    }

    @Override
    public boolean isFlightBlendActive() {
        return super.isFlightBlendActive() && !isTamingStunned() && !isDodging();
    }

    @Override
    protected boolean shouldSuppressPoweredFlightBlend() {
        return isInvertedFlightGlide(1.0F);
    }

    public boolean isInvertedFlightGlide(float partialTick) {
        float roll = getSmoothedRoll(partialTick);
        float nearestInverted = Math.round((roll - Mth.PI) / Mth.TWO_PI) * Mth.TWO_PI + Mth.PI;
        return Math.abs((roll - nearestInverted) * Mth.RAD_TO_DEG) <= 45.0F;
    }

    @Override
    protected boolean isRiderFallRecoveryBlocked() {
        return isGroundRending();
    }

    public boolean isLanded() {
        return getBooleanData(DATA_LANDED);
    }

    @Override
    protected void onStandardLandedRecoveryFinished() {
        setLanded(false);
        landedTimer = 0;
    }
    
    @Nullable
    public Player getRidingPlayer() {
        if (this.getControllingPassenger() instanceof Player player) {
            return player;
        }
        return null;
    }

    @Override
    public RiderAbilityBinding getTertiaryRiderAbility() {
        if (isBaby()) {
            return null;
        }
        return new RiderAbilityBinding(ModAbilities.RAEVYX_THUNDERLANCE.getName(), RiderAbilityBinding.Activation.HOLD);
    }

    @Override
    public RiderAbilityBinding getPrimaryRiderAbility() {
        if (isBaby()) {
            return null;
        }
        return new RiderAbilityBinding(ModAbilities.RAEVYX_STORMS_WRATH.getName(), RiderAbilityBinding.Activation.PRESS);
    }

    @Override
    public RiderAbilityBinding getSecondaryRiderAbility() {
        if (isBaby()) {
            return null;
        }
        return new RiderAbilityBinding(ModAbilities.RAEVYX_TEMPEST_ASCENDANT.getName(), RiderAbilityBinding.Activation.PRESS);
    }

    @Override
    public RiderAbilityBinding getAttackRiderAbility() {
        if (isBaby()) {
            return null;
        }
        if (getMeleeMode() == 0) {
            return new RiderAbilityBinding(ModAbilities.RAEVYX_VOLTFANG.getName(), RiderAbilityBinding.Activation.PRESS);
        } else {
            return new RiderAbilityBinding(ModAbilities.RAEVYX_IMPALER.getName(), RiderAbilityBinding.Activation.PRESS);
        }
    }

    // ===== RIDING SUPPORT =====
    @Override
    public List<DragonSeatDefinition> getRiderSeats() {
        return RaevyxStatProfile.RiderController.SEATS;
    }

    @Override
    public @NotNull Vec3 getDismountLocationForPassenger(@Nonnull LivingEntity passenger) {
        return riderController.getDismountLocationForPassenger(passenger);
    }

    public boolean isDodging() { return this.entityData.get(DATA_DODGING); }

    @Override
    protected double movementClimbReach() {
        return dashDodgeNudge.isActive() ? maxUpStep() + getBbHeight() * MOVE_CLIMB_BODY_SHARE : 0.0D;
    }

    public boolean isDashing() {
        return this.entityData.get(DATA_DASHING);
    }

    private static double constantNudgeSpeed(double distanceBlocks, int durationTicks) {
        return durationTicks <= 0 ? 0.0D : distanceBlocks / durationTicks;
    }

    private double riderDodgeDistance() {
        if (isFlying()) return DODGE_DISTANCE_BLOCKS * AIR_DODGE_DISTANCE_MULTIPLIER;
        return isAerial() ? DODGE_DISTANCE_BLOCKS : GROUND_DODGE_DISTANCE_BLOCKS;
    }

    void setRaevyxNudgeState(int ticks, Vec3 velocity, boolean dashing, boolean dodging, double horizontalDrag) {
        this.entityData.set(DATA_GROUND_DODGE_RECOVERY_TICKS, 0);
        this.entityData.set(DATA_RIDER_NUDGE_TICKS, Math.max(1, ticks));
        this.entityData.set(DATA_RIDER_NUDGE_X, (float) velocity.x);
        this.entityData.set(DATA_RIDER_NUDGE_Z, (float) velocity.z);
        this.entityData.set(DATA_RIDER_NUDGE_DRAG, (float) horizontalDrag);
        this.entityData.set(DATA_DASHING, dashing);
        this.entityData.set(DATA_DODGING, dodging);
    }

    int getRaevyxNudgeTicks() {
        return this.entityData.get(DATA_RIDER_NUDGE_TICKS);
    }

    void setRaevyxNudgeTicks(int ticks) {
        this.entityData.set(DATA_RIDER_NUDGE_TICKS, Math.max(0, ticks));
    }

    Vec3 getRaevyxNudgeVector() {
        return new Vec3(
                this.entityData.get(DATA_RIDER_NUDGE_X),
                0.0D,
                this.entityData.get(DATA_RIDER_NUDGE_Z)
        );
    }

    void setRaevyxNudgeVelocity(Vec3 velocity) {
        this.entityData.set(DATA_RIDER_NUDGE_X, (float) velocity.x);
        this.entityData.set(DATA_RIDER_NUDGE_Z, (float) velocity.z);
    }

    double getRaevyxNudgeDrag() {
        return this.entityData.get(DATA_RIDER_NUDGE_DRAG);
    }

    float getRaevyxNudgeSteerOffset() {
        return this.entityData.get(DATA_RIDER_NUDGE_STEER_OFFSET);
    }

    void setRaevyxNudgeSteerOffset(float offsetDegrees) {
        this.entityData.set(DATA_RIDER_NUDGE_STEER_OFFSET, offsetDegrees);
    }

    void clearRaevyxNudgeState() {
        if (isDodging() && !isAerial() && !isInWaterOrBubble() && !isInLava()) {
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
            hasImpulse = true;
            hurtMarked = true;
        }
        this.entityData.set(DATA_RIDER_NUDGE_TICKS, 0);
        this.entityData.set(DATA_GROUND_DODGE_RECOVERY_TICKS, 0);
        this.entityData.set(DATA_RIDER_NUDGE_X, 0.0F);
        this.entityData.set(DATA_RIDER_NUDGE_Z, 0.0F);
        this.entityData.set(DATA_RIDER_NUDGE_DRAG, 1.0F);
        this.entityData.set(DATA_RIDER_NUDGE_STEER_OFFSET, 0.0F);
        this.entityData.set(DATA_DASHING, false);
        this.entityData.set(DATA_DODGING, false);
        dashHitCooldowns.clear();
    }

    public boolean wasLastDashRight() {
        return this.entityData.get(DATA_LAST_DASH_RIGHT);
    }
    public boolean isGroundRending() { return this.entityData.get(DATA_GROUND_RENDING); }
    public float getGroundRendVisualAge(float partialTick) {
        long start = entityData.get(DATA_GROUND_REND_START);
        return start < 0 || !isGroundRending() || !isAlive()
                ? -1.0F : Math.max(0, level().getGameTime() - start + partialTick);
    }

    public void setGroundRending(boolean rending) {
        boolean wasGroundRending = this.groundRending;
        this.groundRending = rending;
        this.entityData.set(DATA_GROUND_RENDING, rending);
        if (!level().isClientSide && (rending != wasGroundRending || !rending)) {
            entityData.set(DATA_GROUND_REND_START, rending ? level().getGameTime() : -1L);
        }
        if (rending && !wasGroundRending) {
            // Ground Rend owns continuous horizontal movement for its full animation.
            dashDodgeNudge.cancelActive();
            clearGroundRendTrailAnchors();
        }
        if (!rending) {
            dashDodgeNudge.cancelActive();
            clearGroundRendTrailAnchors();
        }
    }
    public void setGroundRendVelocity(Vec3 vec) {
        if (!isGroundRending()) {
            return;
        }
        if (vec.horizontalDistanceSqr() < 1.0E-6D) {
            dashDodgeNudge.cancelActive();
        } else if (dashDodgeNudge.isActive()) {
            dashDodgeNudge.updateContinuous(vec, 3);
        } else {
            dashDodgeNudge.startContinuous(vec, 3);
        }
    }
    public void clearGroundRendTrailAnchors() {
        this.groundRendLeftTrailAnchor = null;
        this.groundRendRightTrailAnchor = null;
    }
    public float getRiderForwardInput() { return this.entityData.get(DATA_RIDER_FORWARD); }

    public void beginDodge(Vec3 vec, int ticks) {
        boolean wasActive = dashDodgeNudge.isActive();
        dashDodgeNudge.startDodge(vec, ticks);
        if (!wasActive && dashDodgeNudge.isActive() && !isAerial()) {
            this.entityData.set(DATA_GROUND_DODGE_RECOVERY_TICKS, Math.max(0, ticks - GROUND_DODGE_MOVEMENT_TICKS));
        }
    }

    @Override
    protected void onRiderDodge(Player player, boolean isLeft) {
        if (isGroundRending() || (isTamingStunned() && !isTame())) {
            return;
        }
        if (isInWaterOrBubble()) {
            return;
        }
        if (isDashing()) {
            dashDodgeNudge.cancelActive();
        }

        if (dodgeCooldownTicks > 0) {
            return;
        }

        double dodgeDistance = riderDodgeDistance();
        int dodgeDuration = isAerial() ? AIR_DODGE_DURATION_TICKS : GROUND_DODGE_DURATION_TICKS;
        double perTickSpeed = constantNudgeSpeed(dodgeDistance,
                isAerial() ? dodgeDuration : GROUND_DODGE_MOVEMENT_TICKS);
        if (perTickSpeed <= 0.0D) {
            return;
        }
        Vec3 dodgeVector = DragonMotionMath.horizontalRight(this.getYRot()).scale(isLeft ? perTickSpeed : -perTickSpeed);
        beginDodge(dodgeVector, dodgeDuration);
        setRaevyxNudgeSteerOffset(isLeft ? -90.0F : 90.0F);
        dodgeCooldownTicks = RIDER_DODGE_COOLDOWN_TICKS;
        dodgeIFramesTicks = DODGE_IFRAMES_TICKS;

        if (isFlying()) {
            if (isLeft) {
                animationHandler.triggerDodgeAirLeftAnimation();
            } else {
                animationHandler.triggerDodgeAirRightAnimation();
            }
        } else if (isLeft) {
            animationHandler.triggerDodgeLeftAnimation();
        } else {
            animationHandler.triggerDodgeRightAnimation();
        }
    }

    @Override
    protected void onRiderBackwardDodge(Player player) {
        if (isGroundRending() || (isTamingStunned() && !isTame())) {
            return;
        }
        if (isInWaterOrBubble()) {
            return;
        }
        if (isDashing()) {
            dashDodgeNudge.cancelActive();
        }

        if (dodgeCooldownTicks > 0) {
            return;
        }

        double dodgeDistance = riderDodgeDistance();
        int dodgeDuration = isAerial() ? AIR_DODGE_DURATION_TICKS : GROUND_DODGE_DURATION_TICKS;
        double perTickSpeed = constantNudgeSpeed(dodgeDistance,
                isAerial() ? dodgeDuration : GROUND_DODGE_MOVEMENT_TICKS);
        if (perTickSpeed <= 0.0D) {
            return;
        }
        Vec3 dodgeVector = DragonMotionMath.horizontalForward(this.getYRot()).scale(-perTickSpeed);
        beginDodge(dodgeVector, dodgeDuration);
        setRaevyxNudgeSteerOffset(180.0F);
        dodgeCooldownTicks = RIDER_DODGE_COOLDOWN_TICKS;
        dodgeIFramesTicks = DODGE_IFRAMES_TICKS;

        if (isFlying()) {
            animationHandler.triggerDodgeAirRightAnimation();
        } else {
            animationHandler.triggerDodgeBackwardAnimation();
        }
    }

    public boolean canStartAiAirDodge() {
        return !level().isClientSide
                && !isVehicle()
                && isAlive()
                && !isDying()
                && (isFlying() || isHovering())
                && !isInRestState()
                && !isLanding()
                && !isTakeoff()
                && !isInWaterOrBubble()
                && !isInLava()
                && !isDodging()
                && !isDashing()
                && !isGroundRending()
                && !dashDodgeNudge.isActive()
                && aiDodgeCooldownTicks <= 0
                && (!isTamingStunned() || isTame());
    }

    public Vec3 getAiAirDodgeDisplacement(boolean isLeft) {
        double distance = DODGE_DISTANCE_BLOCKS * AIR_DODGE_DISTANCE_MULTIPLIER;
        return DragonMotionMath.horizontalRight(getYRot()).scale(isLeft ? distance : -distance);
    }

    public boolean tryAiAirDodge(boolean isLeft) {
        if (!canStartAiAirDodge()) {
            return false;
        }

        boolean dodgeLeft = isLeft;
        Vec3 displacement = getAiAirDodgeDisplacement(dodgeLeft);
        if (!VoxelAabbSweeper.isClear(level(), this, getBoundingBox(), displacement)) {
            dodgeLeft = !dodgeLeft;
            displacement = getAiAirDodgeDisplacement(dodgeLeft);
            if (!VoxelAabbSweeper.isClear(level(), this, getBoundingBox(), displacement)) {
                return false;
            }
        }
        double perTickSpeed = constantNudgeSpeed(displacement.length(), AIR_DODGE_DURATION_TICKS);
        if (perTickSpeed <= 0.0D || displacement.lengthSqr() < 1.0E-6D) {
            return false;
        }

        getAIMovement().stop();
        beginDodge(displacement.normalize().scale(perTickSpeed), AIR_DODGE_DURATION_TICKS);
        if (!isDodging()) {
            return false;
        }

        aiDodgeCooldownTicks = AI_DODGE_COOLDOWN_TICKS;
        dodgeIFramesTicks = DODGE_IFRAMES_TICKS;
        if (dodgeLeft) {
            animationHandler.triggerDodgeAirLeftAnimation();
        } else {
            animationHandler.triggerDodgeAirRightAnimation();
        }
        return true;
    }

    public boolean tryAIGroundDodge(@Nullable LivingEntity threat) {
        if (isAbilityActive(ModAbilities.RAEVYX_THUNDERLANCE)) return false;
        if (isFlying() || isInWaterOrBubble() || isDodging() || isInRestState() || (isTamingStunned() && !isTame())) {
            return false;
        }

        if (isDashing()) {
            dashDodgeNudge.cancelActive();
        }

        if (aiDodgeCooldownTicks > 0) {
            return false;
        }

        int dodgeDuration = isAerial() ? AIR_DODGE_DURATION_TICKS : GROUND_DODGE_DURATION_TICKS;
        double perTickSpeed = constantNudgeSpeed(isAerial() ? DODGE_DISTANCE_BLOCKS : GROUND_DODGE_DISTANCE_BLOCKS,
                isAerial() ? dodgeDuration : GROUND_DODGE_MOVEMENT_TICKS);
        if (perTickSpeed <= 0.0D) {
            return false;
        }

        boolean doBackward = threat != null
                && this.distanceToSqr(threat) < 36.0D
                && this.getRandom().nextFloat() < 0.35f;
        boolean isLeft = this.getRandom().nextBoolean();

        Vec3 dodgeVector;
        if (doBackward) {
            dodgeVector = DragonMotionMath.horizontalForward(this.getYRot()).scale(-perTickSpeed);
        } else {
            dodgeVector = DragonMotionMath.horizontalRight(this.getYRot()).scale(isLeft ? perTickSpeed : -perTickSpeed);
        }

        beginDodge(dodgeVector, dodgeDuration);
        aiDodgeCooldownTicks = AI_DODGE_COOLDOWN_TICKS;
        dodgeIFramesTicks = DODGE_IFRAMES_TICKS;

        if (doBackward) {
            animationHandler.triggerDodgeBackwardAnimation();
        } else if (isLeft) {
            animationHandler.triggerDodgeLeftAnimation();
        } else {
            animationHandler.triggerDodgeRightAnimation();
        }

        return true;
    }

    private boolean tryReactiveHitDodge(@Nonnull DamageSource damageSource, float amount) {
        if (level().isClientSide || amount <= 0.0F || aiDodgeCooldownTicks > 0 || isVehicle() || !isAlive() || isDying() || (isTamingStunned() && !isTame())) {
            return false;
        }

        LivingEntity attacker = null;
        if (damageSource.getEntity() instanceof LivingEntity living) {
            attacker = living;
        } else if (damageSource.getDirectEntity() instanceof LivingEntity living) {
            attacker = living;
        } else if (damageSource.getDirectEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof LivingEntity living) {
            attacker = living;
        }

        if (attacker instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (attacker == null && damageSource.getEntity() == null && damageSource.getDirectEntity() == null) {
            return false;
        }
        if (this.getRandom().nextFloat() >= REACTIVE_HIT_DODGE_CHANCE) {
            return false;
        }
        boolean dodged = isAerial()
                ? tryAiAirDodge(this.getRandom().nextBoolean())
                : tryAIGroundDodge(attacker);
        if (!dodged) {
            return false;
        }

        if (attacker != null) {
            this.setLastHurtByMob(attacker);
            if (!this.isAlly(attacker) && !isTargetValid(getTarget())) {
                this.setBrainTarget(attacker);
            }
        }
        return true;
    }

    private void tickDashState() {
        dashDodgeNudge.tickServerState();

        dashHitCooldowns.entrySet().removeIf(entry -> {
            entry.setValue(entry.getValue() - 1);
            return entry.getValue() <= 0;
        });

        if (isDashing()) {
            Vec3 damageCenter = this.getBoundingBox().getCenter()
                    .add(getLookAngle().normalize().scale(this.getBbWidth() * RaevyxStatProfile.FlashstepAbility.HITBOX_FORWARD_WIDTH_FACTOR));
            AABB dragonBox = this.getBoundingBox().inflate(RaevyxStatProfile.FlashstepAbility.BODY_HITBOX_INFLATE);
            AABB forwardBox = new AABB(damageCenter, damageCenter).inflate(RaevyxStatProfile.FlashstepAbility.FORWARD_HITBOX_INFLATE);
            AABB combinedBox = dragonBox.minmax(forwardBox);
            List<LivingEntity> entities;
            if (this.isVehicle()) {
                entities = this.level().getEntitiesOfClass(
                    LivingEntity.class,
                    combinedBox,
                    entity -> entity != this && entity != this.getControllingPassenger() && !this.isAlly(entity)
                );
            } else {
                LivingEntity currentTarget = this.getTarget();
                if (currentTarget == null
                        || !currentTarget.isAlive()
                        || currentTarget == this
                        || this.isAlly(currentTarget)
                        || !combinedBox.intersects(currentTarget.getBoundingBox())) {
                    entities = Collections.emptyList();
                } else {
                    entities = List.of(currentTarget);
                }
            }

            for (LivingEntity target : entities) {
                int entityId = target.getId();

                if (dashHitCooldowns.containsKey(entityId)) {
                    continue;
                }

                dashAttack.hurtPhysical(this, target, this.damageSources().mobAttack(this), getConfiguredDashDamage());
                double knockbackStrength = RaevyxStatProfile.FlashstepAbility.KNOCKBACK_STRENGTH;
                double dx = target.getX() - damageCenter.x;
                double dz = target.getZ() - damageCenter.z;
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 0) {
                    target.knockback(
                        knockbackStrength,
                        -dx / dist,
                        -dz / dist
                    );
                }
                dashHitCooldowns.put(entityId, RaevyxStatProfile.FlashstepAbility.HIT_INTERVAL_TICKS);
            }
        }
    }

    @Override
    protected void onRiderDash(Player player) {
        if (isGroundRending()) {
            return;
        }
        if (isAerial() || isInWaterOrBubble()) {
            return;
        }
        if (dashDodgeNudge.getDashCooldownTicks() > 0) {
            return;
        }
        if (isDashing()) {
            return;
        }

        final int DASH_DURATION = 27;
        final int DASH_COOLDOWN = 30;
        final double DASH_DISTANCE = 32.0D;
        if (!beginForwardDashMotion(DASH_DURATION, DASH_COOLDOWN, DASH_DISTANCE)) {
            return;
        }
        triggerDashFeedback();
    }

    public void triggerDashFeedback() {
        lastDashWasRight = !lastDashWasRight;
        this.entityData.set(DATA_LAST_DASH_RIGHT, lastDashWasRight);
        getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_DASH.get(), 1.6f, 1.0f, 56);
    }

    public boolean beginForwardDashMotion(int durationTicks, int cooldownTicks, double distanceBlocks) {
        double perTickSpeed = DragonMotionMath.speedForIntegratedDistance(distanceBlocks, DASH_NUDGE_DRAG, durationTicks);
        if (perTickSpeed <= 0.0D) {
            return false;
        }
        Vec3 dashVector = DragonMotionMath.horizontalForward(this.getYRot()).scale(perTickSpeed);
        if (!dashDodgeNudge.startDash(dashVector, durationTicks, cooldownTicks, DASH_NUDGE_DRAG)) return false;
        dashAttack = DragonAttack.begin(this);
        return true;
    }

    private float getConfiguredDashDamage() {
        return getConfiguredAbilityDamage("flashstep", DEFAULT_DASH_DAMAGE);
    }

    @Override
    protected void afterFlightBanking() {
        tickTailCounterBank();
    }

    @Override
    protected FlightNavigationPolicy getFlightNavigationPolicy() {
        return FlightNavigationPolicy.GROUND_FALLBACK;
    }

    @Override
    protected boolean pitchBeforeFlightRoll() {
        return true;
    }

    @Override
    protected void onFlightGroundedWithoutLanding() {
        setLanding(false);
        setLanded(false);
        landingTimer = 0;
        setFlying(false);
    }

    @Override
    protected void onGroundedFlightIdle() {
        landingTimer = 0;
    }

    @Override
    protected void tickFlightLifecycle() {
        if (level() instanceof ServerLevel serverLevel) {
            DragonDestructionManager.applyPassiveTreeDestruction(serverLevel, this);
        }
        tickControllers();
        tickFlightOrientation();
        tickScreenShake();
        if (!level().isClientSide) {
            diveImpactAbility.tickServer();
        }
        tickGroundedFlightState();
        if (!level().isClientSide) {
            syncCustomDiveLoopEnabled();
        }
        if (level().isClientSide) {
            tickClientSideUpdates();
            tickBreathPose();
            return;
        }
        tickBreathPose();
        tickSittingState();
        tickFlightTakeoff();
        tickHurtSoundCooldown();
        spawnPendingFamilyBabies(ModEntities.RAEVYX.get(), Raevyx::applyConfiguredAttributes);
        tickFlightDuration();
        if (isFlying() && getControllingPassenger() != null) {
            if (!isLanding() && !isBeaming() && !isTakeoff() && isHovering()) {
                setHovering(false);
            }
        }

        if (postStandUnlockTicks > 0) {
            postStandUnlockTicks--;
        }
        tickRiderControlLock();

        tickAsyncFlightNavigation();
        if (tickCount % 2 == 0) {
            tickRiderControlLockMovement();
        }
        tickFeedingCooldown();
        if (!level().isClientSide && isTamingStunned()) {
            if (getTarget() != null) {
                super.setTarget(null);
            }
            if (getActiveAbility() != null) {
                combatManager.forceEndActiveAbility();
            }
            setAggressive(false);
            getNavigation().stop();
        }
        if (dodgeCooldownTicks > 0) {
            dodgeCooldownTicks--;
        }
        if (aiDodgeCooldownTicks > 0) {
            aiDodgeCooldownTicks--;
        }
        if (dodgeIFramesTicks > 0) {
            dodgeIFramesTicks--;
        }
        if (dashDodgeNudge.isActive() || dashDodgeNudge.getDashCooldownTicks() > 0 || !dashHitCooldowns.isEmpty()) {
            tickDashState();
        }
        if (aiBeamRetreatActive && !dashDodgeNudge.isActive()) {
            aiBeamRetreatActive = false;
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
        }
        tamingController.tickServer();
        handleAmbientSounds();
        tickBeamEnergy();
        tickAiBeamPursuit();
        if (isFlying() || isTakeoff()) {
            tickFlightPhysics();
        }
        if (tickCount % 5 == 0) {
            tickSuperchargeTimer();
            tickTempInvulnTimer();
            syncStormAura();
        }
        if (tickCount % 100 == 0) {
            tickRecentAggroCleanup();
        }

        if (isSleeping() || isSleepingEntering() || isSleepingExiting()) {
            if (this.isVehicle()) {
                resetForRiderTransition();
            } else if (this.getTarget() != null || this.isAggressive()) {

                wakeUpImmediately();
                suppressSleep(200);
            } else if (this.isInWaterOrBubble() || this.isInLava()) {
                wakeUpImmediately();
                suppressSleep(200);
            }
        }
        if (!this.level().isClientSide) {
            tickAnimationStates();
        }
        if (this.isDodging()) {
            tickBreathPose();
            return;
        }

        if (isBeaming() || isBeamGlowActive() || beamAimDir != null) {
            tickBeamLook();
        }
        tickBreathPose();

        if (!level().isClientSide && isBaby()) {
            if (getTarget() != null) {
                super.setTarget(null);
            }
            if (getActiveAbility() != null) {
                combatManager.forceEndActiveAbility();
            }
            setAggressive(false);
        }

    }

    private void tickGroundedFlightState() {
        tickFlightGroundContact();
        syncFlightAnimationState();
        tickFlightNavigationState();
    }

    private void tickScreenShake() {
        screenShakeComponent.tick();
        if (level().isClientSide) return;
        tickFlexRoar();
        shakeEmitter.tick();
    }

    private void tickFlexRoar() {
        long startedAt = getRoarVisualStartTick();
        if (startedAt < 0L || entityData.get(DATA_STORMS_WRATH_ROAR)) return;

        long elapsed = level().getGameTime() - startedAt;
        RoarVfxProfile visuals = RaevyxStatProfile.Entity.FLEX_ROAR_VISUALS;
        if (!isRiderLookLocked() || elapsed >= visuals.endTick()) {
            cancelBroadcastScreenShake(flexShakeId);
            flexShakeId = 0L;
            setRoarVisualsActive(false);
        } else if (flexShakeId == 0L && elapsed >= visuals.startTick()) {
            flexShakeId = broadcastScreenShake(RaevyxStatProfile.Entity.FLEX_SHAKE, (int) (visuals.endTick() - elapsed));
        }
    }

    public long broadcastScreenShake(ScreenShakeProfile profile, int remainingTicks) {
        return shakeEmitter.playFollowing(profile, remainingTicks);
    }

    public void cancelBroadcastScreenShake(long shakeId) {
        if (shakeId != 0L) shakeEmitter.cancel(shakeId);
    }

    private void tickFlightPhysics() {
        // AI descent is already shaped by the shared flight controller.
        if (level().isClientSide || getControllingPassenger() == null) return;
        if (isFlying() && !isLanding() && getDeltaMovement().y < 0 && isAlive()) {
            setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
        }
    }

    private void tickHurtSoundCooldown() {
        if (hurtSoundCooldown > 0) hurtSoundCooldown--;
    }

    private void tickBeamEnergy() {
        if (!isBeaming() && getBeamEnergy() < 1.0f) {
            float regen = (float) DragonAttributeConfigLoader.getInstance()
                    .getConfig(DragonAttributeConfigLoader.RAEVYX_ID)
                    .extraDouble("thunderlance_regen_per_tick", RaevyxStatProfile.ThunderlanceAbility.FALLBACK_REGEN_PER_TICK);
            regen = Math.max(0.0f, regen);
            if (regen > 0.0f) {
                regenerateBeamEnergy(regen);
            }
        }
    }

    private void tickSittingState() {
        if (!this.level().isClientSide && this.isVehicle() && this.isOrderedToSit()) {
            this.setOrderedToSit(false);
        }
    }
    
    @Override
    protected void onSitStateHardReset() {
        postStandUnlockTicks = 0;
    }
    
    private void tickBeamLook() {
        if (!isBeaming() && !isBeamGlowActive()) {
            resetBeamAim();
            return;
        }

        Vec3 start = getBeamStartAnchor(1.0f);
        if (start == null) {
            resetBeamAim();
            return;
        }

        boolean riderControlled = getControllingPassenger() != null;
        Vec3 aimDir = refreshBeamAimDirection(start, riderControlled);
        if (aimDir == null) {
            beamAimDir = Vec3.directionFromRotation(this.getXRot(), this.yHeadRot).normalize();
            aimDir = beamAimDir;
            updateBeamOffsets(aimDir);
        }
        if (!riderControlled) {
            applyBeamLook(aimDir);
        }
        if (!level().isClientSide && isBeaming()) {
            updateBeamPathFromAim();
        }
    }

    public Vec3 getBeamAimDirection() {
        return beamAimDir;
    }

    private void tickBreathPose() {
        breathPose.tick(this, isBeaming() || isBeamGlowActive(), getBeamVisualDirection(1.0F));
    }

    public Vec3 getBeamVisualDirection(float partialTick) {
        Entity rider = getControllingPassenger();
        if (level().isClientSide && rider instanceof LivingEntity) {
            Vec3 aim = DragonAimHelper.clampDirectionToHead(rider.getViewVector(partialTick),
                    Mth.rotLerp(partialTick, yHeadRotO, yHeadRot), Mth.lerp(partialTick, xRotO, getXRot()),
                    MAX_BEAM_YAW_DEG, MAX_BEAM_PITCH_DEG);
            if (aim != null) return aim;
        }
        if (!level().isClientSide && beamAimDir != null) return beamAimDir;
        // Read the replicated shot, not the animated mouth since the pose cannot chase its own locator
        Vec3 start = getBeamStartPosition();
        Vec3 end = getBeamEndPosition();
        if (start != null && end != null) {
            Vec3 aim = DragonAimHelper.directionTo(start, end);
            if (aim != null) return aim;
        }
        return Vec3.directionFromRotation(Mth.lerp(partialTick, xRotO, getXRot()),
                Mth.rotLerp(partialTick, yHeadRotO, yHeadRot));
    }

    public Vec3 refreshBeamAimDirection(Vec3 start, boolean smooth) {
        if (getControllingPassenger() == null && aiBeamLockedDirection != null) {
            beamAimDir = aiBeamLockedDirection;
            updateBeamOffsets(beamAimDir);
            beamAimRefreshTick = tickCount;
            return beamAimDir;
        }
        if (!level().isClientSide && getControllingPassenger() == null && isTargetValid(getTarget())) {
            beamAimDir = getCombatAim().track(getTarget(), start, BEAM_AIM);
            updateBeamOffsets(beamAimDir);
            beamAimRefreshTick = tickCount;
            return beamAimDir;
        }
        if (beamAimRefreshTick == tickCount && beamAimDir != null) {
            updateBeamOffsets(beamAimDir);
            return beamAimDir;
        }

        Vec3 desiredDir = computeRawBeamAimDirection(start);
        if (desiredDir == null) {
            updateBeamOffsets(null);
            return null;
        }
        Vec3 clamped = clampBeamDirection(desiredDir);
        if (clamped == null) {
            updateBeamOffsets(null);
            return null;
        }

        beamAimDir = DragonAimHelper.blendDirection(beamAimDir, clamped, smooth, 0.35D);

        updateBeamOffsets(beamAimDir);
        beamAimRefreshTick = tickCount;
        return beamAimDir;
    }

    private Vec3 computeRawBeamAimDirection(Vec3 start) {
        Vec3 riderLook = DragonAimHelper.riderViewDirection(this);
        if (riderLook != null) {
            return riderLook;
        }
        if (!level().isClientSide) {
            tickBeamTargeting(start);
        }

        if (beamServerTarget != null) {
            Vec3 towardTarget = DragonAimHelper.directionTo(start, beamServerTarget);
            if (towardTarget != null) {
                return towardTarget;
            }
        }
        Vec3 fallbackDir = DragonAimHelper.fallbackHeadDirection(this);
        return fallbackDir != null ? fallbackDir : Vec3.ZERO;
    }

    private Vec3 clampBeamDirection(Vec3 desiredDir) {
        Vec3 clamped = DragonAimHelper.clampDirectionToHead(
                desiredDir,
                this.yHeadRot,
                this.getXRot(),
                MAX_BEAM_YAW_DEG,
                MAX_BEAM_PITCH_DEG
        );
        if (clamped == null) {
            updateBeamOffsets(null);
            return null;
        }
        return clamped;
    }

    private Vec3 createInitialBeamTarget() {
        LivingEntity target = getTarget();
        Vec3 shootFrom = getBeamStartAnchor(1.0f);
        if (shootFrom == null) {
            shootFrom = position().add(0, getBbHeight() * 0.5, 0);
        }

        if (target != null && target.isAlive()) {
            Vec3 randomOffset = new Vec3(
                -4 + random.nextFloat() * 8F,
                -2 + random.nextFloat() * 4F,
                -4 + random.nextFloat() * 8F
            );
            return target.position().add(randomOffset);
        } else {
            Vec3 forward = new Vec3(0, random.nextBoolean() ? 50 : 10, 30)
                .yRot((float) Math.toRadians(-this.yBodyRot));
            return shootFrom.add(forward);
        }
    }

    private void tickBeamTargeting(Vec3 shootFrom) {
        beamTime++;

        LivingEntity target = getTarget();
        Vec3 currentTarget = beamServerTarget != null ? beamServerTarget : shootFrom;

        if (target != null && target.isAlive()) {
            float maxBeamTime = 16.0F;
            float time = Math.min(beamTime, (int) maxBeamTime) / maxBeamTime;
            float accuracy = 1.0F - time;

            Vec3 wobbleOffset = new Vec3(
                Math.sin(tickCount * 0.2F) * 1.4,
                Math.sin(tickCount * 0.15F) * 0.8,
                Math.cos(tickCount * 0.2F) * -1.4
            ).yRot((float) Math.toRadians(-this.yBodyRot)).scale(accuracy);
            Vec3 targetPoint = target.getEyePosition().add(0, -0.25, 0).add(wobbleOffset);
            beamServerTarget = targetPoint.subtract(currentTarget).scale(0.35F).add(currentTarget);
        } else {
            Vec3 sweepOffset = new Vec3(
                Math.sin(tickCount * 0.1F) * 10,
                0,
                6
            ).yRot((float) Math.toRadians(-this.yBodyRot));
            Vec3 sweepTarget = shootFrom.add(sweepOffset);
            beamServerTarget = sweepTarget.subtract(currentTarget).scale(0.1F).add(currentTarget);
        }
    }

    private void applyBeamLook(@Nullable Vec3 aimDir) {
        if (aimDir == null) {
            return;
        }
        if (getCombatAim().isActive()) {
            getCombatAim().applyFacing();
            return;
        }
        if (isAerial() && getControllingPassenger() == null) return;
        float desiredYaw = DragonAimHelper.yawOrFallback(aimDir, this.yHeadRot);
        float desiredPitch = (float)(-Math.atan2(aimDir.y, Math.sqrt(aimDir.x * aimDir.x + aimDir.z * aimDir.z)) * (180.0 / Math.PI));

        float headYawSpeed = 15.0F;
        float headPitchSpeed = 12.0F;

        this.yHeadRot = Mth.approachDegrees(this.yHeadRot, desiredYaw, headYawSpeed);

        float currentPitch = this.getXRot();
        float pitchDelta = desiredPitch - currentPitch;
        float pitchChange = Mth.clamp(pitchDelta, -headPitchSpeed, headPitchSpeed);
        this.setXRot(currentPitch + pitchChange);

        float yawDiff = Mth.degreesDifferenceAbs(desiredYaw, Mth.wrapDegrees(this.yBodyRot));
        if (yawDiff > MAX_BEAM_YAW_DEG * 0.6F) {
            float bodyRotSpeed = 8.0F;
            this.setYRot(Mth.approachDegrees(this.getYRot(), desiredYaw, bodyRotSpeed));
            this.yBodyRot = Mth.approachDegrees(this.yBodyRot, desiredYaw, bodyRotSpeed);
        }
    }

    private void resetBeamAim() {
        beamLookLerp = null;
        beamAimDir = null;
        beamYawOffsetRad = 0.0f;
        beamPitchOffsetRad = 0.0f;
        beamAimRefreshTick = -1;
        beamPathRefreshTick = -1;
    }

    private void updateBeamOffsets(@Nullable Vec3 direction) {
        if (direction == null || direction.lengthSqr() < 1.0E-6) {
            beamYawOffsetRad = 0.0f;
            beamPitchOffsetRad = 0.0f;
            return;
        }

        Vec3 dir = direction.normalize();
        float finalYawDeg = DragonAimHelper.yawOrFallback(dir, this.yHeadRot);
        float finalPitchDeg = (float)(-Math.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * (180.0 / Math.PI));

        float headYaw = this.yHeadRot;
        float headPitch = this.getXRot();

        float yawOffsetDeg = Mth.degreesDifference(headYaw, finalYawDeg);
        float pitchOffsetDeg = finalPitchDeg - headPitch;

        beamYawOffsetRad = yawOffsetDeg * Mth.DEG_TO_RAD;
        beamPitchOffsetRad = pitchOffsetDeg * Mth.DEG_TO_RAD;
    }

    private void tickClientSideUpdates() {
        if (level().isClientSide) {
            boolean beaming = isBeaming();
            boolean charging = isBeamGlowActive() && !beaming;
            if (charging && !clientWasBeamCharging) {
                clientBeamChargeStartTick = tickCount;
                clientBeamFireStartTick = -1;
            } else if (!charging) {
                clientBeamChargeStartTick = -1;
            }
            // Track transitions while off-screen too; don't replay a burst upon first seeing an active beam.
            if (clientBeamIntroInitialized && beaming && !clientWasBeaming) {
                clientBeamFireStartTick = tickCount;
            }
            clientWasBeamCharging = charging;
            clientWasBeaming = beaming;
            clientBeamIntroInitialized = true;
            this.prevClientBeamEnd = this.clientBeamEnd;
            this.clientBeamEnd = getBeamEndPosition();
        }
    }
    public float getClientBeamChargeAge(float partialTick) {
        return clientBeamChargeStartTick < 0 || !isBeamGlowActive() || isBeaming()
                ? -1.0F : tickCount - clientBeamChargeStartTick + partialTick;
    }

    public float getClientBeamFireAge(float partialTick) {
        return clientBeamFireStartTick < 0 ? -1.0F : tickCount - clientBeamFireStartTick + partialTick;
    }

    private void tickControllers() {
        updateSittingProgress();
    }

    private void updateSittingProgress() {
        if (!level().isClientSide && super.isInSittingPose() && !isOrderedToSit()) {
            setInSittingPose(false);
        }
        tickSitTransition(
                getSitDownAnimationTicks(),
                getSitUpAnimationTicks(),
                animationHandler::triggerSitDownAnimation,
                animationHandler::triggerSitUpAnimation
        );
    }

    @Override
    protected void onSitDownTick(int elapsedTicks) {
        if (elapsedTicks != RaevyxStatProfile.Entity.SIT_IMPACT_TICK || isBaby() || isInWaterOrBubble()) return;
        ScreenShakeProfile shake = RaevyxStatProfile.Entity.SIT_SHAKE;
        broadcastScreenShake(shake, shake.durationTicks());
    }
    
    private void tickRiderControlLockMovement() {
        if (isIncapacitated()) return;
        if (!areRiderControlsLocked() || dashDodgeNudge.isActive()) {
            return;
        }
        if (getControllingPassenger() == null) {
            clearRiderControlLock();
            return;
        }

        this.getNavigation().stop();
        this.setTarget(null);
        this.setDeltaMovement(0, 0, 0);
    }
    
    private void tickSuperchargeTimer() {
        if (superchargeTicks > 0) {
            superchargeTicks -= 5;
            if (superchargeTicks <= 0) {
                superchargeTicks = 0;
                syncSuperchargeHealthModifier();
                if (this.getHealth() > this.getMaxHealth()) {
                    this.setHealth(this.getMaxHealth());
                }
                allowGroundBeamDuringStorm = false;
            }
        }
    }

    private void tickTempInvulnTimer() {
        if (tempInvulnTicks > 0) {
            tempInvulnTicks -= 5;
            if (tempInvulnTicks <= 0) {
                tempInvulnTicks = 0;
                if (!isDying()) this.setInvulnerable(false);
            }
        }
    }
    
    private void syncStormAura() {
        if (this.level().isClientSide) return;
        this.entityData.set(DATA_STORM_AURA, isSupercharged());
    }

    private void tickFeedingCooldown() {
        if (level().isClientSide) {
            return;
        }
        int cooldownTicks = this.entityData.get(DATA_FEEDING_COOLDOWN);
        if (cooldownTicks > 0) {
            cooldownTicks--;
            this.entityData.set(DATA_FEEDING_COOLDOWN, cooldownTicks);
        }
    }

    
    private void tickTailCounterBank() {
        System.arraycopy(tailBankFollow, 0, previousTailBankFollow, 0, tailBankFollow.length);
        float bank = Mth.clamp(flightVisualState.bankAngle / 90.0F, -1.0F, 1.0F);
        for (int i = 0; i < tailBankFollow.length; i++) {
            // Follow the preceding segment's last tick so the bend travels toward the tip.
            float target = i == 0 ? bank : previousTailBankFollow[i - 1];
            tailBankFollow[i] = Mth.lerp(TAIL_BANK_FOLLOW_BLEND, tailBankFollow[i], target);
        }
    }

    public float getTailCounterBankRadians(int segment, float partialTick) {
        return Mth.lerp(partialTick, previousTailBankFollow[segment], tailBankFollow[segment])
                * TAIL_COUNTER_BANK_DEGREES[segment] * Mth.DEG_TO_RAD;
    }

    private void tickRiderLandingBlendTimer() {
        tickStandardRiderLandingBlend(new RiderLandingBlendHooks() {
            @Override
            public void onWaterFlightCleared() {
                clearAerialStateAndUseGroundNavigation();
                timeFlying = 0;
            }

            @Override
            public boolean isLandingBlendSynced() {
                return isRiderLandingBlendActive();
            }

            @Override
            public void clearLandingBlendSync() {
                entityData.set(DATA_RIDER_LANDING_BLEND, false);
            }

            @Override
            public void onRiderLanded() {
                triggerHitboxAnimation(AnimationHelper.MOVEMENT_CONTROLLER, AnimationHelper.LANDED);
                getSoundHandler().playMovingEntitySound(ModSounds.RAEVYX_LANDED.get(), 1.0f, 1.0f, 72);
                completeTouchdownLanding(LandingSource.RIDER);
                lockRiderControls(30);
            }
        });
    }

    private void triggerRiderLandingBlend() {
        triggerRiderLandingBlendTicks(RIDER_LANDING_BLEND_DURATION);
        if (!level().isClientSide) {
            this.entityData.set(DATA_RIDER_LANDING_BLEND, true);
        }
    }

    public boolean isRiderLandingBlendActive() {
        return this.entityData.get(DATA_RIDER_LANDING_BLEND);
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
    protected void tickPitchingLandingBlendTimer() {
        tickRiderLandingBlendTimer();
    }

    @Override
    protected void triggerPitchingLandingBlend() {
        triggerRiderLandingBlend();
    }

    @Override
    protected float getStandardAiLandingPitchDegrees() {
        return 24.0F;
    }

    @Override
    protected void playHurtSound(@Nonnull DamageSource source) {
    }

    @Override
    protected DragonAbilityType<?, ?> getHurtAbilityType() {
        return ModAbilities.RAEVYX_HURT;
    }

    @Override
    protected DragonAbilityType<?, ?> getDeathAbilityType() {
        return ModAbilities.RAEVYX_DIE;
    }

    @Override
    protected void onSuccessfulDamage(DamageSource source, float amount) {
        if (isDying()) {
            return;
        }
        if (hurtSoundCooldown > 0) {
            return;
        }
        super.onSuccessfulDamage(source, amount);
        this.hurtSoundCooldown = this.isVehicle() ? 15 : 8;
    }

    private String selectAmbientGrumble() {
        if (isDying() || isBaby() || isAggressive() || isBeaming() || getActiveAbility() != null) {
            return null;
        }
        if (isOrderedToSit()) {
            return "grumble1";
        }
        return selectWeightedAmbientVocal("grumble1", 0.4f, "grumble2", 0.7f, "grumble3");
    }

    private void handleAmbientSounds() {

        if (isDying() || isSleeping() || isSleepTransitioning() || isInSitTransition() || getSleepAmbientCooldownTicks() > 0 || areRiderControlsLocked()
                || seatedIdleHoldsAmbient()) return;
        tickAmbientVocalSounds(MIN_AMBIENT_DELAY, MAX_AMBIENT_DELAY, this::selectAmbientGrumble);
    }

    @Override
    public void travel(@NotNull Vec3 motion) {
        if (isMovementInputRestricted()) {
            travelWithoutMovementInput();
            return;
        }

        if (isFlying() && areRiderControlsLocked() && !dashDodgeNudge.isActive()
                && getControllingPassenger() instanceof Player player) {
            setDeltaMovement(Vec3.ZERO);
            resetRiderFlightThrottle();
            setLastRiderForward(0.0F);
            setLastRiderStrafe(0.0F);
            setGoingUp(false);
            setGoingDown(false);
            setAccelerating(false);
            player.fallDistance = 0.0F;
            fallDistance = 0.0F;
            calculateEntityAnimation(true);
            return;
        }

        if (!level().isClientSide && aiBeamRetreatActive && dashDodgeNudge.isActive()
                && !canRetreatWithAiBeam(aiBeamRetreatVelocity)) {
            clearAiBeamRetreat();
            if (isAbilityActive(ModAbilities.RAEVYX_THUNDERLANCE)) getActiveAbility().interrupt();
        }
        if (dashDodgeNudge.isActive()) {
            int recoveryTicks = this.entityData.get(DATA_GROUND_DODGE_RECOVERY_TICKS);
            if (isDodging() && !isAerial() && !isInWaterOrBubble() && !isInLava()
                    && recoveryTicks > 0 && getRaevyxNudgeTicks() <= recoveryTicks) {
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                super.travel(Vec3.ZERO);
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                return;
            }
            if (this.isVehicle() && this.getControllingPassenger() instanceof Player player && !isFlying() && !isInWaterOrBubble() && !isInLava()) {
                this.setSpeed(this.getRiddenSpeed(player));
                super.travel(motion);
            } else if (!isAerial() && !isInWaterOrBubble() && !isInLava()) {
                Vec3 current = getDeltaMovement();
                setDeltaMovement(0.0D, current.y, 0.0D);
                super.travel(Vec3.ZERO);
            }
            if (isGroundRending()) {
                dashDodgeNudge.applyContinuousTravelMotion();
            } else {
                if (isDashing() && getControllingPassenger() instanceof Player) {
                    dashDodgeNudge.steerHorizontal(DragonMotionMath.horizontalForward(this.getYRot()));
                } else if (isDodging() && getControllingPassenger() instanceof Player) {
                    dashDodgeNudge.steerHorizontal(DragonMotionMath.horizontalRelative(
                            this.getYRot(),
                            getRaevyxNudgeSteerOffset()
                    ));
                }
                if (isDodging() && !isAerial() && !isInWaterOrBubble() && !isInLava()) {
                    dashDodgeNudge.applyContinuousTravelMotion();
                } else {
                    dashDodgeNudge.applyTravelMotion();
                }
            }
            return;
        }
        if (isGroundRending()) {
            super.travel(Vec3.ZERO);
            return;
        }
        boolean sittingLocked = !this.isVehicle() && (this.isOrderedToSit() || this.isInSittingPose()) && postStandUnlockTicks <= 0;
        if (sittingLocked || this.isDying() || this.isSleeping() || this.isSleepTransitioning()) {
            if (this.getNavigation().getPath() != null) {
                this.getNavigation().stop();
            }
            motion = Vec3.ZERO;
            super.travel(motion);
            return;
        }
        boolean inWater = this.isInWater() || this.isInWaterOrBubble() || this.isInLava();

        if (inWater) {
            clearRiderFlightStateInWaterIfNeeded();
        }

        if (this.isVehicle() && this.getControllingPassenger() instanceof Player player) {
            if (this.getNavigation().getPath() != null) {
                this.getNavigation().stop();
            }
            if (shouldUseRiderFlightMovementInWater()) {
                this.riderController.handleRiderMovement(player, motion);
            } else if (inWater) {
                handleRiderWaterSwimming(motion);
            } else if (isFlying()) {
                this.riderController.handleRiderMovement(player, motion);
            } else {
                this.setSpeed(this.getRiddenSpeed(player));
                super.travel(motion);
            }
        } else {
            super.travel(motion);
        }
    }

    @SuppressWarnings("unused")
    public static boolean canSpawnHere(EntityType<Raevyx> type,
                                       LevelAccessor level,
                                       MobSpawnType reason,
                                       BlockPos pos,
                                       RandomSource random) {
        return DragonSpawnRules.canSpawnHere(BiomeSpawnConfig.RAEVYX, type, level, reason, pos, random);
    }

    public @NotNull SpawnGroupData finalizeSpawn(
            @Nonnull ServerLevelAccessor level,
            @Nonnull DifficultyInstance difficulty,
            @Nonnull MobSpawnType spawnReason,
            @Nullable SpawnGroupData spawnData,
            @Nullable CompoundTag dataTag
    ) {
        spawnData = super.finalizeSpawn(level, difficulty, spawnReason, spawnData, dataTag);
        if (spawnReason == MobSpawnType.CHUNK_GENERATION) {
            if (!(spawnData instanceof RaevyxFamilyData)) {
                if (this.random.nextFloat() < 0.05F) {
                    spawnData = new RaevyxFamilyData(false);
                    this.setGender(DragonGender.FEMALE);
                    scheduleFamilyBabies(2 + this.random.nextInt(2));
                }
            }
        }

        applyConfiguredAttributes();
        this.setHealth(this.getMaxHealth());
        return spawnData;
    }

    @Override
    public DragonElementalDamage.Profile getElementalDamageProfile() {
        return RaevyxStatProfile.ElementalDamage.PROFILE;
    }

    public int getVfxColor() {
        return entityData.get(DATA_VFX_COLOR);
    }

    @Override
    public void setTextureVariantId(ResourceLocation variantId) {
        super.setTextureVariantId(variantId);
        if (!level().isClientSide) syncVariantVfxColor();
    }

    private void syncVariantVfxColor() {
        DragonVariantDefinition variant = getVariantDefinition();
        int color = RaevyxVfxColor.DEFAULT;
        if (variant != null && variant.vfxColor() != DragonVariantDefinition.NO_VFX_COLOR) {
            color = variant.vfxColor();
        } else if (variant != null && variant.legacyId() == VARIANT_NIGHT_GOLD) {
            color = RaevyxVfxColor.NIGHT_GOLD;
        }
        entityData.set(DATA_VFX_COLOR, color);
    }

    @Override
    public void applyConfiguredAttributes() {
        if (level().isClientSide) {
            return;
        }
        // Existing dragons reapply their variant definition after a datapack reload.
        syncVariantVfxColor();
        syncSuperchargeHealthModifier();
        DragonAttributeConfig config = getConfiguredDragonAttributes();
        applyConfiguredFlyingHealthAndArmor(config, BABY_MAX_HEALTH, 0.0D);
        applyConfiguredGroundSpeeds(config, RaevyxStatProfile.Entity.GROUND_WALK_SPEED, RaevyxStatProfile.Entity.GROUND_RUN_SPEED);
        clampHealthToMax();
    }

    private static class RaevyxFamilyData extends AgeableMob.AgeableMobGroupData {
        public RaevyxFamilyData(boolean shouldSpawnBaby) {
            super(shouldSpawnBaby);
        }
    }

    @Override
    protected double getCullingInflateX() {
        return 5.0D;
    }

    @Override
    protected double getCullingInflateY() {
        return 3.0D;
    }

    @Override
    protected double getCullingInflateZ() {
        return 5.0D;
    }

    @Override
    public boolean canTarget(Entity entity) {
        if (this.isBaby()) {
            return false;
        }
        if (entity instanceof Player player && !this.isTame()) {
            return super.canTarget(player) && (isWildAggressionEnabled() || getLastHurtByMob() == player
                    || getCombatTargetSource() == player || remembersAttacker(player));
        }

        return super.canTarget(entity);
    }

    @Override
    public boolean hurt(@Nonnull DamageSource damageSource, float amount) {
        if (isDying()) {
            return false;
        }
        rememberIncomingProjectile(damageSource);
        boolean wasResting = isInRestState();
        if (dodgeIFramesTicks > 0) {
            return false;
        }
        if (isGroundRending()) {
            return false;
        }
        if (damageSource.is(DamageTypeTags.IS_LIGHTNING)) {
            return false;
        }
        if (isSleeping() || isSleepingEntering() || isSleepingExiting()) {
            wakeUpImmediately();
            suppressSleep(200);
        }
        if (damageSource.is(DamageTypes.FALL)) {
            return false;
        }

        if (tamingController.tryEnterHoldStateFromDamage(damageSource, amount)) {
            return true;
        }

        if (isTamingStunned() && !isTame()) {

            return super.hurt(damageSource, amount);
        }

        if (!wasResting && tryReactiveHitDodge(damageSource, amount)) {
            return false;
        }

        boolean wasFlying = isFlying();
        boolean wasRidden = isVehicle();
        boolean result = super.hurt(damageSource, amount);

        if (result && wasRidden && wasFlying && isVehicle()) {
            setFlying(true);
            setLanding(false);
            switchToAirNavigation();
        }

        return result;
    }

    @Override
    public int getMaxAirSupply() {
        return 20 * 60 * 3;
    }

    @Override
    public int increaseAirSupply(int currentAir) {
        int refillPerTick = 50;
        return Math.min(getMaxAirSupply(), currentAir + refillPerTick);
    }

    @Override
    public void thunderHit(@Nonnull ServerLevel level, @Nonnull LightningBolt lightning) {
        if (this.isOnFire()) this.clearFire();
    }
    @Override
    protected boolean canUseBarrelRoll() {
        return isFlying()
                && !areRiderControlsLocked()
                && !isDodging()
                && !isDashing()
                && !isGroundRending();
    }

    @Override
    protected boolean shouldForceBarrelRollUpright() {
        return onGround();
    }

    @Override
    protected boolean isBarrelRollRiddenForHelper(boolean ridden, boolean canBarrelRoll) {
        return canBarrelRoll;
    }

    @Override
    protected boolean isActivelyBarrelRolling() {
        return isFlying()
                && !areRiderControlsLocked()
                && !isDodging()
                && !isDashing()
                && !isGroundRending()
                && this.entityData.get(DATA_RIDER_FORWARD) > 0.1f
                && Math.abs(this.entityData.get(DATA_RIDER_STRAFE)) > 0.1f;
    }

    private static final EntityDataAccessor<Boolean> DATA_STORM_AURA = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_STORMS_WRATH_ROAR = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> DATA_GROUND_STORM_START = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> DATA_STORM_AIR_CAST = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_VFX_COLOR = SynchedEntityData.defineId(Raevyx.class, EntityDataSerializers.INT);

    public void setStormVisuals(boolean active, boolean airCast) {
        if (!level().isClientSide) {
            entityData.set(DATA_STORM_AIR_CAST, airCast);
            entityData.set(DATA_GROUND_STORM_START, active ? level().getGameTime() : -1L);
        }
    }

    public boolean isStormAirCast() { return entityData.get(DATA_STORM_AIR_CAST); }

    @Override
    public boolean isRiderDismountLocked() {
        return super.isRiderDismountLocked() || getStormCastAge(0.0F) >= 0.0F;
    }

    public float getStormCastAge(float partialTick) {
        long start = entityData.get(DATA_GROUND_STORM_START);
        return start < 0 || !isAlive() ? -1.0F : Math.max(0, level().getGameTime() - start + partialTick);
    }

    public boolean isStormAuraActive() { return this.entityData.get(DATA_STORM_AURA); }

    private int superchargeTicks = 0;
    private static final Modifiers.Key SUPERCHARGE_HEALTH_KEY = Modifiers.key("raevyx_supercharge_health", UUID.fromString("08ca1020-8765-44d7-aeba-715454638a25"));

    private void syncSuperchargeHealthModifier() {
        if (level().isClientSide) return;
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        if (isSupercharged()) {
            if (Modifiers.get(health, SUPERCHARGE_HEALTH_KEY) == null) {
                health.addTransientModifier(Modifiers.create(SUPERCHARGE_HEALTH_KEY, 1.0D, Modifiers.MULTIPLY_BASE));
            }
        } else {
            Modifiers.remove(health, SUPERCHARGE_HEALTH_KEY);
        }
    }

    public void startSupercharge(int ticks) {
        if (level().isClientSide) return;
        boolean wasNotSupercharged = !isSupercharged();
        this.superchargeTicks = Math.max(this.superchargeTicks, Math.max(0, ticks));
        if (wasNotSupercharged && isSupercharged()) {
            syncSuperchargeHealthModifier();
            this.setHealth(this.getMaxHealth());
            this.allowGroundBeamDuringStorm = true;
            syncStormAura();
        }
    }
    
    
    public boolean isSupercharged() { return superchargeTicks > 0; }
    public float getDamageMultiplier() {
        if (!isSupercharged()) {
            return 1.0f;
        }
        double configured = DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.RAEVYX_ID)
                .extraDouble("tempest_ascendant_supercharge_damage_multiplier", RaevyxStatProfile.TempestAscendantAbility.DEFAULT_DAMAGE_MULTIPLIER);
        return (float) Math.max(0.0D, configured);
    }

    public void startTemporaryInvuln(int ticks) {
        this.tempInvulnTicks = Math.max(this.tempInvulnTicks, Math.max(0, ticks));
        this.setInvulnerable(true);
    }

    public void spawnSkyLightningVisual(Vec3 impact, boolean wrathStrike) {
        if (!(level() instanceof ServerLevel server)) return;

        LightningVisualEntity.VisualStyle style = wrathStrike ? LightningVisualEntity.VisualStyle.RAEVYX_WRATH_STRIKE
                : LightningVisualEntity.VisualStyle.RAEVYX_BEAM_BOLT;
        Vec3 start = impact.add(0.0D, 40.0D, 0.0D);
        server.addFreshEntity(new LightningVisualEntity(server, start, impact,
                1.8F, 8, server.random.nextLong(), style, getVfxColor()));

        server.playSound(null, impact.x, impact.y, impact.z, SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.WEATHER, 8.0F, 0.8F + server.random.nextFloat() * 0.2F);
        server.playSound(null, impact.x, impact.y, impact.z, SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.WEATHER, 2.0F, 0.5F + server.random.nextFloat() * 0.2F);
    }

    public void spawnGroundRendTrailParticles(Vec3 forwardDir, double speed) {
        if (!(this.level() instanceof ServerLevel server) || !this.onGround() || speed <= 0.0D) {
            clearGroundRendTrailAnchors();
            return;
        }

        Vec3 horizontal = new Vec3(forwardDir.x, 0.0D, forwardDir.z);
        if (horizontal.lengthSqr() < 1.0E-6D) {
            clearGroundRendTrailAnchors();
            return;
        }

        horizontal = horizontal.normalize();
        Vec3 right = new Vec3(-horizontal.z, 0.0D, horizontal.x);
        Vec3 base = this.position()
                .subtract(horizontal.scale(this.getBbWidth() * 0.42D))
                .add(0.0D, 0.08D, 0.0D);
        double spread = this.getBbWidth() * 0.26D;
        double minY = this.getBoundingBox().minY - 0.2D;

        for (int i = 0; i < 5; i++) {
            double lateral = (i - 2) * spread * 0.6D + (this.random.nextDouble() - 0.5D) * 0.14D;
            Vec3 sample = base.add(right.scale(lateral));
            BlockPos groundPos = BlockPos.containing(sample.x, minY, sample.z);
            BlockState groundState = this.level().getBlockState(groundPos);
            if (groundState.isAir() || groundState.liquid()) {
                groundPos = groundPos.below();
                groundState = this.level().getBlockState(groundPos);
            }
            if (groundState.isAir() || groundState.liquid()) {
                continue;
            }

            double particleY = groundPos.getY() + 1.02D;
            server.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, groundState),
                    sample.x,
                    particleY,
                    sample.z,
                    0,
                    -horizontal.x * 0.12D + (this.random.nextDouble() - 0.5D) * 0.08D,
                    0.08D + this.random.nextDouble() * 0.10D,
                    -horizontal.z * 0.12D + (this.random.nextDouble() - 0.5D) * 0.08D,
                    1.0D
            );
        }

        spawnGroundRendLightningTrail(server, base, horizontal, right, -spread * 0.85D, false);
        spawnGroundRendLightningTrail(server, base, horizontal, right, spread * 0.85D, true);
    }

    private void spawnGroundRendLightningTrail(ServerLevel server, Vec3 base, Vec3 forward, Vec3 right, double lateralOffset, boolean rightSideTrail) {
        Vec3 anchorSample = base.add(right.scale(lateralOffset));
        Vec3 currentAnchor = resolveGroundTrailPoint(anchorSample);
        if (currentAnchor == null) {
            setGroundRendTrailAnchor(rightSideTrail, null);
            return;
        }

        Vec3 previousAnchor = getGroundRendTrailAnchor(rightSideTrail);
        setGroundRendTrailAnchor(rightSideTrail, currentAnchor);

        Vec3 start;
        Vec3 end;
        if (previousAnchor != null && previousAnchor.distanceToSqr(currentAnchor) <= GROUND_REND_MAX_LINK_DISTANCE_SQR) {
            start = previousAnchor;
            end = currentAnchor;
        } else {
            start = resolveGroundTrailPoint(anchorSample.subtract(forward.scale(GROUND_REND_BOLT_LINK_START_REACH)));
            end = currentAnchor;
            if (start == null) {
                return;
            }
        }

        if (start.distanceToSqr(end) < 0.04D) {
            return;
        }

        float size = 0.56F + this.random.nextFloat() * 0.14F;
        Vec3 midpoint = start.lerp(end, 0.5D);
        server.addFreshEntity(new LightningVisualEntity(server, start, end, size,
                GROUND_REND_BOLT_LIFETIME, this.random.nextLong(),
                LightningVisualEntity.VisualStyle.RAEVYX_BEAM_BOLT, getVfxColor()));
        server.sendParticles(
                ParticleTypes.ELECTRIC_SPARK,
                midpoint.x,
                midpoint.y,
                midpoint.z,
                1,
                0.03D,
                0.02D,
                0.03D,
                0.0D
        );
    }

    @Nullable
    private Vec3 getGroundRendTrailAnchor(boolean rightSideTrail) {
        return rightSideTrail ? this.groundRendRightTrailAnchor : this.groundRendLeftTrailAnchor;
    }

    private void setGroundRendTrailAnchor(boolean rightSideTrail, @Nullable Vec3 anchor) {
        if (rightSideTrail) {
            this.groundRendRightTrailAnchor = anchor;
        } else {
            this.groundRendLeftTrailAnchor = anchor;
        }
    }

    @Nullable
    private Vec3 resolveGroundTrailPoint(Vec3 sample) {
        BlockPos groundPos = BlockPos.containing(sample.x, this.getBoundingBox().minY - 0.2D, sample.z);
        BlockState groundState = this.level().getBlockState(groundPos);
        if (groundState.isAir() || groundState.liquid()) {
            groundPos = groundPos.below();
            groundState = this.level().getBlockState(groundPos);
        }
        if (groundState.isAir() || groundState.liquid()) {
            return null;
        }
        return new Vec3(sample.x, groundPos.getY() + 1.02D, sample.z);
    }
    private static Vec3 randomUnit(RandomSource rnd) {
        double u = rnd.nextDouble();
        double v = rnd.nextDouble();
        double theta = 2 * Math.PI * u;
        double z = 2 * v - 1;
        double r = Math.sqrt(1 - z * z);
        return new Vec3(r * Math.cos(theta), z, r * Math.sin(theta));
    }

    private int getSitDownAnimationTicks() {
        return 29;
    }
    private int getSitUpAnimationTicks() {
        return 20;
    }
    private int getFallAsleepAnimationTicks() {
        return 50;
    }
    private int getWakeUpAnimationTicks() {
        return 53;
    }

    @Override
    protected DragonSeatedIdleComponent createSeatedIdleComponent() {
        return new DragonSeatedIdleComponent(this, new DragonSeatedIdleComponent.Spec(
                RaevyxAnimationHandler.MOVEMENT_CONTROLLER,
                DragonSeatedIdleComponent.Clip.vocal(RaevyxAnimationHandler.SIT_IDLE_TRIGGER,
                        RaevyxStatProfile.Entity.SIT_IDLE_TICKS, ModSounds.RAEVYX_SIT_IDLE, 1.0F,
                        RaevyxStatProfile.Entity.SIT_IDLE_SOUND_TICKS),
                DragonSeatedIdleComponent.Clip.vocal(RaevyxAnimationHandler.SIT_YAWN_TRIGGER,
                        RaevyxStatProfile.Entity.SIT_YAWN_TICKS, ModSounds.RAEVYX_SIT_YAWN, 1.0F,
                        RaevyxStatProfile.Entity.SIT_YAWN_SOUND_TICKS),
                DragonSeatedIdleComponent.Clip.groom(RaevyxAnimationHandler.SELF_GROOM_TRIGGER,
                        RaevyxStatProfile.Entity.SELF_GROOM_TICKS, ModSounds.RAEVYX_SELF_GROOM, 1.0F,
                        RaevyxStatProfile.Entity.SELF_GROOM_SOUND_TICKS, RaevyxStatProfile.Entity.SELF_GROOM_SHED_TICK)));
    }

    @Override
    public float maxSitTicks() {
        return getSitDownAnimationTicks();
    }

    @Override
    public boolean supportsSleep() {
        return true;
    }

    @Override
    public DragonSleepPreferences getSleepPreferences() {
        return DragonSleepPreferences.NOCTURNAL();
    }

    @Override
    protected boolean useSleepSitDownTimer() {
        return true;
    }

    @Override
    protected boolean requireSeatedBeforeFallAsleep() {
        return true;
    }

    @Override
    protected boolean sleepForceSitDownOnEnter() {
        return true;
    }

    @Override
    protected int getSleepSitDownDuration() {
        return getSitDownAnimationTicks();
    }

    @Override
    protected int getSleepFallAsleepDuration() {
        return getFallAsleepAnimationTicks();
    }

    @Override
    protected int getSleepWakeUpDuration() {
        return getWakeUpAnimationTicks();
    }

    @Override
    protected int getSleepSitUpDuration() {
        return getSitUpAnimationTicks();
    }

    @Override
    protected int getSleepExitSuppressionTicks() {
        return 20;
    }

    @Override
    protected int getSleepWakeUpSuppressionTicks() {
        return 20;
    }

    @Override
    protected boolean isAlreadySeatedForSleep() {
        return getSitProgress() >= maxSitTicks() || shouldStaySeatedCommand();
    }

    @Override
    protected boolean shouldStaySeatedAfterWake(int sleepCommandSnapshot) {
        return isTame() && sleepCommandSnapshot == 1;
    }

    @Override
    public boolean isSleepSuppressed() {
        return super.isSleepSuppressed() || isTamingStunned();
    }

    @Override
    protected void onSleepLockCommand(int snapshot) {
        if (snapshot == 1) {
            this.setCommand(1);
        } else {
            this.setCommand(1);
        }
        this.setOrderedToSit(true);
        this.getNavigation().stop();
        this.setTarget(null);
        this.setRunning(false);
        this.setGroundMoveStateFromAI(0);
        this.setDeltaMovement(Vec3.ZERO);
        this.clearAerialStateForInterrupt();
    }

    @Override
    protected void onSleepUnlockCommand(int desired) {
        if (desired == 1) {
            this.setCommand(1);
            this.setOrderedToSit(true);
        } else {
            this.setCommand(desired);
            this.setOrderedToSit(false);
        }
        this.getNavigation().stop();
        this.setRunning(false);
        this.setGroundMoveStateFromAI(0);
    }

    @Override
    protected void onSleepSitDownAnimation() {
        animationHandler.triggerSitDownAnimation();
    }

    @Override
    protected void onSleepFallAsleepAnimation() {
        animationHandler.triggerFallAsleepAnimation();
    }

    @Override
    protected void onSleepLoopAnimation() {
    }

    @Override
    protected void onSleepWakeUpAnimation() {
        animationHandler.triggerWakeUpAnimation();
        setOrderedToSit(true);
    }

    @Override
    protected void onSleepSitUpAnimation() {
        animationHandler.triggerSitUpAnimation();
        setOrderedToSit(false);
    }

    @Override
    protected void onSleepExitSeated() {
        setOrderedToSit(true);
        setSitProgress(maxSitTicks());
    }

    @Override
    protected void onSleepExitStarted() {
        setOrderedToSit(true);
    }

    @Override
    protected void onSleepWakeUpImmediate() {
        setOrderedToSit(false);
    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        InteractionResult result = lightningInteractionHandler.handleInteraction(player, hand);
        if (result == InteractionResult.PASS) {
            return super.mobInteract(player, hand);
        }
        
        return result;
    }

    @Override
    public void setOrderedToSit(boolean sitting) {
        boolean wasSitting = isOrderedToSit();
        super.setOrderedToSit(sitting);

        if (sitting) {
            if (isFlying()) {
                this.setLanding(true);
            }
            this.setRunning(false);
            this.getNavigation().stop();
        } else if (wasSitting) {
            if (!level().isClientSide) {
                clearAerialStateForInterrupt();
                switchToGroundNavigation();
                postStandUnlockTicks = Math.max(postStandUnlockTicks, 20);
            }
            if (this.getCommand() == 1) {
                this.setCommand(0);
            }
        }
    }

    @Override
    public boolean isFood(@Nonnull ItemStack stack) {
        return stack.is(ModTags.Items.RAEVYX_FOODS);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("RaevyxSaddled", hasSaddle());
        ItemStack armor = armorInventory.getItem(0);
        if (!armor.isEmpty()) tag.put("RaevyxArmor", ItemData.save(armor, level().registryAccess()));
        tag.putInt("TimeFlying", timeFlying);
        tag.putBoolean("UsingAirNav", isUsingAirNavigation());
        tag.putLong("LastLandingGameTime", lastLandingGameTime);
        tag.putBoolean("LandingFlag", landingFlag);
        tag.putInt("LandingTimer", landingTimer);
        tag.putBoolean("LandedFlag", landedFlag);
        tag.putInt("LandedTimer", landedTimer);
        this.combatManager.saveToNBT(tag);
        tag.putInt("SuperchargeTicks", Math.max(0, this.superchargeTicks));
        tag.putInt("TempInvulnTicks", Math.max(0, this.tempInvulnTicks));
        tag.putBoolean("AllowGroundBeamStorm", this.allowGroundBeamDuringStorm);
        tag.putInt("FeedingCooldownTicks", Math.max(0, this.entityData.get(DATA_FEEDING_COOLDOWN)));
        tag.putFloat("BeamEnergy", getBeamEnergy());
        tag.putBoolean("BeamDepleted", isBeamDepleted());
        tamingController.save(tag);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSaddle(tag.getBoolean("RaevyxSaddled"));
        ItemStack armor = ItemData.load(tag.getCompound("RaevyxArmor"), level().registryAccess());
        armorInventory.setItem(0, canEquipDragonArmor(armor) ? armor : ItemStack.EMPTY);
        boolean savedFlying = tag.getBoolean("Flying");
        this.timeFlying = tag.getInt("TimeFlying");
        boolean savedUsingAirNav = tag.getBoolean("UsingAirNav");
        this.lastLandingGameTime = tag.contains("LastLandingGameTime") ? tag.getLong("LastLandingGameTime") : Long.MIN_VALUE;
        this.landingFlag = tag.contains("LandingFlag") && tag.getBoolean("LandingFlag");
        this.landingTimer = tag.contains("LandingTimer") ? tag.getInt("LandingTimer") : 0;
        this.landedFlag = tag.contains("LandedFlag") && tag.getBoolean("LandedFlag");
        this.landedTimer = tag.contains("LandedTimer") ? tag.getInt("LandedTimer") : 0;
        if (!savedFlying) {
            landingTimer = 0;
        }
        this.clearRiderControlLock();
        this.takeoffLockTicks = 0;
        this.combatManager.loadFromNBT(tag);
        if (tag.contains("SuperchargeTicks")) {
            this.superchargeTicks = Math.max(0, tag.getInt("SuperchargeTicks"));
        }
        if (tag.contains("TempInvulnTicks")) {
            this.tempInvulnTicks = Math.max(0, tag.getInt("TempInvulnTicks"));
            if (this.tempInvulnTicks > 0) {
                this.setInvulnerable(true);
            }
        }

        if (tag.contains("AllowGroundBeamStorm")) {
            this.allowGroundBeamDuringStorm = tag.getBoolean("AllowGroundBeamStorm");
        }
        if (tag.contains("FeedingCooldownTicks")) {
            this.entityData.set(DATA_FEEDING_COOLDOWN, Math.max(0, tag.getInt("FeedingCooldownTicks")));
        }
        if (tag.contains("BeamEnergy")) {
            setBeamEnergy(tag.getFloat("BeamEnergy"));
        } else {
            setBeamEnergy(1.0f);
        }
        if (tag.contains("BeamDepleted")) {
            setBeamDepleted(tag.getBoolean("BeamDepleted"));
        } else {
            setBeamDepleted(false);
        }
        tamingController.load(tag);
        if (savedUsingAirNav) {
            switchToAirNavigation();
        } else {
            switchToGroundNavigation();
        }
        if (this.getCommand() != 1 && this.isOrderedToSit()) {
            this.setOrderedToSit(false);
        }
        boolean shouldHaveNoGravity = isFlying() || isHovering();
        this.setNoGravity(shouldHaveNoGravity);

        if (this.isOrderedToSit()) {
            this.getNavigation().stop();
            this.setTarget(null);
            this.setAggressive(false);
        }

        if (!this.isTame() && !isSleepLocked()) {
            this.setCommand(0);
            this.setOrderedToSit(false);
            this.setInSittingPose(false);
            clearSitTransitionState();
            clearSleepCooldowns();
        }
        applyConfiguredAttributes();
        if (isSupercharged() && tag.contains("Health")) {
            // Transient modifiers are rebuilt after vanilla loads (and may clamp) saved health.
            setHealth(Math.min(tag.getFloat("Health"), getMaxHealth()));
        }
        syncStormAura();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationHelper.registerDragonControllers(this, controllers, vocalController,
                movementController, vocalController, actionController, fastActionController, flightController, interactionController);
    }

    private void setupAnimationControllers() {
        animationHandler.setupMovementController(movementController);
        animationHandler.setupActionController(actionController);
        animationHandler.setupFastActionController(fastActionController);
        animationHandler.setupFlightController(flightController);
        animationHandler.setupInteractionController(interactionController);
    }

    @Override
    public Map<String, VocalEntry> getVocalEntries() {
        return VOCAL_ENTRIES;
    }

    @Override
    public DragonVisionProfile getVisionProfile() {
        return RaevyxStatProfile.Vision.PROFILE;
    }

    @Override
    public DragonSoundProfile getSoundProfile() {
        return RaevyxSoundProfile.INSTANCE;
    }

    @Override
    public DragonAbilityType<?, ?> getPrimaryAttackAbility() {
        return getMeleeMode() == 0 ?
            ModAbilities.RAEVYX_VOLTFANG :
            ModAbilities.RAEVYX_IMPALER;
    }

    @Override
    public DragonAbilityType<?, ?> getRoaringAbility() {
        return ModAbilities.RAEVYX_STORMS_WRATH;
    }

    @Override
    public DragonAbilityType<?, ?> getChannelingAbility() {
        return ModAbilities.RAEVYX_TEMPEST_ASCENDANT;
    }

    @Override
    public void lockRiderControls(int ticks) {
        super.lockRiderControls(ticks);
        this.setAccelerating(false);
        this.setGoingUp(false);
        this.setGoingDown(false);
        this.setDeltaMovement(Vec3.ZERO);
        if (!this.level().isClientSide) {
            this.getNavigation().stop();
            this.setTarget(null);
        }
    }

    private int takeoffLockTicks = 0;
    public boolean isTakeoffLocked() { return takeoffLockTicks > 0; }
    public void lockTakeoff(int ticks) { this.takeoffLockTicks = Math.max(this.takeoffLockTicks, Math.max(0, ticks)); }
    public void clearTakeoffLock() { this.takeoffLockTicks = 0; }
    private void tickTakeoffLock() { if (takeoffLockTicks > 0) takeoffLockTicks--; }
    public void clearTemporaryInvuln() {
        this.tempInvulnTicks = 0;
        if (!isDying()) this.setInvulnerable(false);
    }

    private final Map<Integer, Long> recentAggroIds = new ConcurrentHashMap<>();

    public void noteAggroFrom(LivingEntity target) {
        if (target == null || target.level().isClientSide) return;
        recentAggroIds.put(target.getId(), this.level().getGameTime() + AGGRO_TTL_TICKS);
    }

    public List<LivingEntity> getRecentAggro() {
        List<LivingEntity> out = new ArrayList<>();
        long now = this.level().getGameTime();
        Iterator<Map.Entry<Integer, Long>> it = recentAggroIds.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (e.getValue() < now) { it.remove(); continue; }
            Entity ent = this.level().getEntity(e.getKey());
            if (ent instanceof LivingEntity le && le.isAlive()) {
                out.add(le);
            } else {
                it.remove();
            }
        }
        return out;
    }

    private void tickRecentAggroCleanup() {
        if (recentAggroIds.isEmpty()) {
            return;
        }
        long now = this.level().getGameTime();
        recentAggroIds.entrySet().removeIf(entry -> entry.getValue() < now);
    }

    @Override
    protected float getBabyHitboxScale() {
        return 0.4F;
    }

    @Override
    public void ageBoundaryReached() {
        super.ageBoundaryReached();
        applyConfiguredAttributes();
        this.refreshDimensions();
    }

    @Override
    public boolean canBreed() {
        return !this.isBaby() && this.getHealth() >= this.getMaxHealth() && this.isInLove();
    }

    @Override
    protected Supplier<? extends Block> getEggBlock() {
        return ModBlocks.RAEVYX_EGG;
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(@Nonnull ServerLevel level, @Nonnull AgeableMob otherParent) {
        return createBreedOffspring(level, otherParent, ModEntities.RAEVYX.get(), Raevyx::applyConfiguredAttributes);
    }

    @Override
    public @NotNull Vec3 getRiddenInput(@Nonnull Player player, @Nonnull Vec3 deltaIn) {
        if (areRiderControlsLocked()) {
            return Vec3.ZERO;
        }
        Vec3 input = riderController.getRiddenInput(player, deltaIn);
        return super.getRiddenInput(player, input);
    }
    @Override
    protected void tickRidden(@Nonnull Player player, @Nonnull Vec3 travelVector) {
        if (tickIncapacitatedRider(player)) return;
        super.tickRidden(player, travelVector);
        if (!this.level().isClientSide) {
            tickTakeoffLock();
        }
        if (!areRiderControlsLocked()) {
            riderController.tickRidden(player, travelVector);
        } else {
            player.fallDistance = 0.0F;
            this.fallDistance = 0.0F;
            this.setTarget(null);
            copyRiderYaw(player);
            this.setAccelerating(false);
            if (!this.isFlying()) {
                this.setGoingUp(false);
                this.setGoingDown(false);
            }
        }
    }

    @Override
    protected float getRiddenSpeed(@Nonnull Player rider) {
        if (areRiderControlsLocked()) {
            return 0.0F;
        }
        return riderController.getRiddenSpeed(rider);
    }
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (isTamingStunned() && target != null) {
            return;
        }
        if (isBaby()) {
            super.setTarget(null);
            return;
        }
        LivingEntity previousTarget = this.getTarget();
        super.setTarget(target);
    }

    @Override
    public boolean isWildAggressionEnabled() {
        if (isTame() || isBaby()) {
            return false;
        }
        DragonAttributeConfig config = DragonAttributeConfigLoader.getInstance()
                .getConfig(DragonAttributeConfigLoader.RAEVYX_ID);
        return config.extraBoolean("aggressive_wild", false);
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return riderController.getControllingPassenger();
    }

    @Override
    public float getFlightSpeed() {
        if (isBaby()) return 0.0F;
        return getControllingPassenger() instanceof Player
                ? (float) getAttributeValue(Attributes.FLYING_SPEED)
                : (float) RaevyxStatProfile.Config.FLYING_SPEED;
    }

    @Override
    public double getPreferredFlightAltitude() {
        return 15.0;
    }
    
    @Override
    public boolean canTakeoff() {
        return !isBaby() && !isGroundRending() && !isInWaterOrBubble() && onGround();
    }

    private boolean shouldStaySeatedCommand() {
        return this.isTame() && this.getCommand() == 1;
    }

    public boolean canBeBound() {
        return !isSleeping() && !isDying() && !isBeaming();
    }

    @Override
    public boolean ignoresLeashPull() {
        return true;
    }

    @Override
    protected ScreenShakeComponent getScreenShakeComponent() {
        return screenShakeComponent;
    }

    @Override
    public double getShakeDistance() {
        return 25.0;
    }

    @Override
    protected void dropAdditionalDeathLootAfterBase(@NotNull DamageSource source) {
        if (!level().isClientSide && getGender() == DragonGender.FEMALE) {
            DragonLootTables.dropEntityLoot(this, DragonLootTables.RAEVYX_FEMALE_DEATH, source);
        }
    }
}
