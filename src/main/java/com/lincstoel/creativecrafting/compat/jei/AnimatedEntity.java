package com.lincstoel.creativecrafting.compat.jei;

import com.lincstoel.creativecrafting.CreativeCrafting;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** An entity, scaled to fit, seen from about the same angle as Create's machines. TNT flashes and swells. */
final class AnimatedEntity {
    /** The size of the space for it, in pixels. */
    private static final int SIZE = 34;
    /** Keeps small ones such as fireballs from looking huge. */
    private static final float MAX_SCALE = 24;
    private static final float GHAST_SCALE = .7f;
    private static final int GHAST_RISE = 9;
    private static final int FUSE = 40;

    private final Map<EntityType<?>, Entity> entities = new HashMap<>();
    /** Ones from other mods may not work outside of the world. */
    private final Set<EntityType<?>> broken = new HashSet<>();

    /** Draws it standing at this position. */
    void draw(GuiGraphics graphics, EntityType<?> type, int x, int bottom) {
        Entity entity = entity(type);
        if (entity == null)
            return;
        float time = AnimationTickHolder.getRenderTime() % FUSE;
        if (entity instanceof PrimedTnt tnt)
            tnt.setFuse(FUSE - (int) time);
        float scale = Math.min(MAX_SCALE, SIZE / Math.max(entity.getBbWidth(), entity.getBbHeight()));
        if (type == EntityType.GHAST) {
            // Its tentacles hang out of its bounding box.
            scale *= GHAST_SCALE;
            bottom -= GHAST_RISE;
        }

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, bottom, 100);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(15.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        // Turns flat ones, such as fireballs, back to the front.
        dispatcher.overrideCameraOrientation(new Quaternionf(Axis.YP.rotationDegrees(-22.5f))
                .mul(Axis.XP.rotationDegrees(-15.5f)));
        dispatcher.setRenderShadow(false);
        Lighting.setupForEntityInInventory();
        try {
            RenderSystem.runAsFancy(() -> dispatcher.render(entity, 0, 0, 0, 0, time % 1, pose,
                    graphics.bufferSource(), LightTexture.FULL_BRIGHT));
        } catch (RuntimeException e) {
            CreativeCrafting.LOGGER.warn("Can't show {} in JEI", type, e);
            broken.add(type);
        }
        graphics.flush();
        dispatcher.setRenderShadow(true);
        Lighting.setupFor3DItems();
        pose.popPose();
    }

    private Entity entity(EntityType<?> type) {
        var level = Minecraft.getInstance().level;
        if (level == null || broken.contains(type))
            return null;
        Entity entity = entities.get(type);
        if (entity != null && entity.level() == level)
            return entity;
        try {
            entity = type.create(level);
        } catch (RuntimeException e) {
            CreativeCrafting.LOGGER.warn("Can't show {} in JEI", type, e);
            entity = null;
        }
        // Such as players.
        if (entity == null)
            broken.add(type);
        else
            entities.put(type, entity);
        // It would reach down into the text.
        if (entity instanceof EndCrystal crystal)
            crystal.setShowBottom(false);
        return entity;
    }
}
