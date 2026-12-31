// Two steps. EYE works out one eye as a lit, wet 3D surface on a coarse grid (cheap). INK writes that light down in AXON's characters.
'use strict';
const QUAD = `#version 300 es
in vec2 a; uniform vec4 box; out vec2 uv; void main(){ uv=a; gl_Position=vec4(mix(box.xy,box.zw,a),0.,1.); }`;

const EYE = `#version 300 es
precision highp float; in vec2 uv; out vec4 o;
uniform vec2 res; uniform float A, time;
uniform vec4 place;   // centre x, y, half width, roll
uniform vec4 lids;    // upper, lower, inner lid, side (1 or -1)
uniform vec4 gaze;    // yaw, pitch, pupil, how far the iris has split in two
uniform vec4 gaze2;   // the second iris: yaw, pitch, size; size of the first
uniform vec4 life;    // rip: how far the tear has run, seed, anger, glow
uniform vec4 flow;    // threads: run, turn; tilt of the view
uniform vec3 key;
float H(vec2 p){ vec3 q=fract(vec3(p.xyx)*.1031); q+=dot(q,q.yzx+33.33); return fract((q.x+q.y)*q.z); }
float H3(vec3 p){ p=fract(p*.1031); p+=dot(p,p.zyx+31.32); return fract((p.x+p.y)*p.z); }
float N(vec2 p){ vec2 i=floor(p),f=fract(p); f=f*f*(3.-2.*f); return mix(mix(H(i),H(i+vec2(1,0)),f.x),mix(H(i+vec2(0,1)),H(i+vec2(1,1)),f.x),f.y); }
float N3(vec3 p){ vec3 i=floor(p),f=fract(p); f=f*f*(3.-2.*f); vec2 e=vec2(0,1); return mix(mix(mix(H3(i),H3(i+e.yxx),f.x),mix(H3(i+e.xyx),H3(i+e.yyx),f.x),f.y),mix(mix(H3(i+e.xxy),H3(i+e.yxy),f.x),mix(H3(i+e.xyy),H3(i+e.yyy),f.x),f.y),f.z); }
float F(vec2 p){ return N(p)*.55+N(p*2.1+7.3)*.3+N(p*4.3+1.7)*.15; }
float ridge(vec2 p){ return 1.-abs(F(p)*2.-1.); }
float ridge3(vec3 p){ return 1.-abs((N3(p)*.62+N3(p*2.1+5.)*.38)*2.-1.); }
float g(float x,float w){ x/=w; return exp(-x*x); }
const float R=1.2, RI=.44; const vec2 C=vec2(.0,.02);
float seed, L, HU, HL;
float mid(float x){ return -.05+.05*x; }
float prof(float x){ float t=clamp(x/L,-1.,1.); t+=.13*(1.-t*t); return pow(max(0.,1.-pow(abs(t),2.1)),.86); }
float G(vec2 p){ float t=p.x/L; t+=.13*max(0.,1.-t*t); float y=p.y-mid(p.x), h=(y>0.?HU:HL)+.012; return pow(abs(t),2.1)+pow(abs(y)/h,1.163)-1.; }
float dist(vec2 p){             // how far outside the opening; below zero is inside. Torn, not cut
  float e=.006, a=G(p), d=a/max(.35,length(vec2(G(p+vec2(e,0.))-a,G(p+vec2(0.,e))-a))/e);
  float rag=(F(p*5.+seed)-.5)*.085+(ridge(p*vec2(15.,6.)+seed)-.6)*.05+(N(p*vec2(46.,20.))-.5)*.022; return d+rag*smoothstep(0.,.35,HU+HL)*.9+rag*.35+1.5*pow(max(0.,abs(p.x)-.62*L),2.)*(1.-.75*smoothstep(.1,.6,HU+HL));
}
float flesh(vec2 p,float d){    // height of the torn rim: a swollen lip, a second torn layer behind it, fibres pulled across
  float an=atan(p.y*1.5,p.x), rad=length(p*vec2(1.,1.4));
  float fib=ridge(vec2(an*9.+seed+.6*F(p*4.),rad*2.2)), fin=ridge(vec2(an*27.-seed,rad*3.4));
  float h=.17*g(d-.055,.055)+.10*g(d-.17-.05*F(p*3.+seed),.05)+.05*g(d-.29-.07*F(p*2.5),.05);
  h+=.055*fib*smoothstep(.0,.05,d)*smoothstep(.42,.1,d)+.022*fin*smoothstep(.36,.05,d)+.03*F(p*13.+seed)*smoothstep(.4,.1,d); return h;
}
vec3 turn(vec3 v,vec2 a){ float cy=cos(a.x),sy=sin(a.x),cx=cos(a.y),sx=sin(a.y); v=vec3(cy*v.x-sy*v.z,v.y,sy*v.x+cy*v.z); return vec3(v.x,cx*v.y-sx*v.z,sx*v.y+cx*v.z); }
// one whole iris with its pupil. Returns light, heat, how much it covers, distance from its middle
vec4 iris(vec3 P,vec3 view,vec2 dir,float ri,float pup,float sd,vec3 K){
  vec3 Q=turn(P,dir); float qr=length(Q.xy)/ri; if(Q.z<0.||qr>1.25) return vec4(0.,0.,0.,qr+(Q.z<0.?9.:0.));
  vec3 T=refract(turn(view,dir),normalize(Q),.74); vec2 I=(Q+T*((sqrt(R*R-ri*ri)-.08-Q.z)/T.z)).xy/ri;               // light bends at the cornea and meets the iris deeper down
  float d=length(I); vec2 n=I/max(d,.001); float sw=flow.y+.3*(1.-d), c=cos(sw), s=sin(sw); vec2 m=vec2(n.x*c-n.y*s,n.x*s+n.y*c);
  float rim=pup*(1.+.05*(N(n*3.+time*.8)-.5)+.02*N(n*14.)); if(d<rim){ float l=life.w*(.34*(1.-d/rim)+.5*g(d-rim*.55,.05)*ridge3(vec3(m*6.,d*6.-time)))+.09*smoothstep(.94,1.,d/rim); return vec4(l,min(1.,life.w*1.4),1.,qr); }
  float f=clamp((d-rim)/(1.-rim),0.,1.2);
  float th=ridge3(vec3(m*5.4,f*1.1+flow.x+sd)), t2=ridge3(vec3(m*15.+3.,f*1.5+flow.x*1.7+sd)), fine=N3(vec3(m*44.,f*2.2+flow.x*3.)), lace=N3(vec3(m*7.,sd));
  float l=.03+.62*th*th*th+.42*t2*t2*t2*t2+.3*fine*fine; l*=.6+.95*smoothstep(.42,.04,abs(f-.24-.14*lace)); l*=1.-.75*smoothstep(.62,.86,N3(vec3(m*4.6,f*3.2+sd+9.)))*smoothstep(.1,.3,f);
  l*=.8+.2*sin(f*46.+lace*9.); l*=1.-.94*smoothstep(.72,1.,f); l*=.35+.65*smoothstep(0.,.09,f);
  vec3 kl=turn(K,dir); float bowl=clamp(.5-dot(I,normalize(kl.xy+.001))*.66,0.,1.3); l*=.26+.98*bowl;                                    // the far side of the bowl catches the light
  float ht=smoothstep(.6,.95,th)*.5+.3*g(f-.02,.1)+.35*life.w*t2; l*=.3+1.25*smoothstep(.35,.9,t2)*(.55+.45*fine)+.35*smoothstep(.55,.95,th); l=1.25*l/(1.+.42*l); return vec4(l,ht,smoothstep(1.04,.97,qr),qr);
}
void main(){
  vec2 w=(gl_FragCoord.xy/res-.5)*vec2(A,1.)-place.xy; float cr=cos(place.w), sr=sin(place.w); w=vec2(w.x*cr+w.y*sr,w.y*cr-w.x*sr);
  float side=lids.w, px=1.2/(res.y*place.z), rip=life.x; seed=life.y; vec2 p=w/place.z; p.x*=side; if(rip<.01) discard;
  L=max(.03,rip); HU=.60*lids.x*smoothstep(.0,.9,rip); HL=.37*lids.y*smoothstep(.0,.9,rip);
  vec3 K=normalize(vec3(key.x*side,key.yz)); vec2 tilt=vec2(flow.z*side,flow.w); float d=dist(p); if(d>1.) discard;
  float lum=0., heat=0., word=0., cover=smoothstep(.5,.25,d), in1=smoothstep(px,-px,d), open=smoothstep(.0,.25,HU+HL);
  if(d>-px*2.){   // ---- torn flesh, written in code ----
    float grow=.55+.45*rip, D=d/grow; vec2 s=p-tilt*flesh(p,D)*2.; float E=.008+px*.7, h=flesh(s,D), hx=flesh(s+vec2(E,0.),dist(s+vec2(E,0.))/grow), hy=flesh(s+vec2(0.,E),dist(s+vec2(0.,E))/grow), h0=flesh(s,dist(s)/grow);
    vec3 n=normalize(vec3(h0-hx,h0-hy,E*1.1)); float df=max(0.,dot(n,K)), sp=pow(max(0.,dot(reflect(vec3(0.,0.,-1.),n),K)),18.), sp2=pow(max(0.,dot(reflect(vec3(0.,0.,-1.),n),normalize(vec3(-.5,-.6,.6)))),26.);
    float fade=smoothstep(.40,.06,D+.16*(F(p*3.4+seed)-.5)), beat=.88+.12*sin(time*4.4-D*16.);
    lum=(.07+.8*pow(df,1.35))*fade*beat+(1.*sp+.5*sp2)*smoothstep(.34,.03,D); lum*=.35+.65*smoothstep(.0,.035,d); lum+=.3*g(d-.008,.012)*(.35+.65*N(p*17.+time*.2));
    heat=mix(1.,.3,smoothstep(.05,.34,D))-.75*sp; word=smoothstep(.07,.15,D);
    float an=atan(p.y*1.4,p.x), rad=length(p*vec2(1.,1.3)); float ten=smoothstep(.87,.985,ridge(vec2(an*4.2+seed+.5*F(p*3.),rad*2.1)))*smoothstep(.85,.12,D/(.45+.55*rip))*smoothstep(.04,.2,D);             // it reaches out into the black
    float imp=.5+.5*pow(.5+.5*sin(rad*9.-time*2.6+seed),6.); if(ten*.34*imp>lum){ lum=ten*.34*imp; heat=.8; word=0.; } cover=max(cover,step(.05,lum));
  }
  if(in1>0.){     // ---- the ball ----
    vec2 b=p-C; vec3 P=vec3(b,sqrt(max(R*R-dot(b,b),.001))), nb=P/R, view=normalize(vec3(-tilt*.6,-1.)); float inn=-d;
    float dif=.13+.95*pow(clamp(dot(nb,K)*.62+.40,0.,1.),1.5), round=smoothstep(R*R,.3,dot(b,b)); vec2 dir=vec2(gaze.x*side,gaze.y), dir2=vec2(gaze2.x*side,gaze2.y);
    vec3 Q=turn(P,dir); float v1=smoothstep(.88,.99,ridge(Q.xy*vec2(2.6,4.8)+vec2(seed,N(Q.xy*4.)*.9))), v2=smoothstep(.88,.99,ridge(Q.xy*vec2(6.,10.)+seed*2.+.5*N(Q.xy*9.))), v3=smoothstep(.9,.99,ridge(Q.xy*vec2(15.,22.)-seed));
    float edge=smoothstep(.35,1.,length(b*vec2(1.,1.25))), vein=clamp((v1+.7*v2*(.4+edge)+.45*v3*edge)*(.25+edge)*(.45+.7*life.z),0.,1.)*(.8+.2*sin(time*4.4+Q.x*8.));
    float l=dif*(.45+.55*round)*(.84+.16*N(p*34.))*(1.-.35*edge); l*=1.-.62*vein; float ht=.95*vein+.35*smoothstep(.09,.0,inn);
    vec4 a=iris(P,view,dir,RI*gaze2.w,gaze.z,seed,K), c=vec4(0.,0.,0.,9.); if(gaze.w>.004) c=iris(P,view,dir2,RI*gaze2.z,min(.72,gaze.z*1.12),seed+4.7,K);
    float near=min(a.w,c.w); l*=mix(1.,.4,g(near-1.,.09)); vec4 t=a.w*gaze2.w<c.w*gaze2.z?a:c; float seam=gaze.w>.004?g(a.w*gaze2.w-c.w*gaze2.z,.035)*step(max(a.w,c.w),1.05):0.;     // where two still hang together, a wet seam
    l=mix(l,t.x,t.z); ht=mix(ht,t.y,t.z); l=mix(l,.34,seam*.8); ht=mix(ht,1.,seam);
    float me=-1.15+2.4*lids.z, bend=.18*p.y*p.y, mm=smoothstep(.02,-.02,p.x-me+bend)*step(.01,lids.z); l=mix(l,l*.62+.2*dif*(.4+.6*ridge(vec2(p.x*3.-lids.z*5.,p.y*8.))),mm*.9); l+=.35*g(p.x-me+bend,.018)*step(.01,lids.z); ht=mix(ht,.45,mm*.6);
    float up=p.y>mid(p.x)?1.:.0, sh=smoothstep(-.01,mix(.10,.26,up),inn); l*=mix(.06,1.,sh);
    vec2 look=C+vec2(sin(dir.x)*cos(dir.y),sin(dir.y))*R*.92; vec3 nw=normalize(mix(nb,normalize(vec3(b-look+C,.62)),.5*smoothstep(1.25,.8,a.w))); nw.xy+=(vec2(N(b*9.+time*.1),N(b*9.-time*.1+5.))-.5)*.012; vec3 rf=reflect(vec3(0.,0.,-1.),nw);   // the window behind you, in it
    vec2 wn=(rf.xy-vec2(-.30*side,.42))/vec2(.115,.125); float win=smoothstep(1.,.88,max(abs(wn.x),abs(wn.y)))*smoothstep(.05,.14,abs(wn.x))*smoothstep(.05,.14,abs(wn.y)); l+=win*mix(.4,1.,sh)*(1.-.6*mm); ht*=1.-win; l+=.5*g(length((rf.xy-vec2(.42*side,-.44))),.045);
    float wet=g(inn-.022,.016)*(.3+.7*N(vec2(atan(p.y,p.x)*7.,time*.2)))*(1.-up*.6); l+=.55*wet*dif;
    // sinews: they hold the two sides together, stretch, and snap
    float gapy=0.; for(int k=-1;k<=1;k++){ float n=6.5/max(.3,L), id=floor(p.x*n)+float(k), r=H(vec2(id,seed)), r2=H(vec2(id+40.,seed)), x0=(id+.25+.5*r)/n; float pr=prof(x0); if(pr<=0.||abs(x0)>=L) continue;
      float t0=mid(x0)+HU*pr, b0=mid(x0)-HL*pr, gap=t0-b0, hold=.10+.62*r2*r2+.25*smoothstep(.55,1.,abs(x0)/L), st=gap/hold, v=clamp((p.y-b0)/max(gap,.001),0.,1.), end=min(v,1.-v)*gap;
      float wd=(.034-.018*min(st,1.))*(.35+2.6*(v-.5)*(v-.5))*(.7+.8*r), xs=x0+.03*sin(v*5.+r*20.)*st+.012*sin(time*2.+id)*min(st,1.); if(st>1.){ float left=.03+.16*exp(-(st-1.)*2.2); wd*=1.3*smoothstep(left,left*.3,end); xs+=.02*sin(end*40.+time*2.4+id); }
      float q=abs(p.x-xs)/max(wd,.0005), m=smoothstep(1.,.75,q)*step(.0008,wd); if(m>0.){ float c3=sqrt(max(0.,1.-q*q)); l=mix(l,.12+.42*c3*c3+.55*pow(c3,9.)*(.4+.6*N(vec2(v*14.,id))),m); ht=mix(ht,.95-.5*pow(c3,9.),m); } }
    lum=mix(lum,l,in1); heat=mix(heat,ht,in1); word*=1.-in1; cover=1.;
  }
  cover*=smoothstep(.01,.05,rip); o=vec4(clamp(lum,0.,1.2),word,clamp(heat,0.,1.),1.)*cover;
}`;

