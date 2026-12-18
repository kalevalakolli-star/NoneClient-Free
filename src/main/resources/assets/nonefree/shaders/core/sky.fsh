#version 330
#moj_import <nonefree:sky.glsl>
layout(std140) uniform Atmosphere {mat4 inverseViewProjection; vec4 sky; vec4 extra;};
in vec2 uv;
out vec4 fragColor;
void main(){
    vec4 direction=inverseViewProjection*vec4(uv*2.-1.,1.,1.);
    fragColor=vec4(skyColor(normalize(direction.xyz),int(sky.x),sky.y,sky.z,sky.w,extra.x),1.);
}
