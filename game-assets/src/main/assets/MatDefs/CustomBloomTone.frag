#import "Common/ShaderLib/GLSLCompat.glsllib"
#import "Common/ShaderLib/MultiSample.glsllib"
#import "Common/ShaderLib/Hdr.glsllib"

uniform COLORTEXTURE m_Texture;
uniform sampler2D m_GlowMap;
uniform float m_GlowFactor;
uniform vec3 m_Exposure;
uniform vec3 m_Gamma;
varying vec2 texCoord;

void main() {
    vec4 combined = mix(getColor(m_Texture, texCoord), texture2D(m_GlowMap, texCoord), m_GlowFactor);
    gl_FragColor = vec4(HDR_KHRToneMap(combined.rgb, m_Exposure, m_Gamma), combined.a);
}
