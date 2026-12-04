package com.mygame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.texture.image.ColorSpace;
import org.junit.jupiter.api.Test;

class MarketCanopyTest {
    @Test
    void clothNeedsBothRoofSupportsAndACompatibleWorld() {
        MarketCanopy canopy = new MarketCanopy(TestAssets.ASSETS);
        Node root = new Node();
        canopy.attach(root);
        Geometry fabric = (Geometry) root.getChild("market-fabric-awning");
        assertNotNull(fabric.getMesh().getBuffer(VertexBuffer.Type.Tangent));
        assertEquals(ColorSpace.Linear, fabric.getMaterial().getTextureParam("NormalMap").getTextureValue()
                .getImage().getColorSpace());
        canopy.refresh(true, p -> true);
        assertEquals(Spatial.CullHint.Inherit, fabric.getLocalCullHint());
        canopy.refresh(true, p -> p.z < -25);
        assertEquals(Spatial.CullHint.Always, fabric.getLocalCullHint());
        canopy.refresh(false, p -> true);
        assertEquals(Spatial.CullHint.Always, fabric.getLocalCullHint());
        canopy.refresh(true, p -> true);
        assertEquals(Spatial.CullHint.Inherit, fabric.getLocalCullHint());
        canopy.cleanup();
        assertNull(root.getChild("market-fabric-awning"));
    }
}
