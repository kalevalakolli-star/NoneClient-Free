#version 330
#moj_import <minecraft:dynamictransforms.glsl>
uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
void main(){
    float d = texture(Sampler0,texCoord0).a - 0.473;
    float aa = max(0.008, length(vec2(dFdx(d),dFdy(d))) * 0.64);
    fragColor = vertexColor * ColorModulator * vec4(1.,1.,1.,smoothstep(-aa,aa,d));
}
