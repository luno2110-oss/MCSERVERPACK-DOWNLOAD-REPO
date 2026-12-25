// Kuby | Die Zeitbasis ist in Sekunden. Alle Koordinaten innerhalb der Motive
// beziehen sich auf die Originaltexturen, unabhängig vom Ausschnitt der Seite.
const atmosphere=$('#ambience').getContext('2d');
const ShopScenery=(()=>{
 const {sin,cos,PI,abs,max,min,round,floor,ceil,sqrt,pow}=Math, TAU=2*PI;
 const sat=x=>min(1,max(0,x)), smooth=x=>(x=sat(x), x*x*(3-2*x)),wrap=(v,n=1)=>((v%n)+n)%n;
 const rnd=n=>{let v=Math.imul(n+16801,0x793f5e1b);v=Math.imul(v^(v>>>15),0x92d68ca3);return ((v^(v>>>13))>>>0)/4294967296};
 const ctx=(w,h)=>can(w,h).getContext('2d',{willReadFrequently:true});
 const poly=(c,p)=>{c.beginPath();for(const [x,y] of p)c.lineTo(x,y);c.closePath()};
 function shape(c,p,col){poly(c,p);c.fillStyle=col;c.fill()}
 function glow(c,x,y,r,color,strength){
  if(strength<.001)return;
  const q=c.createRadialGradient(x,y,0,x,y,r);
  q.addColorStop(0,color);q.addColorStop(.4,color+'88');q.addColorStop(1,color+'00');
  c.save();c.globalAlpha=sat(strength);c.globalCompositeOperation='lighter';c.fillStyle=q;
  c.fillRect(x-r,y-r,2*r,2*r);c.restore();
 }
 function rect(c,x,y,w,h,color,alpha=1){c.globalAlpha=sat(alpha);c.fillStyle=color;c.fillRect(round(x),round(y),round(w),round(h));c.globalAlpha=1}
 function pin(c,x,y,r,a,col='#bcfff6'){
  if(a<.018)return;
  glow(c,x,y,2.1*r,col,a*.19);
  const w=max(1,round(a*r*.74)),h=max(1,round(a*r));
  rect(c,x-w,y,2*w+1,1,col,a*.93);rect(c,x,y-h,1,2*h+1,col,a*.93);
  rect(c,x-1,y-1,3,3,col,a*.68);rect(c,x,y,1,1,'#ffffff',a)
 }
 // Ein Windfeld über die ganze Szene. Nur die Stoffkanten hinter der Stange folgen ihm.
 function wind(t,x=0){const u=t*TAU/16,p=.0019*x;return .57*sin(3*u-p)+.31*sin(5*u+.44-p)+.19*sin(8*u-1.42-p)}
 // Die äußere Kontur jeder Fahne ist von Hand gesetzt. In den Aussparungen
 // wird das Mauerwerk unter dem Saum sichtbar. Kein rechteckiges Umfeld im Stoff.
 function cloth(base,points,amp,phase=0){
  const xs=points.map(a=>a[0]),ys=points.map(a=>a[1]);
  const x=min(...xs),y=min(...ys),w=max(...xs)-x+1,h=max(...ys)-y+1;
  const tex=ctx(w,h);tex.save();tex.translate(-x,-y);poly(tex,points);tex.clip();tex.drawImage(base.canvas,0,0);tex.restore();
  // Am blauen Tuch ist der Rand aus gestuften Goldpixeln aufgebaut.
  // Nur diese Saumpixel bewegen, das Mauerwerk unter dem V bleibt stehen.
  const source=base.getImageData(x,y,w,h),fabric=tex.getImageData(0,0,w,h),clothMask=fabric.data;
  if(amp>=7){
   const src=source.data;
   for(let j=0;j<h;j++)for(let i=0;i<w;i++){
    let k=4*(j*w+i),xx=x+i,yy=y+j;
    if(yy<(x<500?232:239))continue;
    const dx=xx-(x<500?64:1207),limit=(x<500?240:245)+abs(dx)*1.3;
    const gold=src[k]>src[k+2]+26&&src[k]>128;
    const inside=yy<limit-5||(gold&&yy<limit+9);
    for(let n=0;n<4;n++)clothMask[k+n]=inside?src[k+n]:0;
   }
   tex.putImageData(fabric,0,0);
  }
  const raw=base.getImageData(x-5,y,w+10,h+9),a=raw.data;
  const c0=a.slice(),stride=(w+10)*4;
  for(let j=0;j<h;j++){
   let l=0,r=w-1;while(l<w&&clothMask[4*(j*w+l)+3]<24)l++;
   while(r>=0&&clothMask[4*(j*w+r)+3]<24)r--;
   for(let i=l;i<=r;i++){
    let k=4*(i+5)+j*stride;if(clothMask[4*(j*w+i)+3]<20)continue;
    let edge=i-l<r-i?l-3:r+3;
    let src=4*(edge+5)+j*stride;
    if(j>h*.55&&i-l>5&&r-i>5)src= 4*(i+5)+(h+min(6,(j%4)))*stride;
    if(amp>=7){
     if(j+y>(x<500?229:236)&&i>6&&i<w-7)src=4*(i+5)+(h+1)*stride;
     else src=4*(i<w/2?2:w+7)+j*stride;
    }
    for(let n=0;n<3;n++)a[k+n]=c0[src+n]*.84;
   }
  }
  base.putImageData(raw,x-5,y);
  const silk=ctx(w,h);
  return (c,t)=>{
   const u=TAU*t/16,b=wind(t,x),p=phase+u*3-x*.002;
   silk.clearRect(0,0,w,h);silk.drawImage(tex.canvas,0,0);
   silk.globalCompositeOperation='source-atop';
   const beam=silk.createLinearGradient(0,0,w,h*.34),f=.5+.24*sin(p-.8);
   beam.addColorStop(0,'#2c061121');beam.addColorStop(f-.24,'#0e00142b');
   beam.addColorStop(f,amp>=7?'#fff7d513':'#fff7d50b');beam.addColorStop(f+.22,'#1401162e');beam.addColorStop(1,'#05061b00');
   silk.fillStyle=beam;silk.fillRect(0,0,w,h);silk.globalCompositeOperation='source-over';
   let top=0,dx=0;
   for(let j=1;j<=h;j++){
    const s=j/h,d=round(amp*s*(.42+.9*wind(t-s*.74,x)+.36*sin(6*u-5*s+phase)+.17*b));
    if(j===h||dx!==d){c.drawImage(silk.canvas,0,top,w,j-top,x+dx,y+top,w,j-top);dx=d;top=j}
   }
  }
 }
 // Faltenlicht folgt den originalen roten Stoffpixeln. Kein Licht auf den Säulen.
 function velvet(base,x,y,w,h,sign){
  const a=ctx(w,h);a.drawImage(base.canvas,x,y,w,h,0,0,w,h);let d=a.getImageData(0,0,w,h);
  for(let k=0;k<d.data.length;k+=4){const [r,g,b]=[d.data[k],d.data[k+1],d.data[k+2]];
   d.data[k+3]=r>32&&r>g*3.4&&r>b*1.6?min(245,r+43):0
  }
  a.putImageData(d,0,0);
  return (c,t)=>{
   c.save();c.globalCompositeOperation='lighter';
   for(let j=0;j<h;j+=3){let f=wind(t-j*.009,x);c.globalAlpha=.084+.075*sin(t*TAU*4/16-.035*j+sign);
    c.drawImage(a.canvas,0,j,w,3,x+round(f*j/h*sign*2),y+j,w,3)}
   c.restore()
  }
 }
 // Das Metall bleibt im Original. Nur die bereits gemalte Flamme über dem
 // Schalenrand wird ersetzt. Die Halterung bestimmt die Standlinie des Feuers.
 function brazier(base,cx,by,size,seed,kind='castle'){
  const small=kind==='treasury',ruby=kind==='ruby';
  const rim=dx=>small?round(by+max(0,(seed%2?-dx:dx)-1)*.185):by;
  const hw=small?22:ruby?13:29,hh=small?44:ruby?26:72;
  const data=base.getImageData(cx-hw,by-hh,2*hw,hh+6),ar=data.data;
  for(let dy=-hh;dy<5;dy++)for(let dx=-hw;dx<hw;dx++){
   if(by+dy>=rim(dx))continue;
   const k=((dy+hh)*2*hw+dx+hw)*4,a=smooth((hw-abs(dx))/5)*smooth((hh+dy)/6);
   // Schattenfugen der Steine sind fest im Raum verankert.
   let b=small?(((-dy+6)%16)<2?.64:1):ruby?1:(((-dy+4)%37)<3?.83:1);
   b*=.98+.03*sin(floor(dx/6)*3.2+floor(dy/15));
   const col=small?[146,57,15]:ruby?[193,86,18]:[187,103,63];
   for(let n=0;n<3;n++)ar[k+n]+=(min(ar[k+n],col[n]*b)-ar[k+n])*a;
  }
  base.putImageData(data,cx-hw,by-hh);
  const cell=small?2:ruby?2:4,colors=['#e9510c','#ff8511','#ffb414','#ffdc31','#fff58b','#fffde8'];
  return (c,t)=>{
   const u=TAU*t/16,ph=seed*2.41,air=wind(t,cx),lift=sin(21*u+ph)*.075+.074*sin(39*u+ph)+.041*sin(61*u-ph)+.036*sin(9*u+ph);
   const wide=size*(1+lift),power=.72+lift+.09*cos(33*u+ph);
   const tilt=size*(.1+.19*air+.06*sin(17*u+ph));
   glow(c,cx+tilt*.5,by-size*.37,size*1.58,'#ff760f',power*.29);
   glow(c,cx,by-size*.22,size*.8,'#ff9b0a',power*.52);
   c.save();c.beginPath();c.moveTo(cx-hw,by-hh-16);c.lineTo(cx+hw,by-hh-16);
   for(let dx=hw;dx>=-hw;dx-=2)c.lineTo(cx+dx,rim(dx));c.closePath();c.clip();
   // Verschiedene Zungen entstehen in derselben Wärmequelle. Der Wind
   // verschiebt nur den oberen Teil, der Kern bleibt fest am Brenner.
   for(let j=0;j*cell<wide*1.22;j++){
    const v=j*cell/wide,l=v*v;
    const shear=tilt*l+size*v*(.071*sin(32*u-5*v+ph)+.043*sin(50*u-9*v-ph));
    for(let i=-ceil(hw/cell);i<ceil(hw/cell);i++){
     let d=((i+.5)*cell-shear)/size;
     const flame=1.02-v-abs(d)*2.28+(.044+.06*v)*sin(i*1.95+ph+28*u-7*v);
     let L=.55-v-abs(d+.24+.06*sin(20*u-6*v+ph))*3.25+.095*sin(26*u+ph-2*v);
     let R=.65-v-abs(d-.18-.072*sin(27*u+5*v-ph))*3.75+.115*sin(32*u-ph-4*v);
     let hot=max(flame,L,R)+.034*sin(i+u*51-j+ph);
     hot+=.085*sin(i*1.41+4.3*sin(24*u+ph)+v*3.1)*max(0,1.14-v);if(hot<.015)continue;
     let level=min(5,max(0,floor(hot*6.8+(.23-v*.2))));
     rect(c,cx+i*cell,by+cell-j*cell-cell,cell,cell,colors[level],level?1:.86)
    }
   }
   c.restore();
   for(let i=0;i<3;i++){
    const z=wrap((i===0?10:7)*t/16+i*.37+seed*.13);
    const ix=cx+size*(.17*sin(i*7+seed+z*2.9)+.14*(i-1))+tilt*z*2;
    const iy=by-size*(.54+z*.87),a=sin(z*PI)**1.35;
    if(!ruby&&(!small||iy>by-57))rect(c,ix,iy,cell*.83,cell*(i===0?1.38:.79),i?'#ffcd42':'#fff79a',a*.96)
   }
   glow(c,cx,by-2,size*.42,'#ffb72a',power*.4)
  }
 }

 // Die Wolken werden mit ihren originalen Pixelstufen aus der Himmelstextur
 // gelesen. Festung, Sterne und Bergkämme bleiben im festen Koordinatensystem.
 function cloud(base,x,y,w,h,dx,phase,clip,side){
  let tex=ctx(w,h),b=base.getImageData(x,y,w,h),p=b.data,mask=tex.createImageData(w,h),m=mask.data;
  const full=base.getImageData(side,y,20,h).data;
  for(let j=0;j<h;j++){
   let bg=[0,1,2].map(n=>Array.from({length:20},(_,i)=>full[(j*20+i)*4+n]).sort((a,b)=>a-b)[9]);
   for(let i=0;i<w;i++){
    const u=x+i,v=y+j,k=(w*j+i)*4;
    if(v<y+2||v>=y+h-2||p[k+1]>153||p[k+2]>226)continue;
    if(x>700&&(u>=910||u>=892&&v>110||u>=874&&v>113||u>=866&&v>120||u>=908&&v>103))continue;
    if(x===455&&u<463&&v>152)continue;
    if(x===332&&(u>490||v<30||v>84))continue;
    let a=sat((p[k+1]-bg[1]-7)/10)*sat((p[k+2]-bg[2]-7)/9);
    if(a<.02)continue;
    for(let n=0;n<3;n++){m[k+n]=p[k+n];p[k+n]+=(bg[n]-p[k+n])*a}
    m[k+3]=255*a
   }
  }
  tex.putImageData(mask,0,0);base.putImageData(b,x,y);
  return (c,t)=>{
   const u=TAU*t/16+phase;
   c.save();poly(c,clip);c.clip();c.imageSmoothingEnabled=false;
   c.drawImage(tex.canvas,x+round(dx*sin(u)),y+round(1.7*sin(u*2+phase)));c.restore()
  }
 }
 function castle(base){
  const clouds=[
   cloud(base,332,26,163,63,26,.42,[[310,20],[534,20],[534,93],[341,93],[328,70]],512),
   cloud(base,719,54,196,80,18,-.74,[[680,45],[910,45],[910,98],[904,105],[901,113],[891,113],[891,116],[873,116],[873,127],[867,134],[680,134]],691),
   cloud(base,455,130,123,42,15,-.32,[[454,124],[604,124],[604,175],[465,175]],591)
  ];
  const cloths=[ 
   cloth(base,[[28,98],[99,119],[101,285],[92,285],[90,279],[86,276],[85,270],[82,269],[82,266],[78,265],[77,260],[74,260],[73,255],[67,254],[67,240],[62,240],[60,246],[56,248],[56,251],[52,252],[52,257],[48,258],[47,262],[43,262],[43,267],[39,269],[38,274],[34,277],[27,277]],7.3,.24),
   cloth(base,[[1177,129],[1185,127],[1185,125],[1225,113],[1225,111],[1237,109],[1237,279],[1229,279],[1224,275],[1223,270],[1218,269],[1218,264],[1213,263],[1212,256],[1208,256],[1207,251],[1204,251],[1204,246],[1200,245],[1197,250],[1195,257],[1191,259],[1191,265],[1187,269],[1186,278],[1181,284],[1177,285]],7.8,1.27)];
  const fire=[brazier(base,155,300,57,4),brazier(base,1134,300,55,7)];
  const stars=[[353,25],[393,98],[490,16],[520,115],[530,35],[562,58],[588,27],[646,19],[667,94],[707,16],[751,68],[805,32],[844,14],[691,150],[593,140],[632,70],[478,87],[504,150]];
  const win=[[190,79,31,76],[207,243,38,78],[310,161,10,37],[379,276,12,25],[1094,79,29,79],[1093,244,30,74],[977,229,9,28],[921,130,6,12],[421,141,6,14]];
  return (c,t)=>{
   const u=t*TAU/16;
   for(let i=0;i<stars.length;i++){
    const [x,y]=stars[i],a=sin(u*(2+i%4)+i*2.7);
    if(a>0)pin(c,x,y,2+i%3,.64*a**3,'#b8e4ff');
    else{c.save();c.globalAlpha=-a*.46;c.fillStyle='#061843';c.fillRect(x-3,y-3,7,7);c.restore()}
   }
   for(let q of clouds)q(c,t);
   // Ein einziger kleiner Lichtstreif oberhalb der fernen Festung.
   const streak=wrap((t-4.3)/16)*16/.99;
   if(streak<1){
    for(let j=0;j<20;j++){
     let f=streak-j*.009;if(f<0)break;
     rect(c,862-188*f,10+75*f,3,j<3?2:1,'#c4f6ff',sin(streak*PI)*(1-j/20)**1.8)
    }
   }
   win.forEach(([x,y,w,h],i)=>{
    let a=.5+.3*sin(u*(3+i%3)+i)+.15*sin(u*10-2*i);
    glow(c,x,y,h*.91,'#ff912a',a*.25);
    c.save();c.globalCompositeOperation='lighter';rect(c,x-w/2,y-h/2,w,h,'#ff8e27',a*.092);c.restore()
   });
   for(let q of cloths)q(c,t);
   for(let q of fire)q(c,t);
   // Wenige Flocken in zwei Tiefen, am Rand der Festung sanft ausgeblendet.
   for(let i=0;i<63;i++){
    const depth=rnd(i+322),v=wrap(rnd(i*5+4)+(1+floor(3*depth))*t/16);
    const y=v*428-10,x=20+1190*rnd(i+22)+54*v+9*sin(7*v+i)+9*wind(t,i*21);
    const a=sin(PI*v)**.8*(.28+depth*.59),cell=depth>.83?3:depth>.41?2:1;
    rect(c,x,y,cell,cell,'#e1faff',a);
   }
  }
 }
 function treasury(base){
  const textile=[
   velvet(base,0,0,43,143,1),velvet(base,968,0,40,148,-1),
   cloth(base,[[54,0],[111,0],[99,107],[90,107],[88,95],[84,94],[83,101],[78,101],[77,107],[68,107],[65,96],[62,92],[59,92],[56,101],[41,101]],5,.2),
   cloth(base,[[897,0],[953,0],[968,101],[959,101],[955,91],[950,92],[948,99],[944,100],[944,107],[936,108],[933,102],[929,101],[927,96],[925,96],[922,107],[913,108]],5,.74)
  ];
  for(const [x,y,w,h] of [[209,0,32,115],[373,37,27,84],[606,37,27,84],[768,0,32,115]]){
   textile.push(cloth(base,[[x,y],[x+w,y],[x+w,y+h],[x+w-6,y+h],[x+w-8,y+h-6],[x+w-10,y+h-6],[x+w/2|0,y+h+2],[x+10,y+h-6],[x+8,y+h-6],[x+6,y+h],[x,y+h]],4.5,x*.01))
  }
  const heat=[brazier(base,145,77,32,0,'treasury'),brazier(base,862,77,33,1,'treasury')];
  return (c,t)=>{
   for(let q of textile)q(c,t);
   for(let q of heat)q(c,t);
   for(let i=0;i<2;i++){
    let u=TAU*t/16,a=.52+.22*sin(u*21+2.41*i)+.14*sin(u*39+2.41*i)+.1*sin(6*u+i);
    glow(c,i?919:88,i?179:157,92,'#ff9b22',a*.16);
    glow(c,i?951:59,i?245:231,42,'#71edff',a*.094)
   }
  }
 }

 // Die Kette bleibt am Balken verankert. Das Glas und der Metallrahmen
 // pendeln als starrer Körper, dahinter liegt eine ruhende Felswand.
 function pendulum(base,points,ax,ay,cx,cy,phase,dir){
  const x=min(...points.map(p=>p[0])),y=ay,w=max(...points.map(p=>p[0]))-x+1,h=max(...points.map(p=>p[1]))-ay+1;
  const lamp=ctx(w,h);
  lamp.save();lamp.translate(-x,-y);poly(lamp,points);lamp.clip();lamp.drawImage(base.canvas,0,0);lamp.restore();
  let m=lamp.getImageData(0,0,w,h).data,d=base.getImageData(x-4,y,w+8,h+6),b=d.data,orig=b.slice();
  for(let j=0;j<h;j++){
   let l=0,r=w-1;while(l<w&&!m[4*(j*w+l)+3])l++;while(r>=0&&!m[4*(j*w+r)+3])r--;
   for(let i=l;i<=r;i++){
    const a=4*(j*(w+8)+i+4),k=4*(j*(w+8)+l+1),v=4*(j*(w+8)+r+7);
    for(let n=0;n<3;n++)b[a+n]=orig[k+n]+(orig[v+n]-orig[k+n])*(i-l)/max(1,r-l)
   }
  }
  base.putImageData(d,x-4,y);
  return (c,t)=>{
   const u=TAU*t/16,b=dir*(.041*sin(5*u+phase)+.014*sin(7*u-phase)+.022*wind(t,cx)),lx=cx-sin(b)*(cy-ay);
   const p=.55+.19*sin(17*u+phase)+.14*sin(23*u-phase)+.1*sin(6*u+3*phase);
   glow(c,lx,cy,77,'#ff912a',p*.18);
   c.save();c.translate(ax,ay);c.rotate(b);c.imageSmoothingEnabled=false;c.drawImage(lamp.canvas,x-ax,y-ay);c.restore();
   glow(c,lx,cy,31,'#ffb634',p*.52)
  }
 }
 // Die Lichtkante wandert über die einzelnen Kristallflächen. Ihre Breite
 // und Richtung wechseln an der Facette, die sie gerade kreuzt.
 function refraction(c,p,dir,u){
  const [x,y,w,h,ang]=p;
  c.save();c.translate(x,y);c.rotate(ang);c.scale(w,h);
  c.globalCompositeOperation='lighter';
  const tip=[0,0],left=[-.46,.14],right=[.46,.14],cut=[-.07,.252];
  shape(c,[tip,left,cut],'rgba(60,255,190,'+(.07+.07*cos(u))+')');
  shape(c,[tip,right,cut],'rgba(100,255,215,'+(.09+.08*sin(u))+')');
  for(const s of [-1,1]){
   const edge=s<0?left:right;
   c.save();poly(c,[edge,cut,[-.055,.99],[s*.45,.96]]);c.clip();
   const v=wrap(dir+(.025*s))*2.2-.58;
   const tint=c.createLinearGradient(0,v,-.08*s,v+.25);
   tint.addColorStop(0,'#68ffde00');tint.addColorStop(.33,'#76ffe24c');tint.addColorStop(.44,'#ecffff8b');
   tint.addColorStop(.5,'#b4ffed2e');tint.addColorStop(.8,'#5bffcf0a');tint.addColorStop(1,'#43ffd900');
   c.fillStyle=tint;c.fillRect(-.51,0,1.02,1);c.restore()
  }
  c.restore();
  let k=sat(1-abs(wrap(dir)-.346)*22);
  if(k)pin(c,x-w*.07-h*.25*sin(ang),y+h*.24,7,k)
 }
 // Schienenmitte und Wagenbreite in Texturpixeln. Konstanten Weg statt
 // konstanter Kurvenparameter abtasten, damit der Wagen in Kurven nicht springt.
 const rail=[[896,215,12],[867,217,14],[841,222,16],[832,231,17],[836,241,18],[852,247,20],[879,253,22],[891,260,23],[894,270,24],[887,281,25],[869,290,27],[834,294,29],[800,299,30],[780,305,31],[766,315,32],[766,326,33],[770,338,34],[763,344,35],[743,350,36],[724,351,36]];
 function mineRail(){
  const nodes=[];let d=0;
  for(let i=0;i<rail.length-1;i++){
   const a=rail[max(0,i-1)],b=rail[i],c=rail[i+1],e=rail[min(rail.length-1,i+2)];
   for(let j=0;j<20;j++){
    const v=j/20,p=b.map((s,k)=>s+.5*v*(c[k]-a[k]+v*(2*a[k]-5*s+4*c[k]-e[k]+v*(3*s-3*c[k]+e[k]-a[k]))));
    if(nodes.length){const q=nodes[nodes.length-1];d+=Math.hypot(p[0]-q[0],p[1]-q[1])/p[2]}
    nodes.push([...p,d]);
   }
  }
  function at(f){const target=sat(f)*d;let i=1;while(i<nodes.length-1&&nodes[i][3]<target)i++;const a=nodes[i-1],b=nodes[i];return a.map((n,k)=>n+(b[k]-n)*sat((target-a[3])/(b[3]-a[3])))}
  return (c,t)=>{
   const z=wrap(t-1.6,16)/9.3;if(z>=1)return;
   let [x,y,w]=at(z),ahead=at(z+.014),back=at(z-.014),turn=Math.atan2(ahead[1]-back[1],ahead[0]-back[0]);
   let side=cos(turn),face=abs(sin(turn)),alpha=smooth(z/.085)*smooth((1-z)/.105);
   // Schmalere Seitenansicht in der Biegung. Die Kiste selbst bleibt aufrecht.
   y+=3.1;let width=w*(1-.23*face),dx=width*.12*side;
   glow(c,x,y-w*.62,w*1.6,'#20ff95',.18*alpha);
   c.save();c.translate(x,y);c.globalAlpha=alpha;c.scale(width/24,w/24);
   function bar(x,y,w,h,col){c.fillStyle=col;c.fillRect(x,y,w,h)}
   for(let a of [-7,6]){bar(a-2,-4,5,4,'#080e20');bar(a-1,-3,3,2,'#647786')}
   shape(c,[[-12,-14],[12,-14],[10,-3],[-10,-3]],'#0c1a2a');
   shape(c,[[-11,-13],[11,-13],[9,-5],[-9,-5]],'#708193');
   bar(-9,-10,18,4,'#3b4e60');bar(-11,-13,22,2,'#a4ced3');
   let edge=side>0?-10:10;
   bar(edge-(side>0?0:4),-12,4,7,'#25384b');bar(-8,-9,2,2,'#aacebc');bar(6,-9,2,2,'#aacebc');
   shape(c,[[-11,-14],[-8,-18],[-5,-18],[-3,-21],[1,-21],[3,-17],[6,-19],[9,-17],[10,-14]],'#008346');
   bar(-8,-18,4,3,'#27ef81');bar(-4,-20,4,5,'#03c253');bar(-3,-21,3,2,'#c7ffe6');
   bar(1,-17,4,3,'#21ff87');bar(6,-18,3,3,'#73ffe6');bar(-12,-15,24,2,'#cae6d6');c.restore();
   glow(c,x+dx,y-.68*w,w*.49,'#48ff99',.24*alpha);
  }
 }
 function mine(base){
  const lamps=[
   pendulum(base,[[278,24],[291,24],[292,86],[301,90],[302,99],[316,104],[316,114],[313,115],[313,153],[305,155],[304,157],[265,157],[265,154],[257,154],[257,114],[253,114],[253,104],[267,101],[267,90],[277,87]],285,24,284,129,.45,1),
   pendulum(base,[[1028,54],[1041,54],[1041,102],[1050,105],[1050,112],[1060,114],[1060,125],[1057,125],[1057,158],[1050,159],[1049,161],[1019,161],[1018,159],[1010,159],[1010,125],[1007,125],[1007,115],[1020,112],[1020,104],[1027,102]],1034,54,1034,138,1.39,-1)];
  const gems=[[56,98,87,177,-.022],[159,181,48,94,.32],[1100,201,60,115,-.153],[1196,124,80,169,.03],[1183,247,49,84,.16],[1033,290,42,79,-.41],[250,293,38,64,-.03],[49,323,78,144,-.07]];
  const distant=[[600,193,15],[689,291,13],[784,209,10],[887,166,13]];
  const cart=mineRail();
  return (c,t)=>{
   const u=TAU*t/16;
   for(let q of lamps)q(c,t);
   for(let i=0;i<gems.length;i++){
    const p=gems[i],v=wrap(2*t/16+[.18,.05,.80,.93,.84,.69,.97,.99][i]);
    glow(c,p[0],p[1]+33,p[2]*1.3,'#00fa90',.104+.082*sin(u*3-i*.84));
    refraction(c,p,v,u*3-i*.84)
   }
   for(let i=0;i<distant.length;i++){
    let [x,y,r]=distant[i];glow(c,x,y,r*1.6,'#ff9b37',.27+.12*sin(14*u+i)+.09*sin(25*u+3*i))
   }
   cart(c,t);
   for(let i=0;i<32;i++){
    let f=wrap(rnd(i+5)+t/16*(i%2+1)),x=105+1040*rnd(i+44)+8*sin(5*f+i)+11*f,y=351-280*f;
    if(abs(x-630)<120)continue;
    const c0=x<320||x>980?'#ffdc87':'#79ffd6',w=i%3?2:1;
    rect(c,x,y,w,w,c0,.55*sin(PI*f)**2*(.68+.29*sin(5*u+i)))
   }
   // Abtropfendes Wasser an den unteren Spitzen zweier Hängekristalle.
   for(const [x,y,end,shift]of [[522,137,311,2.1],[889,73,137,9.7],[425,73,172,13.3]]){
    const v=wrap(t-shift,16);
    if(v<2){
     const f=sat((v-1.15)/.78),yp=y+f*f*(end-y),a=smooth(v/.68)*(1-smooth((f-.78)/.22));
     rect(c,x-1,yp,2,2+round(f*6),'#b2ffef',a*.82);glow(c,x,yp,6,'#2fffcd',a*.18)
    }
   }
  }
 }

 function ruby(base){
  const lamps=[[313,154],[448,184],[805,184],[941,154]].map(([x,y],i)=>brazier(base,x,y,18,i+7,'ruby'));
  const flags=[343,843].map((x,i)=>cloth(base,[[x,31],[x+65,31],[x+65,161],[x+58,161],[x+58,179],[x+48,179],[x+48,187],[x+39,187],[x+39,201],[x+27,201],[x+27,190],[x+18,190],[x+18,183],[x+10,183],[x+10,175],[x+5,175],[x+5,163],[x,163]],5,i));
  return(c,t)=>{
   for(let f of [...flags,...lamps])f(c,t);
   for(let i=0;i<2;i++){
    const u=t*TAU/16,f=.5+.24*sin(u*7+i)+.14*sin(u*18-1.6*i)+.105*sin(u*23+.3+i);
    glow(c,i?848:400,283,88,'#ff912a',.035+.14*f);
    glow(c,i?740:514,222,158,'#ff7220',.045+.115*f);
    glow(c,i?724:530,344,108,'#ffac29',.027+.068*f);
   }
   for(let i=0;i<12;i++){
    const f=wrap(rnd(i+75)+t/16*(i%2+1));
    let x=(i%2?705:514)+32*rnd(i)+6*wind(t,i*66)+10*f;
    rect(c,x,357-f*262,2,2,'#ffd57a',.57*sin(PI*f)**2)
   }
  }
 }
 function frost(){
  return (c,t)=>{
   for(let i=0;i<19;i++){const a=wrap(rnd(i+75)+(2+i%4)*t/16);
    const x=(i%2?913:8)+84*rnd(i+498)+9*wind(t,i*25)+12*a;
    rect(c,x,4+a*121,i%3?2:1,2,'#b3edff',.83*sin(a*PI))
   }
   for(let [x,y,delay]of [[27,38,3],[160,31,9],[848,31,6],[947,24,1],[979,46,13]]){
    const u=wrap(t-delay,16);if(u<1.6)pin(c,x,y,5,sin(u*PI/1.6)**3,'#affaff')
   }
  }
 }
 const makers={treasury,castle,mine,ruby,frost},pool=new Map();
 function prepare(name){
  if(pool.has(name))return pool.get(name);
  const img=IM[name],w=img.width,h=img.height,base=ctx(w,h);
  base.drawImage(img,0,0);
  const animate=makers[name](base),frame=can(w,h),p=frame.getContext('2d');
  p.imageSmoothingEnabled=false;
  const item={w,h,base:base.canvas,frame,draw(t){
   p.drawImage(base.canvas,0,0);animate(p,wrap(t,16));return frame
  }};
  pool.set(name,item);return item
 }
 // Beim normalen Zeichnen jede Vordergrundebene separat aufbewahren. Beim
 // Abspielen liegt sie wieder unverändert VOR dem Motiv. Keine Ausschnitte
 // aus dem fertigen Shop und keine Bewegung von Schrift oder Schatten.
 let layersNow=[],record=null,overlay=null;
 function flush(){
  if(!record)return;
  const {x,y,w,h}=record;
  record.front=can(w,h);record.front.getContext('2d').drawImage(g.canvas,x,y,w,h,0,0,w,h);
  const front=g.canvas;
  g=record.screen;g.drawImage(front,0,0);
  layersNow.push(record);record=null
 }
 function reset(){flush();layersNow=[]}
 function begin(k,x,y,w,h,dim,anchor){
  if(!makers[k]||pending||receipt)return;
  const W=3*w,H=3*h,X=3*x,Y=round(3*y),img=IM[k],scale=max(w/img.width,h/img.height)*3;
  const iw=img.width*scale,ih=img.height*scale;
  record={name:k,x:X,y:Y,w:W,h:H,dim,anchor,iw,ih,dx:(W-iw)*.5,dy:(H-ih)*anchor,screen:g};
  if(!overlay)overlay=can(1080,864).getContext('2d');
  overlay.clearRect(0,0,1080,864);g=overlay;
 }
 function draw(t){
  const fx=atmosphere;
  for(const a of layersNow){
   fx.clearRect(a.x,a.y,a.w,a.h);
   const {x,y,w,h,dim}=a,k=prepare(a.name);
   fx.save();fx.clip(cut(x/3,y/3,w/3,h/3));fx.imageSmoothingEnabled=true;fx.imageSmoothingQuality='low';
   fx.drawImage(k.draw(t),x+a.dx,y+a.dy,a.iw,a.ih);
   if(dim){fx.globalAlpha=dim;fx.fillStyle='#06102b';fx.fillRect(x,y,w,h);fx.globalAlpha=1}
   fx.drawImage(a.front,x,y);fx.restore()
  }
 }
 const bounds=()=>{if(!layersNow.length)return null;
  let x=1080,y=864,r=0,b=0;
  for(const q of layersNow){x=min(x,q.x);y=min(y,q.y);r=max(r,q.x+q.w);b=max(b,q.y+q.h)}
  return [x,y,r-x,b-y]
 };
 return {prepare,begin,flush,reset,draw,bounds,get active(){return layersNow.length!==0},get fields(){return layersNow}}
})();
// Die Lupe greift das fertige Bild ab. Die echte Auswahl der Seite bleibt erhalten.
const shopLoupe=(()=>{
 const btn=$('#zoom'),layer=$('#focusView'),c=layer.getContext('2d'),box=$('main');
 let shown=false,region=null;
 function update(){
  if(!shown||!region)return;
  const [x,y,w,h]=region;
  c.clearRect(0,0,w,h);c.drawImage(screenEl,x,y,w,h,0,0,w,h);c.drawImage(atmosphere.canvas,x,y,w,h,0,0,w,h);c.drawImage(fx.canvas,x,y,w,h,0,0,w,h)
 }
 function sync(){
  region=ShopScenery.bounds();if(!region)shown=false;
  btn.hidden=!region;btn.setAttribute('aria-pressed',String(shown));
  btn.textContent=shown?'Gesamte UI':'Bannerlupe';
  box.classList.toggle('zoom',shown);layer.hidden=!shown;hitbox.inert=shown;
  if(shown){
   const [x,y,w,h]=region;layer.width=w;layer.height=h;box.style.setProperty('--ratio',w+'/'+h);
   box.style.setProperty('--best',Math.min(1860,Math.max(350,Math.round(620*w/h)))+'px')
  }
  update()
 }
 btn.addEventListener('click',()=>{shown=!shown;sync()});
 layer.addEventListener('click',()=>{shown=false;sync()});
 document.addEventListener('keydown',e=>{if(shown&&e.key==='Escape'){e.stopImmediatePropagation();shown=false;sync()}},true);
 return {sync,update}
})();
