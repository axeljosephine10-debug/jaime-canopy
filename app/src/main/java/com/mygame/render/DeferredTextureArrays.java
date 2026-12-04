package com.mygame.render;

import com.jme3.asset.AssetInfo;
import com.jme3.asset.AssetKey;
import com.jme3.asset.AssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.Caps;
import com.jme3.renderer.Renderer;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.TextureArray;
import com.jme3.texture.image.ColorSpace;
import com.jme3.texture.image.ImageRaster;
import com.jme3.util.BufferUtils;
import com.jme3.util.MipMapGenerator;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Loads the prepared 256px color, normal and material-data layers for deferred rendering.
 *
 * Each array owns its generated mip buffers; callers must release the images after the renderer has finished
 * using them.
 */
final class DeferredTextureArrays {
    private static final String DIRECTORY = "DeferredTextures/";
    private final TextureArray color, normal, data;
    private final Map<String, Integer> colorLayers, normalLayers, dataLayers;
    private final Map<String, LayerMatch> colorPixels, normalPixels, dataPixels;
    private final List<SampleSignature> colorSamples, normalSamples, dataSamples;
    private final Map<Image, String> imageFingerprints = new IdentityHashMap<>();
    private final Map<Image, Map<String, LayerMatch>> imageMatches = new IdentityHashMap<>();
    private final Map<String, TextureArray> samplerVariants = new HashMap<>();

    private DeferredTextureArrays(Layers color, Layers normal, Layers data) {
        this.color = color.texture;
        this.normal = normal.texture;
        this.data = data.texture;
        colorLayers = color.indices;
        normalLayers = normal.indices;
        dataLayers = data.indices;
        colorPixels = color.pixels;
        normalPixels = normal.pixels;
        dataPixels = data.pixels;
        colorSamples = color.samples;
        normalSamples = normal.samples;
        dataSamples = data.samples;
    }

    /**
     * Decode the manifest and build arrays. Invoke off the render thread; GPU upload is deferred to
     * rendering.
     *
     * @param assets
     *            asset manager containing the generated layers
     * @param renderer
     *            renderer whose capabilities must include texture arrays
     * @return the prepared arrays
     * @throws IOException
     *             if the manifest or any layer is invalid
     */
    static DeferredTextureArrays load(AssetManager assets, Renderer renderer) throws IOException {
        if (!renderer.getCaps().contains(Caps.TextureArray))
            throw new IOException("Texture arrays are not supported by this renderer");
        AssetInfo manifest = assets.locateAsset(new AssetKey<>(DIRECTORY + "manifest.properties"));
        if (manifest == null) throw new IOException("Deferred texture manifest is missing");
        Properties values = new Properties();
        try (InputStream input = manifest.openStream()) {
            values.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        if (!"256".equals(values.getProperty("size")))
            throw new IOException("Unexpected deferred texture size");
        return new DeferredTextureArrays(loadLayers(assets, values, "color", ColorSpace.sRGB),
                loadLayers(assets, values, "normal", ColorSpace.Linear),
                loadLayers(assets, values, "data", ColorSpace.Linear));
    }

    private static Layers loadLayers(AssetManager assets, Properties values, String role, ColorSpace space)
            throws IOException {
        int count;
        try {
            count = Integer.parseInt(values.getProperty(role + ".count", "0"));
        } catch (NumberFormatException error) {
            throw new IOException("Invalid " + role + " layer count", error);
        }
        if (count < 1 || count > 256) throw new IOException("Invalid " + role + " layer count: " + count);
        List<Image> images = new ArrayList<>(count);
        Map<String, Integer> indices = new HashMap<>();
        Map<String, LayerMatch> pixels = new HashMap<>();
        List<SampleSignature> samples = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String key = role + "." + i;
            String file = values.getProperty(key + ".file");
            String source = values.getProperty(key + ".source");
            if (file == null || source == null || file.contains("..") || indices.put(source, i) != null)
                throw new IOException("Invalid " + role + " layer " + i);
            String rgbaFingerprint = values.getProperty(key + ".rgba");
            String flipped = values.getProperty(key + ".rgbaFlipped");
            if (rgbaFingerprint == null || flipped == null)
                throw new IOException("Missing pixel fingerprint for " + key);
            pixels.putIfAbsent(rgbaFingerprint, new LayerMatch(i, false));
            pixels.putIfAbsent(flipped, new LayerMatch(i, true));
            try {
                int width = Integer.parseInt(values.getProperty(key + ".width"));
                int height = Integer.parseInt(values.getProperty(key + ".height"));
                samples.add(new SampleSignature(width, height,
                        decodeHex(values.getProperty(key + ".samples")), new LayerMatch(i, false)));
                samples.add(new SampleSignature(width, height,
                        decodeHex(values.getProperty(key + ".samplesFlipped")), new LayerMatch(i, true)));
            } catch (IllegalArgumentException | NullPointerException error) {
                throw new IOException("Invalid sample fingerprint for " + key, error);
            }
            TextureKey textureKey = new TextureKey(DIRECTORY + file, false);
            textureKey.setGenerateMips(false);
            Image decoded = assets.loadTexture(textureKey).getImage();
            if (decoded.getWidth() != 256 || decoded.getHeight() != 256 || decoded.getDepth() > 1)
                throw new IOException("Invalid dimensions for " + file);
            Image rgba = new Image(Image.Format.RGBA8, 256, 256, BufferUtils.createByteBuffer(256 * 256 * 4),
                    space);
            ImageRaster sourceRaster = ImageRaster.create(decoded, 0, 0, false);
            ImageRaster outputRaster = ImageRaster.create(rgba, 0, 0, false);
            ColorRGBA pixel = new ColorRGBA();
            for (int y = 0; y < 256; y++) for (int x = 0; x < 256; x++) {
                sourceRaster.getPixel(x, y, pixel);
                outputRaster.setPixel(x, y, pixel);
            }
            MipMapGenerator.generateMipMaps(rgba, true, space == ColorSpace.sRGB);
            images.add(rgba);
        }
        TextureArray texture = new TextureArray(images);
        texture.setMinFilter(Texture.MinFilter.Trilinear);
        texture.setMagFilter(Texture.MagFilter.Bilinear);
        texture.setWrap(Texture.WrapMode.Repeat);
        return new Layers(texture, Collections.unmodifiableMap(indices), Collections.unmodifiableMap(pixels),
                Collections.unmodifiableList(samples));
    }

