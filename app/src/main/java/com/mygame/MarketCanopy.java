package com.mygame;

import com.jme3.asset.AssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.texture.Texture;
import com.jme3.texture.image.ColorSpace;
import java.util.function.Predicate;

/**
 * A non-interactive textile awning supported by the market's editable roof.
 */
final class MarketCanopy {
    private static final Vector3f FIRST_SUPPORT = new Vector3f(4.75f, 18.75f, -28.25f);
    private static final Vector3f SECOND_SUPPORT = new Vector3f(4.75f, 18.75f, -19.25f);
    private final Geometry fabric;

    /**
     * Build the detached mesh and material, suitable for background asset loading.
     */
    MarketCanopy(AssetManager assets) {
        Material material = new Material(assets, "Common/MatDefs/Light/PBRLighting.j3md");
        material.setTexture("BaseColorMap", texture(assets, "color.jpg", false));
        material.setTexture("NormalMap", texture(assets, "normal.jpg", true));
        material.setTexture("RoughnessMap", texture(assets, "roughness.jpg", true));
        material.setColor("BaseColor", ColorRGBA.White);
        material.setFloat("Metallic", 0);
        material.setFloat("Roughness", .9f);
        material.setFloat("NormalType", 1);
        material.setFloat("NormalScale", .6f);
        material.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
        fabric = new Geometry("market-fabric-awning", mesh());
        fabric.setMaterial(material);
        fabric.setShadowMode(RenderQueue.ShadowMode.Receive);
        fabric.setCullHint(Spatial.CullHint.Always);
    }

    private static Texture texture(AssetManager assets, String name, boolean linear) {
        TextureKey key = new TextureKey("Textures/MarketFabric/" + name, true);
        key.setGenerateMips(true);
        Texture texture = assets.loadTexture(key);
        texture.setWrap(Texture.WrapMode.Repeat);
        texture.setMinFilter(Texture.MinFilter.Trilinear);
        texture.setMagFilter(Texture.MagFilter.Bilinear);
        if (linear) texture.getImage().setColorSpace(ColorSpace.Linear);
        return texture;
    }

    private static Mesh mesh() {
        int columns = 32, rows = 4, surfaceCount = (columns + 1) * (rows + 1);
        int count = surfaceCount + (columns + 1) * 2;
        float[] position = new float[count * 3], normal = new float[count * 3], uv = new float[count * 2],
                tangent = new float[count * 4];
        int[] index = new int[columns * (rows + 1) * 6];
        for (int row = 0; row <= rows; row++) for (int col = 0; col <= columns; col++) {
            float u = row / (float) rows, v = col / (float) columns;
            float z = -28.25f + 9f * v;
            float bend = FastMath.sin(FastMath.PI * u);
            float dydu = -.5f - .06f * FastMath.PI * FastMath.cos(FastMath.PI * u) * FastMath.cos(z * 2f);
            float dydz = .12f * bend * FastMath.sin(z * 2f);
            Vector3f n = new Vector3f(dydu / 1.6f, 1, -dydz).normalizeLocal();
            Vector3f t = new Vector3f(-1.6f, dydu, 0).normalizeLocal();
            int i = row * (columns + 1) + col;
            position[i * 3] = 4.5f - 1.6f * u;
            position[i * 3 + 1] = 18.7f - .5f * u - .06f * bend * FastMath.cos(z * 2f);
            position[i * 3 + 2] = z;
            normal[i * 3] = n.x;
            normal[i * 3 + 1] = n.y;
            normal[i * 3 + 2] = n.z;
            tangent[i * 4] = t.x;
            tangent[i * 4 + 1] = t.y;
            tangent[i * 4 + 2] = t.z;
            tangent[i * 4 + 3] = 1;
            uv[i * 2] = u * 2f;
            uv[i * 2 + 1] = v * 10f;
        }
        // A short hanging valance makes the awning visible from the path below.
        for (int row = 0; row < 2; row++) for (int col = 0; col <= columns; col++) {
            float v = col / (float) columns;
            float z = -28.25f + 9f * v;
            int i = surfaceCount + row * (columns + 1) + col;
            position[i * 3] = 2.9f;
            position[i * 3 + 1] = 18.2f - row * (.42f + .06f * FastMath.sin(v * FastMath.TWO_PI * 5));
            position[i * 3 + 2] = z;
            normal[i * 3] = -1;
            tangent[i * 4 + 1] = -1;
            tangent[i * 4 + 3] = 1;
            uv[i * 2] = row * .5f;
            uv[i * 2 + 1] = v * 10f;
        }
        int at = 0;
        for (int row = 0; row < rows; row++) for (int col = 0; col < columns; col++) {
            int a = row * (columns + 1) + col, b = a + columns + 1;
            index[at++] = a;
            index[at++] = b;
            index[at++] = a + 1;
            index[at++] = b;
            index[at++] = b + 1;
            index[at++] = a + 1;
        }
        for (int col = 0; col < columns; col++) {
            int a = surfaceCount + col, b = a + columns + 1;
            index[at++] = a;
            index[at++] = b;
            index[at++] = a + 1;
            index[at++] = b;
            index[at++] = b + 1;
            index[at++] = a + 1;
        }
        Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, position);
        mesh.setBuffer(VertexBuffer.Type.Normal, 3, normal);
        mesh.setBuffer(VertexBuffer.Type.Tangent, 4, tangent);
        mesh.setBuffer(VertexBuffer.Type.TexCoord, 2, uv);
        mesh.setBuffer(VertexBuffer.Type.Index, 3, index);
        mesh.updateBound();
        return mesh;
    }

    void attach(Node parent) {
        parent.attachChild(fabric);
    }

    void refresh(boolean marketEnabled, Predicate<Vector3f> support) {
        fabric.setCullHint(marketEnabled && support.test(FIRST_SUPPORT)
                && support.test(SECOND_SUPPORT) ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    void cleanup() {
        fabric.removeFromParent();
    }
}
