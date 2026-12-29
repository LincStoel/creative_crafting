package com.lincstoel.creativecrafting.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.LinkedHashSet;
import java.util.Set;

/** Colors that match how an item looks, to tint gray textures with. Only for clients, on the render thread. */
final class ItemTints {
    private static final int WHITE = 0xFFFFFFFF;
    /** How much gray pixels count, compared to fully colorful ones. */
    private static final float GRAY_WEIGHT = .08f;
    /** How far to brighten the color, as textures only ever darken it. */
    private static final float BRIGHTEN = .6f;

    /** A texture on the item, and the color that the item gives it. */
    private record Layer(TextureAtlasSprite sprite, int color) {}

    private ItemTints() {}

    /** For textures as light as the item. */
    static int bright(ItemStack item, BakedModel model) {
        return brighten(average(layers(item, model)), BRIGHTEN);
    }

    /** As bright as the color can be, for textures that already are as dark as they should look. */
    static int brightest(ItemStack item, BakedModel model) {
        return brighten(average(layers(item, model)), 1);
    }

    private static Set<Layer> layers(ItemStack item, BakedModel model) {
        Set<Layer> layers = new LinkedHashSet<>();
        if (!model.isCustomRenderer()) {
            RandomSource random = RandomSource.create();
            for (BakedModel pass : model.getRenderPasses(item, true)) {
                for (Direction side : Direction.values())
                    addLayers(layers, item, pass, side, random);
                addLayers(layers, item, pass, null, random);
            }
        }
        // Items such as chests are drawn by code, but still have a texture for their particles.
        if (layers.isEmpty())
            layers.add(new Layer(model.getParticleIcon(ModelData.EMPTY), WHITE));
        return layers;
    }

    private static void addLayers(Set<Layer> layers, ItemStack item, BakedModel model, Direction side,
            RandomSource random) {
        random.setSeed(42);
        for (BakedQuad quad : model.getQuads(null, side, random, ModelData.EMPTY, null)) {
            int color = quad.isTinted()
                    ? Minecraft.getInstance().getItemColors().getColor(item, quad.getTintIndex()) : WHITE;
            layers.add(new Layer(quad.getSprite(), FastColor.ARGB32.opaque(color)));
        }
    }

    /** Mostly of the colorful pixels, as outlines and handles would make everything look brown or gray. */
    private static int average(Set<Layer> layers) {
        double red = 0, green = 0, blue = 0, total = 0;
        for (Layer layer : layers) {
            TextureAtlasSprite sprite = layer.sprite();
            for (int x = 0; x < sprite.contents().width(); x++) {
                for (int y = 0; y < sprite.contents().height(); y++) {
                    int pixel = sprite.getPixelRGBA(0, x, y);
                    // Swaps red and blue, which works both ways.
                    int color = FastColor.ARGB32.multiply(FastColor.ABGR32.fromArgb32(pixel), layer.color());
                    int r = FastColor.ARGB32.red(color), g = FastColor.ARGB32.green(color), b = FastColor.ARGB32.blue(color);
                    int chroma = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                    double weight = FastColor.ARGB32.alpha(color) * (GRAY_WEIGHT + chroma / 255.);
                    red += r * weight;
                    green += g * weight;
                    blue += b * weight;
                    total += weight;
                }
            }
        }
        if (total == 0)
            return WHITE;
        return FastColor.ARGB32.color(255, (int) (red / total), (int) (green / total), (int) (blue / total));
    }

    private static int brighten(int color, float amount) {
        int r = FastColor.ARGB32.red(color), g = FastColor.ARGB32.green(color), b = FastColor.ARGB32.blue(color);
        float max = Math.max(1, Math.max(r, Math.max(g, b)));
        float scale = (max + (255 - max) * amount) / max;
        return FastColor.ARGB32.color(255, (int) (r * scale), (int) (g * scale), (int) (b * scale));
    }
}
