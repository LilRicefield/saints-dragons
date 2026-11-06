package com.leon.saintsdragons.server.ai.dragonbrain.behaviour.sylvestria;

import com.leon.saintsdragons.server.entity.dragons.sylvestria.Sylvestria;

public final class SylvestriaWildBehaviour extends SylvestriaTaskBehaviour {
    @Override
    protected boolean taskActive(Sylvestria dragon) {
        return dragon.getWildHandler().hasPriorityTask();
    }
}
