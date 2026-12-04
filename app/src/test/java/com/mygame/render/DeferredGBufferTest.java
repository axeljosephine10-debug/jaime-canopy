package com.mygame.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.renderer.Caps;
import com.jme3.renderer.Limits;
import com.jme3.renderer.Renderer;
import com.jme3.texture.FrameBuffer;
import java.lang.reflect.Proxy;
import java.util.EnumMap;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;

/**
 * Exercises capability fallback and size-dependent attachment ownership without a GPU.
 */
class DeferredGBufferTest {
    private static Renderer renderer(EnumSet<Caps> caps, int attachments) {
        EnumMap<Limits, Integer> limits = new EnumMap<>(Limits.class);
        limits.put(Limits.FrameBufferMrtAttachments, attachments);
        return (Renderer) Proxy.newProxyInstance(Renderer.class.getClassLoader(),
                new Class<?>[] { Renderer.class }, (proxy, method, args) -> {
                    if ("getCaps".equals(method.getName())) return caps;
                    if ("getLimits".equals(method.getName())) return limits;
                    return null;
                });
    }

    private static EnumSet<Caps> required() {
        return EnumSet.of(Caps.FrameBufferMRT, Caps.TextureArray, Caps.GLSL150, Caps.DepthTexture,
                Caps.Depth24, Caps.FrameBufferBlit, Caps.HalfFloatColorBufferRGBA);
    }

    @Test
    void requiresDepthBlittingAndThreeColorAttachments() {
        EnumSet<Caps> caps = required();
        assertTrue(DeferredGBuffer.supported(renderer(caps, 3)));
        assertFalse(DeferredGBuffer.supported(renderer(caps, 2)));
        caps.remove(Caps.FrameBufferBlit);
        assertFalse(DeferredGBuffer.supported(renderer(caps, 3)));
    }

    @Test
    void reusesMatchingSizeAndRecreatesAllTargetsOnResize() {
        Renderer renderer = renderer(required(), 3);
        DeferredGBuffer buffer = new DeferredGBuffer();
        try {
            buffer.resize(renderer, 640, 360);
            FrameBuffer first = buffer.frameBuffer();
            assertEquals(3, first.getNumColorTargets());
            assertTrue(first.isMultiTarget());
            buffer.resize(renderer, 640, 360);
            assertSame(first, buffer.frameBuffer());
            buffer.resize(renderer, 1280, 720);
            assertNotSame(first, buffer.frameBuffer());
            assertEquals(1280, buffer.depth().getImage().getWidth());
            assertEquals(720, buffer.depth().getImage().getHeight());
        } finally {
            buffer.dispose();
        }
    }
}
