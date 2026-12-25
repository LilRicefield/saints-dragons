package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class CindervaneHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "jawController", "lefthorn", "righthorn"),
            new DragonHitboxRegion("neck1", 1.1F, "neck1Controller"),
            new DragonHitboxRegion("neck2", 1.1F, "neck2Controller"),
            new DragonHitboxRegion("neck3", 1.1F, "neck3Controller"),
            new DragonHitboxRegion("neck4", 1.1F, "neck4Controller"),
            new DragonHitboxRegion("body", 1.0F, "heightController"),
            new DragonHitboxRegion("leftWing", 0.9F, "leftwing"),
            new DragonHitboxRegion("leftWingArm", 0.9F, "leftforearm", "leftforearmphalanges", "lefthand"),
            new DragonHitboxRegion("leftWingInner", 0.9F, "leftinnerphalanges", "leftmostinnerphalanges"),
            new DragonHitboxRegion("leftWingTip", 0.9F, "leftmostouterphalanges", "leftfinger", "leftouterphalangesBone"),
            new DragonHitboxRegion("rightWing", 0.9F, "rightwing"),
            new DragonHitboxRegion("rightWingArm", 0.9F, "rightforearm", "rightforearmphalanges", "righthand"),
            new DragonHitboxRegion("rightWingInner", 0.9F, "rightinnerphalanges", "rightmostinnerphalanges"),
            new DragonHitboxRegion("rightWingTip", 0.9F, "rightmostouterphalanges", "rightfinger", "rightouterphalangesBone"),
            new DragonHitboxRegion("tailBase", 0.85F, "tail1"),
            new DragonHitboxRegion("tail1", 0.85F, "tail2"),
            new DragonHitboxRegion("tail2", 0.8F, "tail3", "leftuppertailwing", "rightuppertailwing"),
            new DragonHitboxRegion("tail3", 0.8F, "tail4", "lefttailwing", "righttailwing"),
            new DragonHitboxRegion("tail4", 0.75F, "tail5", "leftlowertailwing", "rightlowertailwing")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS);
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("cindervane", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private CindervaneHitboxes() {}
}
