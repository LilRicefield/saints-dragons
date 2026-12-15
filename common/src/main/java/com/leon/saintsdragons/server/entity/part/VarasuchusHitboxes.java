package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class VarasuchusHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "jawController"),
            new DragonHitboxRegion("neck1", 1.1F, "neck1Controller"),
            new DragonHitboxRegion("neck2", 1.1F, "neck2Controller"),
            new DragonHitboxRegion("neck3", 1.1F, "neck3Controller"),
            new DragonHitboxRegion("chest", 1.0F, "bodypart"),
            new DragonHitboxRegion("hip", 1.0F, "body1"),
            new DragonHitboxRegion("tail1", 0.85F, "tail1"),
            new DragonHitboxRegion("tail2", 0.8F, "tail2"),
            new DragonHitboxRegion("tail3", 0.8F, "tail3"),
            new DragonHitboxRegion("tail4", 0.75F, "tail4"),
            new DragonHitboxRegion("leftFrontLeg", 1.0F, "leftfrontleg", "leftfrontthigh"),
            new DragonHitboxRegion("leftFrontFoot", 1.0F, "leftfrontfeet", "leftfrontthumb", "leftfronttoe4", "leftbone13",
                    "leftfrontmiddle", "leftbone12", "leftfrontpinky", "leftbone11"),
            new DragonHitboxRegion("rightFrontLeg", 1.0F, "rightfrontleg", "rightfrontthigh"),
            new DragonHitboxRegion("rightFrontFoot", 1.0F, "rightfrontfeet", "rightfrontthumb", "rightfrontindex", "rightbone13",
                    "rightfrontmiddle", "rightbone12", "rightfrontpinky", "rightbone11"),
            new DragonHitboxRegion("leftHindLeg", 1.0F, "leftbackleg", "leftbackthigh"),
            new DragonHitboxRegion("leftHindFoot", 1.0F, "leftbackankle", "leftbackfeet", "leftbacktoe1", "leftbacktoe2",
                    "leftbacktoe3", "leftbacktoe4"),
            new DragonHitboxRegion("rightHindLeg", 1.0F, "rightbackleg", "rightbackthigh"),
            new DragonHitboxRegion("rightHindFoot", 1.0F, "rightbackankle", "rightbackfeet", "rightbacktoe1", "rightbacktoe2",
                    "rightbacktoe3", "rightbacktoe5")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS);
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("varasuchus", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private VarasuchusHitboxes() {}
}
