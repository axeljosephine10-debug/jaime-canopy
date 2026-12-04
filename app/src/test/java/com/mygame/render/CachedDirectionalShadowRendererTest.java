package com.mygame.render;

import static org.junit.jupiter.api.Assertions.*;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.Matrix4f;
import com.jme3.math.Vector3f;
import com.jme3.math.Vector4f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class CachedDirectionalShadowRendererTest {
    @Test
    void worldProjectionCoversVoxelsAndDoesNotFollowCamera() throws Exception {
        DesktopAssetManager assets = new DesktopAssetManager(true);
        CachedDirectionalShadowRenderer renderer = new CachedDirectionalShadowRenderer(assets, 256);
        try {
            DirectionalLight light = new DirectionalLight();
            light.setDirection(new Vector3f(-.5f, -1, -.35f).normalizeLocal());
            renderer.setLight(light);
            Node world = new Node();
            world.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.CastAndReceive);
            world.attachChild(new Geometry("voxels", new Box(100, 30, 80)));
            world.updateGeometricState();
            renderer.setVoxelWorld(world);
            Camera player = new Camera(640, 360);
            renderer.updateShadowCams(player);
            Field field = DirectionalLightShadowRenderer.class.getDeclaredField("shadowCam");
            field.setAccessible(true);
            Camera shadow = (Camera) field.get(renderer);
            Matrix4f first = shadow.getViewProjectionMatrix().clone();
            com.jme3.renderer.queue.GeometryList casters = new com.jme3.renderer.queue.GeometryList(
                    new com.jme3.renderer.queue.OpaqueComparator());
            assertEquals(1, renderer.getOccludersToRender(0, casters).size());
            player.setLocation(new Vector3f(100, 35, -72));
            player.lookAtDirection(Vector3f.UNIT_X, Vector3f.UNIT_Y);
            renderer.updateShadowCams(player);
            assertEquals(first, shadow.getViewProjectionMatrix());
            for (float x : new float[] { -100, 100 })
                for (float y : new float[] { -30, 30 }) for (float z : new float[] { -80, 80 }) {
                    Vector4f p = first.mult(new Vector4f(x, y, z, 1));
                    assertTrue(Math.abs(p.x / p.w) <= 1f && Math.abs(p.y / p.w) <= 1f
                            && Math.abs(p.z / p.w) <= 1f);
                }
        } finally {
            renderer.disposeShadowMaps();
        }
    }

    @Test
    void deferredLightingRequiresInitializedSnapshot() throws Exception {
        DesktopAssetManager assets = new DesktopAssetManager(true);
        CachedDirectionalShadowRenderer renderer = new CachedDirectionalShadowRenderer(assets, 256);
        try {
            renderer.setLight(new DirectionalLight());
            Material lighting = new Material(assets, "MatDefs/CustomDeferredLighting.j3md");
            Camera camera = new Camera(640, 360);
            assertFalse(renderer.bindDeferredLighting(lighting, camera));
            Field ready = CachedDirectionalShadowRenderer.class.getDeclaredField("ready");
            ready.setAccessible(true);
            ready.setBoolean(renderer, true);
            assertTrue(renderer.bindDeferredLighting(lighting, camera));
            assertNotNull(lighting.getParamValue("DirectionalShadow0"));
        } finally {
            renderer.disposeShadowMaps();
        }
    }
}
