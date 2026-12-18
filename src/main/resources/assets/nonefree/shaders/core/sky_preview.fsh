#version 330
#moj_import <nonefree:rounded.glsl>
in vec2 localPosition;
in vec4 vertexColor;
flat in vec2 dimensions;
flat in vec2 shape;
flat in float animationTime;
out vec4 fragColor;
#moj_import <nonefree:sky.glsl>
void main(){
    vec2 st=localPosition/dimensions;
    vec3 ray=normalize(vec3((st.x-.5)*1.78,1.-1.38*st.y,1.));
    vec3 rgb=skyColor(ray,int(shape.y),animationTime,vertexColor.r*2.55,vertexColor.g*2.55,vertexColor.b);
    fragColor=vec4(rgb,coverage(roundedDistance(localPosition, dimensions, shape.x))*vertexColor.a);
}
