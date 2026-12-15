package com.leon.saintsdragons.server.entity.part;

import java.util.List;
import java.util.Set;

public final class SylvestriaHitboxes {
    public static final List<DragonHitboxRegion> REGIONS = List.of(
            new DragonHitboxRegion("head", 1.25F, "headController", "jawController"),
            new DragonHitboxRegion("neck", 1.1F, "neck1Controller"),
            new DragonHitboxRegion("chest", 1.0F, "frontbody"),
            new DragonHitboxRegion("body", 1.0F, "heightController"),
            new DragonHitboxRegion("leftWing", 0.9F, "leftwing", "leftwingarm"),
            new DragonHitboxRegion("leftWingTip", 0.9F, "leftwingtip"),
            new DragonHitboxRegion("rightWing", 0.9F, "rightwing", "rightwingarm"),
            new DragonHitboxRegion("rightWingTip", 0.9F, "rightwingtip"),
            new DragonHitboxRegion("tail", 0.85F, "tail1", "tail2"),
            new DragonHitboxRegion("tailTip", 0.8F, "tail3"),
            new DragonHitboxRegion("leftLeg", 1.0F, "leftleg", "leftknee", "leftfemur", "leftinnertoe", "leftmiddletoe",
                    "leftoutertoe"),
            new DragonHitboxRegion("rightLeg", 1.0F, "rightleg", "rightknee", "rightfemur", "rightinnertoe", "rightmiddletoe",
                    "rightoutertoe")
    );
    public static final Set<String> BONES = DragonHitboxRegion.bones(REGIONS);
    private static final class RigHolder {
        private static final CollisionRig RIG = CollisionRig.load("sylvestria", BONES);
    }
    public static CollisionRig rig() { return RigHolder.RIG; }
    private SylvestriaHitboxes() {}
}
