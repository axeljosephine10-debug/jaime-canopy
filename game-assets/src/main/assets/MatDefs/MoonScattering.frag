#import "Common/ShaderLib/GLSLCompat.glsllib"
#import "Common/ShaderLib/MultiSample.glsllib"

uniform COLORTEXTURE m_Texture;
uniform DEPTHTEXTURE m_DepthTexture;
uniform int m_NbSamples;
uniform float m_BlurStart;
uniform float m_BlurWidth;
uniform float m_LightDensity;
uniform float m_Aspect;
uniform vec3 m_LightPosition;
varying vec2 texCoord;

void main() {
    vec4 scene = getColor(m_Texture, texCoord);
    #ifdef DISPLAY
        vec2 ray = texCoord - m_LightPosition.xy;
        float spacing = m_BlurWidth / max(float(m_NbSamples - 1), 1.0);
        float skyWeight = 0.0;
        float totalWeight = 0.0;
        for (int i = 0; i < m_NbSamples; i++) {
            float sampleFraction = float(i) * spacing + m_BlurStart;
            vec2 sampleUv = m_LightPosition.xy + ray * sampleFraction;
            float weight = 1.0 - 0.5 * float(i) / max(float(m_NbSamples - 1), 1.0);
            if (sampleUv.x >= 0.0 && sampleUv.x <= 1.0 && sampleUv.y >= 0.0 && sampleUv.y <= 1.0) {
                float depth = fetchTextureSample(m_DepthTexture, sampleUv, 0).r;
                skyWeight += step(0.999999, depth) * weight;
            }
            totalWeight += weight;
        }
        float visibility = skyWeight / max(totalWeight, 0.0001);
        float distanceFromMoon = length(vec2(ray.x * m_Aspect, ray.y));
        float glow = visibility * exp(-distanceFromMoon * 4.5) * m_LightDensity;
        // Do not multiply by unclipped HDR moon radiance: that creates quantized, blown-out blocks.
        scene.rgb += vec3(0.42, 0.62, 1.0) * glow;
    #endif
    gl_FragColor = scene;
}
