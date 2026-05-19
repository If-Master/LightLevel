package me.IMMLL.lightlevel;

import me.IMMLL.lightlevel.config.LightConfig;
import me.IMMLL.lightlevel.render.CarpetRenderer;
import me.IMMLL.lightlevel.render.CrossPatternRenderer;
import me.IMMLL.lightlevel.render.NumberRenderer;
import me.IMMLL.lightlevel.scan.LightScanner;
import me.IMMLL.lightlevel.scan.TorchOptimizer;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LightLevelMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("lightlevel");
    public static LightConfig config = LightConfig.load();

    @Override
    public void onInitialize() {
        LOGGER.info("LightLevel loaded");
    }
}
