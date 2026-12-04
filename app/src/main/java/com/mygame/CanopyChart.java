package com.mygame;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.shape.Quad;

/**
 * A lightweight schematic of original landmarks, not a live map of editable voxels.
 */
final class CanopyChart {
    private static final float WIDTH = 580f, HEIGHT = 460f, CENTER_X = 290f, CENTER_Y = 238f;
    private static final float PIXELS_PER_METRE = 1.75f, LIMIT = 98f;
    private final Node root = new Node("canopy-chart");
    private final Node expanded = new Node("expanded-landmarks");
    private final Node observatory = new Node("observatory-landmark");
    private final Node market = new Node("market-landmark");
    private final Geometry player;
    private final BitmapText outside, closeHint;
    private final BitmapFont font;
    private final AssetManager assets;
    private boolean visible;

    CanopyChart(AssetManager assets, Node parent) {
        this.assets = assets;
        font = assets.loadFont("Interface/Fonts/Default.fnt");
        parent.attachChild(root);
        root.setCullHint(Spatial.CullHint.Always);
        rectangle(root, "chart-backdrop", 0, 0, WIDTH, HEIGHT, new ColorRGBA(.026f, .046f, .034f, .96f));
        rectangle(root, "chart-border-top", 0, HEIGHT - 3, WIDTH, 3, new ColorRGBA(.63f, .48f, .22f, 1));
        rectangle(root, "chart-map", 104, 51, 372, 350, new ColorRGBA(.065f, .105f, .070f, 1));
        text(root, "CANOPY  /  FIELD CHART", 24, 437, 22, new ColorRGBA(1f, .82f, .4f, 1));
        text(root, "ORIGINAL LANDMARKS - EDITS AND ROUTES NOT SHOWN", 24, 409, 12, ColorRGBA.White);
        text(root, "+Z", CENTER_X - 9, 395, 13, ColorRGBA.White);
        text(root, "+X", 464, CENTER_Y + 5, 13, ColorRGBA.White);
        for (int i = -3; i <= 3; i++) {
            float offset = i * 25 * PIXELS_PER_METRE;
            rectangle(root, "chart-grid", CENTER_X + offset, 66, 1, 330, new ColorRGBA(.13f, .19f, .12f, 1));
            rectangle(root, "chart-grid", 116, CENTER_Y + offset, 348, 1, new ColorRGBA(.13f, .19f, .12f, 1));
        }
        mark(root, 0, 0, "CENTRAL TREE", 9, 18);
        mark(root, 30.5f, 0, "EAST HOUSE", 8, -4);
        mark(root, -16.5f, -24, "WEST HOUSE", -88, -3);
        mark(root, 8.5f, 24, "NORTH HOUSE", -42, 19);
        mark(root, 56.5f, 25, "CANOPY HOUSE", 7, 4);
        root.attachChild(market);
        mark(market, 9, -24, "MARKET", 8, -5);
        root.attachChild(expanded);
        mark(expanded, 83, 0, "WORKSHOP", 8, 16);
        mark(expanded, 10, 74, "SANCTUARY", 8, 13);
        root.attachChild(observatory);
        mark(observatory, -63, 0, "OBSERVATORY", -52, 18);
        Mesh arrow = new Mesh();
        arrow.setBuffer(VertexBuffer.Type.Position, 3, new float[] { 0, 8, 0, -5, -6, 0, 5, -6, 0 });
        arrow.setBuffer(VertexBuffer.Type.Index, 3, new short[] { 0, 1, 2 });
        arrow.updateBound();
        player = new Geometry("chart-player", arrow);
        player.setMaterial(material(new ColorRGBA(1f, .83f, .31f, 1)));
        root.attachChild(player);
        outside = text(root, "", 24, 32, 13, new ColorRGBA(1f, .83f, .31f, 1));
        closeHint = text(root, "F2  CLOSE", 392, 32, 13, ColorRGBA.White);
    }

    void setVisible(boolean visible) {
        this.visible = visible;
        root.setCullHint(visible ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
    }

    boolean isVisible() {
        return visible;
    }

    void update(float width, float height, float hudScale, int version, Vector3f position, Vector3f direction,
            boolean gamepad) {
        if (!visible) return;
        float scale = Math.min(1f / hudScale, Math.min((width - 16f) / WIDTH, (height - 16f) / HEIGHT));
        scale = Math.max(.1f, scale);
        root.setLocalScale(scale);
        root.setLocalTranslation((width - WIDTH * scale) * .5f, (height - HEIGHT * scale) * .5f, 15);
        closeHint.setText(gamepad ? "DPAD UP  CLOSE" : "F2  CLOSE");
        expanded.setCullHint(version >= 10 ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        market.setCullHint(version >= 6 ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        observatory.setCullHint(version >= 11 ? Spatial.CullHint.Inherit : Spatial.CullHint.Always);
        float x = Math.max(-LIMIT, Math.min(LIMIT, position.x));
        float z = Math.max(-LIMIT, Math.min(LIMIT, position.z));
        player.setLocalTranslation(CENTER_X + x * PIXELS_PER_METRE, CENTER_Y + z * PIXELS_PER_METRE, 3);
        if (direction.x * direction.x + direction.z * direction.z > .0001f)
            player.setLocalRotation(new com.jme3.math.Quaternion()
                    .fromAngleAxis((float) -Math.atan2(direction.x, direction.z), Vector3f.UNIT_Z));
        outside.setText(
                Math.abs(position.x) > LIMIT || Math.abs(position.z) > LIMIT ? "YOU ARE BEYOND THE CHART"
                                                                             : "GOLD ARROW: YOU");
    }

    private void mark(Node parent, float x, float z, String label, float dx, float dy) {
        float px = CENTER_X + x * PIXELS_PER_METRE, py = CENTER_Y + z * PIXELS_PER_METRE;
        rectangle(parent, "chart-landmark", px - 3, py - 3, 6, 6, new ColorRGBA(.63f, .8f, .44f, 1));
        text(parent, label, px + dx, py + dy, 12, new ColorRGBA(.89f, .93f, .75f, 1));
    }

    private BitmapText text(Node parent, String value, float x, float y, float size, ColorRGBA color) {
        BitmapText result = new BitmapText(font);
        result.setText(value);
        result.setSize(size);
        result.setColor(color);
        result.setLocalTranslation(x, y, 2);
        parent.attachChild(result);
        return result;
    }

    private void rectangle(Node parent, String name, float x, float y, float w, float h, ColorRGBA color) {
        Geometry shape = new Geometry(name, new Quad(w, h));
        shape.setMaterial(material(color));
        shape.setLocalTranslation(x, y, name.equals("chart-backdrop") ? 0 : 1);
        parent.attachChild(shape);
    }

    private Material material(ColorRGBA color) {
        Material result = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        result.setColor("Color", color);
        if (color.a < 1f) result.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        return result;
    }
}
