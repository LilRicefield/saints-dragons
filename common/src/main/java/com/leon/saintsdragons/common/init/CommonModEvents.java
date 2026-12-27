package com.leon.saintsdragons.common.init;

import com.leon.saintsdragons.common.registry.ModEntities;
import com.leon.saintsdragons.server.command.DragonAllyCommand;
import com.leon.saintsdragons.server.command.DragonSetGenderCommand;
import com.leon.saintsdragons.server.command.DragonSetHungerCommand;
import com.leon.saintsdragons.server.command.DragonSetVariantCommand;
import com.leon.saintsdragons.server.command.DragonSetTraitCommand;
import com.leon.saintsdragons.server.command.DragonSummonCommand;
import com.leon.saintsdragons.server.command.DragonTameCommand;
import com.leon.saintsdragons.server.command.DragonDebugCommand;
import com.leon.saintsdragons.server.entity.dragons.atroxiia.Atroxiia;
import com.leon.saintsdragons.server.entity.dragons.cindervane.Cindervane;
import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;
import com.leon.saintsdragons.server.entity.dragons.ignivorus.Ignivorus;
import com.leon.saintsdragons.server.entity.dragons.hakuguma.Hakuguma;
import com.leon.saintsdragons.server.entity.dragons.nulljaw.Nulljaw;
import com.leon.saintsdragons.server.entity.dragons.varasuchus.Varasuchus;
import com.leon.saintsdragons.server.entity.dragons.raevyx.Raevyx;
import com.leon.saintsdragons.server.entity.dragons.stegonaut.Stegonaut;
import com.leon.saintsdragons.server.entity.dragons.volitans.Volitans;
import com.leon.saintsdragons.server.entity.draconianswarm.Latcher;
import com.leon.saintsdragons.server.entity.draconianswarm.Winged;
import com.leon.saintsdragons.server.entity.draconianswarm.Whettled;
import com.leon.saintsdragons.server.entity.npc.IvyTheDragonMerchant;
import com.leon.saintsdragons.server.entity.dragons.Mossback;
import com.leon.saintsdragons.server.entity.otheranimals.Moop;
import com.leon.saintsdragons.server.entity.otheranimals.BarbedPagif;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;

import com.mojang.brigadier.CommandDispatcher;

import java.util.function.BiConsumer;
import java.util.function.Supplier;


public final class CommonModEvents {
    private CommonModEvents() {
    }

    public static void registerEntityAttributes(
            BiConsumer<EntityType<? extends LivingEntity>, AttributeSupplier.Builder> registrar
    ) {
        registrar.accept(ModEntities.RAEVYX.get(), Raevyx.createAttributes());
        registrar.accept(ModEntities.STEGONAUT.get(), Stegonaut.createAttributes());
        registrar.accept(ModEntities.HAKUGUMA.get(), Hakuguma.createAttributes());
        registrar.accept(ModEntities.CINDERVANE.get(), Cindervane.createAttributes());
        registrar.accept(ModEntities.SYLVESTRIA.get(), Sylvestria.createAttributes());
        registrar.accept(ModEntities.VARASUCHUS.get(), Varasuchus.createAttributes());
        registrar.accept(ModEntities.IGNIVORUS.get(), Ignivorus.createAttributes());
        registrar.accept(ModEntities.VOLITANS.get(), Volitans.createAttributes());
        registrar.accept(ModEntities.NULLJAW.get(), Nulljaw.createAttributes());
        registrar.accept(ModEntities.ATROXIIA.get(), Atroxiia.createAttributes());
        registrar.accept(ModEntities.LATCHER.get(), Latcher.createAttributes());
        registrar.accept(ModEntities.WINGED.get(), Winged.createAttributes());
        registrar.accept(ModEntities.WHETTLED.get(), Whettled.createAttributes());
        registrar.accept(ModEntities.MOOP.get(), Moop.createAttributes());
        registrar.accept(ModEntities.BARBED_PAGIF.get(), BarbedPagif.createAttributes());
        registrar.accept(ModEntities.MOSSBACK.get(), Mossback.createAttributes());
        registrar.accept(ModEntities.IVY_THE_DRAGON_MERCHANT.get(), IvyTheDragonMerchant.createAttributes());
    }

    public static void registerCreativeTabEntries(CreativeTabRegistrar registrar) {
    }

    public static void registerSpawnPlacements(SpawnPlacementRegistrar registrar) {
        registrar.register(
                ModEntities.RAEVYX.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Raevyx::canSpawnHere
        );
        registrar.register(
                ModEntities.STEGONAUT.get(),
                SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Stegonaut::canSpawnHere
        );
        registrar.register(
                ModEntities.CINDERVANE.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Cindervane::canSpawnHere
        );
        registrar.register(
                ModEntities.SYLVESTRIA.get(),
                SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING,
                Sylvestria::canSpawnHere
        );
        registrar.register(
                ModEntities.VARASUCHUS.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Varasuchus::canSpawnHere
        );
        registrar.register(
                ModEntities.IGNIVORUS.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Ignivorus::canSpawnHere
        );
        registrar.register(
                ModEntities.HAKUGUMA.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Hakuguma::canSpawnHere
        );
        registrar.register(
                ModEntities.ATROXIIA.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Atroxiia::canSpawnHere
        );
        registrar.register(
                ModEntities.VOLITANS.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Volitans::canSpawnHere
        );
        registrar.register(
                ModEntities.NULLJAW.get(),
                SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Nulljaw::canSpawnHere
        );
        registrar.register(
                ModEntities.MOOP.get(),
                SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Moop::canSpawnHere
        );
        registrar.register(
                ModEntities.BARBED_PAGIF.get(),
                SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BarbedPagif::canSpawnHere
        );
        registrar.register(
                ModEntities.MOSSBACK.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mossback::canSpawnHere
        );
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        DragonAllyCommand.register(dispatcher);
        DragonTameCommand.register(dispatcher);
        DragonDebugCommand.register(dispatcher);
        DragonSummonCommand.register(dispatcher);
        DragonSetGenderCommand.register(dispatcher);
        DragonSetHungerCommand.register(dispatcher);
        DragonSetVariantCommand.register(dispatcher);
        DragonSetTraitCommand.register(dispatcher);
    }

    @FunctionalInterface
    public interface CreativeTabRegistrar {
        void accept(ResourceKey<CreativeModeTab> tabKey, Supplier<? extends Item> itemSupplier);
    }

    @FunctionalInterface
    public interface SpawnPlacementRegistrar {
        <T extends Mob> void register(EntityType<T> type,
                                      SpawnPlacements.Type placementType,
                                      Heightmap.Types heightmap,
                                      SpawnPlacements.SpawnPredicate<T> predicate);
    }
}
