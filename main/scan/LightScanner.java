package me.IMMLL.lightlevel.client.scan;

import me.IMMLL.lightlevel.LightLevelMod;
import me.IMMLL.lightlevel.config.LightConfig;
import me.IMMLL.lightlevel.scan.BlockLightData;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class LightScanner {

    private volatile Map<Long, BlockLightData> publishedCache = Map.of();

    private ExecutorService pool;
    private final AtomicBoolean scanning  = new AtomicBoolean(false);
    private final AtomicInteger submitted = new AtomicInteger(0);
    private final AtomicInteger finished  = new AtomicInteger(0);
    private long lastScanStartMs = 0L;

    public LightScanner() {
        pool = buildPool();
    }

    public void update(BlockPos playerPos, ClientWorld world) {
        LightConfig cfg = LightLevelMod.config;
        long now = System.currentTimeMillis();
        if (scanning.get()) return;
        if (now - lastScanStartMs < cfg.scanQuality.intervalMs) return;

        startScan(playerPos, world, cfg);
    }

    public void restart() {
        pool.shutdownNow();
        pool = buildPool();
        scanning.set(false);
    }

    public Map<Long, BlockLightData> getCache() {
        return publishedCache;
    }

    public void shutdown() {
        pool.shutdownNow();
    }


    private ExecutorService buildPool() {
        int n = LightLevelMod.config.clampedThreads();
        AtomicInteger idx = new AtomicInteger();
        return Executors.newFixedThreadPool(n, r -> {
            Thread t = new Thread(r, "LightScanner-" + idx.getAndIncrement());
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
    }

    private void startScan(BlockPos center, ClientWorld world, LightConfig cfg) {
        scanning.set(true);
        lastScanStartMs = System.currentTimeMillis();

        int radius      = cfg.clampedRadius();
        int diameter    = radius * 2 + 1;
        int threads     = cfg.clampedThreads();

        int stripeWidth = (int)Math.ceil((double)diameter / threads);

        ConcurrentHashMap<Long, BlockLightData> accumulator = new ConcurrentHashMap<>(diameter * diameter * 4);

        submitted.set(0);
        finished.set(0);

        for (int thread = 0; thread < threads; thread++) {
            int xStart = center.getX() - radius + thread * stripeWidth;
            int xEnd   = Math.min(xStart + stripeWidth, center.getX() + radius + 1);
            if (xStart >= xEnd) continue;

            int taskId = submitted.incrementAndGet();
            final int fxStart = xStart, fxEnd = xEnd;

            pool.submit(() -> {
                try {
                    scanStripe(world, center, fxStart, fxEnd, radius, accumulator);
                } catch (Exception e) {
                    LightLevelMod.LOGGER.warn("[LightLevel] Scan error on thread {}: {}", taskId, e.getMessage());
                } finally {
                    if (finished.incrementAndGet() >= submitted.get()) {
                        publishedCache = Map.copyOf(accumulator);
                        scanning.set(false);
                    }
                }
            });
        }
    }

    private void scanStripe(ClientWorld world,
                            BlockPos center,
                            int xStart, int xEnd,
                            int radius,
                            ConcurrentHashMap<Long, BlockLightData> out) {

        int yMin = center.getY() - 12;
        int yMax = center.getY() + 12;

        yMin = Math.max(yMin, world.getBottomY());
        yMax = Math.min(yMax, world.getBottomY() + world.getHeight() - 1);

        BlockPos.Mutable pos   = new BlockPos.Mutable();
        BlockPos.Mutable above = new BlockPos.Mutable();

        for (int x = xStart; x < xEnd; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                for (int y = yMin; y <= yMax; y++) {
                    pos.set(x, y, z);

                    if (world.getBlockState(pos).isAir()) continue;
                    above.set(x, y + 1, z);
                    if (!world.getBlockState(above).isAir()) continue;

                    int bl = world.getLightLevel(LightType.BLOCK, above);
                    int sl = world.getLightLevel(LightType.SKY,   above);

                    out.put(pos.asLong(), new BlockLightData(bl, sl));
                }
            }
        }
    }
}

