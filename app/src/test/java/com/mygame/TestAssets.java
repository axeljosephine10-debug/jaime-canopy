package com.mygame;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.texture.Texture;

/**
 * Share the same immutable texture images across mesh tests, as a running game does.
 */
public final class TestAssets {
    public static final DesktopAssetManager ASSETS = new DesktopAssetManager(true);
    @SuppressWarnings("unused")
    private static final Texture[] FOLIAGE = loadFoliage();

    private TestAssets() {
    }

    private static Texture[] loadFoliage() {
        String[] paths = { "Textures/LeafSet005/color-alpha.png",
                "Textures/LeafSet005/LeafSet005_2K-JPG_NormalGL.jpg",
                "Textures/LeafSet005/LeafSet005_2K-JPG_Roughness.jpg", "Textures/Pachira/color-alpha.png",
                "Textures/Pachira/normal.jpg", "Textures/Pachira/roughness.jpg" };
        Texture[] result = new Texture[paths.length];
        for (int i = 0; i < paths.length; i++) {
            TextureKey key = new TextureKey(paths[i], i < 3);
            key.setGenerateMips(true);
            result[i] = ASSETS.loadTexture(key);
        }
        return result;
    }
}
