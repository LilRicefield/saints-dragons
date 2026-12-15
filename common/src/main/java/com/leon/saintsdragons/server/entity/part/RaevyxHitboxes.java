package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class RaevyxHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "browridges", "lowerjawController"),
            new DragonHitboxRegion("neck1", 1.1F, "neck1Controller", "spine4"),
            new DragonHitboxRegion("neck2", 1.1F, "neck2Controller", "spine3"),
            new DragonHitboxRegion("neck3", 1.1F, "neck3Controller", "spine2"),
            new DragonHitboxRegion("chest", 1.0F, "upperbody", "spine5"),
            new DragonHitboxRegion("hip", 1.0F, "hip", "spine6"),
            new DragonHitboxRegion("leftWing", 0.9F, "leftwing"),
            new DragonHitboxRegion("leftWingArm", 0.9F, "leftwingarm"),
            new DragonHitboxRegion("leftWingInner", 0.9F, "leftinnerphalanges", "justleft4", "leftmiddlephalanges", "justleft3"),
            new DragonHitboxRegion("leftWingTip", 0.9F, "leftmostmiddlephalanges", "justleft2", "leftouterphalanges", "justleft"),
            new DragonHitboxRegion("rightWing", 0.9F, "rightwing"),
            new DragonHitboxRegion("rightWingArm", 0.9F, "rightwingarm"),
            new DragonHitboxRegion("rightWingInner", 0.9F, "rightinnerphalanges", "justright4", "rightmiddlephalanges", "justright3"),
            new DragonHitboxRegion("rightWingTip", 0.9F, "rightmostmiddlephalanges", "justright2", "rightouterphalanges", "justright"),
            new DragonHitboxRegion("tail1", 0.85F, "tail1", "spine7"),
            new DragonHitboxRegion("tail2", 0.8F, "tail2", "spine8"),
            new DragonHitboxRegion("tail3", 0.8F, "tail3", "spine9"),
            new DragonHitboxRegion("tail4", 0.75F, "tail4", "spine10"),
            new DragonHitboxRegion("tail5", 0.75F, "tail5", "spine11"),
            new DragonHitboxRegion("leftLeg", 1.0F, "leftleg", "leftankle"),
            new DragonHitboxRegion("leftFoot", 1.0F, "leftfemur", "leftfoot", "leftoutertoe1", "leftmiddletoe", "leftoutertoe2", "leftouter3"),
            new DragonHitboxRegion("rightLeg", 1.0F, "rightleg", "rightankle"),
            new DragonHitboxRegion("rightFoot", 1.0F, "rightfemur", "rightfoot", "rightoutertoe1", "rightmiddletoe", "rightoutertoe2", "rightouter3")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS);
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("raevyx", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private RaevyxHitboxes() {}
}