    TextureArray color() {
        return color;
    }

    TextureArray normal() {
        return normal;
    }

    TextureArray data() {
        return data;
    }

    Map<String, Integer> colorLayers() {
        return colorLayers;
    }

    Map<String, Integer> normalLayers() {
        return normalLayers;
    }

    Map<String, Integer> dataLayers() {
        return dataLayers;
    }

    /**
     * A sampler variant shares the same GPU image and therefore does not duplicate array storage.
     */
    TextureArray withSampler(String role, Texture sampler) {
        TextureArray base = "color".equals(role) ? color : "normal".equals(role) ? normal : data;
        if (sampler == null) return base;
        String key = role + ":" + sampler.getWrap(Texture.WrapAxis.S) + ":"
                + sampler.getWrap(Texture.WrapAxis.T) + ":" + sampler.getMinFilter() + ":"
                + sampler.getMagFilter() + ":" + sampler.getAnisotropicFilter();
        TextureArray variant = samplerVariants.get(key);
        if (variant == null) {
            variant = (TextureArray) base.clone();
            variant.setWrap(Texture.WrapAxis.S, sampler.getWrap(Texture.WrapAxis.S));
            variant.setWrap(Texture.WrapAxis.T, sampler.getWrap(Texture.WrapAxis.T));
            variant.setMinFilter(sampler.getMinFilter());
            variant.setMagFilter(sampler.getMagFilter());
            variant.setAnisotropicFilter(sampler.getAnisotropicFilter());
            samplerVariants.put(key, variant);
        }
        return variant;
    }

