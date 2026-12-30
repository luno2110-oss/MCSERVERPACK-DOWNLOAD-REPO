// Trophäen · Mein Rang. Native coordinates in a 1044 × 612 background.
// The sky is built up in depth, independently of the insignia and the progress bar.
function makeNorth(source) {
 const {sin,cos,min,max,round,floor,abs,PI,exp}=Math,turn=2*PI;
 const ctx=(w,h)=>makeCanvas(w,h).getContext('2d',{willReadFrequently:true});
 const clamp=x=>max(0,min(1,x)),blend=x=>clamp(x)**2*(3-2*clamp(x));
 const seeded=n=>{const a=sin(n*27.86+1.231)*31291.231;return a-floor(a)};
 const base=ctx(1044,612),out=ctx(1044,612);base.drawImage(source,0,0);
 const frame=base.getImageData(0,0,1044,612),orig=frame.data.slice();
 const idx=(x,y)=>(y*1044+x)*4;
 // Cloth is pinned just below each rod. Keep the two mounts and the lantern chain fixed.
 const cloth=[];
 for(let side of [0,1]){
  const y0=151,x0=side?912:79,w=53,h=131,pad=14;
  const buf=ctx(w+pad*2,h+6),result=buf.createImageData(w+pad*2,h+6),strip=new Uint8ClampedArray(w*h*4);
  for(let y=0;y<h;y++){
   let v=y+y0,L=v<=258?0:v<=269?12:20,R=v<=258?52:v<=269?41:33;
   if(side){let l=L;L=52-R;R=52-l}
   for(let x=L;x<=R;x++){
    let i=idx(x+x0,v),s=(y*w+x)*4;
    for(let k=0;k<3;k++){
     strip[s+k]=orig[i+k];const under=x<(L+R)/2?L-3-((x-L)%3):R+3+((R-x)%3);
     const beam=side?1043-(x+x0):x+x0;
     const sample=orig[idx(x0+under,v)+k];
     const gap=abs(beam-106)<3&&v>265?(.7*orig[idx(side?1043-106:106,284)+k]+.3*sample):sample;
     frame.data[i+k]=gap;
     if((x===L||x===R)&&v<268)strip[s+k]=[29,16,19][k]*.72+.28*strip[s+k];
    }
    strip[s+3]=255;
   }
  }
  cloth.push({x0,y0,buf,result,strip,w,h,pad,side});
 }
 // Remove the printed lights above the skyline. Preserve the masonry on its pixel contour.
 const lights=[],left=94,right=950,skyWidth=right-left;
 // Pixel contours in pack/halle.png, cropped at y=6. Distances from each
 // outside edge. Each span in the scene is [start, end), in native pixels.
 const roof=[156,158,160,162,163,165,166];
 const farRoof=[181,183,184,186,187,189,190,192,193,194];
 const boundary=y=>y<32?94:y<39?roof[y-32]:y<51?166:y<61?farRoof[y-51]:
   y<67?195:y<118?194:y<120?188:y===120?180:y<134?178:y<136?177:
   y<139?173:y<140?172:y<141?171:y<153?167:y<155?165:y<173?160:
   y<185?159:y<187?165:y<205?172:186;
 function skySpans(y){
   if(y<17||y>=226)return [];
   if(y<32)return [[left,right]];
   const l=boundary(y);
   const r=y<39?[156,157,159,161,163,165,166][y-32]:
     y>=51&&y<61?[180,182,183,185,187,188,190,191,193,194][y-51]:
     y>=61&&y<67?194:l;
   const spans=[[l,1044-r]];
   // Openings above the sloping gold parapets on either side.
   if(y<=65){
     const a=y<56?94:[97,99,103,106,109,111,115,118,121,123][y-56];
     const b=y<35?[147,135,126][y-32]:y>=38&&y<42?124:125;
     const c=y<35?[145,132,125][y-32]:y<42?124:125;
     spans.unshift([a,b]);
     if(y<65)spans.push([1044-c,1044-(y===56?96:a)]);
   }
   if(y===51)spans.push([166,175],[870,878]);
   return spans;
 }
 for(let y=17;y<=182;y++){
  for(const [start,end] of skySpans(y))for(let x=start;x<end;x++){
   const k=idx(x,y),edge=blend((187-y)/32),u=(x-522)/350;
   if(y<55&&(orig[k]>20&&orig[k+2]<98||orig[k+2]<39))continue;
   if(orig[k]>90&&orig[k+2]>112&&y<155){
    if(!lights.some(a=>abs(a.x-x)<4&&abs(a.y-y)<4))lights.push({x,y,v:seeded(k)});
   }
   const grain=(seeded(x+y*1044)-.5)*1.6;
   const t=(y-17)/166;
   frame.data[k]=orig[k]*(1-edge)+(.55+grain)*edge;
   frame.data[k+1]=orig[k+1]*(1-edge)+(11.5+17*t+u*u*5+grain)*edge;
   frame.data[k+2]=orig[k+2]*(1-edge)+(55+50*t+u*u*9+grain)*edge;
  }
 }
 base.putImageData(frame,0,0);
 // Staggered star phases. Some are visible in gaps between the shields.
 for(let i=0;i<38;i++)lights.push({x:round(206+seeded(10*i+2)*630),y:round(26+seeded(i+9)*144),v:seeded(13*i+22)*.9});
 const sky=ctx(skyWidth,226),matte=ctx(skyWidth,226);
 for(let y=17;y<226;y++){
   for(const [start,end] of skySpans(y))matte.fillRect(start-left,y,end-start,1);
 }
 const rays=ctx(skyWidth/2,88),b=rays.createImageData(skyWidth/2,88),d=b.data;
 // Two curtains at different depths. Phase travels along folded sheets, with slower vertical rays.
 function lightVeil(p){
  d.fill(0);
  for(let n=0;n<2;n++)for(let i=0;i<skyWidth/2;i++){
   const x=i*2+left,phase=x*(n ? .0175 : .0206)-p*(n?1:2)+.55*sin(x*.016+p*2+n)+n*1.3;
   const seam=.5+.5*cos(phase-3.1),silk=.5+.5*cos(phase+.85);
   const wave=(n?115:79)+32*sin(phase)+7*sin(phase*2+p*2)+6*sin(x*.01+p*3);
   const glow=(n ? .38 : 1.13)*(.15+.85*seam**1.25)*(.79+.21*sin(p*4+x*.019+n));
   const ridge=sin(x*.151-6*p+.95*sin(x*.042-p))*.5+.5;
   const fibre=.59+.23*ridge+.10*cos(i*.88-12*p)+.075*seeded(floor(i*.6))+.09*sin(i*1.616-14*p);
   const fringe=wave+2.7*sin(x*.12-8*p)+1.4*seeded(floor(i*.35));
   const width=23+27*fibre+10*cos(x*.046-p*3)+8*sin(phase);
   const shade=clamp(.65+.4*sin(phase+2)+.16*sin(p*3));
   for(let j=8;j<min(88,(fringe+22)/2);j++){
    const v=fringe-j*2;
    const beam=blend(1-max(v,0)/width)*blend((v+7)/12);
    const lip=exp(-abs(v-3)*.153),scatter=exp(-abs(v-8)*.055);
    const energy=glow*fibre*(.6*beam+.66*lip+.28*scatter);
    const high=glow*silk*blend(v*.035)*blend(1-v/(width+20))*fibre;
    let k=4*(j*skyWidth/2+i);
    d[k]+=energy*4+high*24;d[k+1]+=energy*(140+45*shade)+high*22;
    d[k+2]+=energy*(96-45*shade)+high*105;d[k+3]=255;
   }
  }
  rays.putImageData(b,0,0);sky.globalCompositeOperation='lighter';sky.imageSmoothingEnabled=false;
  sky.drawImage(rays.canvas,0,0,skyWidth,176);sky.globalCompositeOperation='source-over';
 }
 // A separate bank of narrow, terraced cloud silhouettes below the curtains.
 function bank(width,count,seed){
  const a=ctx(width,70);
  for(let i=0;i<count;i++){
   const x=round((i+.5)*width/count),y=round(21+seeded(seed+i)*36),w=round(60+seeded(seed+24*i)*78);
   const h=7+round(seeded(seed+29*i)*10),m=seeded(seed+59*i);
   for(let k=-1;k<=1;k++){
    const l=x+k*width;
    for(let j=-w/2;j<w/2;j+=3){
     const u=j/w,dx=round(l+j);
     const depth=max(0,round((.88*exp(-((u+.04+m*.12)**2)*33)+(.35+.35*m)*exp(-((u-.14)**2)*(40+45*m))+.18*exp(-((u+.32)**2)*110)+.055*cos(j*.63+i))*h/3)*3);
     if(!depth)continue;
     a.fillStyle='#294393';a.fillRect(dx,y-depth,3,depth);a.fillStyle='#536cbb';a.fillRect(dx,y-depth,3,2);
     if(depth>=6){a.fillStyle=u<0?'#384f9e':'#4258ac';a.fillRect(dx,y-depth+2,3,round(depth*.39))}
     a.fillStyle='#47579e';a.fillRect(dx,y,3,2);
    }
    a.fillStyle='#4963a8';a.fillRect(round(l-w*.47),y+1,round(w*.94),1);a.fillRect(round(l+w*.49),y+1,4,1);
   }
  }
  return a.canvas;
 }
 const banks=[bank(592,3,71),bank(732,4,20)];
 function atmosphere(ms){
  const phase=turn*(ms%32000)/32000;
  sky.clearRect(0,0,skyWidth,226);lightVeil(phase);
  for(const {x,y,v} of lights){
   const b=.5+.5*sin(phase*(5+round(v*6))+v*196);
   const a=.15+.78*(.3+.7*v)*b;
   sky.globalAlpha=a;sky.fillStyle=v>.73?'#fff5ce':'#c6e5ff';
   const z=v>.57?2:1;sky.fillRect(x-left,y,z,z);
   if(v>.72&&b>.69){
    sky.globalAlpha=.6*(b-.69)/.31;
    sky.fillRect(x-left-2,y,6,1);sky.fillRect(x-left,y-2,1,6);
   }
  }
  for(const [i,bank] of banks.entries()){
   const t=bank.width*((ms%128000)/128000),y=i?165:121;
   const r=t-floor(t);
   sky.globalCompositeOperation='lighter';
   for(let k=-1;k<=1;k++){
    const x=floor(t)+k*bank.width-1;
    sky.globalAlpha=(i ? .21 : .17)*(1-r);sky.drawImage(bank,x,y);
    sky.globalAlpha=(i ? .21 : .17)*r;sky.drawImage(bank,x+1,y);
   }
  }
  sky.globalAlpha=1;sky.globalCompositeOperation='destination-in';sky.drawImage(matte.canvas,0,0);
  sky.globalCompositeOperation='source-over';out.globalCompositeOperation='lighter';out.drawImage(sky.canvas,left,0);out.globalCompositeOperation='source-over';
 }
 function flutter(c,p){
  const {x0,y0,w,h,pad,side,result,strip,buf}=c,d=result.data;
  d.fill(0);const phase=p-side*.75;
  const gust=.65*sin(phase*2)+.31*sin(phase*3+.4)+.21*cos(phase*5-.6);
  const tuck=round(1.7*abs(gust)+.5+.45*sin(5*p+side));
  for(let j=0;j<h-tuck;j++){
   const f=j/(h-1-tuck);
   const flap=phase-1.6*f;
   const dx=round((4.8*gust*f+2.6*sin(3*flap)+1.2*sin(5*flap+side))*f*f);
   const s=j+round(tuck*min(1,f*1.6));
   for(let i=0;i<w;i++){
    const m=4*(s*w+i);if(!strip[m+3])continue;
    const gain=1+.14*f*sin(i*.112-3*flap)+.055*f*sin(p*6-f*3+i*.22);
    const l=4*(j*(w+pad*2)+i+dx+pad);
    d[l]=strip[m]*gain;d[l+1]=strip[m+1]*gain;d[l+2]=strip[m+2]*gain;d[l+3]=255;
   }
  }
  buf.putImageData(result,0,0);out.drawImage(buf.canvas,x0-pad,y0);
 }
 return (ms,particlesOn=true,clothOn=true)=>{
  out.clearRect(0,0,1044,612);out.drawImage(base.canvas,0,0);atmosphere(ms);
  if(clothOn)for(const c of cloth)flutter(c,turn*(ms%8000)/8000);
  return out.canvas;
 };
}
