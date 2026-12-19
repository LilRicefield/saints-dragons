package com.leon.saintsdragons.server.entity.dragons.util;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.block.AbstractDragonEggBlockEntity;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

public enum DragonAdvancements {
    ENCOUNTER_DRAGON("encounter_dragon"),
    MEET_IVY("meet_ivy"),
    WHY("why", "hit_baby"),
    POCKET_DRAGON("pocket_dragon", "bind_dragon"),

    TAME_ATROXIIA("tame_atroxiia"),
    TAME_CINDERVANE("tame_cindervane"),
    TAME_HAKUGUMA("tame_hakuguma"),
    TAME_IGNIVORUS("tame_ignivorus"),
    TAME_NULLJAW("tame_nulljaw"),
    TAME_RAEVYX("tame_raevyx"),
    TAME_STEGONAUT("tame_stegonaut"),
    TAME_SYLVESTRIA("tame_sylvestria"),
    TAME_VARASUCHUS("tame_varasuchus"),
    TAME_VOLITANS("tame_volitans"),

    HATCH_ATROXIIA("hatch_atroxiia", "hatch_dragon"),
    HATCH_CINDERVANE("hatch_cindervane", "hatch_dragon"),
    HATCH_HAKUGUMA("hatch_hakuguma", "hatch_dragon"),
    HATCH_IGNIVORUS("hatch_ignivorus", "hatch_dragon"),
    HATCH_RAEVYX("hatch_raevyx", "hatch_dragon"),
    HATCH_STEGONAUT("hatch_stegonaut", "hatch_dragon"),
    HATCH_SYLVESTRIA("hatch_sylvestria", "hatch_dragon"),
    HATCH_VARASUCHUS("hatch_varasuchus", "hatch_dragon"),
    HATCH_VOLITANS("hatch_volitans", "hatch_dragon"),
    RAEVYX_LIGHTNING_HATCH("raevyx_lightning_hatch"),

    SADDLE_UP("saddle_up"),
    PACK_ANIMAL("pack_animal"),
    BARDING_UP("barding_up"),
    FASHION_OVER_FUNCTION("fashion_over_function"),
    A_GROWING_FAMILY("a_growing_family"),

    COOK_WITH_FIRE_DRAGON("cook_with_fire_dragon"),
    FIRE_HYDRANT("fire_hydrant"),
    RAEVYX_DIVE_EXIT("raevyx_dive_exit"),
    TACTICAL_NUKE("tactical_nuke"),

    ENCOUNTER_DRACONIAN_SWARM("encounter_draconian_swarm"),
    SUMMON_DRACONIAN_SWARM("summon_draconian_swarm"),
    VANQUISH_DRACONIAN_SWARM("vanquish_draconian_swarm");

    private final ResourceLocation id;
    private final String criterion;

    DragonAdvancements(String id) {
        this(id, id);
    }

    DragonAdvancements(String id, String criterion) {
        this.id = SaintsDragonsCommon.rl(id);
        this.criterion = criterion;
    }

    public void award(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            awardIfPresent(serverPlayer, id, criterion);
        }
    }

    // Look up the current definition after data pack reloads. A completed award still counts as present.
    private static boolean awardIfPresent(ServerPlayer player, ResourceLocation id, String criterion) {
        var advancement = player.server.getAdvancements().getAdvancement(id);
        if (advancement == null) return false;
        player.getAdvancements().award(advancement, criterion);
        return true;
    }

    /** Commands and creative meals also support species and female variants supplied by data packs. */
    public static void awardCommandTaming(Player owner, DragonEntity dragon) {
        if (!(owner instanceof ServerPlayer player)) return;
        String id = "tame_" + dragon.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        if (dragon.isFemale()) {
            String female = id + "_female";
            if (awardIfPresent(player, SaintsDragonsCommon.rl(female), female)) return;
        }
        awardIfPresent(player, SaintsDragonsCommon.rl(id), id);
    }

    public void awardHatch(ServerLevel level, BlockPos pos, @Nullable AbstractDragonEggBlockEntity egg) {
        UUID ownerId = egg == null ? null : egg.getHatchAdvancementOwnerUUID();
        if (ownerId != null) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null) {
                award(owner);
                return;
            }
        }
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 32.0D * 32.0D) {
                award(player);
            }
        }
    }
}
