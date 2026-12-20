package com.leon.saintsdragons.common.item.dragonfood;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class HeartyDragonMealItem extends Item {
    private record DragonEffects(float adultHealing, boolean adultRegeneration, boolean babyRegeneration) {}

    private static final Map<ResourceLocation, DragonEffects> DRAGON_EFFECTS = Map.of(
            SaintsDragonsCommon.rl("atroxiia"), new DragonEffects(28.0F, false, false),
            SaintsDragonsCommon.rl("cindervane"), new DragonEffects(15.0F, true, false),
            SaintsDragonsCommon.rl("hakuguma"), new DragonEffects(20.0F, false, false),
            SaintsDragonsCommon.rl("ignivorus"), new DragonEffects(30.0F, true, false),
            SaintsDragonsCommon.rl("raevyx"), new DragonEffects(28.0F, true, true),
            SaintsDragonsCommon.rl("stegonaut"), new DragonEffects(18.0F, false, false),
            SaintsDragonsCommon.rl("sylvestria"), new DragonEffects(28.0F, false, false),
            SaintsDragonsCommon.rl("varasuchus"), new DragonEffects(35.0F, true, false),
            SaintsDragonsCommon.rl("volitans"), new DragonEffects(28.0F, true, false)
    );

    public HeartyDragonMealItem(Properties props) {
        super(props);
    }

    public static float getDragonHealAmount(DragonEntity dragon) {
        DragonEffects effects = DRAGON_EFFECTS.get(BuiltInRegistries.ENTITY_TYPE.getKey(dragon.getType()));
        return effects == null ? 0.0F : effects.adultHealing();
    }

    public static void applyDragonRegeneration(DragonEntity dragon) {
        dragon.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
    }

    public static void feedDragon(DragonEntity dragon) {
        dragon.playEatingFeedback();
        DragonEffects effects = DRAGON_EFFECTS.get(BuiltInRegistries.ENTITY_TYPE.getKey(dragon.getType()));
        var baby = dragon.getBabyComponent();
        if (dragon.isBaby() && baby != null && effects != null) {
            if (effects.babyRegeneration()) applyDragonRegeneration(dragon);
            baby.applyHeartyMealGrowth();
        } else {
            dragon.applyFeedingHunger(true);
            if (!dragon.isBaby() && effects != null) {
                dragon.heal(effects.adultHealing());
                if (effects.adultRegeneration()) applyDragonRegeneration(dragon);
            }
        }
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        return InteractionResultHolder.fail(player.getItemInHand(hand));
    }
}
