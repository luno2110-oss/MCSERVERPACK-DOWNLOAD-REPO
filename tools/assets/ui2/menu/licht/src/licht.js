// Zeit in Sekunden, lokale Koordinaten in Bildpixeln. RGB-Werte additiv.
const tau=2*Math.PI;
function phase(layer,t){
 const v=t/layer.seconds+layer.phase;
 return v-Math.floor(v);
}
function band(u,start,end,width){
 const v=(u-start)/(end-start);
 if(v<=0 || v>=1)return null;
 return {center:-width+(1+2*width)*v, gain:Math.sin(Math.PI*v)**2};
}
function licht(c,l,t,w,h){
 const u=phase(l,t), a=tau*u;
 if(l.kind==='himmel'){
   // Je Spalte ein weiches Band über dem Bergkamm
   for(let x=0;x<w;x++){
     const q=tau*x/w;
     const y=49+16*Math.sin(2*q-a)+8*Math.cos(3*q+2*a);
     const f=(.58+.42*Math.cos(q-a))*(.74+.26*Math.sin(3*q+a));
     const g=c.createLinearGradient(0,y-58,0,y+58);
     g.addColorStop(0,'rgba(0,0,0,0)');
     g.addColorStop(.5,'rgba(18,54,78,'+f+')');
     g.addColorStop(1,'rgba(0,0,0,0)');
     c.fillStyle=g;c.fillRect(x,0,1,h);
   }
   return true;
 }
 if(l.kind==='rand'){
   // Gegenüberliegende Lichtpunkte, geschlossene Bahn am Umfang
   const D=2*(w+h);
   for(let i=0;i<2;i++){
     const s=((u+i*.5)%1)*D;
     const x=Math.min(w,Math.max(0,Math.min(s,2*w+h-s)));
     const y=Math.min(h,Math.max(0,Math.min(s-w,D-s)));
     const g=c.createRadialGradient(x,y,0,x,y,168);
     g.addColorStop(0,'#506480');g.addColorStop(1,'rgba(0,0,0,0)');
     c.fillStyle=g;c.fillRect(x-168,y-168,336,336);
   }
   return true;
 }
 const [end,width,tilt,color]={
   reiter:[.55,.18,0,[68,80,129]],
   karte:[.23,.23,.36,[56,54,46]],
   klinge:[.32,.19,.48,[64,91,112]]
 }[l.kind];
 const b=band(u,0,end,width);
 if(!b)return false;
 // d = (x + tilt*(y-h/2))/w - center
 const x=b.center*w, r=width*w/(1+tilt*tilt);
 const g=c.createLinearGradient(x-r,h/2-r*tilt,x+r,h/2+r*tilt);
 for(const [p,k] of [[0,0],[.32,.38],[.5,1],[.68,.38],[1,0]])
   g.addColorStop(p,'rgba('+color.join(',')+','+k*b.gain+')');
 c.fillStyle=g;c.fillRect(0,0,w,h);return true;
}
function frame(t){return Math.floor(((t%4+4)%4)*20+1e-8)%80}
const tmp=document.createElement('canvas');
tmp.width=1080;tmp.height=864;
const ctx=tmp.getContext('2d');
function render(c,images,state,t,still){
 c.globalCompositeOperation='copy';c.drawImage(images[state],0,0);
 c.globalCompositeOperation='source-over';
 if(still)return;
 c.globalCompositeOperation='lighter';
 for(const l of PLAN.states[state]){
   const [x,y,w,h]=l.rect.map(v=>v*3);
   if(l.kind==='hinweis'){c.drawImage(images[frame(t)],x,y);continue}
   ctx.clearRect(0,0,w,h);
   if(!licht(ctx,l,t,w,h))continue;
   ctx.globalCompositeOperation='destination-in';
   ctx.drawImage(images[l.mask],0,0);
   ctx.globalCompositeOperation='source-over';
   c.drawImage(tmp,0,0,w,h,x,y,w,h);
 }
 c.globalCompositeOperation='source-over';
}
