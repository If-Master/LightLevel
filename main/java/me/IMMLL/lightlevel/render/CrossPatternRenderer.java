package me.IMMLL.lightlevel.render;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.IMMLL.lightlevel.LightLevelMod;
import me.IMMLL.lightlevel.config.LightConfig;
import me.IMMLL.lightlevel.scan.BlockLightData;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import java.util.Map;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormats;

public class CrossPatternRenderer {

    private static final float Y_OFFSET = 0.003f;
    private static final float HALF_W   = 0.08f;

    private static final int[] RED   = {220,  50,  50, 200};
    private static final int[] GREEN = { 50, 200,  50, 200};

    public void render(Camera camera, Matrix4f positionMatrix, Map<Long, BlockLightData> cache) {
        if (cache.isEmpty()) return;

        LightConfig cfg = LightLevelMod.config;
        Vec3d camPos    = camera.getCameraPos();

        GlStateManager._enableBlend();
        GlStateManager._blendFuncSeparate(770, 771, 1, 0);
        GlStateManager._depthMask(false);

        Tessellator tess  = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        boolean hasVerts  = false;

        for (Map.Entry<Long, BlockLightData> entry : cache.entrySet()) {
            BlockPos bp         = BlockPos.fromLong(entry.getKey());
            BlockLightData data = entry.getValue();

            boolean danger = CarpetRenderer.isDangerous(data, cfg);
            if (!danger && !cfg.showSafe) continue;

            int[] col = danger ? RED : GREEN;

            float ox = (float)(bp.getX() - camPos.x);
            float oy = (float)(bp.getY() - camPos.y) + 1f + Y_OFFSET;
            float oz = (float)(bp.getZ() - camPos.z);

            addDiagonalArm(buf, positionMatrix, ox, oy, oz, 0f, 0f, 1f, 1f, col);
            addDiagonalArm(buf, positionMatrix, ox, oy, oz, 1f, 0f, 0f, 1f, col);

            hasVerts = true;
        }

        if (hasVerts) {
            CarpetRenderer.getOverlayLayer().draw(buf.end());
        }

        GlStateManager._depthMask(true);
        GlStateManager._disableBlend();
    }

    private void addDiagonalArm(BufferBuilder buf, Matrix4f mat,
                                float bx, float by, float bz,
                                float x0, float z0, float x1, float z1,
                                int[] col) {
        float dx = x1 - x0, dz = z1 - z0;
        float len = (float)Math.sqrt(dx * dx + dz * dz);
        dx /= len; dz /= len;

        float px = -dz * HALF_W, pz = dx * HALF_W;
        int r = col[0], g = col[1], b = col[2], a = col[3];

        buf.vertex(mat, bx + x0 + px, by, bz + z0 + pz).color(r, g, b, a);
        buf.vertex(mat, bx + x1 + px, by, bz + z1 + pz).color(r, g, b, a);
        buf.vertex(mat, bx + x1 - px, by, bz + z1 - pz).color(r, g, b, a);
        buf.vertex(mat, bx + x0 - px, by, bz + z0 - pz).color(r, g, b, a);
    }
}