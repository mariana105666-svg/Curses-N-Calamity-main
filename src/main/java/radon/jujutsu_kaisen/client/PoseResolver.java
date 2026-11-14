package radon.jujutsu_kaisen.client;

import java.util.Collection;
import java.util.Comparator;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;
import radon.jujutsu_kaisen.ability.base.ActivePose;

public final class PoseResolver {

    private PoseResolver() {}

    public static ActivePose resolveForLimb(
        Map<ResourceLocation, ActivePose> activePoses,
        PoseLimb limb
    ) {
        ActivePose best = null;
        int bestPriority = Integer.MIN_VALUE;
                
        for (ActivePose active : activePoses.values()) {
            JJKPose pose = active.pose;
            if (pose == null) continue;
            if (!pose.definition().affects(limb)) continue;
            int priority = pose.priority();
            if (priority > bestPriority) {
                bestPriority = priority;
                best = active;
            }
        }

        return best;
    }
}
