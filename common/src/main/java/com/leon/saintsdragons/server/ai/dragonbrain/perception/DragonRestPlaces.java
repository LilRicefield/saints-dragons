package com.leon.saintsdragons.server.ai.dragonbrain.perception;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class DragonRestPlaces {
    public static final int CAPACITY = 24;
    public static final int CELL_SHIFT = 4;
    public static final float NEUTRAL = 0.35F;
    public static final float PEACEFUL = 0.6F;
    public static final float CALM_ANNOYANCE = 0.3F;
    public static final long UNSAFE_TICKS = 20L * 60L * 5L;
    private static final float CALM_LESSON = 0.25F;
    private static final float ANNOYED_LOSS = 0.35F;
    private static final float ATTACK_LOSS = 0.5F;
    private static final float FORGET_WITHIN = 0.05F;
    private static final long PEACE_HALF_LIFE_TICKS = 24000L * 5L;
    private static final String SAVE_KEY = "DragonRestPlaces";

    private final Map<Cell, Place> places = new LinkedHashMap<>();

    public void attacked(String dimension, BlockPos pos, long now) {
        Cell cell = Cell.of(dimension, pos);
        Place place = place(cell, now);
        place.attackedAt = now;
        place.peace *= ATTACK_LOSS;
        trim(cell, now);
    }

    public void rested(String dimension, BlockPos pos, float completion, float annoyance, long now) {
        Cell cell = Cell.of(dimension, pos);
        Place place = place(cell, now);
        float done = Mth.clamp(finite(completion), 0.0F, 1.0F);
        float annoyed = Math.max(0.0F, finite(annoyance));
        if (annoyed < CALM_ANNOYANCE) {
            place.peace += CALM_LESSON * done * (1.0F - place.peace);
        } else {
            place.peace -= ANNOYED_LOSS * Math.min(1.0F, annoyed) * place.peace;
        }
        trim(cell, now);
    }

    public boolean isSafe(String dimension, BlockPos pos, long now) {
        Cell center = Cell.of(dimension, pos);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Place place = places.get(new Cell(center.dimension, center.x + dx, center.z + dz));
                if (place != null && place.attackedRecently(now)) return false;
            }
        }
        return true;
    }

    public float peace(String dimension, BlockPos pos, long now) {
        Place place = places.get(Cell.of(dimension, pos));
        if (place == null) return NEUTRAL;
        place.settle(now);
        return place.peace;
    }

    public boolean isPeaceful(String dimension, BlockPos pos, long now) {
        return peace(dimension, pos, now) >= PEACEFUL;
    }

    public int size() {
        return places.size();
    }

    public void clear() {
        places.clear();
    }

    public String describe(String dimension, BlockPos pos, long now) {
        return String.format(Locale.ROOT, "%s/%s peace=%.2f known=%d",
                isSafe(dimension, pos, now) ? "safe" : "unsafe",
                isPeaceful(dimension, pos, now) ? "peaceful" : "unsettled",
                peace(dimension, pos, now), places.size());
    }

    public void save(CompoundTag tag, long now) {
        ListTag list = new ListTag();
        for (Map.Entry<Cell, Place> entry : places.entrySet()) {
            Place place = entry.getValue();
            place.settle(now);
            if (place.forgotten(now)) continue;
            CompoundTag saved = new CompoundTag();
            saved.putString("Dimension", entry.getKey().dimension);
            saved.putInt("X", entry.getKey().x);
            saved.putInt("Z", entry.getKey().z);
            saved.putFloat("Peace", place.peace);
            saved.putLong("AttackedAt", place.attackedAt);
            saved.putLong("VisitedAt", place.visitedAt);
            saved.putLong("DecayedAt", place.decayedAt);
            list.add(saved);
        }
        if (list.isEmpty()) tag.remove(SAVE_KEY);
        else tag.put(SAVE_KEY, list);
    }

    public void load(CompoundTag tag, long now) {
        places.clear();
        ListTag list = tag.getList(SAVE_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag saved = list.getCompound(i);
            String dimension = saved.getString("Dimension");
            if (dimension.isEmpty()) continue;
            Cell cell = new Cell(dimension, saved.getInt("X"), saved.getInt("Z"));
            if (places.containsKey(cell)) continue;
            Place place = new Place(Math.min(now, saved.getLong("VisitedAt")));
            place.decayedAt = Math.max(place.visitedAt, Math.min(now, saved.getLong("DecayedAt")));
            place.attackedAt = saved.contains("AttackedAt") ? Math.min(now, saved.getLong("AttackedAt")) : Long.MIN_VALUE;
            place.peace = Mth.clamp(finite(saved.getFloat("Peace")), 0.0F, 1.0F);
            place.settle(now);
            places.put(cell, place);
        }
        trim(null, now);
    }

    private static float finite(float value) {
        return Float.isFinite(value) ? value : 0.0F;
    }

    private Place place(Cell cell, long now) {
        Place place = places.computeIfAbsent(cell, ignored -> new Place(now));
        place.settle(now);
        place.visitedAt = Math.max(place.visitedAt, now);
        return place;
    }

    private void trim(@Nullable Cell keep, long now) {
        places.entrySet().removeIf(entry -> !entry.getKey().equals(keep) && entry.getValue().forgotten(now));
        while (places.size() > CAPACITY) {
            Cell weakest = places.entrySet().stream()
                    .filter(entry -> !entry.getKey().equals(keep))
                    .min(Comparator.comparingDouble((Map.Entry<Cell, Place> entry) -> entry.getValue().significance(now))
                            .thenComparingLong(entry -> entry.getValue().visitedAt))
                    .orElseThrow().getKey();
            places.remove(weakest);
        }
    }

    private record Cell(String dimension, int x, int z) {
        private Cell {
            Objects.requireNonNull(dimension);
        }

        private static Cell of(String dimension, BlockPos pos) {
            return new Cell(dimension, pos.getX() >> CELL_SHIFT, pos.getZ() >> CELL_SHIFT);
        }
    }

    private static final class Place {
        private float peace = NEUTRAL;
        private long attackedAt = Long.MIN_VALUE;
        private long visitedAt;
        private long decayedAt;

        private Place(long now) {
            this.visitedAt = now;
            this.decayedAt = now;
        }

        private void settle(long now) {
            if (now <= decayedAt) return;
            float keep = (float) Math.pow(0.5D, (double) (now - decayedAt) / PEACE_HALF_LIFE_TICKS);
            peace = NEUTRAL + (peace - NEUTRAL) * keep;
            decayedAt = now;
        }

        private boolean attackedRecently(long now) {
            return attackedAt != Long.MIN_VALUE && now - attackedAt < UNSAFE_TICKS;
        }

        private boolean forgotten(long now) {
            return !attackedRecently(now) && Math.abs(peace - NEUTRAL) < FORGET_WITHIN;
        }

        private float significance(long now) {
            return attackedRecently(now) ? 2.0F : Math.abs(peace - NEUTRAL);
        }
    }
}
