package net.alexjones.locationping.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alexjones.locationping.Ping;
import net.alexjones.locationping.PingManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import net.alexjones.locationping.PingConfig;

public class PingRender {

    public static void renderHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return;
        if (!PingConfig.getReceivePings()) return;
        
        int y = 5;
        for (Ping ping : PingManager.INSTANCE.getPings()) {
            // Check dimension match
            // if (mc.player != null && !mc.player.getWorld().getRegistryKey().getValue().toString().equals(ping.dimension)) {
            //    continue;
            // }

            // Client Side Deletion Logic
            if (PingConfig.isPingIgnored(ping.id)) continue;

            // Calculate distance
            double dist = 0;
            if (mc.player != null) {
                dist = Math.sqrt(Math.pow(mc.player.getX() - ping.x, 2) + 
                                 Math.pow(mc.player.getY() - ping.y, 2) + 
                                 Math.pow(mc.player.getZ() - ping.z, 2));
            }
            
            // Choose color based on type
            int color = "LOCATION".equals(ping.type) ? PingConfig.getMyPingColor() : PingConfig.getCoordPingColor();
            
            // Format: Name [distance]
            // We differentiate logic: User = IGN, Admin = Label
            String displayName = "LOCATION".equals(ping.type) ? ping.author : ping.label;
            String text = String.format("%s [%.0fm]", displayName, dist);
            
            // Just simple text for HUD still, using scaling
            float scale = (float) PingConfig.getWaypointScale();
            context.getMatrices().push();
            context.getMatrices().scale(scale, scale, 1.0f);
            context.drawTextWithShadow(mc.textRenderer, text, 5, (int)(y / scale), color);
            context.getMatrices().pop();
            
            y += 10 * scale;
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        if (!PingConfig.getReceivePings()) return;

        Camera camera = context.camera();
        Vec3d camPos = camera.getPos();
        MatrixStack matrices = context.matrixStack();
        TextRenderer textRenderer = mc.textRenderer;
        
        String currentDim = mc.player.getWorld().getRegistryKey().getValue().toString();
        float baseScale = (float) PingConfig.getWaypointScale();

        for (Ping ping : PingManager.INSTANCE.getPings()) {
            // if (!currentDim.equals(ping.dimension)) continue;
             // Client Side Deletion Logic
            if (PingConfig.isPingIgnored(ping.id)) continue;

            Vec3d pingPos = new Vec3d(ping.x, ping.y, ping.z);
            double bioOffset = 2.0; 
            
            matrices.push();
            matrices.translate(pingPos.x - camPos.x, (pingPos.y + bioOffset) - camPos.y, pingPos.z - camPos.z);
            matrices.multiply(camera.getRotation());
            matrices.scale(-0.025f * baseScale, -0.025f * baseScale, 0.025f * baseScale);

            Matrix4f matrix4f = matrices.peek().getPositionMatrix();
            int color = "LOCATION".equals(ping.type) ? PingConfig.getMyPingColor() : PingConfig.getCoordPingColor();
            
            String displayName = "LOCATION".equals(ping.type) ? ping.author : ping.label;
            
            // Draw text manually
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();

            // Background color (Semi-transparent black)
            int bgColor = 0x80000000;
            
            // Calculate format: "Name [distance]"
            double dist = Math.sqrt(mc.player.squaredDistanceTo(ping.x, ping.y, ping.z));
            String fullText = String.format("%s [%.0fm]", displayName, dist);
            
            float textX = (float)(-textRenderer.getWidth(fullText) / 2);
            textRenderer.draw(fullText, textX, -10, color, false, matrix4f, context.consumers(), TextRenderer.TextLayerType.SEE_THROUGH, bgColor, 0xF000F0);

            // Re-enable depth
            RenderSystem.enableDepthTest();
            matrices.pop();
        }
    }
}
