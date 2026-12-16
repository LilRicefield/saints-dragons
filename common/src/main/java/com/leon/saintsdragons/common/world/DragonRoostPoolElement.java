package com.leon.saintsdragons.common.world;

import com.leon.saintsdragons.common.SaintsDragonsCommon;
import com.leon.saintsdragons.common.registry.ModStructures;
import com.leon.saintsdragons.server.entity.component.DragonRoostComponent;
import com.leon.saintsdragons.server.world.DragonSpawnRules;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Function;

public final class DragonRoostPoolElement extends SinglePoolElement {
    public static final Codec<DragonRoostPoolElement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            templateCodec(),
            processorsCodec(),
            projectionCodec(),
            BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("dragon").forGetter(element -> element.dragon)
    ).apply(instance, DragonRoostPoolElement::new));
    private static final Map<StructureTemplate, Optional<Vec3>> SLEEP_ANCHORS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private final EntityType<?> dragon;

    private DragonRoostPoolElement(Either<ResourceLocation, StructureTemplate> template,
                                   Holder<StructureProcessorList> processors,
                                   StructureTemplatePool.Projection projection,
                                   EntityType<?> dragon) {
        super(template, processors, projection);
        this.dragon = dragon;
    }

    @Override
    public boolean place(StructureTemplateManager templates, WorldGenLevel level, StructureManager structures,
                         ChunkGenerator generator, BlockPos offset, BlockPos pos, Rotation rotation,
                         BoundingBox box, RandomSource random, boolean keepJigsaws) {
        if (!super.place(templates, level, structures, generator, offset, pos, rotation, box, random, keepJigsaws)) {
            return false;
        }
        StructureTemplate structure = template.map(templates::getOrCreate, Function.identity());
        sleepAnchor(structure).ifPresent(anchor -> {
            StructurePlaceSettings settings = getSettings(rotation, box, keepJigsaws);
            Vec3 spot = StructureTemplate.transform(anchor, settings.getMirror(), settings.getRotation(),
                    settings.getRotationPivot()).add(offset.getX(), offset.getY(), offset.getZ());
            BlockPos cell = BlockPos.containing(spot);
            if (box.isInside(cell) && !DragonSpawnRules.blocksColdRoostResident(level, dragon, cell)) {
                spawnResident(level, spot, random);
            }
        });
        return true;
    }

    private void spawnResident(WorldGenLevel level, Vec3 spot, RandomSource random) {
        if (!(dragon.create(level.getLevel()) instanceof Mob resident)) {
            return;
        }
        resident.moveTo(spot.x, spot.y, spot.z, random.nextFloat() * 360.0F, 0.0F);
        resident.finalizeSpawn(level, level.getCurrentDifficultyAt(resident.blockPosition()),
                MobSpawnType.STRUCTURE, null, null);
        level.addFreshEntityWithPassengers(resident);
    }

    private Optional<Vec3> sleepAnchor(StructureTemplate structure) {
        return SLEEP_ANCHORS.computeIfAbsent(structure, this::findSleepAnchor);
    }

    private Optional<Vec3> findSleepAnchor(StructureTemplate structure) {
        StringTag anchorTag = StringTag.valueOf(DragonRoostComponent.SLEEP_ANCHOR_TAG);
        ListTag entities = structure.save(new CompoundTag()).getList("entities", Tag.TAG_COMPOUND);
        for (int i = 0; i < entities.size(); i++) {
            CompoundTag entity = entities.getCompound(i);
            ListTag position = entity.getList("pos", Tag.TAG_DOUBLE);
            if (position.size() == 3
                    && entity.getCompound("nbt").getList("Tags", Tag.TAG_STRING).contains(anchorTag)) {
                return Optional.of(new Vec3(position.getDouble(0), position.getDouble(1), position.getDouble(2)));
            }
        }
        SaintsDragonsCommon.LOGGER.warn("Roost template {} has no {} marker; no resident will spawn",
                template.map(ResourceLocation::toString, unused -> "inline"), DragonRoostComponent.SLEEP_ANCHOR_TAG);
        return Optional.empty();
    }

    @Override
    public StructurePoolElementType<?> getType() {
        return ModStructures.DRAGON_ROOST_ELEMENT.get();
    }

    @Override
    public String toString() {
        return "DragonRoost[" + template + ", " + BuiltInRegistries.ENTITY_TYPE.getKey(dragon) + "]";
    }
}
