// Master coordinates describe the tall artwork. Shorter banners use their own
// original pixels and calibrated cut heights. Time is in seconds at 0.65x.
const mine=(()=>{
 const tau=2*Math.PI,cycle=16,unit=tau/cycle;
 const clamp=x=>Math.min(1,Math.max(0,x)),mod=(t,p)=>(t%p+p)%p;
 const sin=Math.sin,cos=Math.cos,exp=Math.exp;
 function canvas(w,h){
   const el=document.createElement('canvas');el.width=w;el.height=h;
   return el.getContext('2d',{willReadFrequently:true})
 }
 function glow(g,x,y,r,color,strength){
   if(strength<.001)return;
   const grad=g.createRadialGradient(x,y,0,x,y,r);
   grad.addColorStop(0,'rgba('+color+','+strength+')');
   grad.addColorStop(.4,'rgba('+color+','+strength*.38+')');
   grad.addColorStop(1,'rgba('+color+',0)');
   g.fillStyle=grad;g.fillRect(x-r,y-r,r*2,r*2)
 }
 function shine(g,x,y,size,alpha){
   if(alpha<.005)return;
   x=Math.round(x);y=Math.round(y);const k=Math.round(size*alpha);
   glow(g,x+1,y+1,size*2.7,'40,212,255',alpha*.56);
   g.globalAlpha=alpha*.86;g.fillStyle='#73faff';
   g.fillRect(x-k,y,2*k+2,1);g.fillRect(x,y-k,1,2*k+2);
   g.fillStyle='#efffff';g.globalAlpha=alpha;
   g.fillRect(x-1,y,4,2);g.fillRect(x,y-1,2,4);g.globalAlpha=1;
 }
 // Cut only the actual metal housing, glass and connector below the pivot.
 // Fill the small formerly hidden cavity on the same scanline. Rock, bridge
 // and the broad baked light stay locked to the original coordinates.
 function cutLamp(base,off,near){
   const vs=near?[[118,49],[121,49],[121,50],[127,50],[134,58],[137,59],[136,63],[133,65],[133,84],[136,86],[135,89],[130,91],[129,94],[110,94],[109,91],[104,89],[104,86],[106,84],[106,65],[103,63],[103,60],[107,58],[113,50],[118,50]]:
   [[749,115],[752,115],[752,117],[759,122],[759,124],[758,126],[758,138],[756,139],[756,140],[746,140],[743,138],[743,126],[742,124],[742,121],[748,117]];
   const box=near?[94,48,52,49,119.5,49,76]:[738,114,26,29,750.5,115,131];
   const [x,y,w,h,cx,cy,lightY]=box;
   const src=base.getImageData(x,y-off,w,h),dest=base.getImageData(x,y-off,w,h),spr=canvas(w,h),mask=spr.createImageData(w,h);
   for(let j=0;j<h;j++){
     let min=w,max=-1,edges=[];
     for(let k=0;k<vs.length;k++){
       let [u,v]=vs[k],[r,s]=vs[(k+1)%vs.length];
       if((v>j+y+.5)!==(s>j+y+.5))edges.push(u+(r-u)*(j+y+.5-v)/(s-v)-x);
     }
     if(edges.length<2)continue;
     min=Math.floor(Math.min(...edges));max=Math.ceil(Math.max(...edges));
     let a=Math.max(0,min-2),b=Math.min(w-1,max+2);
     for(let i=min;i<max;i++){
       let f=(i-a)/(b-a),ii=4*(j*w+i);
       for(let c=0;c<3;c++){
          let l=4*(j*w+a)+c,r=4*(j*w+b)+c;
          let air=(near?[28,15,2]:[6,4,1])[c]*sin(f*Math.PI)*exp(-(((j+y-lightY)/(near?19:10))**2));
          dest.data[ii+c]=src.data[l]*(1-f)+src.data[r]*f+air;
          mask.data[ii+c]=src.data[ii+c]
       }
       mask.data[ii+3]=255;
     }
   }
   spr.putImageData(mask,0,0);base.putImageData(dest,x,y-off);
   return {x,y:y-off,w,h,near,cx,cy:cy-off,lightY:lightY-off,spr}
 }
 // The two different pendulum lengths and a shared draft are phase-locked
 // to an eight second loop. No rectangular patch travels with either lantern.
 function lamp(q,t){
   let a=t*unit;
   let angle=q.near?.096*sin(10*a+.38)+.031*sin(6*a-.7)+.009*sin(18*a):.086*sin(14*a+.88)+.027*sin(6*a-.75);
   let k=q.fx??=canvas(q.w,q.h);k.clearRect(0,0,q.w,q.h);
   let x=q.cx-q.x,y=q.cy-q.y;
   k.save();k.translate(x,y);k.rotate(angle);k.drawImage(q.spr.canvas,-x,-y);
   k.globalCompositeOperation='source-atop';k.fillStyle='rgba(102,31,5,'+(.085+.062*sin(14*a+.5)+.028*sin(30*a))+')';
   k.fillRect(-x,-y,q.w,q.h);
   k.globalCompositeOperation='lighter';
   glow(k,0,q.lightY-q.cy,q.near?14:7,'255,157,38',.19+.075*sin(22*a)+.06*sin(12*a));
   k.restore();return k.canvas
 }
 // Remove pre-painted hot pixels from inside the torch while retaining
 // the iron sconce, the wick and its upper rim.
 function putOut(base,off){
   const [x,y,w,h]=[877,63-off,30,44];
   const pic=base.getImageData(x,y,w,h),p=pic.data;
   for(let j=0;j<h;j++)for(let i=0;i<w;i++){
     let a=i+x,b=j+63,k=4*(j*w+i),u=a-891;
     if(b>=101&&a>=890&&a<=892&&p[k+1]<210)continue;
     let radius=b<78?10:b<85?11:b<103?12:9;
     let f=clamp((radius-Math.abs(u))/2.7)*clamp(j/4);
     if(!f)continue;
     let border=j*w*4;
     for(let c=0;c<3;c++){
       let src=p[k+c],left=p[border+c],right=p[border+(w-1)*4+c];
       const dark=(left*.49+right*.51)*.71+[33,7,1][c]+(b>81?[31,16,2][c]:0);
       p[k+c]=src+(Math.min(src,dark)-src)*f
     }
   }
   base.putImageData(pic,x,y)
 }
 // Heat field in a 2 pixel lattice, advected upward. Forks are attached at
 // the same wick and receive delayed draft towards the tips.
 const colors=[[0,121,35,3,0],[.12,181,41,1,88],[.22,237,55,0,201],[.36,254,104,0,252],[.52,255,162,4,255],[.69,255,212,36,255],[.88,255,241,129,255],[1,255,253,207,255]];
 function draft(t){return 2.45*sin(6*t*unit+.35)+1.9*sin(2*t*unit-.6)}
 function flick(t){let a=t*unit;return .47*sin(a*22-.9)+.25*sin(a*38+.7)+.19*sin(a*58)+.09*sin(a*90+.3)}
 function fire(q,t){
   const g=q.fx??=canvas(q.w,q.h),layer=q.layer??=g.createImageData(q.w,q.h),out=layer.data;
   const a=t*unit,breathe=flick(t);
   out.fill(0);
   for(let py=0;py<q.h;py+=2){
     const y=q.h-1-py,z=y/40;
     const l=t-y*.009,f=unit*l;
     const lean=draft(t-y*.012)*z*1.6+sin(28*f)*2.5*z+sin(42*f+.2)*2.4*z;
     const core=35+5*sin(22*f+.3)+4.2*sin(34*f)+2.2*sin(62*f-.2);
     const lH=21+5.5*sin(26*f+.4)+4*sin(36*f+.1);
     const rH=23+4*sin(30*f-.2)+6*sin(22*f-1.6);
     for(let px=0;px<q.w;px+=2){
       const x=px+1-q.w*.5,dx=x-lean;
       let root=clamp(.65+y*.095);
       const seed=.5*sin(px*12.7+py*4.44)+.5*sin(8*px+5*py+46*f);
       let h=1.24-y/core*.97-Math.abs(dx-.3)*(.084+.049*z);
       let heel=1.12-((y-6)/12)**2-(dx/10.2)**2;
       let p=1.04-y/lH*.89-Math.abs(dx+6.6+sin(f*36+.6+z*2)*1.6)*.165;
       let r=.99-y/rH*.86-Math.abs(dx-6+sin(f*42+.3)*2)*.173;
       let v=Math.max(h,heel,p,r)*root+.086*seed+.043*breathe+.061*sin(56*f+px*.68);
       if(v<=0||Math.abs(x)>8.9&&y<5)continue;
       v=clamp(v);
       let k=1;while(colors[k][0]<v)k++;
       const c=colors[k-1],d=colors[k],mix=(v-c[0])/(d[0]-c[0]);
       for(let yy=py;yy<py+2;yy++)for(let xx=px;xx<px+2;xx++){
         let pos=(yy*q.w+xx)*4;
         for(let m=0;m<4;m++)out[pos+m]=c[m+1]+mix*(d[m+1]-c[m+1]);
         if(Math.abs(xx-q.w*.5)<1.9&&yy>q.h-6)out[pos+3]*=yy>q.h-5?.06:.38;
       }
     }
   }
   g.putImageData(layer,0,0);return g.canvas
 }
 function coals(g,t){
   for(const [phase,len,dir] of [[.22,1.32,-1],[1.75,1.08,1],[2.25,1.65,1],[4.4,1.29,-1],[5,1.42,1],[5.49,1.21,-1],[7.26,1.13,1]]){
     const u=mod(t-phase,8)/len;if(u>=1)continue;
     const x=891+dir*(5+u*5)+draft(t)*u*2.7+2*sin(phase*7+u*6);
     const y=88-39*u+5*u*u,amp=sin(Math.PI*u)**.76;
     glow(g,x,y,4.7,'255,94,5',.29*amp);
     g.globalAlpha=amp;g.fillStyle='#ffbc3b';g.fillRect(Math.floor(x),Math.floor(y),u<.6?2:1,2);
     g.globalAlpha=1
   }
 }

// Each reflection is bound to the blue facets of one particular cluster.
 // Copper bands, sleepers and beams cannot become part of a moving highlight.
 const groups=[
   [916,119,88,36, .12,1.98, [965,126,5],[945,136,3]],
   [766,121,94,71, 3.08,2.38, [837,128,5],[800,150,3]],
   [855,181,54,24, 6.05,1.45, [880,190,3]],
   [18,170,155,97, 7.79,3.06, [110,175,5],[54,190,3]],
   [76,99,59,39, 12,1.68, [94,105,4]],
   [970,192,60,45, 13.87,1.76, [1015,206,3]],
   [751,208,63,38, 10.96,1.76,[773,218,3]]
 ];
 function facet(base,off,r){
   const [x,y,w,h,when,d,...stars]=r,y0=y-off;
   if(y0>=base.canvas.height-18||y0+h<18)return;
   let src=base.getImageData(x,y0,w,h),v=src.data,buf=canvas(w,h),im=buf.createImageData(w,h);
   const coords=[],alpha=[],across=[];
   for(let j=0;j<h;j++)for(let i=0;i<w;i++){
     let k=(j*w+i)*4;
     const [a,b,c]=[v[k],v[k+1],v[k+2]];
     let f=clamp((c-a-29)*.016)*clamp((b-a-17)*.016)*clamp((c-52)*.009);
     if(!f)continue;
     coords.push(k);
     alpha.push(f*(.43+.4*b/255+.17*clamp((c-b)/86)));
     across.push((i+j*.45)/(w+h*.45))
   }
   return {x,y:y0,w,h,when,d,stars,coords,alpha,across,buf,im};
 }
 function reflection(q,u){
   let src=q.im.data;
   let center=1.32*u-.16,env=Math.pow(Math.max(0,sin(u*Math.PI)),.54);
   for(let i=0;i<q.coords.length;i++){
     let k=q.coords[i],delta=q.across[i]-center;
     let broad=clamp(1-Math.abs(delta)*4.6),ridge=clamp(1-Math.abs(delta)*22),slice=clamp(1-Math.abs(delta+.113)*29);
     const f=(.09+.59*broad*broad+.34*ridge+.12*slice)*q.alpha[i]*env;
     src[k]=f*104;src[k+1]=f*134;src[k+2]=f*110;src[k+3]=255;
   }
   q.buf.putImageData(q.im,0,0);
   return q.buf.canvas
 }
 // Object-space relighting, precomputed once from the original stone,
 // gold, glass and cyan channels. This also reaches the rails near the fire.
 function mask(base,off,x,top,w,h,weight){
    const y=top-off,original=base.getImageData(x,y,w,h),d=original.data;
    const target=base.createImageData(w,h),values=[],indices=[];
    for(let j=0;j<h;j++)for(let i=0;i<w;i++){
      const n=(j*w+i)*4,v=weight(i+x,top+j,d[n],d[n+1],d[n+2]);
      if(v&&Math.abs(v[0])+Math.abs(v[1])+Math.abs(v[2])>2){
        indices.push(n);values.push(...v)
      }
    }
    return {x,y,w,h,original,target,indices:new Uint32Array(indices),values:new Float32Array(values)}
 }
 function light(g,m,intensity){
    const src=m.original.data,out=m.target.data;
    out.set(src);
    const idx=m.indices,k=m.values;
    for(let i=0,j=0;i<idx.length;i++,j+=3){
      let n=idx[i];
      out[n]=src[n]+intensity*k[j];out[n+1]=src[n+1]+intensity*k[j+1];out[n+2]=src[n+2]+intensity*k[j+2]
    }
    g.putImageData(m.target,m.x,m.y)
 }
 function forge(x,y,r,g,b){
   let f=clamp((r-b+7)/101)*clamp(r/114);
   let dist=clamp(1-Math.hypot((x-891)/70,(y-96)/85));
   let floor=clamp(1-Math.hypot((x-888)/91,(y-201)/37));
   let k=f*(dist*1.35+floor*.79);
   return [k*50,k*37,k*11]
 }
 // Small ribbons of falling water. Each column follows the visible lip
 // and stops at the rock edge. Nothing moves over the wooden bridge.
 const falls=[
   [722,52,10,112,1.0,12],[718,108,8,121,.7,7],
   [550,27,6,66,.49,9],[577,78,8,119,.37,11],
   [626,187,20,272,.49,18]
 ];
 function water(g,t,off,H){
   const a=t*unit;
   for(let [x,y,w,stop,light,rate] of falls){
     if(stop<=off+17||y>=off+H-17)continue;
     for(let i=0;i<w;i++){
       let j=i/w,top=y+((1-j)*3|0),bot=stop-((1+sin(i*1.3))*3|0);
       if(x===626&&i>8)bot-=7;
       let mid=i*1.861;
       const energy=(.66+.28*sin(mid*6.9)+.13*sin(a*4+mid))*light;
       let period=(i%3)+3;
       let delta=rate*period*t/16+mid;
       g.fillStyle=(i%4===0?'#abebff':'#46b8ef');
       for(let py=top;py<bot;py+=2){
         let env=clamp((bot-py)*.19),v=py-top;
         let p=mod((v-delta)/rate,1);
         let s=.5+.5*cos(p*tau);
         g.globalAlpha=energy*env*(.018+.25*s*s*(.62+.37*sin(2*a+mid-py*.123)));
         g.fillRect(x+i,py,1,2);
       }
     }
     if(x===722){
       glow(g,725,56,10,'52,215,255',.09+.046*sin(8*a));
       for(let i=0;i<6;i++){
         const u=mod(t/4+i*.375,1);
         g.globalAlpha=.35*(1-u)*light;g.fillStyle='#82c7ff';
         g.fillRect(Math.floor(723+sin(i*2.7)*(u*8+2)),Math.round(115+u*5-17*u*(1-u)),1,1);
       }
     }
     g.globalAlpha=1;
   }
 }
 // Once per loop, a second ore wagon crosses the far viaduct. The curve
 // comes from the individual rail heights in the back opening.
 function viaduct(g,t){
   let u=(t-1.6)/10.75;if(u<0||u>=1)return;
   let f=clamp(Math.min(u,1-u)*8);
   const x=590+101*u,y=68.65-5.6*u*u+.17*sin(36*Math.PI*u);
   g.save();g.translate(x,y);g.globalAlpha=f;g.globalCompositeOperation='source-over';
   const rect=(x,y,w,h,col)=>{g.fillStyle=col;g.fillRect(x,y,w,h)};
   rect(-6,-6,12,4,'#1c1732');rect(-5,-2,10,1,'#30243e');
   rect(-4,-1,2,2,'#121430');rect(3,-1,2,2,'#121430');
   rect(-4,-8,3,2,'#264e7a');rect(-2,-9,3,3,'#3777a3');rect(2,-8,2,2,'#3a719a');
   rect(-1,-9,1,1,'#70a5bb');rect(-7,-6,14,1,'#483451');rect(4,-5,1,4,'#76526a');
   rect(6,-6,2,2,'#ffb950');rect(7,-6,1,1,'#ffe9b0');
   g.globalCompositeOperation='lighter';
   glow(g,7,-5,8,'249,121,37',.47);
   g.restore();
 }
 function dust(g,t,small){
   for(let i=0;i<19;i++){
     let u=mod(t/8+i*.271,1),a=sin(Math.PI*u)**2;
     const side=i%4,x=[89,751,980,821][side]+(i*53%93)-38+9*sin(i+u*3)+8*u;
     if(small&&side<2)continue;
     const y=[133,182,156,194][side]-u*(52+(i%7)*7);
     let warm=side<2;
     glow(g,x,y,3,warm?'255,159,61':'64,212,255',a*.10);
     g.globalAlpha=a*(.29+.17*cos(i+u*6));g.fillStyle=warm?'#ffcd68':'#8de7ff';
     g.fillRect(Math.round(x),Math.round(y),i%3?1:2,i%3?1:2)
   }
   g.globalAlpha=1
 }
 function drip(g,t){
   let u=mod(t+1,8)/3;if(u>1)return;
   let x=222,y=26+Math.min(u*3,1)*2+70*clamp((u-.35)/.65)**2;
   let f=clamp(u*4)*clamp((1-u)*7);
   glow(g,x,y,4,'44,165,251',.2*f);
   g.fillStyle='#67e3ff';g.globalAlpha=f*.65;g.fillRect(x,Math.round(y),2,u>.55?3:2);g.globalAlpha=1
 }
 function create(source,ref){
   const off={mine_51:58,mine_63:40,mine_90:0}[ref];
   const w=source.width,h=source.height,small=off===58;
   if(w!==1044||h!==({mine_51:171,mine_63:207,mine_90:288})[ref])throw Error('Falsches Format '+ref);
   const base=canvas(w,h),dst=canvas(w,h);
   base.drawImage(source,0,0);
   const lamps=small?[]:[cutLamp(base,off,true),cutLamp(base,off,false)];
   putOut(base,off);
   let torch={x:874,y:59-off,w:34,h:48};
   const facets=groups.filter(q=>!small||q[0]>765).map(q=>facet(base,off,q)).filter(Boolean);
   const iron=mask(base,off,797,44,181,199,forge);
   const timber=small?null:mask(base,off,21,30,173,124,(x,y,r,g,b)=>{
     let f=clamp((r-b+7)/94)*clamp(1-Math.hypot(x-119,y-72)/81);
     return [f*47,f*29,f*7]
   });
   const points=[[983,91,16],[999,98,12],[750,131,19],[162,106,13],[304,110,10],[519,129,8],[450,136,7]];
   function frame(seconds){
     const t=mod(seconds,16),a=t*unit,p=flick(t);
     let g=dst;g.drawImage(base.canvas,0,0);
     light(g,iron,p);
     if(timber)light(g,timber,.34*sin(22*a)+.46*sin(10*a+.38)+.17*sin(34*a));
     g.save();g.translate(0,-off);g.globalCompositeOperation='lighter';
     if(!small){
       water(g,t,off,h);
       viaduct(g,t);if(!off)drip(g,t)
     }
     for(const q of lamps){
       g.globalCompositeOperation='source-over';
       g.drawImage(lamp(q,t),q.x,q.y+off);
       g.globalCompositeOperation='lighter'
     }
     if(!small)glow(g,119-2.7*sin(10*a+.38),76,41,'255,126,30',.103+.048*sin(10*a)+.041*sin(28*a));
     points.forEach(([x,y,r],i)=>{
       if(small&&i>2)return;
       const f=(.19+.078*sin((i+6)*a+i*5)+.058*sin(24*a+7*i)+.049*cos(34*a+i))*(small&&i===2?.35:1);
       glow(g,x,y,r*1.46,'255,122,22',f);glow(g,x,y,r*.54,'255,185,59',f*1.2)
     });
     glow(g,891+draft(t)*.5,91,34,'253,71,2',.37+p*.13);
     glow(g,891,98,18,'255,153,13',.42+p*.12);
     g.globalCompositeOperation='source-over';
     g.drawImage(fire(torch,t),torch.x,torch.y+off);
     g.globalCompositeOperation='lighter';coals(g,t);
     for(const q of facets){
       let u=mod(t-q.when,16)/q.d;
       if(u>=1)continue;
       g.drawImage(reflection(q,u),q.x,q.y+off);
       for(let [x,y,r] of q.stars){
         let pick=((x-q.x+(y-q.y-off)*.45)/(q.w+.45*q.h)+.16)/1.32;
         let b=clamp(1-Math.abs(u-pick)*q.d/.48);
         shine(g,x,y,r,b*b*(3-2*b));
       }
     }
     let wave=.5+.5*sin(a*3+1.85);
     glow(g,960,143,31,'14,173,255',.018+.133*wave);
     glow(g,821,170,43,'7,160,239',.028+.086*(1-wave));
     dust(g,t,small);g.restore();
     // Restore the bevel exactly, including its partially transparent corners.
     for(const [x,y,b,d] of [[0,0,w,17],[0,h-17,w,17],[0,17,17,h-34],[w-17,17,17,h-34]]){
       g.clearRect(x,y,b,d);g.drawImage(source,x,y,b,d,x,y,b,d)
     }
     return g.canvas
   }
   return {base,lamps,facets,torch,off,frame,w,h,ref}
 }
 return {create,canvas,cycle,fire,lamp,reflection,falls,groups};
})();
