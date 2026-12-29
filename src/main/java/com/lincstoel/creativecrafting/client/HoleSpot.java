package com.lincstoel.creativecrafting.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where a hole fits into the top of a block's north side, found by looking at the block from the north and from above.
 *
 * @param hole places the hole's model, which is made for a full block
 * @param gears places the gears, which keep their proportions
 */
record HoleSpot(Matrix4f hole, Matrix4f gears) {
    /** Pixels per block, as in most textures. */
    private static final int SIZE = 16;
    /** The pixels that are looked at, as models can be larger than a block. */
    private static final int FROM = -SIZE, RANGE = 3 * SIZE;
    /** The smallest side, in pixels, that a hole still looks like one in. */
    private static final int MIN_SIDE = 6;
    /** How far, in pixels, parts can be from the surface that the hole is in, such as the frames of casings. */
    private static final float UNEVENNESS = 1.5f;
    /** How much of the hole has to have the block behind it. */
    private static final float MIN_COVERED = .75f;
    /** Where the hole is in its model, and the middle of its gears, in pixels. */
    private static final int HOLE_WEST = 3, HOLE_EAST = 11, HOLE_BOTTOM = 9, HOLE_SOUTH = 5;
    private static final float GEARS_X = 7.5f;

    /** The distance to the block's surface at every pixel from {@link #FROM}. NaN where there is nothing. */
    private record Surface(float[][] depths) {
        /** The depth that most of it has, or NaN. The nearer one if there are several. */
        float main() {
            Map<Integer, Integer> counts = new HashMap<>();
            for (float[] column : depths) {
                for (float depth : column) {
                    if (!Float.isNaN(depth))
                        counts.merge(Math.round(depth * 8), 1, Integer::sum);
                }
            }
            return counts.entrySet().stream()
                    .max(Map.Entry.<Integer, Integer>comparingByValue()
                            .thenComparing(Map.Entry.<Integer, Integer>comparingByKey().reversed()))
                    .map(entry -> entry.getKey() / 8f).orElse(Float.NaN);
        }

        boolean isAt(int u, int v, float depth) {
            return Math.abs(depths[u - FROM][v - FROM] - depth) <= UNEVENNESS;
        }

        /** The smallest area with everything that is at that depth. */
        Area area(float depth) {
            int minU = FROM + RANGE, minV = minU, maxU = FROM, maxV = FROM;
            for (int u = FROM; u < FROM + RANGE; u++) {
                for (int v = FROM; v < FROM + RANGE; v++) {
                    if (isAt(u, v, depth)) {
                        minU = Math.min(minU, u);
                        minV = Math.min(minV, v);
                        maxU = Math.max(maxU, u + 1);
                        maxV = Math.max(maxV, v + 1);
                    }
                }
            }
            return new Area(minU, minV, maxU, maxV);
        }

        /** How much of a part of the area is at that depth. The part is given in pixels of a full block. */
        float covered(Area area, float depth, int fromU, int fromV, int toU, int toV) {
            int covered = 0, all = 0;
            for (int u = fromU; u < toU; u++) {
                for (int v = fromV; v < toV; v++) {
                    all++;
                    if (isAt(Mth.floor(area.minU + (u + .5f) * area.width() / SIZE),
                            Mth.floor(area.minV + (v + .5f) * area.height() / SIZE), depth))
                        covered++;
                }
            }
            return (float) covered / all;
        }
    }

    private record Area(int minU, int minV, int maxU, int maxV) {
        int width() {
            return maxU - minU;
        }

        int height() {
            return maxV - minV;
        }
    }

