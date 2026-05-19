package me.IMMLL.lightlevel.scan;

import me.IMMLL.lightlevel.LightLevelMod;
import me.IMMLL.lightlevel.config.LightConfig;
import net.minecraft.util.math.BlockPos;

import java.util.*;

public class TorchOptimizer {

    private static final int TORCH_REACH = 13;

    private volatile List<BlockPos> suggestions = List.of();

    private int lastCacheSize = -1;

    public void update(Map<Long, BlockLightData> cache) {
        if (!LightLevelMod.config.torchOptimizer) return;
        if (cache.size() == lastCacheSize) return;
        lastCacheSize = cache.size();
        suggestions = compute(cache);
    }

    public List<BlockPos> getSuggestions() {
        return suggestions;
    }


    private List<BlockPos> compute(Map<Long, BlockLightData> cache) {
        LightConfig cfg = LightLevelMod.config;
        int maxSuggestions = cfg.maxTorchSuggestions;

        Set<BlockPos> darkSet = new HashSet<>();
        for (Map.Entry<Long, BlockLightData> e : cache.entrySet()) {
            if (isDangerous(e.getValue(), cfg)) {
                darkSet.add(BlockPos.fromLong(e.getKey()));
            }
        }
        if (darkSet.isEmpty()) return List.of();

        Set<BlockPos> candidates = buildCandidates(darkSet, cache);

        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> remaining = new HashSet<>(darkSet);

        while (!remaining.isEmpty() && result.size() < maxSuggestions) {
            BlockPos best = null;
            int bestCount = 0;

            for (BlockPos candidate : candidates) {
                if (result.contains(candidate)) continue;
                int count = countIlluminated(candidate, remaining);
                if (count > bestCount) {
                    bestCount = count;
                    best = candidate;
                }
            }

            if (best == null || bestCount == 0) break;

            result.add(best);
            BlockPos finalBest = best;
            remaining.removeIf(dark -> wouldIlluminate(finalBest, dark));
        }

        return Collections.unmodifiableList(result);
    }

    private Set<BlockPos> buildCandidates(Set<BlockPos> dark, Map<Long, BlockLightData> allSurfaces) {
        Set<BlockPos> candidates = new HashSet<>();
        for (BlockPos d : dark) {
            for (int dx = -4; dx <= 4; dx += 2) {
                for (int dz = -4; dz <= 4; dz += 2) {
                    for (int dy = 0; dy <= 2; dy++) {
                        BlockPos cand = d.add(dx, dy + 1, dz);
                        if (!allSurfaces.containsKey(cand.asLong())) {
                            candidates.add(cand);
                        }
                    }
                }
            }
        }
        return candidates;
    }

    private int countIlluminated(BlockPos torch, Set<BlockPos> remaining) {
        int count = 0;
        for (BlockPos dark : remaining) {
            if (wouldIlluminate(torch, dark)) count++;
        }
        return count;
    }

    private boolean wouldIlluminate(BlockPos torchPos, BlockPos surface) {
        BlockPos target = surface.up(); // air block where light is measured
        int dist = Math.abs(torchPos.getX() - target.getX())
                + Math.abs(torchPos.getY() - target.getY())
                + Math.abs(torchPos.getZ() - target.getZ());
        int provided = 14 - dist;
        return provided > LightLevelMod.config.threshold;
    }


    private boolean isDangerous(BlockLightData data, LightConfig cfg) {
        return switch (cfg.lightType) {
            case BLOCK -> data.blockLight() <= cfg.threshold;
            case SKY   -> data.skyLight()   <= cfg.threshold;
            case BOTH  -> data.blockLight() <= cfg.threshold && data.skyLight() <= cfg.threshold;
        };
    }
}