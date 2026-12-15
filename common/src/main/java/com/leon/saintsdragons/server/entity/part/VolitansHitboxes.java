package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class VolitansHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "lowerjawController"),
            new DragonHitboxRegion("neck1", 1.1F, "neck1Controller"),
            new DragonHitboxRegion("neck2", 1.1F, "neck2Controller"),
            new DragonHitboxRegion("chest", 1.0F, "heightController"),
            new DragonHitboxRegion("hip", 1.0F, "secondbody", "thirdbody"),
            new DragonHitboxRegion("leftWing", 0.9F, "leftwing"),
            new DragonHitboxRegion("leftWingArm", 0.9F, "leftarm", "leftspikes"),
            new DragonHitboxRegion("leftWingInner", 0.9F, "leftinnerphalanges", "leftmostinnerphalanges"),
            new DragonHitboxRegion("leftWingTip", 0.9F, "leftouterphalanges", "leftmostouterphalanges", "leftmostouterphalangesBone"),
            new DragonHitboxRegion("rightWing", 0.9F, "rightwing"),
            new DragonHitboxRegion("rightWingArm", 0.9F, "rightarm", "rightspikes"),
            new DragonHitboxRegion("rightWingInner", 0.9F, "rightinnerphalanges", "rightmostinnerphalanges"),
            new DragonHitboxRegion("rightWingTip", 0.9F, "rightouterphalanges", "rightmostouterphalanges", "rightmostouterphalangesBone"),
            new DragonHitboxRegion("tail1", 0.85F, "tail1"),
            new DragonHitboxRegion("tail2", 0.8F, "tail2"),
            new DragonHitboxRegion("tail3", 0.8F, "tail3"),
            new DragonHitboxRegion("tail4", 0.75F, "tail4"),
            new DragonHitboxRegion("leftFrontLeg", 1.0F, "leftouterleg", "leftfrontknee", "smalllefttoe"),
            new DragonHitboxRegion("leftFrontFoot", 1.0F, "leftfrontfeet", "left1", "left2", "left3", "left4", "left5"),
            new DragonHitboxRegion("rightFrontLeg", 1.0F, "rightouterleg", "rightfrontknee", "smallrighttoe"),
            new DragonHitboxRegion("rightFrontFoot", 1.0F, "rightfrontfeet", "right1", "right2", "right3", "right4", "right5"),
            new DragonHitboxRegion("leftHindLeg", 1.0F, "leftbackleg", "leftknee"),
            new DragonHitboxRegion("leftHindFoot", 1.0F, "leftankle", "leftfoot", "somethinglefttoe", "somethinglefttoe2",
                    "middlelefttoe", "outerlefttoe"),
            new DragonHitboxRegion("rightHindLeg", 1.0F, "rightbackleg", "rightknee"),
            new DragonHitboxRegion("rightHindFoot", 1.0F, "rightankle", "rightfoot", "somethingrighttoe", "somethingrighttoe2",
                    "middlerighttoe", "outerrighttoe")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS);
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("volitans", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private VolitansHitboxes() {}
}
