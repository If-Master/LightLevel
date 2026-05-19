package me.IMMLL.lightlevel.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import me.IMMLL.lightlevel.LightLevelMod;
import me.IMMLL.lightlevel.LightlevelClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.ObjectAllocator;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderEnd(ObjectAllocator allocator, RenderTickCounter tickCounter,
                             boolean renderBlockOutline, Camera camera,
                             Matrix4f positionMatrix, Matrix4f basicProjectionMatrix,
                             Matrix4f projectionMatrix, GpuBufferSlice fogBuffer,
                             Vector4f fogColor, boolean renderSky, CallbackInfo ci) {

        MinecraftClient client = MinecraftClient.getInstance();
        if (!LightLevelMod.config.enabled) return;
        if (client.world == null || client.player == null) return;

        var cache = LightlevelClient.scanner.getCache();
        if (cache.isEmpty()) return;

        switch (LightLevelMod.config.visualizationMode) {
            case CARPET -> LightlevelClient.carpetRenderer.render(camera, positionMatrix, cache);
            case CROSS  -> LightlevelClient.crossRenderer.render(camera, positionMatrix, cache);
            case NUMBER -> LightlevelClient.numberRenderer.render(camera, positionMatrix, cache);
        }
    }
}
