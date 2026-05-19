package me.IMMLL.lightlevel.render;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.IMMLL.lightlevel.LightLevelMod;
import me.IMMLL.lightlevel.config.LightConfig;
import me.IMMLL.lightlevel.scan.BlockLightData;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import java.util.Map;
import net.minecraft.client.render.RenderLayers;
import me.IMMLL.lightlevel.LightlevelClient;

public class CarpetRenderer {

    private static final float Y_OFFSET = 0.003f;
    private static RenderPipeline overlayPipeline;
    private static RenderLayer    overlayLayer;

    private static final int[] RED   = {220,  50,  50, 140};
    private static final int[] GREEN = { 50, 200,  50, 140};
    private static final int[] TORCH = {255, 200,  30, 180};

    static RenderPipeline getOverlayPipeline() {
        if (overlayPipeline == null) {
            overlayPipeline = RenderPipelines.register(
                    RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
                            .withLocation(Identifier.of("lightlevel", "pipeline/carpet_overlay"))
                            .withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS)
                            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                            .withoutBlend()
                            .build()
            );
        }
        return overlayPipeline;
    }
    static RenderLayer getOverlayLayer() {
        return RenderLayers.debugQuads();
    }

    public void render(Camera camera, Matrix4f positionMatrix, Map<Long, BlockLightData> cache) {
        if (cache.isEmpty()) return;

        LightConfig cfg = LightLevelMod.config;
        Vec3d camPos = camera.getCameraPos();

        GlStateManager._enableBlend();
        GlStateManager._blendFuncSeparate(770, 771, 1, 0);
        GlStateManager._depthMask(false);

        Tessellator tess  = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        boolean hasVerts  = false;

        for (Map.Entry<Long, BlockLightData> entry : cache.entrySet()) {
            BlockPos bp         = BlockPos.fromLong(entry.getKey());
            BlockLightData data = entry.getValue();

            boolean danger = isDangerous(data, cfg);
            if (!danger && !cfg.showSafe) continue;

            int[] col = danger ? RED : GREEN;

            float ox = (float)(bp.getX() - camPos.x);
            float oy = (float)(bp.getY() - camPos.y) + 1f + Y_OFFSET;
            float oz = (float)(bp.getZ() - camPos.z);

            buf.vertex(positionMatrix, ox,        oy, oz        ).color(col[0], col[1], col[2], col[3]);
            buf.vertex(positionMatrix, ox,        oy, oz + 1.0f ).color(col[0], col[1], col[2], col[3]);
            buf.vertex(positionMatrix, ox + 1.0f, oy, oz + 1.0f).color(col[0], col[1], col[2], col[3]);
            buf.vertex(positionMatrix, ox + 1.0f, oy, oz        ).color(col[0], col[1], col[2], col[3]);
            hasVerts = true;
        }

        if (hasVerts) {
            getOverlayLayer().draw(buf.end());
        }

        if (cfg.torchOptimizer) {
            renderTorchSuggestions(positionMatrix, camPos);
        }

        GlStateManager._depthMask(true);
        GlStateManager._disableBlend();
    }

    private void renderTorchSuggestions(Matrix4f mat, Vec3d camPos) {
        var suggestions = LightlevelClient.torchOptimizer.getSuggestions();
        if (suggestions.isEmpty()) return;

        Tessellator tess  = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        boolean hasVerts  = false;

        for (BlockPos tp : suggestions) {
            BlockPos surface = tp.down();
            float ox = (float)(surface.getX() - camPos.x);
            float oy = (float)(surface.getY() - camPos.y) + 1f + Y_OFFSET * 2;
            float oz = (float)(surface.getZ() - camPos.z);
            int[] c  = TORCH;

            buf.vertex(mat, ox + 0.15f, oy, oz + 0.15f).color(c[0], c[1], c[2], c[3]);
            buf.vertex(mat, ox + 0.15f, oy, oz + 0.85f).color(c[0], c[1], c[2], c[3]);
            buf.vertex(mat, ox + 0.85f, oy, oz + 0.85f).color(c[0], c[1], c[2], c[3]);
            buf.vertex(mat, ox + 0.85f, oy, oz + 0.15f).color(c[0], c[1], c[2], c[3]);
            hasVerts = true;

            renderTorchPillar(mat, camPos, tp, buf);
        }

        if (hasVerts) {
            getOverlayLayer().draw(buf.end()); // ← was BufferRenderer.drawWithGlobalProgram
        }
    }

    private void renderTorchPillar(Matrix4f mat, Vec3d camPos, BlockPos tp, BufferBuilder buf) {
        int[] c = TORCH;
        float px = (float)(tp.getX() - camPos.x) + 0.45f;
        float pz = (float)(tp.getZ() - camPos.z) + 0.45f;
        float yB = (float)(tp.getY() - camPos.y);
        float yT = yB + 1.0f;

        buf.vertex(mat, px,        yB, pz        ).color(c[0], c[1], c[2], c[3]);
        buf.vertex(mat, px,        yT, pz        ).color(c[0], c[1], c[2], c[3]);
        buf.vertex(mat, px + 0.1f, yT, pz        ).color(c[0], c[1], c[2], c[3]);
        buf.vertex(mat, px + 0.1f, yB, pz        ).color(c[0], c[1], c[2], c[3]);
        buf.vertex(mat, px,        yB, pz + 0.1f ).color(c[0], c[1], c[2], c[3]);
        buf.vertex(mat, px,        yT, pz + 0.1f ).color(c[0], c[1], c[2], c[3]);
        buf.vertex(mat, px + 0.1f, yT, pz + 0.1f).color(c[0], c[1], c[2], c[3]);
        buf.vertex(mat, px + 0.1f, yB, pz + 0.1f).color(c[0], c[1], c[2], c[3]);
    }

    static boolean isDangerous(BlockLightData d, LightConfig cfg) {
        return switch (cfg.lightType) {
            case BLOCK -> d.blockLight() <= cfg.threshold;
            case SKY   -> d.skyLight()   <= cfg.threshold;
            case BOTH  -> d.blockLight() <= cfg.threshold && d.skyLight() <= cfg.threshold;
        };
    }
}