// Unit direction in world space. Project the spherical cap without a longitude seam.
float rand2(vec2 p){
    vec3 n=fract(p.xyx*vec3(.1031,.11369,.13787));
    n+=dot(n,n.yzx+19.19);
    return fract((n.x+n.y)*n.z);
}
float field2(vec2 p){
    vec2 i=floor(p),u=fract(p);
    u=u*u*(3.-2.*u);
    return mix(mix(rand2(i),rand2(i+vec2(1,0)),u.x),mix(rand2(i+vec2(0,1)),rand2(i+1.),u.x),u.y);
}
float vapor(vec2 p){
    float sum=0.,k=.52;
    for(int i=0;i<5;i++){
        sum+=k*field2(p);
        p=mat2(1.63,1.24,-1.24,1.63)*p+13.;
        k*=.48;
    }
    return sum;
}
float lineAA(float d,float width){
    float aa=max(fwidth(d),.0004);
    return 1.-smoothstep(width-aa*.6,width+aa*.6,abs(d));
}
float constellations(vec2 p,float t){
    vec2 q=p*66.;
    vec2 id=floor(q);
    float h=rand2(id);
    vec2 v=fract(q)-.18-.64*vec2(h,rand2(id+67.));
    float l=length(v);
    float px=clamp(length(dFdx(q)),.03,.65);
    float r=.023+.031*h;
    return smoothstep(.32,.89,h)*(.66+.34*sin(h*93.+t))*(
        exp(-l*l/(r*r+px*px*.33))*min(1.,.12/px)+.1*exp(-l*12.));
}
vec3 skyColor(vec3 ray,int style,float t,float scale,float exposure,float stars){
    vec2 p=ray.xz/(1.+max(-.4,ray.y));
    vec2 q=p/scale;
    float horizon=exp(-max(0.,ray.y)*4.5);
    float above=max(0.,ray.y);
    float f=t*.15;
    vec3 navy=vec3(.016,.03,.095);
    vec3 c=navy+vec3(.12,.19,.3)*horizon;
    vec2 center=vec2(0.,.59);
    float r=length(p-center);
    float a=atan(p.y-center.y,p.x+.00001);
    float starPower=.84;
    if(style==0){
        vec2 u=q*2.85;
        vec2 warp=vec2(sin(u.y+f),cos(u.x*.77-f*.8));
        u+=warp*.67;
        float z=sin(u.x*1.6+sin(u.y*1.3))+cos(1.52*u.y-.45*u.x)+.33*sin(2.4*u.x+1.7*u.y+f*.42);
        float levels=z*3.4;
        float l=abs(fract(levels+.5)-.5);
        float grad=max(length(vec2(dFdx(levels),dFdy(levels))),.00001);
        float width=clamp(grad*1.15,.019,.082);
        float contour=1.-smoothstep(width-grad*.55,width+grad*.55,l);
        c=vec3(.012,.019,.033)+.045*horizon+vec3(.93,.957,1.)*(contour+.12*exp(-l*18.));
        starPower=.14;
    }else if(style==1||style==17){
        c=vec3(.014,.02,.08)+vec3(.09,.15,.19)*horizon;
        vec2 u=style==17?vec2(q.x+q.y*.5,q.y):q;
        for(int i=0;i<3;i++){
            float z=float(i);
            float k=u.x*5.+z*1.3+f;
            float y=u.y-.27*sin(k+.6*sin(2.4*k-2.*f))-.46+z*.35;
            float w=.39+.095*sin(k*31.+f+2.*sin(9.*k))+.11*sin(k*3.+f);
            vec3 tint=style==1?mix(vec3(.03,1.,.69),vec3(.57,.21,1.),.5+.5*sin(k*.85)):
                vec3(.15,.95,.46);
            c+=tint*w*exp(-abs(y)*8.+y*4.9);
        }
    }else if(style==2||style==6||style==15){
        vec2 u=q+vec2(f*.035,0.);
        float n=vapor(u*5.)+.4*vapor(u*19.);
        float band=exp(-abs(u.x+.35*u.y+.42*(n-.7))*4.);
        vec3 hue=style==2?vec3(.32,.52,.96):style==6?vec3(.81,.23,.95):vec3(.49,.29,.85);
        c=navy*.46+band*hue*(.22+n*n*.8)+pow(max(0.,n-.56),2.)*band*vec3(2.,1.4,1.1);
        if(style==15)c=c*smoothstep(.15,.162,r/scale)+hue*exp(-abs(r/scale-.16)*52.);
        starPower=1.35;
    }else if(style==3||style==8||style==16||style==19){
        float n=vapor(q*4.+vec2(.17*f,.04*f));
        vec3 zenith=style==3?vec3(.26,.17,.46):style==8?vec3(.014,.076,.24):
                    style==16?vec3(.61,.32,.61):vec3(.16,.047,.29);
        vec3 low=style==3?vec3(1.,.57,.49):style==8?vec3(.29,.64,.97):
                 style==16?vec3(1.,.77,.88):vec3(1.,.35,.095);
        c=mix(zenith,low,pow(1.-above,1.65));
        c+=low*.36*pow(n,2.)+low*.7*exp(-length(p-vec2(.18,.9))*6.);
        if(style==16)c+=vec3(.37,.14,.26)*constellations(q*1.5+vec2(f*.07,f*.1),t);
        starPower=.32;
    }else if(style==4||style==12||style==18){
        float radius=scale*.16;
        vec3 tint=style==4?vec3(1.,.45,.16):style==18?vec3(1.,.58,.2):vec3(.56,.79,1.);
        c=navy*.52+horizon*tint*.19;
        if(style==4){
            float d=r-radius;
            c+=tint*(exp(-abs(d)*17.)*(.79+.1*sin(a*22.+t)+.07*sin(55.*a-f))+1.4*exp(-abs(d)*190.));
            c=mix(vec3(.009,.004,.023),c,smoothstep(-.002,.002,d));
        }else{
            float rock=vapor(p*44.);
            c+=tint*(.38*exp(-r*4.)+(1.-smoothstep(radius-.003,radius,r))*(.64+.57*rock));
            if(style==12)c+=tint*(.68*exp(-abs(r-radius*2.2)*83.)+.32*exp(-abs(r-radius*2.7)*63.));
            if(style==18){
                float other=length(p-vec2(-.34,.73));
                c+=vec3(.95,.21,.17)*(exp(-other*4.)+1.-smoothstep(.069,.072,other));
            }
        }
        starPower*=smoothstep(radius,radius+.025,r);
    }else if(style==5||style==13||style==20){
        vec2 u=q*5.;
        float wave=sin(u.x+1.4*sin(u.y+f))+.46*cos(1.7*u.y-.8*f)+.27*sin(u.x*2.7+f);
        vec3 hue=style==5?vec3(.04,.69,.97):style==13?vec3(.93,.49,.21):vec3(.66,.93,1.);
        c=navy;
        c+=hue*(.11+.12*horizon+.11*cos(wave*5.)+.43*exp(-abs(sin(wave*5.))*9.));
        if(style==20)c+=.17*cos(vec3(0.,2.,4.)+wave*3.)+.17;
        if(style==5)c+=vec3(.19,.62,.86)*exp(-abs(wave)*2.);
    }else if(style==7||style==9||style==11){
        r/=scale;
        float angle=a+(style==7?0.:1.8*r)-f*.5;
        float pattern=style==7?r*130.:angle*13.;
        float rays=pow(.5+.5*sin(pattern+2.*sin(angle*5.)),8.);
        vec3 hue=style==7?vec3(.5,.71,1.):style==9?vec3(.95,.34,.1):vec3(1.,.45,.78);
        c=navy*.66+hue*(.1+.44*rays)*exp(-r*.96);
        if(style==7)c*=.39+.61*smoothstep(.0,.8,sin(a*7.+f+r*64.));
        if(style==11)c+=hue*exp(-r*6.)*2.+exp(-abs(p.y-.59)*146.)*exp(-r*2.);
        if(style==9)c+=hue*.53*vapor(q*6.+f*.6);
    }else if(style==10||style==14){
        vec2 g=q*8.+f*.18;
        if(style==10){
            vec2 grid=abs(fract(g)-.5);
            c=vec3(.026,.015,.11)+vec3(.23,.77,.94)*lineAA(min(grid.x,grid.y),.013);
        }else{
            float l=abs(sin(g.x*2.+sin(g.y*2.))+cos(g.y*2.));
            c=vec3(.11,.29,.41)+vec3(.38,.69,.92)*(.19*l+exp(-l*12.));
        }
    }else c=vec3(.002,.003,.014)+vec3(.031,.077,.14)*horizon;
    if(stars>.5)c+=starPower*vec3(.86,.95,1.)*(constellations(q,t)+.48*constellations(q*1.63+11.,t*.82));
    return max(vec3(0.),c*exposure);
}
