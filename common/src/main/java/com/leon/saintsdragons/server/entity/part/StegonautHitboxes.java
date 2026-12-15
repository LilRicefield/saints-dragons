package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class StegonautHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "lowerjawController"),
            new DragonHitboxRegion("neck", 1.1F, "neck1Controller", "neck2Controller"),
            new DragonHitboxRegion("body", 1.0F, "heightController"),
            new DragonHitboxRegion("hip", 1.0F, "waist"),
            new DragonHitboxRegion("tail", 0.85F, "tail1", "tail2"),
            new DragonHitboxRegion("tailTip", 0.8F, "tail3", "tail4"),
            new DragonHitboxRegion("leftFrontLeg", 1.0F, "leftfrontleg", "leftfrontfemur", "leftfrontlegankle", "leftfrontfeet",
                    "leftfrontmiddle", "leftfrontpinky", "leftfrontindex", "leftfrontthumb"),
            new DragonHitboxRegion("rightFrontLeg", 1.0F, "rightfrontleg", "rightfrontfemur", "rightfrontlegankle", "rightfrontfeet",
                    "rightfrontmiddle", "rightfrontpinky", "rightfrontindex", "rightfrontthumb"),
            new DragonHitboxRegion("leftHindLeg", 1.0F, "leftbackleg", "leftbackknee", "leftbackfemur", "leftbackfeet",
                    "leftbackpinky", "leftbackindex", "leftbackthumb", "leftbackmiddle"),
            new DragonHitboxRegion("rightHindLeg", 1.0F, "rightbackleg", "rightbackknee", "rightbackfemur", "rightbackfeet",
                    "rightbackpinky", "rightbackindex", "rightbackthumb", "rightbackmiddle")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS);
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("stegonaut", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private StegonautHitboxes() {}
}
