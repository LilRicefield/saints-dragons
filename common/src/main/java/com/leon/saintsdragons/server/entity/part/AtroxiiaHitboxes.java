package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class AtroxiiaHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "lowerJawController", "upperteeth", "lowerteeth"),
            new DragonHitboxRegion("neck1", 1.1F, "neck1Controller"),
            new DragonHitboxRegion("neck2", 1.1F, "neck2Controller"),
            new DragonHitboxRegion("body", 1.0F, "heightController"),
            new DragonHitboxRegion("tail1", 0.9F, "tail1"),
            new DragonHitboxRegion("tail2", 0.85F, "tail2"),
            new DragonHitboxRegion("tail3", 0.85F, "tail3"),
            new DragonHitboxRegion("tail4", 0.8F, "tail4"),
            new DragonHitboxRegion("tail5", 0.8F, "tail5"),
            new DragonHitboxRegion("tail6", 0.75F, "tail6"),
            new DragonHitboxRegion("leftArm", 1.0F, "leftshoulder", "leftbicep"),
            new DragonHitboxRegion("leftForearm", 1.0F, "leftforearm", "lefthand", "leftindex", "leftindexjoint", "leftmiddle",
                    "leftmiddlejoint", "leftpinky", "leftpinkyjoint", "lefthumb", "leftthumbjoint"),
            new DragonHitboxRegion("rightArm", 1.0F, "rightshoulder", "rightbicep"),
            new DragonHitboxRegion("rightForearm", 1.0F, "rightforearm", "righthand", "rightindex", "rightindexjoint", "rightmiddle",
                    "rightmiddlejoint", "rightpinky", "rightpinkyjoint", "righthumb", "rightthumbjoint")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS);
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("atroxiia", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private AtroxiiaHitboxes() {}
}
