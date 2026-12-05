package com.leon.saintsdragons.server.entity.controller.hakuguma;

import com.leon.saintsdragons.common.config.dragon.profile.HakugumaStatProfile;
import com.leon.saintsdragons.common.registry.ModAbilities;
import com.leon.saintsdragons.server.entity.ability.abilities.hakuguma.HakugumaClawComboAbility;
import com.leon.saintsdragons.server.entity.controller.GroundDragonRiderControllerHelper;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.server.flight.DragonSeatDefinition;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public record HakugumaRiderController(Hakuguma dragon) {
    public List<DragonSeatDefinition> getRiderSeats() {
        return HakugumaStatProfile.RiderController.SEATS;
    }

    public Vec3 getRiddenInput(Player rider) {
        return GroundDragonRiderControllerHelper.standardGroundInput(rider);
    }

    public float getRiddenSpeed() {
        return dragon.getGroundSpeed(dragon.isAccelerating());
    }

    public void tickRidden(Player rider) {
        GroundDragonRiderControllerHelper.tickStandardGroundRider(dragon, rider);
    }

    public void attack() {
        if (dragon.<Hakuguma>getActiveAbility() instanceof HakugumaClawComboAbility combo) {
            combo.queueNextClick();
        } else {
            dragon.combatManager.tryUseAbility(ModAbilities.HAKUGUMA_CLAW_COMBO);
        }
    }
}
