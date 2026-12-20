package com.leon.saintsdragons.forge.entity.part;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.NoSuchElementException;

/** A level's Forge part order, grouped by the dragon that owns each box. */
public final class ForgePartIndex {
    public interface Holder {
        void saintsdragons$invalidatePartIndex();
    }

    private static final Class<?> CLASS_TEST = EntityTypeTest.forClass(Entity.class).getClass();

    private final Collection<?> source;
    private final PartEntity<?>[] ordered;
    private final BitSet foreign;
    private final Group[] dragons;

    public ForgePartIndex(Collection<?> parts) {
        source = parts;
        ordered = parts.toArray(PartEntity<?>[]::new);
        foreign = new BitSet(ordered.length);
        var groups = new IdentityHashMap<ForgeDragonPartManager, Group>();
        for (int i = 0; i < ordered.length; i++) {
            if (ordered[i] instanceof ForgeDragonPart part && part.manager() != null) {
                groups.computeIfAbsent(part.manager(), Group::new).slots.add(i);
            } else {
                foreign.set(i);
            }
        }
        dragons = groups.values().toArray(Group[]::new);
    }

    public boolean matches(Collection<?> parts) {
        return source == parts && ordered.length == parts.size();
    }

    public Iterator<?> candidates(AABB query, EntityTypeTest<?, ?> type) {
        if (type.getClass() == CLASS_TEST) {
            if (!type.getBaseClass().isAssignableFrom(ForgeDragonPart.class)) return selectedParts(foreign);
        } else if (type.getClass() != EntityType.class) {
            // A custom tryCast can have side effects or return a different entity before the box test.
            return source.iterator();
        }
        return candidates(query);
    }

    public Iterator<?> candidates(AABB query) {
        if (dragons.length == 0) return source.iterator();
        // If every dragon overlaps, the original order already is the complete candidate set.
        int firstMiss = 0;
        while (firstMiss < dragons.length && dragons[firstMiss].owner.intersects(query)) firstMiss++;
        if (firstMiss == dragons.length) return new Candidates(ordered, null);

        // Every invocation owns its selection. Predicates can issue nested entity queries.
        BitSet selected = foreign;
        for (int group = 0; group < dragons.length; group++) {
            Group dragon = dragons[group];
            if (group == firstMiss) continue;
            if (group > firstMiss && !dragon.owner.intersects(query)) continue;
            if (selected == foreign) selected = (BitSet) foreign.clone();
            for (int i = 0; i < dragon.slots.size(); i++) {
                selected.set(dragon.slots.getInt(i));
            }
        }
        return selectedParts(selected);
    }

    private Iterator<?> selectedParts(BitSet selected) {
        return selected.isEmpty() ? Collections.emptyIterator() : new Candidates(ordered, selected);
    }

    private record Group(ForgeDragonPartManager owner, IntArrayList slots) {
        Group(ForgeDragonPartManager owner) {
            this(owner, new IntArrayList(owner.getParts().length));
        }
    }

    // Preserve Forge's iteration order for predicates and result limits, even across mixed owners.
    private static final class Candidates implements Iterator<PartEntity<?>> {
        private final PartEntity<?>[] parts;
        private final @Nullable BitSet selected;
        private int next;

        Candidates(PartEntity<?>[] parts, @Nullable BitSet selected) {
            this.parts = parts;
            this.selected = selected;
            next = selected == null ? 0 : selected.nextSetBit(0);
        }

        @Override public boolean hasNext() {
            return next >= 0 && next < parts.length;
        }

        @Override public PartEntity<?> next() {
            if (!hasNext()) throw new NoSuchElementException();
            PartEntity<?> part = parts[next];
            next = selected == null ? next + 1 : selected.nextSetBit(next + 1);
            return part;
        }
    }
}
