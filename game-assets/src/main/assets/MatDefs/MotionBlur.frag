#import "Common/ShaderLib/GLSLCompat.glsllib"
#import "Common/ShaderLib/MultiSample.glsllib"

uniform COLORTEXTURE m_Texture;
uniform DEPTHTEXTURE m_DepthTexture;
uniform mat4 m_InverseViewProjection;
uniform mat4 m_PreviousViewProjection;
uniform float m_ShutterScale;
varying vec2 texCoord;

void main() {
    vec4 original = getColor(m_Texture, texCoord);
    float depth = getDepth(m_DepthTexture, texCoord).r;
    if (depth >= 0.99999 || m_ShutterScale <= 0.0) {
        gl_FragColor = original;
        return;
    }
    vec4 clip = vec4(texCoord * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec4 world = m_InverseViewProjection * clip;
    world /= world.w;
    vec4 oldClip = m_PreviousViewProjection * world;
    if (oldClip.w <= 0.0001) {
        gl_FragColor = original;
        return;
    }
    vec2 oldUv = oldClip.xy / oldClip.w * 0.5 + 0.5;
    vec2 velocity = (texCoord - oldUv) * m_ShutterScale;
    float magnitude = length(velocity);
    if (magnitude > 0.025) velocity *= 0.025 / magnitude;
    vec4 accumulated = original;
    float weight = 1.0;
    for (int i = 1; i < 8; i++) {
        vec2 uv = texCoord - velocity * (float(i) / 7.0);
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) continue;
        float otherDepth = getDepth(m_DepthTexture, uv).r;
        // Reject unrelated foreground/background surfaces to limit edge halos.
        if (abs(otherDepth - depth) > 0.0025) continue;
        accumulated += getColor(m_Texture, uv);
        weight += 1.0;
    }
    gl_FragColor = accumulated / weight;
}
