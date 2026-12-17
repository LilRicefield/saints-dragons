package com.leon.saintsdragons.server.flight;

/** Distances are in blocks. Torso share is relative to one wing at full forward speed. */
public record DragonFlightWakeProfile(double wingOffset, double maxHeight, float strength, float torsoShare) {
}
