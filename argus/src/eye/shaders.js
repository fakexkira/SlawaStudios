// Two passes. Pass 1 paints an anatomical eye into a small buffer:
//   r = luminance, g = "bone" (0 = pure tone, 1 = pale wet highlight), b = emission, a = opacity
// Pass 2 turns that buffer into glyphs / dots / engraving in a single colour tone.

export const VERT = `#version 300 es
in vec2 a; out vec2 uv;
void main(){ uv = a*.5+.5; gl_Position = vec4(a,0.,1.); }`;

export const EYE = `#version 300 es
precision highp float;
in vec2 uv; out vec4 o;
uniform float T, asp, open, pupil, irr, glow, tear, talk, warp;
uniform int form;
uniform vec2 gaze;
#define PI 3.14159265

float h1(float n){ return fract(sin(n*127.1)*43758.5453); }
float h2(vec2 p){ p=fract(p*vec2(123.34,456.21)); p+=dot(p,p+45.32); return fract(p.x*p.y); }
float ns(vec2 p){ vec2 i=floor(p), f=fract(p); f=f*f*(3.-2.*f);
  return mix(mix(h2(i),h2(i+vec2(1,0)),f.x), mix(h2(i+vec2(0,1)),h2(i+vec2(1,1)),f.x), f.y); }
float fbm(vec2 p){ float s=0., a=.5; for(int i=0;i<4;i++){ s+=a*ns(p); p=mat2(1.6,1.2,-1.2,1.6)*p+3.1; a*=.5; } return s; }
float ridge(vec2 p){ return 1.-abs(2.*fbm(p)-.94)*2.; }

const float HW = 1.14;                                  // half width of the eye opening
float corner(float s){ return mix(-.17,.03,s); }
float upO(float s){ return corner(s)+.62*pow(max(sin(PI*pow(s,.80)),0.),.78); }
float loO(float s){ return corner(s)-.35*pow(max(sin(PI*pow(s,1.22)),0.),.88); }
float loE(float s){ return mix(mix(loO(s),upO(s),.16), loO(s), clamp(open,0.,1.1)); }
float upE(float s){ return mix(loE(s)+.004, upO(s), open); }

// A row of tapered, slightly clumped lashes. dir=+1 grows up, -1 grows down.
float lashes(vec2 p, float count, float len, float dir, bool upper, float width){
  float m=0., base=(p.x+HW)/(2.*HW)*count;
  for(int k=-7;k<=7;k++){
    float id=floor(base)+float(k), s=(id+.5+.7*(h1(id+(upper?0.:77.))-.5))/count;
    if(s<.09||s>.985) continue;
    float rx=s*2.*HW-HW, ry=upper?upE(s):loE(s);
    float L=len*(.55+.6*h1(id*3.7+1.))*(.55+.75*smoothstep(.0,.75,s))*smoothstep(1.03,.9,s);
    float dy=(p.y-ry)*dir; if(dy<-.012||dy>L) continue;
    float t=pow(max(dy,0.)/L,.72);
    float lean=(s-.40)*1.55+.38*(h1(id*9.1)-.5);
    float x=rx+lean*L*t*(.55+.75*t);
    m=max(m, smoothstep(width*(1.12-t), width*.35*(1.-t), abs(p.x-x)));
  }
  return m;
}

void main(){
  vec2 p=(uv*2.-1.)*vec2(asp,1.); p*=1.03; p.y-=.0;
  // warp = "distorted" state: flesh crawls
  p+=warp*.05*(vec2(ns(p*3.+T*1.7),ns(p*3.+9.-T*1.3))-.5)*2.;
  float s=clamp((p.x+HW)/(2.*HW),0.,1.), xo=max(abs(p.x)-HW,0.);
  float U=upE(s), Lw=loE(s), U0=upO(s), L0=loO(s);
  float lum=0., bone=0., emi=0., alpha=0.;

  // ---------- skin ----------
  float above=p.y-U0, below=L0-p.y;
  float d=length(vec2(xo*2.3, max(max(above,below),0.)));
  float mid=smoothstep(.0,.10,s)*smoothstep(1.,.92,s);              // lid folds melt away at the corners
  float sn=pow(max(sin(PI*s),0.),.6);
  float creaseH=.035+.150*sn+.05*s;                              // eyelid fold height above the lash line
  float grain=fbm(p*vec2(17.,21.)), pore=h2(floor(p*230.));
  float wr=fbm(vec2(p.x*5.+2.,(p.y-U0*.8)*34.));                 // creases that follow the lid
  float feet=fbm(vec2(atan(p.y-.03,p.x-.75)*9.,length(p-vec2(.75,.03))*2.));
  if(p.y>Lw){                                                    // upper lid + brow bone
    float k=p.y-(U0+creaseH);
    float lidT=clamp((p.y-U)/max(U0+creaseH-U,.02),0.,1.);
    float lid=(.30+.42*sin(PI*pow(lidT,.75)))*(.72+.28*sn);      // convex eyelid over the ball
    lid+=.20*(1.-clamp(open,0.,1.))*exp(-pow((p.x-gaze.x*.4)/.45,2.))*sin(PI*lidT); // cornea bulge under a shut lid
    float brow=.62*exp(-max(k,0.)*4.6)*(.65+.35*sn);
    lum=mix(lid,brow,smoothstep(-.012,.03,k));
    lum*=1.-.92*mid*exp(-pow(k/.020,2.));                            // the fold itself
    lum*=1.-.45*exp(-pow((k-.075-.02*s)/.012,2.))*smoothstep(.2,.8,s);
  } else {                                                       // lower lid + bag
    float k=Lw-p.y;
    lum=.66*exp(-k*3.6)*(.55+.45*sn);
    lum*=1.-.55*exp(-pow((k-.115-.05*sn)/.018,2.));
    lum*=1.-.60*exp(-pow((k-.235-.07*sn)/.030,2.));
    lum+=.25*exp(-pow((k-.018)/.012,2.))*sn;                     // wet rim
  }
  float cross_=ridge(vec2(p.x*13.+p.y*4.,p.y*15.-p.x*3.));          // fine criss-cross of real skin
  lum*=.60+.50*grain+.85*(wr-.5)+.22*(pore-.5)-.22*smoothstep(.55,1.,cross_);
  if(p.y<Lw){ float cr=fbm(vec2(p.x*4.+7.,(L0-p.y)*30.)); lum*=.72+.75*cr; }
  lum*=mix(1.,.45+1.1*feet,smoothstep(.75,1.25,p.x)*.8);
  float fade=smoothstep(.50,.06,d+.16*(fbm(p*3.2+4.)-.5)+.02*(1.-sn));
  lum*=fade; alpha=smoothstep(.0,.5,fade);
  float gl0=exp(-d*5.); lum+=glow*.12*gl0; emi+=glow*.10*gl0*fade;

  // ---------- eyeball ----------
  float inside=smoothstep(-.004,.010,U-p.y)*smoothstep(-.004,.010,p.y-Lw)*step(xo,0.)*smoothstep(0.,.02,U-Lw);
  vec3 G=normalize(vec3(gaze,1.));
  vec2 ic;
  { vec2 c=vec2(0.,.075); float R=1.24; vec2 q=(p-c)/R; float qq=dot(q,q);
    vec3 n=vec3(q,sqrt(max(1.-qq,.0)));
    vec3 rt=normalize(cross(vec3(0,1,0),G)), uw=cross(G,rt);
    vec2 e=vec2(dot(n,rt),dot(n,uw)); float r=acos(clamp(dot(n,G),-1.,1.))/.355;
    ic=c+G.xy*R;
    float scale = form==1?1.32 : form==3?.80 : 1.; r/=scale;
    float th=atan(e.y,e.x); vec2 cs=vec2(cos(th),sin(th));

    // sclera
    float sc=.98*pow(max(n.z,0.),1.15)*(.86+.2*fbm(p*7.));
    vec2 vp=vec2(e.x,e.y); vp+=.16*(vec2(fbm(vp*5.+1.),fbm(vp*5.+8.))-.5);
    float reach=smoothstep(1.0,2.5,r+irr*.9);
    float v1=smoothstep(.80,.99,ridge(vp*vec2(3.0,5.2)+2.7));
    float v2=smoothstep(.80,.98,ridge(vp*vec2(8.,13.)+11.));
    float v3=smoothstep(.82,.98,ridge(vp*vec2(17.,25.)+31.));
    float vein=clamp(v1*(.35+reach)+v2*(.10+reach*.8)+v3*reach*(.35+irr),0.,1.)*(.55+.75*irr);
    float blotch=irr*smoothstep(.42,.75,fbm(vp*4.+20.));
    float sb=clamp(1.-vein*1.15-blotch*.9,0.,1.);
    sc*=1.-.62*vein-.35*blotch;
    float cx=smoothstep(.0,.17,s)*smoothstep(1.,.80,s);           // corners sink into shadow
    sc*=.30+.70*cx; sb*=.25+.75*cx;
    if(form==3){ sc*=.05+.25*vein; sb*=.0; }

    // caruncle: the wet pink bead in the inner corner
    float car=smoothstep(.105,.035,length((p-vec2(-1.035,-.150))*vec2(.8,1.25))); 
    sc=mix(sc,.42+.35*fbm(p*22.),car); sb=mix(sb,.12,car);

    // iris
    float P=pupil;
    if(form==1) P=.10;
    float ir, emI=0.; float f=clamp((r-P)/(1.-P),0.,1.);
    float w=.35*(fbm(cs*3.2+r*2.2)-.5);
    float fib=ns(vec2(th*0.,0.)+cs*(17.+5.*w)+vec2(f*1.1,-f*1.1)*.9);
    float fib2=ns(cs*(41.)+f*2.2+7.);
    float fur=fib*.62+fib2*.42;
    float crypt=smoothstep(.50,.72,fbm(cs*5.5+vec2(f*2.6,3.)))*smoothstep(.1,.35,f)*smoothstep(1.,.6,f);
    float coll=exp(-pow((f-.27-.05*w)/.055,2.));
    ir=.24+.80*pow(fur,1.35)*(1.1-.35*f)+.30*coll*(.5+fur);
    ir*=1.-.65*crypt;
    ir*=mix(1.,.10,smoothstep(.80-.16*fib,1.0,f));               // ragged limbal ring
    ir*=.72+.55*smoothstep(.35,-.5,e.y*2.6+e.x*.8);              // caustic opposite the light
    float ib=.10*fur;
    if(form==1){ ir=.60+.22*fur+.18*exp(-pow(f/.4,2.)); ir*=mix(1.,.25,smoothstep(.86,1.,r)); }
    if(form==3){ ir=.9*exp(-pow((r-.80)/.10,2.))*(.6+.7*fib)+.02; }
    if(form==5){ float tick=step(.55,fract(th/PI*18.+T*.12)), tick2=step(.8,fract(th/PI*30.-T*.2));
      ir=.10+.75*exp(-pow((r-.92)/.035,2.))+.65*tick*exp(-pow((r-.76)/.06,2.))+.55*tick2*exp(-pow((r-.58)/.035,2.))+.5*exp(-pow((r-P-.05)/.03,2.)); }
    ir*=1.+glow*1.0; emI=glow*(.35+.6*fur)*smoothstep(1.05,.6,r);

    // pupil
    float edge=.035*(fib-.5)+warp*.10*(fbm(cs*2.5+T*2.)-.5), pm;
    vec2 pe=e/(.355*scale);
    if(form==1){ float hw=.055+.17*P*0.+.20*max(pupil-.28,0.); pm=smoothstep(.03,-.03,length(vec2(pe.x/hw,pe.y/.80))-1.)+0.; pm=clamp(smoothstep(1.12,.90,length(vec2(pe.x/hw,pe.y/.80))+edge*2.),0.,1.); }
    else if(form==2){ vec2 g=abs(pe); float b=max(g.x-(.26+pupil*.5),0.); pm=smoothstep(.03,-.03,length(vec2(b,g.y))-(.10+pupil*.16)+edge); }
    else if(form==4){ pm=0.; for(int i=0;i<3;i++){ float a=float(i)*2.0944+T*.10+.5; pm=max(pm,smoothstep(.03,-.03,length(pe-vec2(cos(a),sin(a))*.34)-pupil*.44+edge)); } }
    else pm=smoothstep(.028,-.028,r-P+edge);
    ir*=1.-pm; ib*=1.-pm; emI*=1.-pm;
    // something small and lit, deep inside the pupil. brighter while it speaks or thinks.
    float core=exp(-dot(pe,pe)*70.)*(.10+.9*talk+.5*glow)*(form==4?0.:1.);
    ir+=core*(.7+.3*sin(T*31.)); emI+=core*.6;

    float im=smoothstep(1.03,.965,r+.05*(fib-.5));
    float L=mix(sc,ir,im), B=mix(sb,ib,im);

    // shade cast by upper lid + lashes, and the lower meniscus
    float sh=smoothstep(-.02,.26,U-p.y); L*=.20+.80*sh; B*=.45+.55*sh;
    L*=.62+.38*smoothstep(.0,.10,p.y-Lw);
    float men=exp(-pow((p.y-Lw-.016)/.010,2.))*(.35+.65*ns(vec2(p.x*16.,T*.4)));
    L+=.50*men*cx; B=max(B,men*.8*cx);

    // window reflection on the cornea
    vec2 wc=mix(vec2(0.,.075),ic,.72)+vec2(-.155,.185); vec2 wq=p-wc; wq.x+=wq.y*.10; wq.y+=wq.x*.10+wq.x*wq.x*.6;
    vec2 aw=abs(wq); float pane=smoothstep(.010,-.004,max(aw.x-.092,aw.y-.082))*smoothstep(.005,.013,min(aw.x,aw.y));
    pane*=smoothstep(-.01,.05,U-p.y);
    L=mix(L,1.,pane*.95); B=mix(B,1.,pane);
    vec2 dq=p-(mix(vec2(0.),ic,.8)+vec2(.17,-.13)); float dot2=exp(-dot(dq,dq)*2600.); L+=dot2*.8; B=max(B,dot2);

    lum=mix(lum,L,inside); bone=mix(bone,B,inside); emi=mix(emi,emI,inside); alpha=max(alpha,inside);
  }

  // ---------- lashes ----------
  float dir=open>.32?1.:-1.;
  float la=lashes(p,64.,.27,dir,true,.0125);
  float ll=lashes(p,44.,.115,-1.,false,.0085)*.85;
  float dark=max(la*.97,ll); lum*=1.-dark; bone*=1.-dark; emi*=1.-dark;
  lum*=1.-.90*exp(-pow((p.y-U)/.013,2.))*step(xo,0.)*mid;            // lash line
  alpha=max(alpha,dark*.9);

  // ---------- tears ----------
  if(tear>.001){
    for(int i=0;i<5;i++){ float fi=float(i), x0=-.62+.30*fi+.10*h1(fi+3.); float ss=(x0+HW)/(2.*HW);
      float y0=loE(ss), len=tear*(.25+.75*h1(fi*7.+1.))*.62; float yy=y0-p.y;
      float x1=x0+.018*sin(yy*17.+fi)+.02*(ns(vec2(yy*6.,fi))-.5);
      float tw=.010+.012*exp(-pow((yy-len)/.028,2.));
      float m=smoothstep(tw,tw*.35,abs(p.x-x1))*step(0.,yy)*smoothstep(len+.03,len,yy);
      lum=mix(lum,.62+.3*ns(vec2(yy*30.-T*3.,fi)),m); emi+=m*.12; alpha=max(alpha,m); }
  }
  // dust shed while distorted
  if(warp>.01){ vec2 g=p*26.; g.y+=T*1.4; vec2 id=floor(g); float hh=h2(id+7.);
    float m=step(1.-.055*warp,hh)*smoothstep(1.5,.6,length(p*vec2(.75,1.1)));
    lum=max(lum,m*.75*(1.-inside)); alpha=max(alpha,m); }

  o=vec4(clamp(lum,0.,1.),clamp(bone,0.,1.),clamp(emi,0.,1.),clamp(alpha,0.,1.));
}`;

