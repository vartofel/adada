package com.teamping.client.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.teamping.client.Projection;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.memory.ObjectAllocator;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void teamping$captureCamera(ObjectAllocator allocator, RenderTickCounter tickCounter,
                                        boolean renderBlockOutline, Camera camera, Matrix4f viewMatrix,
                                        Matrix4f projectionMatrix, Matrix4f cullProjectionMatrix,
                                        GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky,
                                        CallbackInfo ci) {
        Projection.capture(camera.getCameraPos(), viewMatrix, projectionMatrix);
    }
}
