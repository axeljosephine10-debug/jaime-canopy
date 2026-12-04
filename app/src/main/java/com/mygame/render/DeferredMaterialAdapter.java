package com.mygame.render;

import com.jme3.asset.AssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.material.MatParam;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.texture.Texture;
import java.util.HashMap;
import java.util.Map;

/**
 * Builds snapshots of supported opaque PBR and unlit materials for the deferred geometry pass. Unknown
 * texture identities and unsupported material options are reported to the caller.
 */
final class DeferredMaterialAdapter {
    private static final String PBR = "Common/MatDefs/Light/PBRLighting.j3md";
    private static final String UNSHADED = "Common/MatDefs/Misc/Unshaded.j3md";
    private static final String GEOMETRY = "MatDefs/CustomDeferredGeometry.j3md";
    private static final String[] UNSUPPORTED = { "UseSpecGloss", "ParallaxMap", "LightMap",
            "SunLightExposureMap", "UseVertexColorsAsSunIntensity", "StaticSunIntensity", "UseFog" };
    private final AssetManager assets;
    private final DeferredTextureArrays arrays;

    DeferredMaterialAdapter(AssetManager assets, DeferredTextureArrays arrays) {
        this.assets = assets;
        this.arrays = arrays;
    }

    /**
     * Convert supported material parameters. A null result identifies an unsupported opaque material.
     * Snapshot materials must be refreshed whenever their original parameters or animation change.
     */
    Material convert(Material source) {
        if (UNSHADED.equals(source.getMaterialDef().getAssetName())) return convertUnlit(source);
        if (!PBR.equals(source.getMaterialDef().getAssetName())
                || source.getAdditionalRenderState().getBlendMode() != RenderState.BlendMode.Off)
            return null;
        for (String name : UNSUPPORTED) {
            Object value = value(source, name);
            if (value != null && !Boolean.FALSE.equals(value)) return null;
        }
        Material result = new Material(assets, GEOMETRY);
        Map<String, Texture> samplers = new HashMap<>();
        if (!layer(source, result, "BaseColorMap", "BaseLayer", arrays.colorLayers(), samplers)
                || !layer(source, result, "NormalMap", "NormalLayer", arrays.normalLayers(), samplers)
                || !layer(source, result, "MetallicRoughnessMap", "MetallicRoughnessLayer",
                        arrays.dataLayers(), samplers)
                || !layer(source, result, "RoughnessMap", "RoughnessLayer", arrays.dataLayers(), samplers)
                || !layer(source, result, "MetallicMap", "MetallicLayer", arrays.dataLayers(), samplers)
                || !layer(source, result, "LightMap", "OcclusionLayer", arrays.dataLayers(), samplers)
                || !layer(source, result, "EmissiveMap", "EmissiveLayer", arrays.colorLayers(), samplers))
            return null;
        result.setTexture("ColorArray", arrays.withSampler("color", samplers.get("color")));
        result.setTexture("NormalArray", arrays.withSampler("normal", samplers.get("normal")));
        result.setTexture("DataArray", arrays.withSampler("data", samplers.get("data")));
        String[] matching = { "BaseColor", "Emissive", "EmissivePower", "EmissiveIntensity", "Metallic",
                "Roughness", "NormalScale", "NormalType", "AlphaDiscardThreshold", "UseVertexColor",
                "HSVOffset", "NumberOfBones", "BoneMatrices", "MorphWeights", "NumberOfMorphTargets",
                "NumberOfTargetsBuffers", "UseInstancing" };
        for (String name : matching) copy(source, result, name, name);
        // jME uses an emissive texture directly when no emissive color was specified.
        if (value(source, "EmissiveMap") != null && value(source, "Emissive") == null)
            result.setColor("Emissive", ColorRGBA.White);
        copy(source, result, "AoStrength", "OcclusionStrength");
        copy(source, result, "AoPackedInMRMap", "PackedOcclusion");
        result.getAdditionalRenderState()
                .setFaceCullMode(source.getAdditionalRenderState().getFaceCullMode());
        return result;
    }

