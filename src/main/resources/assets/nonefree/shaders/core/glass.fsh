#version 330
#moj_import <nonefree:rounded.glsl>
in vec2 localPosition;
in vec4 vertexColor;
flat in vec2 dimensions;
flat in vec2 shape;
flat in float animationTime;
out vec4 fragColor;
void main(){
    vec2 uv=localPosition/dimensions;
    float encoded=shape.x*16.;
    float radius=mod(encoded,256.)*.25;
    float strength=floor(encoded/256.)*.01;
    float d=roundedDistance(localPosition,dimensions,radius);
    float mask=coverage(d);
    float aa=max(fwidth(d),0.01);
    vec2 n=normalize(vec2(dFdx(d),dFdy(d))+vec2(0.00001));
    float edge=exp(-abs(d)/max(aa*.83,0.4));
    float bevel=exp(-abs(d)/max(1.0,radius*.62));
    float wave=sin(uv.x*4.8+animationTime*.76+uv.y*1.6);
    float glint=pow(max(0.,dot(n,normalize(vec2(-.52+.26*wave,.9)))),3.);
    float reflection=1.-smoothstep(.0,.56,uv.y+.09*wave);
    vec3 tint=vertexColor.rgb;
    vec3 dark=vec3(.008,.015,.033)+tint*.026;
    vec3 base=dark+tint*(.026+.035*wave);
    base+=reflection*vec3(.084,.093,.11)+tint*bevel*.15;
    base+=edge*(.14+.57*glint+.08*wave)*mix(tint,vec3(1.),.74);
    float opacity=.74+.18*edge+.045*reflection;
    if(shape.y>0.0){
        float code=shape.y*16.-1.;
        vec2 pointer=vec2(mod(code,128.),floor(code/128.))/127.;
        vec2 delta=localPosition-(pointer*(dimensions+160.)-80.);
        float proximity=exp(-dot(delta,delta)/2450.);
        float rim=exp(-abs(d)/max(aa*1.35,.72));
        float sweep=uv.x+.26*uv.y+.045*wave-.5-.52*sin(animationTime*.43);
        float sheen=exp(-sweep*sweep*38.);
        vec3 pearl=mix(tint,vec3(1.),.66);
        base+=pearl*(.034*sheen+.075*proximity+.12*rim);
        base+=tint*(.27*proximity+.13*sheen)*bevel;
        opacity=mix(opacity,1.,rim);
    }
    base=mix(dark,base,strength*1.35);
    if(tint.r==tint.g && tint.g==tint.b){
        float gray=dot(base,vec3(.2126,.7152,.0722));
        base=vec3(mix(.072,gray,shape.y>0.0?.43:1.));
    }
    fragColor=vec4(base,vertexColor.a*mask*mix(1.,opacity+.11,strength));
}
