package com.lincstoel.creativecrafting.client;

import net.createmod.catnip.theme.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.FastColor;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.IdentityHashMap;
import java.util.Map;

/** Colors for particles that match how a fluid looks. Only for clients, on the render thread. */
public final class FluidColors {
    private static final int WHITE = 0xFFFFFF;
    private static final int BLACK = 0x000000;

    private static final Map<Fluid, Average> AVERAGES = new IdentityHashMap<>();

    /** The sprite is a new one after resources reload, which outdates the color. */
    private record Average(TextureAtlasSprite sprite, int color) {}

    private FluidColors() {}

    public static int light(Fluid fluid) {
        return Color.mixColors(average(fluid), WHITE, .2f) & WHITE;
    }

    public static int dark(Fluid fluid) {
        return Color.mixColors(average(fluid), BLACK, .15f) & WHITE;
    }

    /** The average of its texture, tinted, as many fluids have colored textures and others a gray one with a tint. */
    private static int average(Fluid fluid) {
        var look = IClientFluidTypeExtensions.of(fluid);
        FluidStack stack = new FluidStack(fluid, FluidType.BUCKET_VOLUME);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(look.getStillTexture(stack));
        Average average = AVERAGES.get(fluid);
        if (average == null || average.sprite() != sprite) {
            average = new Average(sprite, average(sprite));
            AVERAGES.put(fluid, average);
        }
        return FastColor.ARGB32.multiply(average.color(), FastColor.ARGB32.opaque(look.getTintColor(stack)));
    }

    /** Of its first frame, not counting what is transparent. */
    private static int average(TextureAtlasSprite sprite) {
        int width = sprite.contents().width();
        int height = sprite.contents().height();
        long red = 0, green = 0, blue = 0, weight = 0;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                // Not in the order its name says.
                int pixel = sprite.getPixelRGBA(0, x, y);
                int alpha = FastColor.ABGR32.alpha(pixel);
                red += (long) FastColor.ABGR32.red(pixel) * alpha;
                green += (long) FastColor.ABGR32.green(pixel) * alpha;
                blue += (long) FastColor.ABGR32.blue(pixel) * alpha;
                weight += alpha;
            }
        }
        if (weight == 0)
            return FastColor.ARGB32.opaque(WHITE);
        return FastColor.ARGB32.color(255, (int) (red / weight), (int) (green / weight), (int) (blue / weight));
    }
}
