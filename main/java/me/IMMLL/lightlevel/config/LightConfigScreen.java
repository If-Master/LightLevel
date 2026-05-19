package me.IMMLL.lightlevel.config;

import me.IMMLL.lightlevel.LightLevelMod;
import me.IMMLL.lightlevel.LightlevelClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class LightConfigScreen extends Screen {

    private static final int ENTRY_H  = 20;
    private static final int GAP      = 4;
    private static final int ROW      = ENTRY_H + GAP;
    private static final int COL_W    = 160;
    private static final int TITLE_H  = 30;

    private final Screen parent;

    public LightConfigScreen(Screen parent) {
        super(Text.translatable("lightlevel.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y  = TITLE_H + 4;

        addDrawableChild(CyclingButtonWidget
                .onOffBuilder(LightLevelMod.config.enabled)
                .build(cx - COL_W / 2, y, COL_W, ENTRY_H,
                        Text.translatable("lightlevel.config.enabled"),
                        (btn, val) -> LightLevelMod.config.enabled = val));
        y += ROW;

        addDrawableChild(CyclingButtonWidget
                .<LightConfig.VisualizationMode>builder(
                        m -> Text.translatable("lightlevel.mode." + m.name().toLowerCase()),
                        LightLevelMod.config.visualizationMode)
                .values(LightConfig.VisualizationMode.values())
                .build(cx - COL_W / 2, y, COL_W, ENTRY_H,
                        Text.translatable("lightlevel.config.viz_mode"),
                        (btn, val) -> LightLevelMod.config.visualizationMode = val));
        y += ROW;  // ← add this

        addDrawableChild(CyclingButtonWidget
                .<LightConfig.LightTypeMode>builder(
                        t -> Text.translatable("lightlevel.lighttype." + t.name().toLowerCase()),
                        LightLevelMod.config.lightType)
                .values(LightConfig.LightTypeMode.values())
                .build(cx - COL_W / 2, y, COL_W, ENTRY_H,
                        Text.translatable("lightlevel.config.light_type"),
                        (btn, val) -> LightLevelMod.config.lightType = val));
        y += ROW;  // ← add this

        addDrawableChild(new LabelledSlider(cx - COL_W / 2, y, COL_W, ENTRY_H,
                Text.translatable("lightlevel.config.threshold"),
                0, 15, LightLevelMod.config.threshold,
                val -> LightLevelMod.config.threshold = val));
        y += ROW;

        addDrawableChild(CyclingButtonWidget
                .onOffBuilder(LightLevelMod.config.showSafe)
                .build(cx - COL_W / 2, y, COL_W, ENTRY_H,
                        Text.translatable("lightlevel.config.show_safe"),
                        (btn, val) -> LightLevelMod.config.showSafe = val));
        y += ROW + 4;
        addDrawableChild(new LabelledSlider(cx - COL_W / 2, y, COL_W, ENTRY_H,
                Text.translatable("lightlevel.config.scan_radius"),
                4, 48, LightLevelMod.config.scanRadius,
                val -> LightLevelMod.config.scanRadius = val));
        y += ROW;

        addDrawableChild(new LabelledSlider(cx - COL_W / 2, y, COL_W, ENTRY_H,
                Text.translatable("lightlevel.config.thread_count"),
                1, 8, LightLevelMod.config.threadCount,
                val -> {
                    LightLevelMod.config.threadCount = val;
                    LightlevelClient.scanner.restart();
                }));
        y += ROW;

        addDrawableChild(CyclingButtonWidget
                .<LightConfig.ScanQuality>builder(
                        q -> Text.translatable("lightlevel.quality." + q.name().toLowerCase()),
                        LightLevelMod.config.scanQuality)
                .values(LightConfig.ScanQuality.values())
                .build(cx - COL_W / 2, y, COL_W, ENTRY_H,
                        Text.translatable("lightlevel.config.scan_quality"),
                        (btn, val) -> LightLevelMod.config.scanQuality = val));

        addDrawableChild(CyclingButtonWidget
                .onOffBuilder(LightLevelMod.config.torchOptimizer)
                .build(cx - COL_W / 2, y, COL_W, ENTRY_H,
                        Text.translatable("lightlevel.config.torch_opt"),
                        (btn, val) -> LightLevelMod.config.torchOptimizer = val));
        y += ROW + 8;

        int btnW = (COL_W - 4) / 2;
        addDrawableChild(ButtonWidget.builder(
                        Text.translatable("lightlevel.config.done"), btn -> close())
                .dimensions(cx - COL_W / 2, y, btnW, ENTRY_H)
                .build());

        addDrawableChild(ButtonWidget.builder(
                        Text.translatable("lightlevel.config.reset"), btn -> resetDefaults())
                .dimensions(cx - COL_W / 2 + btnW + 4, y, btnW, ENTRY_H)
                .build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
//        renderBackground(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer,
                Text.literal("§7─── Display ────────────────────"),
                width / 2 - COL_W / 2, TITLE_H - 2, 0xAAAAAA);
        super.render(ctx, mx, my, delta);
    }

    @Override
    public void close() {
        LightLevelMod.config.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    private void resetDefaults() {
        LightLevelMod.config = new LightConfig();
        LightLevelMod.config.save();
        clearChildren();
        init();
    }

    static final class LabelledSlider extends SliderWidget {
        private final Text   label;
        private final int    min;
        private final int    max;
        private final java.util.function.IntConsumer onChange;

        LabelledSlider(int x, int y, int w, int h,
                       Text label, int min, int max, int initial,
                       java.util.function.IntConsumer onChange) {
            super(x, y, w, h, label, (double)(initial - min) / (max - min));
            this.label    = label;
            this.min      = min;
            this.max      = max;
            this.onChange = onChange;
            updateMessage();
        }

        private int currentValue() {
            return min + (int)Math.round(this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label.getString() + ": §e" + currentValue()));
        }

        @Override
        protected void applyValue() {
            onChange.accept(currentValue());
        }
    }
}