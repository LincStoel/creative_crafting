package com.lincstoel.creativecrafting.compat.jei;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.block.Blocks;

/** A lightning rod that is struck every now and then. */
final class AnimatedLightning {
    private static final int CYCLE = 40;
    private static final int STRIKE_TICKS = 22;
    private static final int GLOW = 0x60A8B8FF;
    private static final int CORE = 0xFFF4F6FF;
    /** Where the bolt goes from side to side, from the top to the tip of the rod, for two different strikes. */
    private static final int[][] BOLTS = {{7, 3, 6, 0, 3, -2, 0}, {-8, -3, -5, 1, -2, 2, 0}};
    private static final int SEGMENT = 5;
    /** From the bottom of the picture to the tip of the rod. */
    private static final int ROD_HEIGHT = 24;

    private final AnimatedBlock rod = new AnimatedBlock(Blocks.LIGHTNING_ROD.defaultBlockState());

    void draw(GuiGraphics graphics, int x, int bottom) {
        rod.draw(graphics, x - 11, bottom);
        int time = AnimationTickHolder.getTicks() % (CYCLE * BOLTS.length);
        if (time % CYCLE >= STRIKE_TICKS)
            return;
        int[] bolt = BOLTS[time / CYCLE];
        int top = bottom - ROD_HEIGHT - SEGMENT * (bolt.length - 1);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        drawBolt(graphics, bolt, x, top, 2, GLOW);
        drawBolt(graphics, bolt, x, top, 1, CORE);
        graphics.pose().popPose();
    }

    private static void drawBolt(GuiGraphics graphics, int[] bolt, int x, int top, int halfWidth, int color) {
        for (int i = 0; i < bolt.length - 1; i++) {
            for (int y = 0; y < SEGMENT; y++) {
                int middle = x + Math.round(bolt[i] + (bolt[i + 1] - bolt[i]) * (float) y / SEGMENT);
                int rowY = top + i * SEGMENT + y;
                graphics.fill(middle - halfWidth, rowY, middle + halfWidth, rowY + 1, color);
            }
        }
    }
}
