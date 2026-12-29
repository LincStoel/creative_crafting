package com.lincstoel.creativecrafting.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

/** What something happens to on the left, a picture of what that is with a line of text below, and results on the right. */
public abstract class SceneCategory<T extends Recipe<?>> extends CreateRecipeCategory<T> {
    static final int WIDTH = 177;
    static final int HEIGHT = 82;
    private static final int TEXT_COLOR = 0xFF404040;

    /** The middle of the slots. */
    static final int SLOTS_Y = 33;
    static final int INPUT_X = 32;
    static final int OUTPUT_X = WIDTH - INPUT_X;

    private static final int PICTURE_X = 62;
    static final int PICTURE_BOTTOM = 54;
    /** How long each thing is shown if there are several. */
    private static final int CYCLE_TICKS = 40;

    protected SceneCategory(Info<T> info) {
        super(info);
    }

    /** Around the middle of the page, and above {@link #PICTURE_BOTTOM}. */
    protected abstract void drawPicture(T recipe, GuiGraphics graphics);

    protected abstract Component caption(T recipe);

    /** Tooltip lines about how it works. */
    protected abstract List<Component> help(T recipe);

    /** The one to show now. */
    static <E> E cycle(List<E> list) {
        return list.get(AnimationTickHolder.getTicks() / CYCLE_TICKS % list.size());
    }

    @Override
    protected void draw(T recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        AllGuiTextures shadow = AllGuiTextures.JEI_SHADOW;
        shadow.render(graphics, WIDTH / 2 - shadow.getWidth() / 2, PICTURE_BOTTOM - 9);
        drawPicture(recipe, graphics);

        drawCaption(graphics, caption(recipe), WIDTH, HEIGHT);
    }

    /** At the bottom of a page of this size. Smaller if it doesn't fit, as names from other mods can be long. */
    static void drawCaption(GuiGraphics graphics, Component text, int pageWidth, int pageHeight) {
        Font font = Minecraft.getInstance().font;
        int width = font.width(text);
        float scale = Math.min(1, (float) pageWidth / width);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(Math.round((pageWidth - width * scale) / 2),
                pageHeight - 1 - font.lineHeight * (1 + scale) / 2, 0);
        pose.scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, TEXT_COLOR, false);
        pose.popPose();
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<T> recipe, IRecipeSlotsView slots, double mouseX,
            double mouseY) {
        if (mouseX >= PICTURE_X && mouseX < WIDTH - PICTURE_X && mouseY >= 0 && mouseY < HEIGHT)
            help(recipe.value()).forEach(tooltip::add);
    }
}
