#import "Common/ShaderLib/HSVUtils.glsllib"

uniform sampler2DArray m_ColorArray;
uniform sampler2DArray m_NormalArray;
uniform sampler2DArray m_DataArray;
uniform int m_BaseLayer;
uniform int m_NormalLayer;
uniform int m_MetallicRoughnessLayer;
uniform int m_RoughnessLayer;
uniform int m_MetallicLayer;
uniform int m_OcclusionLayer;
uniform int m_EmissiveLayer;
uniform bool m_BaseFlip;
uniform bool m_NormalFlip;
uniform bool m_MetallicRoughnessFlip;
uniform bool m_RoughnessFlip;
uniform bool m_MetallicFlip;
uniform bool m_OcclusionFlip;
uniform bool m_EmissiveFlip;
uniform vec4 m_BaseColor;
uniform vec4 m_Emissive;
uniform float m_EmissivePower;
uniform float m_EmissiveIntensity;
uniform float m_Metallic;
uniform float m_Roughness;
uniform float m_NormalScale;
uniform float m_NormalType;
uniform float m_OcclusionStrength;
uniform float m_AlphaDiscardThreshold;
uniform bool m_PackedOcclusion;
uniform bool m_Unlit;
uniform bool m_ReceivesShadows;
#ifdef HSV_OFFSET
uniform vec3 m_HSVOffset;
#endif
in vec2 texCoord;
in vec3 worldNormal;
in vec4 worldTangent;
in vec4 vertexColor;
out vec4 outFragData[3];

vec2 layerUv(bool flipY) {
    return flipY ? vec2(texCoord.x, 1.0 - texCoord.y) : texCoord;
}

void main() {
    vec4 base = m_BaseColor * vertexColor;
    if (m_BaseLayer >= 0) base *= texture(m_ColorArray, vec3(layerUv(m_BaseFlip), float(m_BaseLayer)));
    if (base.a < m_AlphaDiscardThreshold) discard;
    // Negative roughness marks an unlit surface in the floating-point G-buffer.
    if (m_Unlit) {
        outFragData[0] = vec4(0.0, 0.0, 0.0, 1.0);
        outFragData[1] = vec4(0.0, 0.0, 1.0, m_ReceivesShadows ? -1.0 : -1.25);
        outFragData[2] = vec4(base.rgb, 0.0);
        return;
    }
    #ifdef HSV_OFFSET
        base.rgb = alterColorWithHsvOffset(base.rgb, m_HSVOffset);
    #endif
    float roughness = m_Roughness;
    float metallic = m_Metallic;
    float occlusion = 1.0;
    if (m_MetallicRoughnessLayer >= 0) {
        vec3 packedData = texture(m_DataArray, vec3(layerUv(m_MetallicRoughnessFlip), float(m_MetallicRoughnessLayer))).rgb;
        roughness *= packedData.g;
        metallic *= packedData.b;
        if (m_PackedOcclusion) occlusion = packedData.r;
    } else {
        if (m_RoughnessLayer >= 0) roughness *= texture(m_DataArray, vec3(layerUv(m_RoughnessFlip), float(m_RoughnessLayer))).r;
        if (m_MetallicLayer >= 0) metallic *= texture(m_DataArray, vec3(layerUv(m_MetallicFlip), float(m_MetallicLayer))).r;
    }
    if (m_OcclusionLayer >= 0) occlusion = texture(m_DataArray, vec3(layerUv(m_OcclusionFlip), float(m_OcclusionLayer))).r;
    occlusion = clamp(mix(1.0, occlusion, m_OcclusionStrength), 0.0, 1.0);
    vec3 normal = normalize(worldNormal);
    vec3 tangent = worldTangent.xyz - normal * dot(worldTangent.xyz, normal);
    if (m_NormalLayer >= 0 && dot(tangent, tangent) > 1e-8 && abs(worldTangent.w) > 0.5) {
        tangent = normalize(tangent);
        vec3 bitangent = normalize(cross(normal, tangent)) * worldTangent.w;
        vec3 mapNormal = texture(m_NormalArray, vec3(layerUv(m_NormalFlip), float(m_NormalLayer))).xyz * 2.0 - 1.0;
        mapNormal.xy *= vec2(m_NormalScale, m_NormalScale * m_NormalType);
        normal = normalize(mat3(tangent, bitangent, normal) * normalize(mapNormal));
    }
    vec4 emissive = m_Emissive;
    if (m_EmissiveLayer >= 0) emissive *= texture(m_ColorArray, vec3(layerUv(m_EmissiveFlip), float(m_EmissiveLayer)));
    vec3 emission = emissive.rgb * pow(max(emissive.a, 0.0), m_EmissivePower) * m_EmissiveIntensity;
    outFragData[0] = vec4(base.rgb, occlusion);
    float storedRoughness = clamp(roughness, 0.0001, 1.0);
    // Negative values below -2 encode the receiver flag without another G-buffer attachment.
    outFragData[1] = vec4(normal, m_ReceivesShadows ? storedRoughness : -2.0 - storedRoughness);
    outFragData[2] = vec4(emission, clamp(metallic, 0.0, 1.0));
}
