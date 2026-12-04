package com.mygame.render;

import com.jme3.renderer.Caps;
import com.jme3.renderer.Limits;
import com.jme3.renderer.Renderer;
import com.jme3.texture.FrameBuffer;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;

/**
 * Owns the multiple render targets used by the planned opaque deferred geometry pass.
 *
 * The attachment layout is linear base color and occlusion, world normal and roughness, emissive radiance and
 * metallic, plus a sampled depth texture. Transparent geometry and the sky require separate passes.
 */
final class DeferredGBuffer {
    private FrameBuffer frameBuffer;
    private Texture2D baseOcclusion, normalRoughness, emissiveMetallic, depth;
    private int width, height;

    /**
     * Whether this renderer exposes the capabilities needed for the planned G-buffer.
     */
    static boolean supported(Renderer renderer) {
        Integer attachments = renderer.getLimits().get(Limits.FrameBufferMrtAttachments);
        return renderer.getCaps().contains(Caps.FrameBufferMRT)
                && renderer.getCaps().contains(Caps.TextureArray) && renderer.getCaps().contains(Caps.GLSL150)
                && renderer.getCaps().contains(Caps.DepthTexture) && renderer.getCaps().contains(Caps.Depth24)
                && renderer.getCaps().contains(Caps.FrameBufferBlit)
                && renderer.getCaps().contains(Caps.HalfFloatColorBufferRGBA) && attachments != null
                && attachments >= 3;
    }

    /**
     * Recreate size-dependent targets on the render thread; unchanged dimensions reuse existing targets.
     */
    void resize(Renderer renderer, int newWidth, int newHeight) {
        if (!supported(renderer)) throw new IllegalStateException("Deferred rendering capabilities missing");
        if (newWidth <= 0 || newHeight <= 0) throw new IllegalArgumentException("Invalid G-buffer size");
        if (frameBuffer != null && width == newWidth && height == newHeight) return;
        dispose();
        width = newWidth;
        height = newHeight;
        baseOcclusion = target(width, height, Image.Format.RGBA8);
        normalRoughness = target(width, height, Image.Format.RGBA16F);
        emissiveMetallic = target(width, height, Image.Format.RGBA16F);
        depth = target(width, height, Image.Format.Depth24);
        frameBuffer = new FrameBuffer(width, height, 1);
        frameBuffer.setName("custom-gbuffer");
        frameBuffer.addColorTarget(FrameBuffer.FrameBufferTarget.newTarget(baseOcclusion));
        frameBuffer.addColorTarget(FrameBuffer.FrameBufferTarget.newTarget(normalRoughness));
        frameBuffer.addColorTarget(FrameBuffer.FrameBufferTarget.newTarget(emissiveMetallic));
        frameBuffer.setDepthTarget(FrameBuffer.FrameBufferTarget.newTarget(depth));
        frameBuffer.setMultiTarget(true);
    }

    private static Texture2D target(int width, int height, Image.Format format) {
        Texture2D texture = new Texture2D(width, height, format);
        texture.setMinFilter(Texture.MinFilter.NearestNoMipMaps);
        texture.setMagFilter(Texture.MagFilter.Nearest);
        texture.setWrap(Texture.WrapMode.EdgeClamp);
        return texture;
    }

    FrameBuffer frameBuffer() {
        return frameBuffer;
    }

    Texture2D baseOcclusion() {
        return baseOcclusion;
    }

    Texture2D normalRoughness() {
        return normalRoughness;
    }

    Texture2D emissiveMetallic() {
        return emissiveMetallic;
    }

    Texture2D depth() {
        return depth;
    }

    /**
     * Dispose framebuffer and attachment images when replaced or no longer in use.
     */
    void dispose() {
        if (frameBuffer != null) frameBuffer.dispose();
        if (baseOcclusion != null) baseOcclusion.getImage().dispose();
        if (normalRoughness != null) normalRoughness.getImage().dispose();
        if (emissiveMetallic != null) emissiveMetallic.getImage().dispose();
        if (depth != null) depth.getImage().dispose();
        frameBuffer = null;
        baseOcclusion = normalRoughness = emissiveMetallic = depth = null;
        width = height = 0;
    }
}
