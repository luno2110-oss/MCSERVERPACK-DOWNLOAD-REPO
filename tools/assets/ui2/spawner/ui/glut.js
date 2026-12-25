// Input: the three panels from glut/<ref>.png. Target: an RGBA8 copy of the
// isolated base sprite. Composite over the actual background after animation.
const embers=(()=>{
 const tau=2*Math.PI,cycle=8, sin=Math.sin;
 function hash(name){
   let h=2166136261;
   for(let i=0;i<name.length;i++)h=Math.imul(h^name.charCodeAt(i),16777619);
   return (h>>>0)/4294967296;
 }
 function prepare(map,w){
   if(map.length!==12*w*w)throw Error('Glutatlas '+w);
   const free=new Uint8Array(w*w),zone=new Uint8Array(w*w);
   const idx=[],lo=[],delta=[],glow=[],areas=[];
   let l=w,r=0,u=w,d=0;
   for(let i=0;i<w*w;i++){
     let x=i%w,y=(i-x)/w,a=4*(y*w*3+x),b=a+4*w,m=b+4*w;
     if(!map[m+3])continue;
     idx.push(i*4);
     for(let c=0;c<4;c++){
       const v=c===3?map[a+3]:map[a+c]*map[a+3]/255;
       const h=c===3?map[b+3]:map[b+c]*map[b+3]/255;
       lo.push(v);delta.push(h-v);
     }
     free[i]=map[m];glow.push(map[m+1]);areas.push(zone[i]=map[m+2]);
     l=Math.min(l,x);r=Math.max(r,x);u=Math.min(u,y);d=Math.max(d,y);
   }
   return {w,idx:Uint32Array.from(idx),lo:Float32Array.from(lo),delta:Float32Array.from(delta),
     glow:Uint8Array.from(glow),areas:Uint8Array.from(areas),free,zone,bounds:[l,u,r-l+1,d-u+1]};
 }
 // A few independent, gently meandering pinpoints. Coordinates below are in
 // the standard 117 px projection. Small gaps naturally occlude the cores.
 // opening, start, lifetime, x, y, rise, drift, amplitude, core radius
 const streams=[
   [1,0.03,1.90,22.5,88,24,1.6,1.05,1.12],
   [1,0.95,2.52,15.0,83,43,-.1,.94,.87],
   [1,1.84,1.74,30.7,89,20,.8,.86,1.03],
   [1,2.72,2.20,23.5,84,38,-.4,1.10,1.02],
   [1,3.98,1.82,14.4,82,24,.6,.77,.94],
   [1,4.48,1.54,30.3,90,16,.6,.82,.86],
   [1,5.51,2.76,21.6,87,46,2.5,1.04,1.15],
   [1,6.69,2.14,30.6,83,32,-1.2,.92,.82],
   [1,7.44,1.86,14.9,82,21,-.3,.77,.93],
   [3,0.60,2.39,56.6,89,31,2.1,1.0,1.02],
   [3,2.49,1.55,53.0,89,14,-.6,.8,.85],
   [3,3.55,2.57,67.9,91,36,-1.2,.91,.94],
   [3,5.60,1.50,60.9,89,18,3,.78,.85],
   [3,6.80,1.92,53.4,86,24,2.3,.91,.86],
   [2,0.44,1.55,56,24,6,2,.75,.88],
   [2,3.27,1.91,61,23,9,-3,.81,.94],
   [2,6.14,1.27,51,25,6,3,.72,.92],
   [4,0.22,1.69,86.8,88,17,1.3,.86,1.00],
   [4,1.12,2.52,95.1,84,38,-.7,1.02,1.01],
   [4,2.30,1.90,85.3,88,22,1.1,.89,.97],
   [4,3.54,2.13,94.3,83,27,1.45,.95,1.09],
   [4,4.87,1.49,87.1,87,14,-1.1,.81,.88],
   [4,5.75,2.58,95.6,84,43,-.7,1.00,.97],
   [4,6.76,1.68,86.5,88,20,-1.2,.91,.86],
   [4,7.44,1.68,93.8,84,21,1.1,.82,.94]
 ];
 function create(a,ref,slot=0){
   const {w,idx,lo,delta,glow,areas,free,zone,bounds}=a;
   const shift=hash(ref)*cycle+slot*3.05572809;
   const phase=hash('feuer/'+ref)*tau+.72*slot;
   const tiny=w<65,scale=w===117?1:(w-2)/117,pad=w===117?0:1;
   function spark(dst,z,x,y,size,alpha){
     x=pad+scale*x-.5;y=pad+scale*y-.5;
     const radius=Math.max(.46,size*scale),blur=radius*4.85;
     const xl=Math.max(0,Math.floor(x-blur)),xr=Math.min(w-1,Math.ceil(x+blur));
     for(let j=Math.max(0,Math.floor(y-blur));j<=Math.min(w-1,Math.ceil(y+blur));j++){
       let v=(j-y)/radius;
       for(let k=xl;k<=xr;k++){
         let p=j*w+k;if(zone[p]!==z||!free[p])continue;
         const h=(k-x)/radius,q=h*h+v*v;
         if(q>23)continue;
         const f=alpha*free[p]/255;
         const peak=Math.max(0,Math.min(1,1.52-Math.max(Math.abs(h),Math.abs(v)*.92)));
         const haze=(1-q/23)**3*f;
         let c=f*peak,i=4*p;
         const old=dst[i+3]/255,light=(1-old)*Math.min(1,c+.38*haze),a=old+light;
         if(!a)continue;
         dst[i]=((dst[i]+206*c+93*haze)*old+255*light)/a;
         dst[i+1]=((dst[i+1]+160*c+43*haze)*old+(115+95*c)*light)/a;
         dst[i+2]=((dst[i+2]+94*c+5*haze)*old+(12+76*c)*light)/a;
         dst[i+3]=255*a;
       }
     }
   }
   function paint(dst,time){
     const t=((time%cycle)+cycle+shift)%cycle, angle=t*tau/cycle;
     const fire=.548+.189*sin(2*angle)+.109*sin(3*angle+phase)+.053*sin(7*angle+.44)+.026*sin(13*angle+phase);
     const vent=.52+.19*sin(2*angle-.96)+.135*sin(5*angle+phase);
     const bounce=.55+.89*(fire-.54);
     const right=.54+.17*sin(2*angle+phase+1.6)+.11*sin(3*angle-.5)+.07*sin(8*angle+phase);
     const warmth=8+17*fire+6*sin(4*angle+phase);
     const rim=8+17*right+6*sin(4*angle+phase+1.35);
     for(let j=0,i=0;j<idx.length;j++,i+=4){
       const q=idx[j],s=areas[j],f=s===1?fire:s===2?vent:s===4?right:bounce;
       const gain=glow[j]/255*(s===2?vent*42:s===4?rim:warmth);
       const a=lo[i+3]+delta[i+3]*f;
       if(a<.5){dst[q]=dst[q+1]=dst[q+2]=dst[q+3]=0;continue;}
       const scale=255/a;
       dst[q]=(lo[i]+delta[i]*f)*scale+gain;
       dst[q+1]=(lo[i+1]+delta[i+1]*f)*scale+gain*.47;
       dst[q+2]=(lo[i+2]+delta[i+2]*f)*scale+gain*.04;
       dst[q+3]=a;
     }
     // Coal at the grate catches the same pulse slightly earlier than the rim.
     if(!tiny){
       spark(dst,1,15.1+.5*sin(3*angle),84.6+.64*sin(4*angle+phase),1.01,.54+.27*sin(5*angle+phase)+.17*fire);
       spark(dst,1,24.3+.61*sin(3*angle+phase),87.2+.49*sin(2*angle),1.17,.40+.26*sin(4*angle)+.43*fire);
       spark(dst,2,53.8+1.2*sin(2*angle+phase),21.1+.65*sin(4*angle),1.01,.31+.53*vent);
       spark(dst,4,86.1+.42*sin(3*angle),84.3+.38*sin(4*angle),.98,.44+.25*sin(5*angle+.88)+.25*right);
       spark(dst,4,95.4+.34*sin(2*angle),84.4+.53*sin(3*angle+phase),1.06,.36+.21*sin(4*angle+phase)+.44*right);
     }
     for(let j=0;j<streams.length;j++){
       if(tiny&&(j%2||(j>=9&&j<17)))continue;
       const [z,start,life,x,y,dy,drift,peak,size]=streams[j];
       const u=(t+cycle-start)%cycle/life;if(u>=1)continue;
       const breath=sin(u*Math.PI),wind=sin(phase+j*1.915+u*tau*1.22);
       let alpha=Math.min(1,u*5.7,(1-u)*3.3)*peak*(.92+.113*sin(2.23*j+u*11)+.17*(z===4?right:fire));
       spark(dst,z,x+drift*u+wind*(z===3?1.52:.92)*breath,
         y-dy*(.72*u+.28*u*u),size*(1.12-.38*u),alpha*(tiny?.57:1));
     }
     return fire;
   }
   return {paint,bounds,shift};
 }
 return {prepare,create,cycle};
})();
if(typeof module!=='undefined'&&module.exports)module.exports=embers;
