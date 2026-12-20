package com.leon.saintsdragons.server.entity.dragons.sylvestria.handlers;

import com.leon.saintsdragons.common.config.dragon.profile.SylvestriaStatProfile.Harvesting;
import com.leon.saintsdragons.common.registry.ModItems;
import com.leon.saintsdragons.server.entity.component.DragonRegrowingPart;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class SylvestriaHarvestHandler {
    private final Sylvestria dragon;
    private final DragonRegrowingPart horns;
    private final DragonRegrowingPart moss;

    public SylvestriaHarvestHandler(Sylvestria dragon) {
        this.dragon = dragon;
        this.horns = new DragonRegrowingPart(dragon, "SylvestriaHornRegrowthTicks", DragonRegrowingPart::isAxe,
                ModItems.SYLVESTRIA_HORN, () -> Harvesting.HORN_COUNT, SoundEvents.AXE_STRIP, dragon::setHasHorns);
        this.moss = new DragonRegrowingPart(dragon, "SylvestriaMossRegrowthTicks", DragonRegrowingPart::isShears,
                ModItems.SYLVESTRIA_MOSS,
                () -> dragon.isFemale() ? Harvesting.FEMALE_MOSS_COUNT : Harvesting.MALE_MOSS_COUNT,
                SoundEvents.SHEEP_SHEAR, dragon::setHasMoss);
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack tool = player.getItemInHand(hand);
        DragonRegrowingPart part = horns.accepts(tool) ? horns : moss.accepts(tool) ? moss : null;
        if (part == null) return InteractionResult.PASS;
        if (!dragon.isAlive() || dragon.isDying() || player.isSpectator()) return InteractionResult.PASS;
        if (dragon.level().isClientSide) return InteractionResult.SUCCESS;
        if (!dragon.isTame()) {
            dragon.getWildHandler().onHarvestAttempt(player);
            return InteractionResult.CONSUME;
        }
        return part.harvest(player, hand);
    }

    public void tick() {
        horns.tick();
        moss.tick();
    }

    public int hornRegrowthPercent() {
        return horns.regrowthPercent();
    }

    public int mossRegrowthPercent() {
        return moss.regrowthPercent();
    }

    public void save(CompoundTag tag) {
        horns.save(tag);
        moss.save(tag);
    }

    public void load(CompoundTag tag) {
        horns.load(tag);
        moss.load(tag);
    }
}