    /**
     * Converts plain unshaded opaque geometry into an emissive G-buffer surface. Textured or blended variants
     * remain unsupported until their sampling behavior is mapped.
     */
    private Material convertUnlit(Material source) {
        if (source.getAdditionalRenderState().getBlendMode() != RenderState.BlendMode.Off
                || value(source, "ColorMap") != null || value(source, "GlowMap") != null)
            return null;
        Material result = new Material(assets, GEOMETRY);
        result.setTexture("ColorArray", arrays.color());
        result.setTexture("NormalArray", arrays.normal());
        result.setTexture("DataArray", arrays.data());
        result.setBoolean("Unlit", true);
        copy(source, result, "Color", "BaseColor");
        copy(source, result, "VertexColor", "UseVertexColor");
        copy(source, result, "NumberOfBones", "NumberOfBones");
        copy(source, result, "BoneMatrices", "BoneMatrices");
        copy(source, result, "MorphWeights", "MorphWeights");
        copy(source, result, "NumberOfMorphTargets", "NumberOfMorphTargets");
        copy(source, result, "NumberOfTargetsBuffers", "NumberOfTargetsBuffers");
        copy(source, result, "UseInstancing", "UseInstancing");
        result.getAdditionalRenderState()
                .setFaceCullMode(source.getAdditionalRenderState().getFaceCullMode());
        result.getAdditionalRenderState().setLineWidth(source.getAdditionalRenderState().getLineWidth());
        return result;
    }

    private boolean layer(Material source, Material target, String input, String output,
            Map<String, Integer> layers, Map<String, Texture> samplers) {
        Object parameter = value(source, input);
        if (parameter == null) return true;
        Texture texture = (Texture) parameter;
        String role = layers == arrays.colorLayers() ? "color"
                                                     : layers == arrays.normalLayers() ? "normal" : "data";
        if (!supportedWrap(texture.getWrap(Texture.WrapAxis.S))
                || !supportedWrap(texture.getWrap(Texture.WrapAxis.T)))
            return false;
        Texture previous = samplers.putIfAbsent(role, texture);
        if (previous != null && !sameSampler(previous, texture)) return false;
        Integer index = texture.getKey() == null ? null : layers.get(texture.getKey().getName());
        boolean flip;
        if (index != null && texture.getKey() instanceof TextureKey) {
            flip = ((TextureKey) texture.getKey()).isFlipY();
        } else {
            DeferredTextureArrays.LayerMatch match = arrays.matchPixels(texture, role);
            if (match == null) return false;
            index = match.index;
            flip = match.flip;
        }
        target.setInt(output, index);
        target.setBoolean(output.substring(0, output.length() - "Layer".length()) + "Flip", flip);
        return true;
    }

    private static boolean supportedWrap(Texture.WrapMode mode) {
        return mode == Texture.WrapMode.Repeat || mode == Texture.WrapMode.EdgeClamp
                || mode == Texture.WrapMode.MirroredRepeat;
    }

    private static boolean sameSampler(Texture first, Texture second) {
        return first.getWrap(Texture.WrapAxis.S) == second.getWrap(Texture.WrapAxis.S)
                && first.getWrap(Texture.WrapAxis.T) == second.getWrap(Texture.WrapAxis.T)
                && first.getMinFilter() == second.getMinFilter()
                && first.getMagFilter() == second.getMagFilter()
                && first.getAnisotropicFilter() == second.getAnisotropicFilter();
    }

    private static Object value(Material material, String name) {
        MatParam parameter = material.getParam(name);
        return parameter == null ? null : parameter.getValue();
    }

    private static void copy(Material source, Material target, String from, String to) {
        MatParam parameter = source.getParam(from);
        if (parameter != null && parameter.getValue() != null) target.setParam(to,
                target.getMaterialDef().getMaterialParam(to).getVarType(), parameter.getValue());
    }
}