// The same seven sets of characters as in AXON, the same ink, the same running code.
const SETS = ['.\'`,', ':;-_"', '~=+<>|/\\!', '(){}[]?i1tfr', 'cvxznueoas7*', 'k24356dbpqhA', '#%&$08@BMWNRH'];
const INK = `#version 300 es
precision highp float; precision highp int; in vec2 uv; out vec4 o; uniform sampler2D light, atlas, sets, code; uniform vec2 px, cell; uniform float time, bright, glitch, words; uniform vec3 warm, hot; uniform float heatv;
float H(vec2 p){ vec3 q=fract(vec3(p.xyx)*.1031); q+=dot(q,q.yzx+33.33); return fract((q.x+q.y)*q.z); }
void main(){
  vec2 P=vec2(uv.x,1.-uv.y)*px; float row=floor(P.y/cell.y), tk=floor(time*14.), gr=H(vec2(floor(row*.5),tk)), slip=gr<glitch*.55?floor((H(vec2(floor(row*.5),tk+9.))-.5)*44.*glitch):0.;
  vec2 id=floor(P/cell), f=fract(P/cell), cu=(id+vec2(.5+slip,.5))*cell/px, su=uv+vec2(slip*cell.x/px.x,0.); cu.y=1.-cu.y;
  vec4 c=texture(light,cu), s=texture(light,su); float l=clamp(c.r*bright,0.,1.); if(l<.035){ o=vec4(0.,0.,0.,1.); return; }
  float r=H(id+7.), tick=floor(time*(.12+1.7*r*r*r)+r*19.); int ch;
  if(c.g>.5&&l>.08&&words>.5) ch=int(texelFetch(code,ivec2(int(mod(row*61.+id.x+floor(time*(id.y*cell.y<px.y*.5?-.9:.7)),2048.)),0),0).r*255.+.5);
  else ch=int(texelFetch(sets,ivec2(int(H(id*1.7+tick)*16.),int(min(6.,l*7.))),0).r*255.+.5);
  float m=texture(atlas,(vec2(float(ch%16),float(ch/16))+f)/vec2(16.,8.)).r, v=mix(l,clamp(s.r*bright,0.,1.),.6), q=pow(max(v,0.),.72);
  vec3 a=vec3(22.+230.*q,22.+229.*q,24.+222.*q); float h=clamp(s.b/max(s.a,.05),0.,1.), k=h*heatv; vec3 tone=mix(warm,hot,smoothstep(.3,.85,h)); vec3 i=mix(a,tone/190.*(a*.7+60.),k)*(1.-.18*k*(1.-q));
  if(heatv<.01){ float y=230.*pow(q,1.25)*(1.-.34*h*(1.-smoothstep(.45,.95,v))); i=vec3(14.+y*1.05); }      // no colour: what would be red is darker, its wet edges stay white
  vec3 z=i*m*smoothstep(.02,.07,v)+i*smoothstep(.04,.75,v)*.42; o=vec4(z/255.,1.);
}`;
