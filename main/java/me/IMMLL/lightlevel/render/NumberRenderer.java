package me.IMMLL.lightlevel.render;

import me.IMMLL.lightlevel.LightLevelMod;
import me.IMMLL.lightlevel.config.LightConfig;
import me.IMMLL.lightlevel.scan.BlockLightData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.Map;

public class NumberRenderer {

    private static final float TEXT_SCALE = 0.04f;

    private static final int COLOUR_RED        = 0xFFFF3232;
    private static final int COLOUR_GREEN      = 0xFF32CC32;
    private static final int COLOUR_BOTH_BLOCK = 0xFFFFAA00;
    private static final int COLOUR_BOTH_SKY   = 0xFF55AAFF;

    public void render(Camera camera, Matrix4f positionMatrix, Map<Long, BlockLightData> cache) {
        if (cache.isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        LightConfig cfg = LightLevelMod.config;
        Vec3d camPos    = camera.getCameraPos();
        MatrixStack ms = new MatrixStack();
        ms.multiplyPositionMatrix(positionMatrix);

        VertexConsumerProvider.Immediate immediate =
                client.getBufferBuilders().getEntityVertexConsumers();

        TextRenderer tr = client.textRenderer;

        for (Map.Entry<Long, BlockLightData> entry : cache.entrySet()) {
            BlockPos bp         = BlockPos.fromLong(entry.getKey());
            BlockLightData data = entry.getValue();

            boolean danger = me.IMMLL.lightlevel.render.CarpetRenderer.isDangerous(data, cfg);
            if (!danger && !cfg.showSafe) continue;

            double wx = bp.getX() + 0.5 - camPos.x;
            double wy = bp.getY() + 1.002 - camPos.y;
            double wz = bp.getZ() + 0.5 - camPos.z;

            if (wx * wx + wy * wy + wz * wz > 32.0 * 32.0) continue;

            ms.push();
            ms.translate(wx, wy, wz);
//            ms.multiply(camera.getRotation());   // ← camera parameter, not ctx
            ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(90f));
            ms.scale(TEXT_SCALE, TEXT_SCALE, TEXT_SCALE);

            renderLabel(ms, tr, immediate, data, cfg, danger);

            ms.pop();
        }

        immediate.draw();
    }

    private void renderLabel(MatrixStack ms, TextRenderer tr,
                             VertexConsumerProvider immediate,
                             BlockLightData data, LightConfig cfg, boolean danger) {
        switch (cfg.lightType) {
            case BLOCK -> {
                int colour  = danger ? COLOUR_RED : COLOUR_GREEN;
                Text text   = Text.literal(String.valueOf(data.blockLight()));
                tr.draw(text, -tr.getWidth(text) / 2f, 0f, colour, false,
                        ms.peek().getPositionMatrix(), immediate,
                        TextRenderer.TextLayerType.NORMAL, 0,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE);
            }
            case SKY -> {
                int colour = danger ? COLOUR_RED : COLOUR_GREEN;
                Text text  = Text.literal(String.valueOf(data.skyLight()));
                tr.draw(text, -tr.getWidth(text) / 2f, 0f, colour, false,
                        ms.peek().getPositionMatrix(), immediate,
                        TextRenderer.TextLayerType.NORMAL, 0,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE);
            }
            case BOTH -> {
                Text blockLine = Text.literal("B:" + data.blockLight());
                Text skyLine   = Text.literal("S:" + data.skyLight());
                float lineH    = tr.fontHeight + 1f;
                float totalH   = lineH * 2;

                tr.draw(blockLine, -tr.getWidth(blockLine) / 2f, -totalH / 2f,
                        COLOUR_BOTH_BLOCK, false, ms.peek().getPositionMatrix(), immediate,
                        TextRenderer.TextLayerType.NORMAL, 0,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE);

                tr.draw(skyLine, -tr.getWidth(skyLine) / 2f, -totalH / 2f + lineH,
                        COLOUR_BOTH_SKY, false, ms.peek().getPositionMatrix(), immediate,
                        TextRenderer.TextLayerType.NORMAL, 0,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE);
            }
        }
    }
}