package com.mygame.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.renderer.Caps;
import com.jme3.renderer.Renderer;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import com.jme3.texture.image.ColorSpace;
import com.jme3.util.BufferUtils;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.EnumSet;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Checks material selection independently of the graphics driver.
 */
class DeferredMaterialAdapterTest {
    private static DesktopAssetManager assets;
    private static DeferredTextureArrays arrays;
    private static DeferredMaterialAdapter adapter;

    @BeforeAll
    static void prepare() throws Exception {
        assets = new DesktopAssetManager(true);
        Renderer renderer = (Renderer) Proxy.newProxyInstance(Renderer.class.getClassLoader(),
                new Class<?>[] { Renderer.class }, (proxy, method, args) -> {
                    if ("getCaps".equals(method.getName())) return EnumSet.of(Caps.TextureArray);
                    return null;
                });
        arrays = DeferredTextureArrays.load(assets, renderer);
        adapter = new DeferredMaterialAdapter(assets, arrays);
    }

    @AfterAll
    static void release() {
        if (arrays != null) arrays.dispose();
    }

    private static Material withTexture(boolean flipped, boolean anonymous) {
        Texture texture = assets.loadTexture(new TextureKey("Textures/banana-peel.png", flipped));
        texture = texture.clone();
        texture.setWrap(Texture.WrapMode.Repeat);
        if (anonymous) texture.setKey(null);
        Material source = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        source.setTexture("BaseColorMap", texture);
        return source;
    }

    @Test
    void onlyReceivingShadowModesAreMarkedForDeferredLighting() {
        com.jme3.renderer.queue.RenderQueue.ShadowMode[] modes = com.jme3.renderer.queue.RenderQueue.ShadowMode
                .values();
        for (com.jme3.renderer.queue.RenderQueue.ShadowMode mode : modes) {
            boolean expected = mode == com.jme3.renderer.queue.RenderQueue.ShadowMode.Receive
                    || mode == com.jme3.renderer.queue.RenderQueue.ShadowMode.CastAndReceive;
            assertEquals(expected, DeferredGeometryPass.receivesShadows(mode), mode.name());
        }
    }

    @Test
    void mapsPlainUnlitGeometryWithoutAForwardMaterial() {
        Material source = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        com.jme3.math.ColorRGBA color = new com.jme3.math.ColorRGBA(.2f, .4f, .7f, 1f);
        source.setColor("Color", color);
        Material converted = adapter.convert(source);
        assertNotNull(converted);
        assertEquals(true, converted.getParam("Unlit").getValue());
        assertEquals(color, converted.getParam("BaseColor").getValue());
    }

    @Test
    void mapsKnownAndEmbeddedStyleTexturesWithTheirOrientation() {
        for (boolean anonymous : new boolean[] { false, true }) {
            for (boolean flipped : new boolean[] { false, true }) {
                Material converted = adapter.convert(withTexture(flipped, anonymous));
                assertNotNull(converted, "Known texture should map, including anonymous decoded images");
                assertTrue((Integer) converted.getParam("BaseLayer").getValue() >= 0);
                assertEquals(flipped, converted.getParam("BaseFlip").getValue());
            }
        }
    }

    @Test
    void preservesEdgeClampAndKeepsBlendingOnTheForwardPath() {
        Material clamp = withTexture(false, false);
        clamp.getTextureParam("BaseColorMap").getTextureValue().setWrap(Texture.WrapMode.EdgeClamp);
        Material converted = adapter.convert(clamp);
        assertNotNull(converted);
        assertEquals(Texture.WrapMode.EdgeClamp,
                converted.getTextureParam("ColorArray").getTextureValue().getWrap(Texture.WrapAxis.S));
        Material transparent = withTexture(false, false);
        transparent.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        assertNull(adapter.convert(transparent));

        Material conflict = withTexture(false, false);
        Texture emission = conflict.getTextureParam("BaseColorMap").getTextureValue().clone();
        emission.setWrap(Texture.WrapMode.EdgeClamp);
        conflict.setTexture("EmissiveMap", emission);
        assertNull(adapter.convert(conflict), "One array cannot use two sampler states in one draw");
    }

    @Test
    void doesNotMapAnUnrelatedEmbeddedStyleTexture() {
        ByteBuffer pixels = BufferUtils.createByteBuffer(128 * 128 * 4);
        while (pixels.hasRemaining()) pixels.put((byte) 127);
        pixels.flip();
        Texture unknown = new Texture2D(new Image(Image.Format.RGBA8, 128, 128, pixels, ColorSpace.sRGB));
        unknown.setName("image0.jpeg");
        unknown.setWrap(Texture.WrapMode.Repeat);
        Material source = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        source.setTexture("BaseColorMap", unknown);
        assertNull(adapter.convert(source), "Unknown texture must be reported as unsupported");
    }

    @Test
    void gameModelOpaqueMaterialsAreCoveredByTheDeferredPass() {
        String[] models = { "Models/Banana/bananas_2k.gltf", "Models/Lantern/wooden_lantern_01_2k.gltf",
                "Models/WoodenCrate/wooden_crate_02_2k.gltf", "Models/WickerBasket/wicker_basket_01_2k.gltf",
                "Models/WoodenTable/wooden_table_02_2k.gltf", "Models/Fern/fern_02_2k.gltf",
                "Models/BananaPlant/banana-plant.glb", "Models/Hornet/hornet.glb" };
        for (String path : models) {
            Spatial model = assets.loadModel(path);
            model.depthFirstTraversal(spatial -> {
                if (!(spatial instanceof Geometry)) return;
                Material material = ((Geometry) spatial).getMaterial();
                if (material == null
                        || material.getAdditionalRenderState().getBlendMode() != RenderState.BlendMode.Off)
                    return;
                assertNotNull(adapter.convert(material),
                        "Unsupported opaque material in " + path + ": " + material.getName());
            });
        }
    }

    @Test
    void unsupportedOpaqueMaterialFailsRatherThanFallingBack() {
        Material source = new Material(assets, "Common/MatDefs/Light/Lighting.j3md");
        Geometry geometry = new Geometry("unsupported-example");
        geometry.setMaterial(source);
        com.jme3.renderer.queue.GeometryList opaque = new com.jme3.renderer.queue.GeometryList(
                new com.jme3.renderer.queue.OpaqueComparator());
        opaque.add(geometry);
        Renderer renderer = (Renderer) Proxy.newProxyInstance(Renderer.class.getClassLoader(),
                new Class<?>[] { Renderer.class }, (proxy, method, args) -> {
                    if ("getLimits".equals(method.getName()))
                        return new java.util.EnumMap<com.jme3.renderer.Limits, Integer>(
                                com.jme3.renderer.Limits.class);
                    return null;
                });
        com.jme3.renderer.RenderManager manager = new com.jme3.renderer.RenderManager(renderer);
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new DeferredGeometryPass(adapter).render(manager, opaque));
        assertTrue(error.getMessage().contains("unsupported-example"));
    }

    @Test
    void mapsTheEmbeddedOpaqueHornetEyeTexture() {
        Spatial model = assets.loadModel("Models/Hornet/hornet.glb");
        Material[] eye = new Material[1];
        model.depthFirstTraversal(spatial -> {
            if (spatial instanceof Geometry) {
                Material material = ((Geometry) spatial).getMaterial();
                if ("Eye".equals(material.getName())) eye[0] = material;
            }
        });
        assertNotNull(eye[0], "Hornet eye material should exist");
        assertNotNull(adapter.convert(eye[0]), "Embedded eye texture should map to its array layer");
    }
}
