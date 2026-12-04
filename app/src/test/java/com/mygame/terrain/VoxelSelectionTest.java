package com.mygame.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import com.jme3.asset.DesktopAssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;

import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import java.nio.FloatBuffer;
import org.junit.jupiter.api.Test;

class VoxelSelectionTest {
    @Test
    void outlinesMatchTheTopOfEveryEditableShape() {
        for (int type : new int[] { 1, VoxelGeometry.WOOD_SLAB, 7, 8, 9, 10, VoxelGeometry.PALE_PLANK_SLAB,
                VoxelGeometry.THATCH_SLAB }) {
            Mesh mesh = VoxelSelection.outline(type);
            assertEquals(Mesh.Mode.Lines, mesh.getMode());
            FloatBuffer points = mesh.getFloatBuffer(VertexBuffer.Type.Position);
            for (int corner = 0; corner < 4; corner++) {
                float x = corner == 1 || corner == 2 ? VoxelScale.SIZE : 0;
                float z = corner >= 2 ? VoxelScale.SIZE : 0;
                float top = VoxelGeometry.ramp(type) ? VoxelGeometry.rampHeight(type, 0, 0, x, z)
                                                     : VoxelGeometry.height(type);
                assertEquals(top + .004f, points.get((corner + 4) * 3 + 1), .00001f);
            }
        }
    }

    @Test
    void highlightAndCracksFollowEveryShapeAndClearOnRelease() {
        Node scene = new Node("scene");
        VoxelSelection selection = new VoxelSelection(new DesktopAssetManager(true), scene);
        Node root = (Node) scene.getChild("voxel-selection");
        Geometry highlight = (Geometry) root.getChild("highlight-voxel");
        Geometry cracks = (Geometry) root.getChild("cracks-voxel");
        for (int type : new int[] { 1, VoxelGeometry.WOOD_SLAB, 7, 8, 9, 10 }) {
            selection.target(1, 2, 3, type, 0);
            assertEquals(Spatial.CullHint.Inherit, highlight.getLocalCullHint());
            assertEquals(Spatial.CullHint.Always, cracks.getLocalCullHint());
            FloatBuffer points = highlight.getMesh().getFloatBuffer(VertexBuffer.Type.Position);
            for (int corner = 0; corner < 4; corner++) {
                float x = corner == 1 || corner == 2 ? VoxelScale.SIZE : 0;
                float z = corner >= 2 ? VoxelScale.SIZE : 0;
                float top = VoxelGeometry.ramp(type) ? VoxelGeometry.rampHeight(type, 0, 0, x, z)
                                                     : VoxelGeometry.height(type);
                assertEquals(top + .006f, points.get(corner * 3 + 1), .00001f);
            }
            selection.target(1, 2, 3, type, .2f);
            assertEquals(Spatial.CullHint.Inherit, cracks.getLocalCullHint());
            Object early = cracks.getMaterial().getTextureParam("ColorMap").getTextureValue();
            selection.target(1, 2, 3, type, .8f);
            Object late = cracks.getMaterial().getTextureParam("ColorMap").getTextureValue();
            assertNotEquals(early, late);
            selection.target(1, 2, 3, type, 0);
            assertEquals(Spatial.CullHint.Always, cracks.getLocalCullHint());
        }
        selection.hideTarget();
        assertEquals(Spatial.CullHint.Always, highlight.getLocalCullHint());
        selection.cleanup();
    }
}
