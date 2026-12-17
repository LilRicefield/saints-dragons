package com.leon.saintsdragons.common.registry;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.world.DragonRoostPoolElement;
import com.leon.saintsdragons.common.world.DragonRoostStructure;
import com.leon.saintsdragons.platform.RegistryHelper;
import com.leon.saintsdragons.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;

import java.util.function.Supplier;

public final class ModStructures {
    private static final RegistryHelper.RegistryWrapper<StructurePoolElementType<?>> POOL_ELEMENTS =
            Services.PLATFORM.getRegistryHelper()
                    .create(Registries.STRUCTURE_POOL_ELEMENT, () -> BuiltInRegistries.STRUCTURE_POOL_ELEMENT,
                            SaintsDragonsCommon.MOD_ID);

    public static final Supplier<StructurePoolElementType<DragonRoostPoolElement>> DRAGON_ROOST_ELEMENT =
            POOL_ELEMENTS.register("dragon_roost",
                    () -> (StructurePoolElementType<DragonRoostPoolElement>) () -> DragonRoostPoolElement.CODEC);

    private static final RegistryHelper.RegistryWrapper<StructureType<?>> STRUCTURE_TYPES =
            Services.PLATFORM.getRegistryHelper()
                    .create(Registries.STRUCTURE_TYPE, () -> BuiltInRegistries.STRUCTURE_TYPE,
                            SaintsDragonsCommon.MOD_ID);

    public static final Supplier<StructureType<DragonRoostStructure>> DRAGON_ROOST_STRUCTURE =
            STRUCTURE_TYPES.register("roost",
                    () -> (StructureType<DragonRoostStructure>) () -> DragonRoostStructure.CODEC);

    private ModStructures() {
    }

    public static void register() {
        POOL_ELEMENTS.register();
        STRUCTURE_TYPES.register();
    }
}
