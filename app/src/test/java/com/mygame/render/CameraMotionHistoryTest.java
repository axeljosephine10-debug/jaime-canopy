package com.mygame.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.material.Material;
import com.jme3.math.Matrix4f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import org.junit.jupiter.api.Test;

class CameraMotionHistoryTest {
    @Test
    void preservesPreviousCameraAndResetsAfterTeleportOrPause() {
        Camera camera = new Camera(640, 360);
        camera.setFrustumPerspective(60, 640f / 360f, .05f, 300f);
        CameraMotionHistory history = new CameraMotionHistory();
        Material material = new Material(new DesktopAssetManager(true), "MatDefs/MotionBlur.j3md");
        history.update(camera, 1f / 60f, material);
        assertEquals(0f, (Float) material.getParamValue("ShutterScale"));
        Matrix4f first = camera.getViewProjectionMatrix().clone();
        camera.setLocation(new Vector3f(.2f, 0, 0));
        history.update(camera, 1f / 60f, material);
        assertEquals(first, material.getParamValue("PreviousViewProjection"));
        assertNotEquals(camera.getViewProjectionMatrix(), material.getParamValue("PreviousViewProjection"));
        assertTrue((Float) material.getParamValue("ShutterScale") > 0);
        camera.setLocation(new Vector3f(100, 0, 0));
        history.update(camera, 1f / 60f, material);
        assertEquals(0f, (Float) material.getParamValue("ShutterScale"));
        history.update(camera, .5f, material);
        assertEquals(0f, (Float) material.getParamValue("ShutterScale"));
        history.reset();
        history.update(camera, 1f / 60f, material);
        assertEquals(0f, (Float) material.getParamValue("ShutterScale"));
    }
}
