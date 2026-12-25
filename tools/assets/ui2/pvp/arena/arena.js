// Kuby | Zwei Arenen. Textfreies Banner in Originalauflösung, eigener Zeitgeber in ms.
// Eine gemeinsame Böe erreicht die einzelnen Stoffbahnen und Feuer zeitversetzt.
function makeArena(source,name) {
 const duel=name==='Duelle', W=source.width,H=source.height,END=H-17;
 const out=document.createElement('canvas');out.width=W;out.height=H;
 const ctx=out.getContext('2d',{willReadFrequently:true});
 ctx.drawImage(source,0,0);
 const frame=ctx.getImageData(0,0,W,H),p=frame.data,original=new Uint8ClampedArray(p);
 const clean=original.slice(), still=original.slice(),TAU=Math.PI*2;
 const {sin,cos,min,max,abs,round,floor,pow}=Math;
 const pin=v=>min(1,max(0,v)), mod=v=>v-floor(v),adr=(x,y)=>(y*W+x)*4;
 const gust=(a,x)=>.33+.52*sin(4*a-x*.012)+.23*sin(9*a-x*.018+1.4)+.15*sin(2*a-x*.005);
 function mix(i,r,g,b,v){
  p[i]+=(r-p[i])*v;p[i+1]+=(g-p[i+1])*v;p[i+2]+=(b-p[i+2])*v;
 }
 function pix(x,y,r,g,b,v=1,s=1){
  x=round(x);y=round(y);if(x<17||x+s>W-17||y<17||y+s>END||v<=0)return;
  for(let dy=0;dy<s;dy++)for(let dx=0;dx<s;dx++)mix(adr(x+dx,y+dy),r,g,b,v);
 }
 function spark(x,y,v,cold){
  if(v<.025)return;
  const r=cold?159:255,g=cold?234:201,b=cold?255:74;
  pix(x,y,245,251,cold?255:206,v,2);
  for(let k=1;k<=3;k++){
   let f=v*v*(1-k*.26);
   pix(x+k+1,y,r,g,b,f);pix(x-k,y+1,r,g,b,f);
   pix(x,y-k,r,g,b,f);pix(x+1,y+k+1,r,g,b,f);
  }
 }
 // The cloth top is attached. Each vertical fiber has its own length and hem.
 // Store only the fabric within the original seams, including its stepped gold trim.
 const flags=[];
 function flag(l,t,r,u,lb,rb,hem,amp){
  const n=round(r-l),cols=[],y0=min(t,u),y1=max(...hem);
  for(let j=0;j<=n;j++){
   let f=j/n, f2=f*(hem.length-1),k=min(hem.length-2,floor(f2));
   let top=round(t+(u-t)*f),bottom=round(hem[k]+(hem[k+1]-hem[k])*(f2-k));
   cols.push([f,top,bottom]);
  }
  // Rasterize the original textile. The stone exposed at the trailing edge comes
  // from that same course of masonry, never from a blurred rectangular patch.
  const rows=[];
  for(let y=y0;y<=y1+3;y++){
   let v=pin((y-(t+u)*.5)/(y1-(t+u)*.5)),left=round(l+(lb-l)*v),right=round(r+(rb-r)*v);
   let strip=[];
   for(let x=left-2;x<=right+2;x++){
    let f=pin((x-left)/(right-left)),[,top,bottom]=cols[round(f*n)];
    if(y<top)continue;
    let i=adr(x,y),q=adr(x<=.5*(left+right)?left-3:right+3,y);
    let atHem=y>bottom-6;
    if(atHem){
     // Use the stone below the longest point. No other tooth of the trim is sampled.
     q=adr(x,min(END-1,y1+4+((y1-y+4)>>3)));
    }
    let full=x>=left&&x<=right&&y<=bottom;
    const mask=pin((min(x-left,right-x)+3)*.5)*pin((y1+4-y)/3);
    for(let k=0;k<3;k++)clean[i+k]+=(original[q+k]*.795-clean[i+k])*(full?1:mask);
    if(!full)continue;
    // Keep the entire fringe in the moving shape, including both swallowtail points.
    let j=i;
    if(atHem){
     const isHem=z=>duel&&l>700?original[z+2]>102&&original[z+1]>66:original[z]>original[z+2]*1.54&&original[z]>(duel?(l>210?68:140):l<100||l>900?100:38);
     if(!isHem(j))for(let dy=1;dy<=5;dy++)if(isHem(i-4*W*dy)){j=i-4*W*dy;break}
    }
    strip.push({i,j,x,f});
   }
   rows.push({y,v,strip});
  }
  flags.push({rows,amp,l});
 }
 if(duel){
  flag(97,54,124,59,97,125,[105,97,102,113,105,98,106],5.4);
  flag(177,27,198,32,177,198,[69,62,69,75,70,64,72],4);
  flag(227,72,242,75,227,242,[106,100,112,101,108],2.7);
  flag(867,76,884,72,867,884,[111,104,115,103,109],3.3);
  flag(917,35,939,29,917,939,[80,69,80,67,73],4.6);
 }else{
  flag(31,60,66,72,24,58,[159,153,148,145,137,142,146,153,162],7.6);
  flag(978,73,1012,60,985,1019,[162,153,146,142,137,145,148,153,159],7.6);
  flag(418,17,442,17,418,442,[62,53,60,67,61,53,60],3);
  flag(602,17,626,17,602,626,[60,53,61,67,60,53,62],3);
  flag(415,97,441,97,415,441,[168,156,166,158,172],3.7);
  flag(603,97,629,97,603,629,[172,158,166,156,168],3.7);
 }
 function cloth(a){
  for(const {rows,amp,l}of flags){
   const wind=gust(a,l),wave=5*a-.017*l;
   for(const {y,v,strip}of rows){
    if(!strip.length)continue;
    const z=wave-v*5.7,w=.47*sin(z)+.21*sin(z*2+2*a)+.52*wind+.2;
    const step=min(W-18-strip[strip.length-1].x,max(17-strip[0].x,v*amp*w)),dx=floor(step),part=step-dx;
    const slope=sin(z+.6)*.17, fold=sin(z+1.7);
    for(let j=0;j<strip.length;j++){
     let {i,j:sample,x,f}=strip[j],ax=x+dx;
     if(ax<17||ax>=W-17)continue;
     // Keep the cross-section intact. Folds move across the weave and catch the light.
     const face=1+v*(.135*sin(f*6.28-z)+.07*fold+slope*(.5-f));
     let k=i+dx*4;
     const prev=j&&strip[j-1].x===x-1?strip[j-1].j:-1;
     const last=j+1===strip.length||strip[j+1].x!==x+1;
     for(let q=0;q<3;q++){
       let value=original[sample+q]*face;
       p[k+q]=value*(1-part)+part*(prev>=0?original[prev+q]*face:p[k+q]);
       if(last&&part>0&&ax+1<W-17)p[k+4+q]+=part*(value-p[k+4+q]);
     }
    }
   }
  }
 }
 // Hearth positions are measured at the lip of each brazier. Width, hot height
 // and exposure change with distance. Regrow each fire from its fixed fuel bed.
 const fire=duel?[
  [39,109,20,22,.95],[163,109,18,21,.94],[209,114,12,15,.78],[271,124,11,13,.57],
  [333,132,9,10,.4],[389,126,10,10,.43],[417,132,9,9,.36],[642,132,9,9,.36],
  [668,126,10,10,.43],[724,132,9,9,.36],[799,125,11,12,.57],[133,31,7,9,.9]
 ]:[
  [62,42,18,16,1],[126,56,13,16,1],[171,72,12,12,.91],[279,90,9,10,.7],
  [110,159,20,26,.88],[233,173,14,18,.64],[381,180,11,12,.41],[455,175,12,17,.39],
  [485,51,12,13,.38],[560,51,12,13,.38],[589,175,12,17,.39],[664,180,11,12,.41],
  [811,173,14,18,.64],[934,159,20,26,.88],[765,90,9,10,.7],[873,72,12,13,.91],
  [918,56,13,16,1],[981,42,17,16,1]
 ];
 // Relight nearby stone, brackets and steps. Cache light transport, never blur the scene.
 function falloff(x,y,r,stretch=1){
  let A=[];
  for(let yy=max(17,floor(y-r*stretch));yy<=min(END-1,y+r*stretch);yy++)
   for(let xx=max(17,floor(x-r));xx<=min(W-18,x+r);xx++){
    const d=((xx-x)**2+((yy-y)/stretch)**2)/(r*r);
    if(d<1)A.push(adr(xx,yy),(1-d)**3);
   }
  return A;
 }
 function bounce(area,v,r,g,b){
  for(let j=0;j<area.length;j+=2){
   let i=area[j],k=area[j+1]*v;p[i]+=r*k;p[i+1]+=g*k;p[i+2]+=b*k;
  }
 }
 const braziers=fire.map(([x,y,w,h,exp],j)=>{
  let w2=w*.5,light=falloff(x,y-h*.37,1.58*h,.98);
  // Remove only the previous tongues. Preserve firebox rim, wall and reflected light.
  for(let dy=1;dy<=min(h*1.14,y-17);dy++){
   let size=w2+2;
   let a=adr(x-round(size),y-dy),b=adr(x+round(size),y-dy);
   for(let dx=-floor(size);dx<=floor(size);dx++){
    let i=adr(x+dx,y-dy),u=dx/size,k=dy/h;
    const m=pin((1.14-k)*4)*pin((size-abs(dx))*.48);
    const v=.5+.5*u;
    const red=original[a]*(1-v)+original[b]*v,green=original[a+1]*(1-v)+original[b+1]*v,blue=original[a+2]*(1-v)+original[b+2]*v;
    for(const s of [clean,still]){
     s[i]+=(red+(1-u*u)*exp*49-original[i])*m;
     s[i+1]+=(green+(1-u*u)*exp*13-original[i+1])*m;
     s[i+2]+=(blue-original[i+2])*m;
    }
   }
  }
  return {x,y,w,h,exp,j,light};
 });
 function flames(a,particles){
  for(const {x,y,w,h,exp,j,light}of braziers){
   const f=j*7.31+x*.23,wind=gust(a,x),s=a*(27+j%7)+f;
   const lift=1.008+.14*sin(s)+.09*sin(49*a+2*f)+.09*sin(a*13+f);
   const left=.655+.14*sin(23*a+f)+.125*sin(42*a+f);
   const right=.62+.15*sin(31*a-2*f)+.125*sin(54*a-f);
   const heat=(lift-1)*1.6+.11*sin(a*66+f)+.105*sin(22*a-f);
   bounce(light,exp*(heat+.12),92,54,18);
   const cell=h>=22?2:1, span=min(y-17,Math.ceil(max(lift,left,right)*h));
   for(let row=0;row<span;row+=cell){
    let u=(row+.5)/h,z=sin(44*a-7*u+f),
        curl=u*(.16*wind+.094*z+.044*sin(s-12*u)),
        mid=curl+.036*sin(s-6*u),L=-.29+curl*.71+.045*sin(s+2*u),
        R=.295+curl*.9-.041*sin(2*s-u*8);
    let r1=(1-u/lift)*(.305+.066*sin(42*a-6*u+f)),r2=(1-u/left)*.218,r3=(1-u/right)*.2;
    for(let d=-Math.ceil(w*.52);d<=w*.65;d+=cell){
     let b=(d+cell*.5)/w;
     let fire=max((r1-abs(b-mid))/.29,(r2-abs(b-L))/.22,(r3-abs(b-R))/.21);
     if(u<.19)fire=max(fire,(.48-abs(b))/.48-.28*u);
     if(fire<-.25)continue;
     if(fire<-.018){
      if(y-row-cell>=17)pix(x+d,y-row-cell,255,109,14,exp*pin(1+5*fire)*.56,cell);
      continue;
     }
     let k=pin(fire+.071*z+.118*(1-u)),alpha=pin(4*fire+.56);
     let rr=(242+13*pin(k*4))*exp,gg=(78+171*pin(k*2.35))*exp;
     let bb=(duel?13:5)+(210*pin((k-.29)*1.61)+22)*exp;
     if(h>15&&u>.55){gg-=16;bb*=.72}
     if(u>.46&&r1>.025&&r1<.14&&abs(b-mid)<r1*.38)gg=min(255,gg+34*exp);
     if(y-row-cell>=17)pix(x+d,y-row-cell,rr,gg,bb,alpha,cell);
    }
   }
   if(particles&&h>=12){
    for(let b=0;b<(h>=20?3:1);b++){
     let r=mod(a/TAU*(9+(j+b)%4)+.392*b+j*.612),dx=w*(.28*sin(f+b*21)+r*(.53*wind+.212*sin(a*(13+j%3)+f-5*r+4*b)));
     let v=sin(Math.PI*r)**1.4*exp;
     pix(x+dx,y-(.46+1.79*r)*h,255,162+48*r,49,v,h>16&&b===0?2:1);
    }
   }
  }
 }
 // Horizon measured along the last distant ridge. Clouds end at its silhouette.
 const skyline=[[262,57],[280,47],[289,52],[305,50],[321,38],[343,51],[351,46],[365,30],[378,35],[387,16],[426,16],[435,37],[449,40],[452,47],[468,47],[485,38],[508,31],[529,43],[540,45],[556,31],[565,16],[573,16],[586,32],[601,44],[623,53],[647,49],[665,41],[676,44],[688,38],[709,47],[725,34],[739,16],[747,16],[756,38],[779,44],[793,33],[808,36],[817,39]];
 const ridge=[];
 for(let j=1;j<skyline.length;j++){
  const [x0,y0]=skyline[j-1],[x1,y1]=skyline[j];
  for(let x=x0;x<x1;x++)ridge[x]=y0+(y1-y0)*(x-x0)/(x1-x0);
 }
 function sky(a,particles){
  for(let x=262;x<817;x++){
   const bx=x>>1, slow=(bx+136-round(a*136/TAU))%136, far=(bx+87-round(a*87/TAU))%87;
   const t=slow<14?22:slow<32?20:slow<38?23:slow<49?26:slow<56?27:slow<87?31:slow<105?29:slow<123?27:24;
   const bottom=slow<50?28:slow<57?29:slow<84?20:slow<112?33:slow<133?30:28;
   const h2=far<10?40:far<25?37:far<35?34:far<41?37:far<57?39:45;
   let light=sin(2*a-x*.017),blend=pin((x-262)/22)*pin((817-x)/22),red=pin(1-(x-268)/500);
   for(let y=17;y<ridge[x]-1;y++){
    let i=adr(x,y);
    if(p[i]<46||p[i+2]<52)continue;
    let v=blend*pin((ridge[x]-y)*.38);
    p[i]+=light*9*v;p[i+1]+=light*4*v;p[i+2]-=light*3*v;
    if(y>=t&&y<=bottom)mix(i,62+98*red,31+34*red,97,.36*v);
    if(y===bottom+1&&bottom-t>=3)mix(i,139+110*red,80+34*red,145,.21*v);
    if(y>=h2&&y<=40)mix(i,149+98*red,84+24*red,155,.25*v);
   }
  }
  if(!particles)return;
  for(let j=0;j<21;j++){
   let x=275+(j*127)%541,y=19+(j*31)%32;
   if(y>ridge[x]-2)continue;
   pix(x,y,255,225,199,.72*pow(.5+.5*sin(a*(4+j%3)+j*5),4),j%3?1:2);
  }
  // Two very distant flocks above the valley follow different arcs between the towers.
  for(let j=0;j<2;j++){
   let phase=mod(a/TAU+.47*j);
   if(phase>.36)continue;
   let u=phase/.36;
   for(let k=0;k<3;k++){
    let x=j?813-u*161-8*k:268+u*115-9*k,y=round(30+5*sin(u*5+j)+k*3);
    if(x<263||x>814||y>ridge[round(x)]-3)continue;
    let v=pin(5*u)*pin((1-u)*7)*.81,flap=round(sin(a*46+k*1.7));
    pix(x,y,30,16,42,v);for(let dx of [-1,1]){pix(x+dx,y+flap,30,16,42,v);pix(x+2*dx,y+flap-1,30,16,42,v*.82)}
   }
  }
 }
 const ice=[];
 if(duel)for(const [x,y,w,h]of [[819,17,28,32],[835,71,26,34],[896,96,14,16],[921,104,17,19],[944,85,22,23],[977,94,12,23],[970,42,49,47],[973,17,39,23],[997,100,29,30]]){
  const edge=[];
  for(let yy=y;yy<y+h;yy++)for(let xx=x;xx<x+w;xx++){
   let i=adr(xx,yy);if(original[i+2]<122||original[i+1]<77||original[i+2]-original[i]<24)continue;
   edge.push(i,(xx-x+.37*(yy-y))/(w+.37*h));
  }
  ice.push({edge,x,y,w,h,light:falloff(x+w/2,y+h/2,w*.9+9)});
 }
 function frost(a,particles){
  for(const {edge,x,y,w,h,light}of ice){
   const b=sin(4*a+x*.04),s=mod(3*a/TAU-x*.012)*1.94-.46;
   bounce(light,.46*b,3,33,39);
   for(let k=0;k<edge.length;k+=2){
    let i=edge[k],d=abs(edge[k+1]-s),shine=pin(1-d*10);
    p[i]+=64*shine+7*b;p[i+1]+=36*shine+16*b;p[i+2]+=24*shine+11*b;
   }
  }
  if(!particles)return;
  for(let k=0;k<25;k++){
   let u=mod((2+k%3)*a/TAU+k*.392),x=770+((k*157)%218)+u*21+sin(3*a+5*k)*4;
   let y=18+(63+(k*37)%57)*u;
   pix(x,y,162,232,255,sin(u*Math.PI)*(.47+.24*sin(a*7+k)),k%4?1:2);
  }
  for(const [x,y,d]of [[827,33,0],[956,95,1.8],[999,60,3.8],[904,101,5.1]]){
   spark(x,y,pow(.5+.5*sin(5*a+d),14),true);
  }
 }
 // The old fixed gold dust is replaced, not duplicated. Recover the local stone
 // by sampling the same row immediately next to each original glint.
 const flecks=[[148,168,6],[350,169,5],[694,169,5],[841,166,6],[349,104,5],[697,127,5],[705,78,5],[197,75,4],[320,83,4],[725,84,4],[347,66,2]];
 if(!duel)for(const [x,y,r]of flecks){
  for(let dy=-r-1;dy<=r+1;dy++)for(let dx=-r-1;dx<=r+1;dx++){
   let i=adr(x+dx,y+dy);
   if(abs(dx)+abs(dy)>r+2)continue;
   for(const base of [clean,still])for(let q=0;q<3;q++){
    let k=Math.round(r+2-abs(dy)*.73);
    const side=original[adr(x+(dx<0?-k:k),y+dy)+q],above=original[adr(x+dx,y+(dy<0?-r-2:r+2))+q];
    base[i+q]+=((side*.38+above*.62)-base[i+q])*pin((r+2.25-abs(dx)-abs(dy))*.54);
   }
  }
 }
 // Side swags fixed at both ends. Only the free bend moves, below the railing.
 const swags=[];
 if(!duel)for(let [x0,x1,y0,y1,depth] of [[149,202,105,117,39],[267,332,130,136,32],[712,777,136,130,32],[843,893,117,105,39]]){
  for(let x=x0;x<=x1;x++){
   let f=(x-x0)/(x1-x0),s=sin(Math.PI*f),y=round(y0+(y1-y0)*f);
   let first=y,last=y;
   for(let yy=y;yy<y+depth+3;yy++){
    let i=adr(x,yy);if(original[i]>original[i+1]*2.1&&original[i]>original[i+2]*1.27)last=yy;
   }
   if(last-first>10)swags.push({x,first,last,s,f});
  }
 }
 function garlands(a){
  for(let {x,first,last,s,f} of swags){
   let b=sin(6*a-.016*x-2*f),dy=round(s*(1.9*b+.72*sin(11*a+.04*x)));
   for(let y=first;y<=last+2;y++){
    let q=round((y-first)*(last-first)/(last-first+dy)),i=adr(x,y);
    if(y>last+dy)q=y<=last?last-first+2:y-first;
    let j=adr(x,q+first),k=y<=last+dy?1+.13*b*s*(y-first)/(last-first):1;
    for(let n=0;n<3;n++)p[i+n]=original[j+n]*k;
   }
  }
 }
 function amphitheatre(a,particles){
  // Amber sun filters through the west arch. Pillars interrupt the shafts.
  for(const [cx,thick,power]of [[193,8,.35],[238,17,.59],[264,4,.28],[300,9,.21],[799,11,.17]]){
   let gain=power*(.66+.31*sin(3*a+cx*.031)+.13*sin(5*a+.28));
   for(let y=18;y<169;y++){
    let u=(y-18)/151,x0=cx+(cx>500?-1:1)*u*(162+sin(a*2+cx)*14);
    let r=thick*(.7+u*1.6),strength=gain*(1-u)**1.55;
    for(let x=floor(x0-r);x<=x0+r;x++){
     let i=adr(x,y),v=strength*pin((1-abs(x-x0)/r)*1.5);
     p[i]+=76*v;p[i+1]+=52*v;p[i+2]+=21*v;
    }
   }
  }
  if(!particles)return;
  for(let k=0;k<flecks.length;k++){
   const [x,y,r]=flecks[k],u=mod((2+k%2)*a/TAU+k*.227);
   let px=x+26*(u-.5)+3*sin(4*a+k),py=y-28*(u-.5);
   let v=.66*pow(sin(Math.PI*u),1.6)*(.62+.38*sin(7*a+.59*k));
   pix(px,py,255,207,75,v,2);if(r>4)spark(px,py,v*.84,false);
  }
  for(let j=0;j<35;j++){
   const u=mod(a*(2+j%3)/TAU+.181*j),x=(j%3===0?665:145)+(j*91%181)+u*39;
   pix(x,30+(j*67)%127+23*u+3*sin(4*a+j),255,208,99,.58*sin(Math.PI*u)**2,j%6?1:2);
  }
 }
 return function render(ms,particles=true,clothOn=true){
  const a=TAU*mod(ms/16000);
  p.set(clothOn?clean:still);
  if(clothOn){cloth(a);if(!duel)garlands(a)}
  if(duel){sky(a,particles);frost(a,particles)}
  else amphitheatre(a,particles);
  flames(a,particles);
  ctx.putImageData(frame,0,0);
  return out;
 }
}

