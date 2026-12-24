// Render a single frame in logical GUI coordinates. The layer is transparent.
const CUT=3.24, LENGTH=5.5;
const ranks=['Bronze','Silber','Gold','Platin','Diamant','Champion'];
const limits=[0,100,300,700,1300,1800], demo=[43,200,510,965,1580,1950];
const hue=['#ff8439','#b6ddff','#ffc027','#1dffcb','#23bfff','#e046ff'];
const cold=['#ffcc6e','#effbff','#fff08a','#8efbff','#9befff','#ff8cee'];
const TAU=Math.PI*2, sat=v=>Math.min(1,Math.max(0,v)), ease=v=>(v=sat(v),v*v*(3-2*v));
const ramp=(t,a,b)=>ease((t-a)/(b-a)), peak=(t,c,r)=>Math.exp(-((t-c)**2)/(r*r));
const frac=x=>x-Math.floor(x), rand=n=>frac(Math.sin(n*12.9898+78.233)*43758.5453);
const ri=Math.round;
function makeCanvas(w,h){let c=document.createElement('canvas');c.width=w;c.height=h;return c}
function ascentState(t,from,to,start=demo[from],finish=demo[to]){
  let u=sat((t-.18)/1.8);
  const a=limits[from],b=limits[from+1],next=limits[to];
  const fill=u*.32+.68*(u*u*(3-2*u)), hit=t>=CUT;
  const count=hit?Math.round(next+(finish-next)*ramp(t,CUT+.20,CUT+1.50)):Math.min(b,Math.floor(start+(b-start)*fill+1e-5));
  const portion=hit?(to===5?1:(count-next)/(limits[to+1]-next)):(count-a)/(b-a);
  const scale=hit ? 1+.29*peak(t,CUT+.195,.16)-.052*peak(t,CUT+.46,.11)+.017*peak(t,CUT+.64,.14) : 1-.22*ramp(t,2.88,3.18);
  return {count,portion,hit,scale,bar:75+ri(210*portion),tier:hit?to:from};
}
// Suppress the secondary glow smoothly under type. The stream layer always
// comes AFTER this mask. Identical geometry in the browser and the pack.
let backdropMask;
function veilBackground(g){
  if(!backdropMask){
    backdropMask=makeCanvas(360,288);
    const b=backdropMask.getContext('2d'),img=b.createImageData(360,288);
    for(let y=0;y<288;y++)for(let x=0;x<360;x++){
      const dx=Math.abs(x-180);
      function gap(cx,cy,w,h,soft){
        return ease(Math.hypot(Math.max(0,Math.abs(dx-cx)-w),Math.max(0,Math.abs(y-cy)-h))/soft);
      }
      let a=ramp(y,80,89)*(1-ramp(y,233,240))*(1-ramp(dx,116,127));
      a*=gap(95,171,24,11,6)*gap(0,177,49,8,7)*gap(0,197,61,7,5)*gap(118,224,7,5,6);
      img.data[(y*360+x)*4+3]=ri(255*a);
    }
    b.putImageData(img,0,0);
  }
  g.save();g.globalAlpha=1;g.globalCompositeOperation='destination-in';g.drawImage(backdropMask,0,0);g.restore();
}
function streamPose(v,side,b){
  // Pass between the trophy count and each side label, then bend inwards.
  const d=79-25*v-17*v*v-2*v*v*v;
  const twist=Math.sin(Math.PI*v)*(2.25*Math.sin(10*v+2.35*b)+.85*Math.sin(21*v-b));
  return [180+side*(d+twist),223-95*v];
}
function drawEnergy(g,t,from,to,progress,hiddenHero){
  const c=hue[to], hi=cold[to], gold='#ffc948', bright='#fffbe2',ice='#f2ffff';
  const X=180,Y=128,dr=t-CUT;
  const f=ramp(t,.18,2),hot=ramp(t,1.91,2.84)*(1-ramp(t,3.01,3.21)),over=ramp(t,2.01,2.94),arrival=ramp(t,2.79,3.18);
  const crest=peak(dr,-.025,.137);
  g.clearRect(0,0,360,288);g.save();
  g.beginPath();g.rect(14,80,332,184);g.clip();
  const dot=(x,y,w,h,color,a=1)=>{if(a<.03)return;g.globalAlpha=sat(a);g.fillStyle=color;g.fillRect(ri(x),ri(y),ri(w),ri(h))};
  function glow(x,y,r,col,a,ry=r){
    if(a<.02||r<.2||ry<.2)return;
    g.save();g.translate(x,y);g.scale(r,ry);let v=g.createRadialGradient(0,0,0,0,0,1);
    v.addColorStop(0,col);v.addColorStop(.4,col+'9a');v.addColorStop(1,col+'00');g.fillStyle=v;g.globalAlpha=sat(a);g.fillRect(-1,-1,2,2);g.restore();
  }
  function line(x1,y1,x2,y2,color,a,width=1){
    const steps=Math.max(1,Math.ceil(Math.max(Math.abs(x2-x1),Math.abs(y2-y1))));
    for(let i=0;i<=steps;i++)dot(x1+(x2-x1)*i/steps,y1+(y2-y1)*i/steps,width,width,color,a);
  }
  function star(x,y,r,col,a){
    if(a<.035)return; r=ri(r);glow(x,y,r*1.98+1,col,.62*a);
    dot(x-r,y,r*2+1,1,col,a*.91);dot(x,y-r,1,2*r+1,col,a);
    if(r>2){dot(x-1,y-1,3,3,col,.91*a);dot(x-1,y,3,1,ice,a);dot(x,y-1,1,3,ice,a)}
    dot(x,y,1,1,ice,a);
  }
  function ring(x,y,r,stretch,col,alpha,thick,spin,parts=1){
    if(alpha<.025||r<1)return;
    let n=ri(r*7);
    for(let j=0;j<n;j++){
      const a=TAU*j/n, k=frac(a*parts/TAU+spin);
      if(parts>1&&k>.75)continue;
      dot(x+r*Math.cos(a),y+stretch*r*Math.sin(a),thick,thick,col,alpha*(parts===1?1:.42+.58*Math.sin(Math.PI*k/.76)));
    }
  }
  // The fully loaded rail compresses before the hit. Only the rail kicks.
  if(t<CUT){
    let x=progress.bar, charge=ramp(t,.08,.56)*(1-ramp(t,2.95,3.217)),len=x-75;
    const wind=ramp(t,.36,1.9), preload=peak(t,1.88,.085);
    const smash=peak(t,2.015,.084), echo=peak(t,2.163,.076);
    const punch=ri(3*smash-1.6*echo+peak(t,2.30,.068)-1.5*preload);
    let beat=.5+.5*Math.sin(t*9+Math.pow(over,2)*4+t*t*1.2);
    g.save();g.translate(0,punch);
    glow(75+len/2,224,len*.71,c,(.24+.26*wind+.39*hot)*charge,7+8*hot+beat*2);
    dot(75,221,len,5,c,(.34+hot*.49)*charge);
    dot(75,222,len,2,hi,(.38+.51*hot)*charge);
    dot(75,222,len,1,ice,(.47+.45*hot)*charge);
    for(let j=0;j<3;j++){
      let m=frac(t*.92+.18*t*t+j/3)*Math.max(1,len+12);
      for(let v=0;v<8;v++)if(m-v>=0&&m-v<len-1)dot(75+m-v,221,1,5,ice,(1-v/8)*charge*.74);
    }
    glow(x,223,13+hot*6+wind*5,hi,.78*charge);
    if(t<2.08){
      for(let j=0;j<20;j++){
        const u=frac(rand(j+450)+t*(.96+rand(j)*1.58)+wind*.41);
        const px=x-u*(9+rand(31+j)*34),py=223+(j%2?1:-1)*u*(5+rand(j)*9);
        let a=wind*(1-u)*charge;
        if(px<76)continue;
        line(px,py,Math.max(75,px-2-5*wind*(1-u)),py,j%3?hi:gold,a);
      }
      glow(x-6,223,26,c,wind*.85,10);
      dot(x-10,222,10,3,ice,wind);
      for(let j=0;j<5;j++)dot(x-3-Math.abs(2-j),219+2*j,3,2,bright,wind);
      for(let k=0;k<2;k++){
        const q=frac(t*.27+t*t*.525+k*.5);
        const px=75+len*q;
        glow(px,223,13,hi,wind*.87,6);
        for(let l=-3;l<=3;l++)dot(px-Math.abs(l),223+l,2,1,ice,wind*.97);
      }
    }
    star(x,223,4+beat*2+wind*2,c,charge);
    if(hot>.01){
      for(let sign of [-1,1]){
        let y=sign>0?227:219;
        dot(75,y,len,1,gold,hot*(.7+beat*.3));
        for(let j=0;j<2;j++){
          let py=y;
          for(let dx=0;dx<len;dx+=4){
            let pointer=frac(t*1.58+j*.5);
            let ny=y+sign*hot*(.7+5*rand(dx+sign*32+j+Math.floor(t*28)*19));
            line(75+dx,py,75+Math.min(dx+4,len),ny,j?hi:bright,hot*(.1+.86*peak(dx/len,pointer,.21)));py=ny;
          }
        }
      }
      glow(180,224,132,gold,hot*(.45+beat*.25),12);dot(75,223,len,2,bright,hot);
    }
    for(let i=0;i<64;i++){
      let u=frac(rand(i)+t*(.69+rand(i+60)*1.12)+f*.21),p=rand(i+21);
      let xx=75+len*p+Math.sin(i)*u*6,yy=222-u*(5+rand(i+72)*13+hot*8);
      let a=charge*(1-u)*(.53+.81*hot);
      if(i%8===0)star(xx,yy,1+2*hot,i%16?hi:gold,a);else dot(xx,yy,1,1+hot*2,i%5?hi:gold,a);
    }
    // Impact wave races back across the bar. A second pair converges on
    // the launch points. These accents line up with the 20 Hz sample ticks.
    if(t>=1.90&&t<3.22){
      const fHit=ramp(t,1.90,2.0)*(1-ramp(t,2.0,2.36));
      const release=peak(t,2.79,.105);
      const pulse=sat(smash+.54*echo+.61*release);
      const live=ramp(t,1.90,2.0)*charge;
      const half=ri(3+3*pulse+1.5*hot*beat);
      glow(180,223,126,c,live*(.66+.23*pulse),14+12*pulse);
      dot(75,223-half,210,2*half+1,c,live*.89);
      for(const s of [-1,1]){
        dot(75,223+s*half,210,1,hi,live);
        dot(77,223+s*(half+1),206,1,gold,live*(.55+.45*beat));
        dot(74,223+s*(half+2),212,1,c,live*pulse*.64);
        const anchor=180+s*79;
        glow(anchor,223,17+12*pulse,c,live,13+9*pulse);
        for(let l=0;l<3;l++){
          const q=frac((t-2)*1.45+l/3);
          let u=180+s*(79*q);
          for(let k=-3;k<=3;k++)dot(u-s*Math.abs(k),223+k,2,1,ice,live*.93);
        }
        // Three pixel-art fins on each end catch the recoil.
        for(let k=0;k<3;k++){
          let xx=180+s*(104-k*4),h=half+ri((4-k)*(.7+pulse));
          dot(xx-1,223-h,3,2*h+1,c,live);
          dot(xx,223-h,1,2*h+1,k?hi:gold,live);
        }
      }
      dot(76,221,208,5,hi,live*.74);
      dot(76,222,208,3,ice,live*(.48+.38*beat));
      // Short specular accents chase each other across the charged core.
      for(const s of [-1,1]){
        let u=frac((t-2)*2.34),px=180+s*(88*u);
        for(let l=0;l<=13;l++)dot(px-s*l,221,2,5,ice,(1-l/14)*live);
        dot(px,219,1,9,ice,live);
      }
      if(fHit>.01){
        const q=sat((t-1.984)/.38),px=284-207*(1-(1-q)**1.43);
        glow(px,223,36,gold,fHit,21);
        glow(px,223,21,ice,fHit,19);
        dot(75,223-ri(5*fHit),210,1+2*ri(5*fHit),bright,fHit*.9);
        star(px,223,4+10*fHit,gold,fHit);
        star(282,223,4+11*smash,ice,fHit);
      }
      // A sharp burst at the stop, then the reflected pulse hits the opposite cap.
      for(const s of [1,-1]){
        const age=t-(s>0?1.968:2.274);
        if(age<0||age>.46)continue;
        const u=age/.46, speed=1-(1-u)**3,fade=(1-ramp(u,.12,1))*(s>0?1:.78);
        const x=180+s*101,y=223;
        const r=6+24*speed;
        glow(x,y-4,r*1.14,gold,.67*fade,r*1.5);
        for(let j=0;j<21;j++){
          const ang=(.085+.60*rand(672+j))*Math.PI;
          const vx=-s*Math.cos(ang),vy=-Math.sin(ang);
          const reach=(.69+.66*rand(121+j))*r;
          const a0=(.25+.72*speed)*reach,m=reach+3;
          const col=j%3===0?hi:j%3===1?bright:gold;
          line(x+vx*a0,y+vy*a0,x+vx*m,y+vy*m,col,fade*(.43+.56*rand(j+911)),j%5===0?2:1);
          if(j%5===0)star(x+vx*m,y+vy*m,2,col,fade);
        }
        for(let j=0;j<=60;j++){
          const angle=(j/60)*Math.PI*.73;
          const xx=x-s*r*Math.cos(angle),yy=y-r*Math.sin(angle);
          dot(xx,yy,1,1,hi,fade*(.88-.34*speed));
        }
        star(x,y-1,4+10*(1-speed),bright,fade);
      }
      // Hot, luminous fragments thrown clear of the rail, slowing as they rise.
      for(let j=0;j<68;j++){
        const sx=76+rand(300+j)*208;
        const u=(t-1.98-.07*rand(j+365)-.15*(284-sx)/208)/(.42+.33*rand(j+17));
        if(u<0||u>1)continue;
        const dir=j%4===0?1:-1;
        const height=dir===1?10+10*rand(j+7):(Math.abs(sx-180)<64?10:21)+11*rand(j+13);
        const vx=27*(rand(j+73)-.5);
        const px=sx+vx*u,py=223+dir*height*(2.5*u-1.5*u*u);
        const strength=(1-ramp(u,.18,1))*live;
        const color=j%3?hi:gold;
        line(px,py,px-vx*.19*(1-u),py-dir*(1-u)*height*.33,color,strength*.76,j%7===0?2:1);
        if(j%6===0)star(px,py,2+1.2*(1-u),color,strength);
        else dot(px,py,1,2,ice,strength);
      }
    }
    g.restore();
  }
  const pull=ramp(t,1.88,2.8)*(1-ramp(t,3.15,CUT+.09));
  if(pull>.01){
    for(let i=0;i<70;i++){
      let u=frac(rand(i*13)+t*(.56+.51*rand(i+51))+arrival*.5);
      let a=rand(i+312)*TAU+u*.88+arrival*.35;
      let r=30+u*5+(1-u)*(34+rand(i+122)*29);
      let ax=X+Math.cos(a)*r,ay=Y+Math.sin(a)*r*.69;
      let v=pull*Math.sin(u*Math.PI);if(i%6===0)star(ax,ay,2,i%3?hi:gold,v);else dot(ax,ay,1,2,i%3?hi:gold,v);
    }
    ring(X,Y,45-9*arrival,.83,c,pull*.88,1,t*1.13,8);
    ring(X,Y,48-8*arrival,.83,bright,pull*.62,1,-t*1.24,4);
  }
  if(dr>=-.26&&dr<1.91){
    let u=sat(dr/1.76), fwd=1-(1-u)**3;
    let shock=1-(1-sat(dr/.62))**2, power=peak(dr,.055,.24);
    for(let i=0;i<42;i++){
      let a=TAU*(i+rand(i+600)*.72)/42;
      let rx=Math.cos(a),ry=Math.sin(a)*.58;
      let len=28+rand(i+50)*70,inner=12+26*shock;
      const alpha=power*(.35+.65*rand(i*17));
      if(dr>-.09)for(let k=0;k<4;k++)line(X+rx*inner-ry*k,Y+ry*inner+rx*k,X+rx*(len+shock*28),Y+ry*(len+shock*28),i%4?c:gold,alpha*(.54-k*.11));
    }
    if(dr>=0){
      ring(X,Y,8+107*shock,.63,hi,Math.pow(1-shock,.70),2,0);
      ring(X,Y,15+107*shock,.63,ice,(1-shock)*.88,1,0);
      ring(X,Y,28+105*shock,.58,gold,(1-shock)*.79,1,dr,11);
      for(let i=0;i<121;i++){
        let a=rand(i*59+498)*TAU, len=32+rand(i*4+33)*94;
        let life=.58+rand(i+11)*1.34,v=sat(dr/life),w=1-(1-v)**3;
        let xx=X+Math.cos(a)*(14+len*w),yy=Y+Math.sin(a)*(.56*len*w+7)+27*v*v-7*w;
        let alpha=(1-ramp(v,.48,1))*(.71+.28*Math.sin(v*13+i));
        const col=i%4==0?gold:i%4==1?hi:c;
        if(i%5==1)star(xx,yy,1+3*(1-v),col,alpha);
        else line(xx,yy,xx-Math.cos(a)*10*(1-v)**5,yy-Math.sin(a)*7*(1-v)**5,col,alpha,i%4===0?2:1);
      }
    }
    if(hiddenHero)hiddenHero();
    glow(X,Y,77,c,.78*crest,53);glow(X,Y,41,ice,.99*crest,43);
    glow(X,Y,120,hi,crest,6);
    dot(X-93*crest,Y,186*crest,1,ice,crest);star(X,Y,17*crest,ice,crest);
  }
  g.restore();
  veilBackground(g);
  // Last pass, no clipping boxes. Both travelling cores keep their full
  // width even where the previous text mask crossed the trails.
  if(t>2.005 && t<3.24){
    g.save();
    const launch=ramp(t,2.005,2.13)*(1-ramp(t,2.87,3.15));
    for(const side of [-1,1]){
      const [x0,y0]=streamPose(0,side,0);
      glow(x0,y0,16,c,.91*launch,14);
      star(x0,y0,5+2*Math.cos(t*25),hi,launch);
      // The leading pulse lights the trail. The tail follows the last pulse up.
      let tip=sat((t-2.025)/.73),tail=sat((t-2.62)/.54);
      for(let n=0;n<100;n++){
        const u=n/100;
        if(u>tip||u<tail)continue;
        const a=launch*ramp(tip-u,0,.08)*ramp(u-tail,0,.09)*(.58+.17*Math.sin(20*u-t*18));
        const [x,y]=streamPose(u,side,1);
        if(n%3===0)glow(x,y,7,c,.34*a);
        dot(x-1,y,3,2,c,.66*a);
        dot(x,y,1,1,hi,a);
        if(n%8===0){
          const p=frac(17.5*u+1.8*t);
          dot(x+side*(4+2*Math.sin(u*144))*Math.cos(117*u),y-6*p,1,2,n%3?hi:gold,a*(1-p));
        }
      }
      for(let b=0;b<5;b++){
        const p=(t-2.025-b*.135)/(.73-b*.028);
        if(p<0||p>1.41)continue;
        const col=b%2?gold:c;
        for(let j=28;j>=0;j--){
          let v=p-j*.013;if(v<=.001||v>=1)continue;
          const [xx,yy]=streamPose(v,side,b),[px,py]=streamPose(Math.max(0,v-.014),side,b);
          const a=(1-j/29)**1.14*ramp(v,0,.07)*(1-ramp(v,.92,1));
          if(j%3===0)glow(xx,yy,7,col,a*.55);
          line(px-1,py,xx-1,yy,col,a*.83,j<9?3:2);
          line(px,py,xx,yy,j<10?ice:col,a,j<4?2:1);
          if(!j)star(xx,yy,b===4?4:3,col,a);
        }
      }
    }
    g.restore();
  }
}
