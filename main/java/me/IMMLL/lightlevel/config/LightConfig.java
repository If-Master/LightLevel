package me.IMMLL.lightlevel.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class LightConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("lightlevel");

    public boolean enabled = false;
    public VisualizationMode visualizationMode = VisualizationMode.CARPET;
    public LightTypeMode lightType = LightTypeMode.BOTH;
    public int threshold = 0;
    public boolean showSafe = true;
    public int scanRadius = 16;
    public int threadCount = 2;
    public ScanQuality scanQuality = ScanQuality.MEDIUM;
    public boolean torchOptimizer = false;
    public int maxTorchSuggestions = 8;

    public enum VisualizationMode { CARPET, CROSS, NUMBER }
    public enum LightTypeMode { BLOCK, SKY, BOTH }

    public enum ScanQuality {
        LOW(3000L, 0.5f),
        MEDIUM(1000L, 1.0f),
        HIGH(200L, 1.0f);

        public final long intervalMs;
        public final float radiusFraction;

        ScanQuality(long intervalMs, float radiusFraction) {
            this.intervalMs = intervalMs;
            this.radiusFraction = radiusFraction;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("lightlevel.json");
    }

    public static LightConfig load() {
        Path path = configPath();
        if (Files.exists(path)) {
            try (Reader r = Files.newBufferedReader(path)) {
                LightConfig cfg = GSON.fromJson(r, LightConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception e) {
                LOGGER.warn("[LightLevel] Failed to read config — using defaults. {}", e.getMessage());
            }
        }
        LightConfig defaults = new LightConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try (Writer w = Files.newBufferedWriter(configPath())) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            LOGGER.warn("[LightLevel] Failed to save config. {}", e.getMessage());
        }
    }

    public int clampedRadius() {
        return (int)(Math.max(4, Math.min(48, scanRadius)) * scanQuality.radiusFraction);
    }

    public int clampedThreads() {
        return Math.max(1, Math.min(8, threadCount));
    }
}