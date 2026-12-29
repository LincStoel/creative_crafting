package com.lincstoel.creativecrafting.client;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.lincstoel.creativecrafting.transformation.Exposure;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.joml.Matrix4f;

/** Shows how long items have been out in the sun: a bar above ones in the world, and a line in their tooltips. */
final class ExposureDisplay {
    private static final double MAX_DISTANCE = 16;
    /** The size of name tags. */
    private static final float SCALE = .025f;
    private static final float HEIGHT = .75f;
    private static final int HALF_WIDTH = 14;
    private static final int BACKGROUND = 0xC0000000;

    private ExposureDisplay() {}

    /** Fired for every entity, whether it has a name tag or not. */
    static void onRenderNameTag(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !ClientConfig.SHOW_TRANSFORMATION_BARS.get())
            return;
        Exposure exposure = Exposure.of(item.getItem());
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if (exposure == null || Minecraft.getInstance().options.hideGui
                || dispatcher.distanceToSqr(item) > MAX_DISTANCE * MAX_DISTANCE)
            return;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, HEIGHT, 0);
        pose.mulPose(dispatcher.cameraOrientation());
        pose.scale(SCALE, -SCALE, SCALE);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.textBackground());
        fill(buffer, matrix, -HALF_WIDTH - 1, -1, HALF_WIDTH + 1, 3, 0, BACKGROUND);
        float end = -HALF_WIDTH + 2 * HALF_WIDTH * exposure.progress();
        // Name tags also have their text this much in front of the background.
        fill(buffer, matrix, -HALF_WIDTH, 0, end, 2, .03f, 0xFF000000 | exposure.barColor());
        pose.popPose();
    }

    private static void fill(VertexConsumer buffer, Matrix4f matrix, float left, float top, float right, float bottom,
            float z, int color) {
        buffer.addVertex(matrix, left, bottom, z).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, right, bottom, z).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, right, top, z).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, left, top, z).setColor(color).setLight(LightTexture.FULL_BRIGHT);
    }

    static void onTooltip(ItemTooltipEvent event) {
        Exposure exposure = Exposure.of(event.getItemStack());
        if (exposure != null)
            event.getToolTip().add(1, Component.translatable(CreativeCrafting.MOD_ID + ".exposure",
                    StringUtil.formatTickDuration(exposure.ticks(), 20),
                    StringUtil.formatTickDuration(exposure.time(), 20)).withStyle(ChatFormatting.GRAY));
    }
}
