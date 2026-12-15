package com.leon.saintsdragons.server.entity.part;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record DragonHitboxRegion(String name, float damage, String... bones) {
    public static Set<String> bones(List<DragonHitboxRegion> regions, String... extra) {
        Set<String> names = new HashSet<>(Set.of(extra));
        for (DragonHitboxRegion region : regions) Collections.addAll(names, region.bones());
        return Set.copyOf(names);
    }
}