    /**
     * Identify embedded textures by decoded pixels, including vertically flipped images.
     */
    LayerMatch matchPixels(Texture texture, String role) {
        Image image = texture.getImage();
        if (image == null || image.getDepth() > 1) return null;
        try {
            Map<String, LayerMatch> matchedRoles = imageMatches.get(image);
            if (matchedRoles != null && matchedRoles.containsKey(role)) return matchedRoles.get(role);
            String fingerprint = imageFingerprints.get(image);
            if (fingerprint == null) {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                int width = image.getWidth(), height = image.getHeight();
                for (int number : new int[] { width, height })
                    for (int shift = 24; shift >= 0; shift -= 8) digest.update((byte) (number >>> shift));
                ImageRaster raster = ImageRaster.create(image, 0, 0, false);
                ColorRGBA pixel = new ColorRGBA();
                for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
                    raster.getPixel(x, y, pixel);
                    digest.update(toByte(pixel.r));
                    digest.update(toByte(pixel.g));
                    digest.update(toByte(pixel.b));
                    digest.update(toByte(pixel.a));
                }
                StringBuilder hex = new StringBuilder(64);
                for (byte b : digest.digest()) hex.append(String.format("%02x", b & 255));
                fingerprint = hex.toString();
                imageFingerprints.put(image, fingerprint);
            }
            Map<String, LayerMatch> lookup = "color"
                    .equals(role) ? colorPixels : "normal".equals(role) ? normalPixels : dataPixels;
            LayerMatch result = lookup.get(fingerprint);
            // Embedded JPEGs receive generic imageN.jpeg names, and different decoders can disagree by
            // a few values. Do not apply approximate matching to arbitrary or dynamically named textures.
            String textureName = texture.getName();
            if (result == null && textureName != null && textureName.matches("(?i)image[0-9]+\\.jpe?g")) {
                List<SampleSignature> candidates = "color"
                        .equals(role) ? colorSamples : "normal".equals(role) ? normalSamples : dataSamples;
                result = approximateMatch(image, candidates);
            }
            if (matchedRoles == null) {
                matchedRoles = new HashMap<>();
                imageMatches.put(image, matchedRoles);
            }
            matchedRoles.put(role, result);
            return result;
        } catch (IllegalArgumentException | UnsupportedOperationException | NoSuchAlgorithmException error) {
            return null;
        }
    }

    /**
     * Compare sparse samples when JPEG decoders differ slightly; reject ambiguous candidates.
     */
    private static LayerMatch approximateMatch(Image image, List<SampleSignature> candidates) {
        int width = image.getWidth(), height = image.getHeight();
        ImageRaster raster = ImageRaster.create(image, 0, 0, false);
        byte[] actual = new byte[8 * 8 * 4];
        ColorRGBA pixel = new ColorRGBA();
        int position = 0;
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) {
            raster.getPixel((2 * x + 1) * width / 16, (2 * y + 1) * height / 16, pixel);
            actual[position++] = toByte(pixel.r);
            actual[position++] = toByte(pixel.g);
            actual[position++] = toByte(pixel.b);
            actual[position++] = toByte(pixel.a);
        }
        int best = Integer.MAX_VALUE, second = Integer.MAX_VALUE;
        LayerMatch result = null;
        for (SampleSignature candidate : candidates) {
            if (candidate.width != width || candidate.height != height) continue;
            int error = 0;
            for (int i = 0; i < actual.length; i++)
                error += Math.abs((actual[i] & 255) - (candidate.samples[i] & 255));
            if (error < best) {
                if (result == null || result.index != candidate.match.index) second = best;
                best = error;
                result = candidate.match;
            } else
                if (result != null && result.index != candidate.match.index && error < second) second = error;
        }
        // Mean error at most two levels per channel; require a clear gap from another layer.
        return best <= actual.length * 2 && second - best > actual.length / 4 ? result : null;
    }

    private static byte[] decodeHex(String value) {
        if (value == null || value.length() != 8 * 8 * 4 * 2) throw new IllegalArgumentException();
        byte[] result = new byte[value.length() / 2];
        for (int i = 0; i < result.length; i++) {
            int high = Character.digit(value.charAt(i * 2), 16);
            int low = Character.digit(value.charAt(i * 2 + 1), 16);
            if (high < 0 || low < 0) throw new IllegalArgumentException();
            result[i] = (byte) ((high << 4) | low);
        }
        return result;
    }

    private static byte toByte(float value) {
        return (byte) Math.round(Math.max(0f, Math.min(1f, value)) * 255f);
    }

    /**
     * Release GPU resources after detaching all materials using these arrays.
     */
    void dispose() {
        color.getImage().dispose();
        normal.getImage().dispose();
        data.getImage().dispose();
        imageFingerprints.clear();
        imageMatches.clear();
        samplerVariants.clear();
    }

    private static final class Layers {
        final TextureArray texture;
        final Map<String, Integer> indices;
        final Map<String, LayerMatch> pixels;
        final List<SampleSignature> samples;

        Layers(TextureArray texture, Map<String, Integer> indices, Map<String, LayerMatch> pixels,
                List<SampleSignature> samples) {
            this.texture = texture;
            this.indices = indices;
            this.pixels = pixels;
            this.samples = samples;
        }
    }

    private static final class SampleSignature {
        final int width, height;
        final byte[] samples;
        final LayerMatch match;

        SampleSignature(int width, int height, byte[] samples, LayerMatch match) {
            this.width = width;
            this.height = height;
            this.samples = samples;
            this.match = match;
        }
    }

    static final class LayerMatch {
        final int index;
        final boolean flip;

        LayerMatch(int index, boolean flip) {
            this.index = index;
            this.flip = flip;
        }
    }
}
