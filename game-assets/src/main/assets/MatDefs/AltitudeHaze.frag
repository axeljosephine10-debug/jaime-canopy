#import "Common/ShaderLib/GLSLCompat.glsllib"
#import "Common/ShaderLib/MultiSample.glsllib"

uniform COLORTEXTURE m_Texture;
uniform DEPTHTEXTURE m_DepthTexture;
uniform mat4 m_InverseViewProjection;
uniform vec3 m_CameraPosition;
uniform vec3 m_FogColor;
varying vec2 texCoord;

float lowDensity(float y) {
    return 1.0 - smoothstep(-8.0, 12.0, y);
}

void main() {
    vec4 color = getColor(m_Texture, texCoord);
    float depth = getDepth(m_DepthTexture, texCoord).r;
    if (depth >= 0.99999) {
        gl_FragColor = color;
        return;
    }
    vec4 projected = vec4(texCoord, depth, 1.0) * 2.0 - 1.0;
    vec4 world = m_InverseViewProjection * projected;
    vec3 surface = world.xyz / world.w;
    vec3 ray = surface - m_CameraPosition;
    float opticalLength = length(ray);
    float density = (lowDensity(m_CameraPosition.y + ray.y * .2)
                   + lowDensity(m_CameraPosition.y + ray.y * .5)
                   + lowDensity(m_CameraPosition.y + ray.y * .8)) / 3.0;
    // Keep falling players able to see the world above and around them.
    float cameraFade = smoothstep(-6.0, 12.0, m_CameraPosition.y);
    float haze = (1.0 - exp(-.20 * opticalLength * density)) * cameraFade;
    // Atmospheric fog has no direct image of the moon and cannot project it onto occluding trunks.
    gl_FragColor = vec4(mix(color.rgb, m_FogColor, clamp(haze, 0.0, .70)), color.a);
}
