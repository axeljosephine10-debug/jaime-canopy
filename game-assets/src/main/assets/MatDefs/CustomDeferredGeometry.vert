#import "Common/ShaderLib/GLSLCompat.glsllib"
#import "Common/ShaderLib/Instancing.glsllib"
#import "Common/ShaderLib/Skinning.glsllib"
#import "Common/ShaderLib/MorphAnim.glsllib"

attribute vec3 inPosition;
attribute vec3 inNormal;
attribute vec4 inTangent;
attribute vec2 inTexCoord;
#ifdef VERTEX_COLOR
attribute vec4 inColor;
#endif
varying vec2 texCoord;
varying vec3 worldNormal;
varying vec4 worldTangent;
varying vec4 vertexColor;

void main() {
    vec4 position = vec4(inPosition, 1.0);
    vec3 normal = inNormal;
    vec3 tangent = inTangent.xyz;
    #ifdef NUM_MORPH_TARGETS
        Morph_Compute(position, normal, tangent);
    #endif
    #ifdef NUM_BONES
        Skinning_Compute(position, normal, tangent);
    #endif
    gl_Position = TransformWorldViewProjection(position);
    texCoord = inTexCoord;
    worldNormal = TransformWorldNormal(normal);
    worldTangent = vec4(TransformWorldNormal(tangent), inTangent.w);
    vertexColor = vec4(1.0);
    #ifdef VERTEX_COLOR
        vertexColor = inColor;
    #endif
}
