package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class IgnivorusHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "lowerJawController"),
            new DragonHitboxRegion("neck1", 1.1F, "neck1Controller"),
            new DragonHitboxRegion("neck2", 1.1F, "neck2Controller"),
            new DragonHitboxRegion("neck3", 1.1F, "neck3Controller"),
            new DragonHitboxRegion("neck4", 1.1F, "neck4Controller"),
            new DragonHitboxRegion("chest", 1.0F, "heightController"),
            new DragonHitboxRegion("body", 1.0F, "middlebody"),
            new DragonHitboxRegion("hip", 1.0F, "hip"),
            new DragonHitboxRegion("leftWing", 0.9F, "leftwing"),
            new DragonHitboxRegion("leftWingOuter", 0.9F, "leftwingjoint", "leftfinger"),
            new DragonHitboxRegion("leftWingTip", 0.9F, "leftinnerphalanges", "leftphalanges", "leftmiddlephalanges", "leftouterphalanges", "leftouterphalangesBone"),
            new DragonHitboxRegion("rightWing", 0.9F, "rightwing"),
            new DragonHitboxRegion("rightWingOuter", 0.9F, "rightwingjoint", "rightfinger"),
            new DragonHitboxRegion("rightWingTip", 0.9F, "rightinnerphalanges", "rightphalanges", "rightmiddlephalanges", "rightouterphalanges", "rightouterphalangesBone"),
            new DragonHitboxRegion("tail1", 0.85F, "tail1"),
            new DragonHitboxRegion("tail2", 0.8F, "tail2"),
            new DragonHitboxRegion("tail3", 0.8F, "tail3"),
            new DragonHitboxRegion("tail4", 0.75F, "tail4"),
            new DragonHitboxRegion("leftFrontLeg", 1.0F, "leftfrontleg", "leftfrontknee"),
            new DragonHitboxRegion("leftFrontFoot", 1.0F, "leftfrontfeet"),
            new DragonHitboxRegion("rightFrontLeg", 1.0F, "rightfrontleg", "rightfrontknee"),
            new DragonHitboxRegion("rightFrontFoot", 1.0F, "rightfrontfeet"),
            new DragonHitboxRegion("leftBackLeg", 1.0F, "leftbackleg", "leftbackknee"),
            new DragonHitboxRegion("leftBackFoot", 1.0F, "leftbackankle", "leftbackfeet"),
            new DragonHitboxRegion("rightBackLeg", 1.0F, "rightbackleg", "rightbackknee"),
            new DragonHitboxRegion("rightBackFoot", 1.0F, "rightbackankle", "rightbackfeet")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS, "fireBone", "headController");
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("ignivorus", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private IgnivorusHitboxes() {}
}
