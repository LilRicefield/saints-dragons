package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class HakugumaHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "upperjaw", "realJawController", "fakeJawController",
                    "bone", "bone2", "bone3", "bone4", "leftspikes", "rightspikes", "leftlowerfang", "rightlowerfang"),
            new DragonHitboxRegion("neck", 1.1F, "neck1Controller", "neck2Controller"),
            new DragonHitboxRegion("body", 1.0F, "heightController"),
            new DragonHitboxRegion("hip", 1.0F, "lowerBody"),
            new DragonHitboxRegion("tail", 0.85F, "tail1", "tail2", "tail3"),
            new DragonHitboxRegion("tailTip", 0.8F, "tail4", "tail5", "tail6"),
            new DragonHitboxRegion("leftFrontLeg", 1.0F, "leftfrontleg", "leftfrontknee", "leftfrontfoot",
                    "leftfrontoutertoe", "leftfrontmiddletoe", "leftfrontinnertoe"),
            new DragonHitboxRegion("rightFrontLeg", 1.0F, "rightfrontleg", "rightfrontknee", "rightfrontfoot",
                    "rightfrontoutertoe", "rightfrontmiddletoe", "rightfrontinnertoe"),
            new DragonHitboxRegion("leftHindLeg", 1.0F, "leftbackleg", "leftbackknee", "leftbackankle", "leftbackfoot",
                    "leftbackoutertoe", "leftbackmiddletoe", "leftbackinnertoe"),
            new DragonHitboxRegion("rightHindLeg", 1.0F, "rightbackleg", "rightbackknee", "rightbackankle", "rightbackfoot",
                    "rightbackoutertoe", "rightbackmiddletoe", "rightbackinnertoe")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS);
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("hakuguma", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private HakugumaHitboxes() {}
}