export const POST = `#version 300 es
precision highp float;
in vec2 uv; out vec4 o;
uniform sampler2D tex, atlas;
uniform vec2 res, tres; uniform float cell, T, glitch, nG, backing, flash;
uniform int mode;
uniform vec3 tone, pale;
float h2(vec2 p){ p=fract(p*vec2(123.34,456.21)); p+=dot(p,p+45.32); return fract(p.x*p.y); }
vec3 ramp(float l,float b,float e){                         // one hue: black -> tone -> hot tone, bone only where wet
  vec3 c=tone*(.10*smoothstep(0.,.08,l)+1.02*pow(l,1.12));
  c+=(vec3(1.)-tone)*tone*.35*smoothstep(.65,1.,l);
  c=mix(c,pale*pow(l,1.05)*1.06,b*.88);
  return c+tone*e*.75;
}
vec4 S(vec2 u,float lod){ return textureLod(tex,clamp(u,.002,.998),lod); }
void main(){
  vec2 px=uv*res; vec2 cs=mode==0||mode==4?vec2(cell,cell*1.7):vec2(cell);
  if(mode==1) cs=vec2(1.);
  vec2 id=floor(px/cs), f=fract(px/cs), cu=(id+.5)*cs/res;
  // tearing: bands of rows slip sideways
  float band=floor(cu.y*18.), tk=floor(T*13.);
  float slip=(step(1.-.55*glitch,h2(vec2(band,tk)))*(h2(vec2(band+3.,tk))-.5)*.22 + (h2(vec2(id.y,tk))-.5)*.02)*glitch;
  cu.x+=slip; vec2 pu=uv+vec2(slip,0.);
  float lod=max(log2(cs.y*tres.y/res.y)-1.0,0.);
  vec4 c=S(cu,lod), fine=S(pu,max(lod-1.3,0.));
  vec4 b1=S(pu,4.2), b2=S(pu,5.4);
  vec3 bloom=tone*(b1.r*.10+b2.r*.09)+tone*(b1.b*.55+b2.b*.75);
  float l=c.r, A=c.a; vec3 col;
  if(mode==0||mode==4){
    float j=(h2(id+floor(T*7.))-.5)*(.05+.5*glitch);
    float g=clamp(pow(l,.70)*1.16+j*step(.03,l),0.,.999);
    float gi=mode==4?(l<.05?0.:1.+step(.5,h2(id+floor(T*2.+h2(id)*9.)))):floor(g*nG);
    float row=mode==4?1.:0.;
    float cov=textureGrad(atlas,vec2((gi+f.x)/nG,(row+1.-f.y)/2.),vec2(1./(nG*cs.x),0.),vec2(0.,.5/cs.y)).r;
    vec3 ink=ramp(pow(mix(l,fine.r,.5),.82),mix(c.g,fine.g,.4),c.b);
    col=ink*(cov*2.0+.24); 
  } else if(mode==2){                                          // halftone
    float r=.74*sqrt(clamp(l*1.05,0.,1.)), dd=length(f-.5); float aa=.9/cell;
    col=ramp(max(l,.35)*1.1,c.g,c.b)*smoothstep(r*.72+aa,r*.72-aa,dd)*step(.02,l);
  } else if(mode==3){                                          // copperplate engraving
    float w=clamp(fine.r*1.02,0.,1.); vec2 q=pu*res/cell; float ln=abs(fract(q.y*.8+.22*sin(q.x*.05)+fine.r*.9)-.5)*2.;
    float aa=1.4/cell; col=ramp(max(w,.45),fine.g,fine.b)*smoothstep(1.-w-aa,1.-w+aa,ln+.02)*step(.03,w);
  } else {                                                     // flesh: straight render, grain + scanlines
    vec4 k=S(pu,0.); float gr=h2(px+fract(T)*91.)-.5;
    col=ramp(clamp(k.r+gr*.055*step(.01,k.a),0.,1.),k.g,k.b)*(.90+.10*sin(px.y*2.1)); A=k.a;
  }
  col+=bloom; col*=1.+flash; 
  float ga=clamp(max(max(bloom.r,bloom.g),bloom.b)*1.2,0.,.8);
  float al=clamp(max(A*.94,ga),0.,1.); al=max(al,backing);
  o=vec4(min(col,vec3(al)),al);
}`;
