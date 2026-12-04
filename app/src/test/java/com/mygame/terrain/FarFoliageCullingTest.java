package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import org.junit.jupiter.api.Test;

class FarFoliageCullingTest {
    @Test
    void changesOnlyDecorationsAndUsesHysteresis() {
        Node root = new Node();
        Node chunk = new Node();
        root.attachChild(chunk);
        Geometry leaf = new Geometry("foliage-details", new Box(.1f, .1f, .1f));
        Geometry vine = new Geometry("canopy-vines", new Box(.1f, .1f, .1f));
        Geometry voxel = new Geometry("jaimecanopy-2", new Box(.1f, .1f, .1f));
        for (Geometry geometry : new Geometry[] { leaf, vine, voxel }) {
            geometry.setLocalTranslation(65, 0, 0);
            chunk.attachChild(geometry);
        }
        root.updateGeometricState();
        FarFoliageCulling.update(root, Vector3f.ZERO);
        assertEquals(Spatial.CullHint.Always, leaf.getLocalCullHint());
        assertEquals(Spatial.CullHint.Always, vine.getLocalCullHint());
        assertEquals(Spatial.CullHint.Inherit, voxel.getLocalCullHint());
        FarFoliageCulling.update(root, new Vector3f(5, 0, 0));
        assertEquals(Spatial.CullHint.Always, leaf.getLocalCullHint());
        FarFoliageCulling.update(root, new Vector3f(10, 0, 0));
        assertEquals(Spatial.CullHint.Inherit, leaf.getLocalCullHint());
        assertEquals(Spatial.CullHint.Inherit, vine.getLocalCullHint());
        FarFoliageCulling.update(root, new Vector3f(5, 0, 0));
        assertEquals(Spatial.CullHint.Inherit, leaf.getLocalCullHint());
        FarFoliageCulling.update(root, Vector3f.ZERO);
        assertEquals(Spatial.CullHint.Always, leaf.getLocalCullHint());
    }

    @Test
    void replacementMeshUsesCurrentCameraAndNoCachedChunkState() {
        Node root = new Node();
        Node chunk = new Node();
        root.attachChild(chunk);
        Geometry original = new Geometry("foliage-details", new Box(.1f, .1f, .1f));
        original.setLocalTranslation(-90, 0, 0);
        chunk.attachChild(original);
        root.updateGeometricState();
        FarFoliageCulling.update(root, Vector3f.ZERO);
        assertEquals(Spatial.CullHint.Always, original.getLocalCullHint());
        chunk.detachChild(original);
        Geometry replacement = new Geometry("foliage-details", new Box(.1f, .1f, .1f));
        replacement.setLocalTranslation(-90, 0, 0);
        chunk.attachChild(replacement);
        root.updateGeometricState();
        FarFoliageCulling.update(root, new Vector3f(-90, 0, 0));
        assertEquals(Spatial.CullHint.Inherit, replacement.getLocalCullHint());
    }
}
