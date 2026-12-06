package com.leon.saintsdragons.server.ai.navigation.async;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FlightWanderTurn {
    private Vec3 before;
    private Vec3 corner;
    private Vec3 after;
    private List<Vec3> samples = List.of();

    @Nullable Vec3 aim(List<Vec3> route, int segment, Vec3 position, double speed, double width,
                       AsyncFlightPathResolver.SegmentChecker clearance) {
        double lead = Mth.clamp(speed * 2.0D + 0.5D, 0.75D, 4.0D);
        // closest raw segment changes halfway through a bend. Finish the same arc on its outgoing side
        if (matches(route, segment) && !samples.isEmpty()) {
            Vec3 exit = samples.get(samples.size() - 1);
            if (position.distanceToSqr(exit) > 0.25D && position.subtract(exit).dot(after.subtract(corner)) < 0.0D) {
                return aimAlongTurn(position, lead);
            }
        }

        int index = segment + 1;
        if (index + 1 >= route.size()) return null;
        Vec3 point = route.get(index);
        double trim = Mth.clamp(2.0D + speed * 7.0D + width * 0.75D, 2.0D, 14.0D);
        if (position.distanceToSqr(point) > (trim + lead) * (trim + lead)) return null;
        if (!matches(route, index)) {
            before = route.get(index - 1);
            corner = point;
            after = route.get(index + 1);
            samples = checkedTurn(trim, clearance);
        }
        return samples.isEmpty() ? null : aimAlongTurn(position, lead);
    }

    private boolean matches(List<Vec3> route, int index) {
        return index > 0 && index + 1 < route.size() && route.get(index - 1) == before
                && route.get(index) == corner && route.get(index + 1) == after;
    }

    private Vec3 aimAlongTurn(Vec3 position, double lead) {
        return AsyncFlightPathGeometry.calculateLookAhead(samples, 0, position, lead, -1.0D).target();
    }

    private List<Vec3> checkedTurn(double trim, AsyncFlightPathResolver.SegmentChecker clearance) {
        Vec3 incoming = corner.subtract(before);
        Vec3 outgoing = after.subtract(corner);
        trim = Math.min(trim, Math.min(incoming.length(), outgoing.length()) * 0.45D);
        if (trim < 1.0D) return List.of();
        Vec3 in = incoming.normalize();
        Vec3 out = outgoing.normalize();
        double alignment = in.dot(out);
        if (alignment > 0.5D || alignment < -0.9D) return List.of();

        Vec3 entry = corner.subtract(in.scale(trim));
        Vec3 exit = corner.add(out.scale(trim));
        List<Vec3> points = new ArrayList<>(5);
        points.add(entry);
        for (int step = 1; step <= 4; step++) {
            double t = step / 4.0D;
            Vec3 sample = entry.lerp(corner, t).lerp(corner.lerp(exit, t), t);
            if (!clearance.isClear(points.get(step - 1), sample)) return List.of();
            points.add(sample);
        }
        return points;
    }
}
