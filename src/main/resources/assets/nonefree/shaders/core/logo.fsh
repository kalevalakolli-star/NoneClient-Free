#version 330
#moj_import <minecraft:dynamictransforms.glsl>
uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
void main(){
    vec2 dx=dFdx(texCoord0),dy=dFdy(texCoord0);
    float mask=0.;
    for(int i=0;i<5;i++)for(int j=0;j<5;j++){
        vec4 s=texture(Sampler0,texCoord0+(float(i-2)*dx+float(j-2)*dy)*.24);
        mask+=s.a*s.r;
    }
    fragColor=vec4(vertexColor.rgb,vertexColor.a*mask/25.)*ColorModulator;
}