    /** Null if there is no room. The transform turns the quads so that the hole's side is in the north. */
    @Nullable
    static HoleSpot find(List<BakedQuad> quads, Matrix4f transform) {
        Surface north = surface(quads, transform, 0, 1, 2, 1);
        Surface top = surface(quads, transform, 0, 2, 1, -1);
        float z = north.main();
        float y = -top.main();
        if (Float.isNaN(z) || Float.isNaN(y))
            return null;
        Area side = north.area(z);
        Area roof = top.area(-y);
        if (side.width() < MIN_SIDE || side.height() < MIN_SIDE || roof.width() < MIN_SIDE || roof.height() < MIN_SIDE)
            return null;
        // They have to meet at an edge.
        if (Math.abs(side.maxV - y) > UNEVENNESS || Math.abs(roof.minV - z) > UNEVENNESS)
            return null;
        if (north.covered(side, z, HOLE_WEST, HOLE_BOTTOM, HOLE_EAST, SIZE) < MIN_COVERED
                || top.covered(roof, -y, HOLE_WEST, 0, HOLE_EAST, HOLE_SOUTH) < MIN_COVERED)
            return null;

        float scaleX = (float) side.width() / SIZE;
        float scaleY = (float) side.height() / SIZE;
        float scaleZ = (float) roof.height() / SIZE;
        float scale = Math.min(scaleX, Math.min(scaleY, scaleZ));
        return new HoleSpot(
                new Matrix4f().translate((float) side.minU / SIZE, y / SIZE, z / SIZE)
                        .scale(scaleX, scaleY, scaleZ).translate(0, -1, 0),
                new Matrix4f().translate((side.minU + GEARS_X * scaleX) / SIZE, y / SIZE, z / SIZE)
                        .scale(scale).translate(-GEARS_X / SIZE, -1, 0));
    }

    /** Looks along the axis {@code w}, from its low end if {@code sign} is 1 or else from its high end. */
    private static Surface surface(List<BakedQuad> quads, Matrix4f transform, int u, int v, int w, int sign) {
        float[][] depths = new float[RANGE][RANGE];
        for (float[] column : depths)
            Arrays.fill(column, Float.NaN);
        for (BakedQuad quad : quads) {
            float[][] corners = new float[4][];
            for (int i = 0; i < 4; i++) {
                int offset = i * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
                int uv = i * IQuadTransformer.STRIDE + IQuadTransformer.UV0;
                int[] vertices = quad.getVertices();
                Vector3f corner = transform.transformPosition(new Vector3f(Float.intBitsToFloat(vertices[offset]),
                        Float.intBitsToFloat(vertices[offset + 1]), Float.intBitsToFloat(vertices[offset + 2])))
                        .mul(SIZE);
                corners[i] = new float[] {corner.get(u), corner.get(v), corner.get(w) * sign,
                        Float.intBitsToFloat(vertices[uv]), Float.intBitsToFloat(vertices[uv + 1])};
            }
            addTriangle(depths, quad.getSprite(), corners[0], corners[1], corners[2]);
            addTriangle(depths, quad.getSprite(), corners[0], corners[2], corners[3]);
        }
        return new Surface(depths);
    }

    /** Corners have two coordinates, a depth and where they are on the texture. */
    private static void addTriangle(float[][] depths, TextureAtlasSprite sprite, float[] a, float[] b, float[] c) {
        float area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]);
        if (Math.abs(area) < 1e-4f)
            return;
        for (int u = 0; u < RANGE; u++) {
            for (int v = 0; v < RANGE; v++) {
                float x = FROM + u + .5f - a[0], y = FROM + v + .5f - a[1];
                float toB = (x * (c[1] - a[1]) - (c[0] - a[0]) * y) / area;
                float toC = ((b[0] - a[0]) * y - x * (b[1] - a[1])) / area;
                if (toB < -1e-4f || toC < -1e-4f || toB + toC > 1.0001f)
                    continue;
                float depth = a[2] + toB * (b[2] - a[2]) + toC * (c[2] - a[2]);
                if ((Float.isNaN(depths[u][v]) || depth < depths[u][v]) && !isTransparent(sprite,
                        a[3] + toB * (b[3] - a[3]) + toC * (c[3] - a[3]),
                        a[4] + toB * (b[4] - a[4]) + toC * (c[4] - a[4])))
                    depths[u][v] = depth;
            }
        }
    }

    private static boolean isTransparent(TextureAtlasSprite sprite, float u, float v) {
        int width = sprite.contents().width(), height = sprite.contents().height();
        int x = Mth.clamp((int) ((u - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * width), 0, width - 1);
        int y = Mth.clamp((int) ((v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * height), 0, height - 1);
        return FastColor.ABGR32.alpha(sprite.getPixelRGBA(0, x, y)) == 0;
    }
}
