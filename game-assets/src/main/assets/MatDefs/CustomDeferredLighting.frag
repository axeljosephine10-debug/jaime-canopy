#import "Common/ShaderLib/GLSLCompat.glsllib"

// The engine's PBR utility reads these globals when constructing a surface.
vec3 wPosition;
vec3 wNormal;
#define ENABLE_PBRLightingUtils_computeDirectLightContribution 1
#define ENABLE_PBRLightingUtils_computeProbesContribution 1
#import "Common/ShaderLib/module/pbrlighting/PBRLightingUtils.glsllib"

uniform sampler2D m_BaseOcclusion;
uniform sampler2D m_NormalRoughness;
uniform sampler2D m_EmissiveMetallic;
uniform sampler2D m_SceneDepth;
uniform mat4 m_InverseViewProjection;
uniform vec3 m_EyePosition;
uniform vec4 g_LightData[NB_LIGHTS];
uniform int g_LightCount;
uniform bool g_IsFirstLightPass;
varying vec2 screenUv;

#ifdef DIRECTIONAL_SHADOWS
    #ifdef SHADOW_HARDWARE
        uniform sampler2DShadow m_DirectionalShadow0;
    #else
        uniform sampler2D m_DirectionalShadow0;
    #endif
    uniform mat4 m_DirectionalShadowMatrix0;
    uniform float m_DirectionalShadowIntensity;

    #ifndef SHADOW_HARDWARE
        // Match bilinear percentage-closer filtering when hardware depth comparison is unavailable.
        float softwareBilinearShadow(sampler2D shadowMap, vec3 coordinates) {
            vec2 size = vec2(textureSize(shadowMap, 0));
            vec2 texel = coordinates.xy * size - vec2(0.5);
            vec2 base = floor(texel);
            vec2 weight = fract(texel);
            float a = step(coordinates.z, texture(shadowMap, (base + vec2(0.5, 0.5)) / size).r);
            float b = step(coordinates.z, texture(shadowMap, (base + vec2(1.5, 0.5)) / size).r);
            float c = step(coordinates.z, texture(shadowMap, (base + vec2(0.5, 1.5)) / size).r);
            float d = step(coordinates.z, texture(shadowMap, (base + vec2(1.5, 1.5)) / size).r);
            return mix(mix(a, b, weight.x), mix(c, d, weight.x), weight.y);
        }
    #endif

    float directionalShadow(vec3 position) {
        vec4 worldPosition = vec4(position, 1.0);
        vec4 projected = m_DirectionalShadowMatrix0 * worldPosition;
        vec3 coordinates = projected.xyz / projected.w * 0.5 + 0.5;
        if (coordinates.x < 0.0 || coordinates.x > 1.0 || coordinates.y < 0.0 || coordinates.y > 1.0
                || coordinates.z < 0.0 || coordinates.z > 1.0) return 1.0;
        #ifdef SHADOW_HARDWARE
            float visibility = texture(m_DirectionalShadow0, coordinates);
        #else
            float visibility = softwareBilinearShadow(m_DirectionalShadow0, coordinates);
        #endif
        return mix(1.0, visibility, m_DirectionalShadowIntensity);
    }
#endif

void main() {
    float depth = texture2D(m_SceneDepth, screenUv).r;
    // Leave the background untouched for the separate sky pass.
    if (depth >= 1.0) discard;
    vec4 clip = vec4(screenUv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec4 world = m_InverseViewProjection * clip;
    wPosition = world.xyz / world.w;
    vec4 base = texture2D(m_BaseOcclusion, screenUv);
    vec4 normalRoughness = texture2D(m_NormalRoughness, screenUv);
    vec4 emissiveMetallic = texture2D(m_EmissiveMetallic, screenUv);
    float shadow = 1.0;
    #ifdef DIRECTIONAL_SHADOWS
        bool receivesShadows = normalRoughness.a >= 0.0 || normalRoughness.a == -1.0;
        if (receivesShadows) shadow = directionalShadow(wPosition);
    #endif
    // Unlit geometry contributes exactly once even when the light list spans multiple passes.
    if (normalRoughness.a > -1.5 && normalRoughness.a < 0.0) {
        gl_FragColor = vec4(g_IsFirstLightPass ? emissiveMetallic.rgb * shadow : vec3(0.0), 1.0);
        return;
    }
    wNormal = normalize(normalRoughness.xyz);
    PBRSurface surface = PBRLightingUtils_createPBRSurface(normalize(m_EyePosition - wPosition));
    surface.albedo = base.rgb;
    surface.ao = vec3(base.a);
    surface.normal = wNormal;
    float roughness = normalRoughness.a < -1.5 ? -normalRoughness.a - 2.0 : normalRoughness.a;
    surface.roughness = clamp(roughness, 0.0001, 1.0);
    surface.metallic = clamp(emissiveMetallic.a, 0.0, 1.0);
    surface.emission = emissiveMetallic.rgb;
    PBRLightingUtils_calculatePreLightingValues(surface);
    for (int i = 0; i < NB_LIGHTS; i += 3) {
        if (i >= g_LightCount * 3) break;
        PBRLightingUtils_computeDirectLightContribution(g_LightData[i], g_LightData[i + 1],
                g_LightData[i + 2], surface);
    }
    vec3 result = surface.directLightContribution;
    if (g_IsFirstLightPass) {
        PBRLightingUtils_computeProbesContribution(surface);
        result += surface.bakedLightContribution + surface.envLightContribution + surface.emission;
    }
    gl_FragColor = vec4(result * shadow, 1.0);
}
