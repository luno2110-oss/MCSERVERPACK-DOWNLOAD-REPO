// Gibt Standbilder und Bewegungen des Entwurfs aus (laeuft in Edge ohne Fenster).
(async()=>{
 const post=(n,b,q='')=>fetch('/out?name='+n+q,{method:'POST',body:b});
 try{
 while(!document.body.dataset.ready)await new Promise(r=>setTimeout(r,50));
 $('#motion').checked=false;startFx();
 const png=c=>new Promise(r=>c.toBlob(r,'image/png'));
 const save=async(n,c)=>post(n,await png(c));
 const T0=text,S0=sprite,A0=art;
 const noText=()=>{text=()=>{}};
 const main=screenEl.getContext('2d',{willReadFrequently:true});
 const full=()=>{const c=can(1080,864);return c.getContext('2d',{willReadFrequently:true})};
 // skip: Grafiken, die als Auflage kommen
 let skip=new Set();
 sprite=(k,...a)=>{if(!skip.has(k))S0(k,...a)};
 noText();
 const plate=async(name,fn)=>{g=full();landscape=null;layers=[];hits=[];tracks=[];hitbox.replaceChildren();fn();const c=g;g=main;await save('p_'+name,c.canvas);return c};
 const crop=(c,x,y,w,h)=>{const o=can(w*3,h*3);o.getContext('2d').drawImage(c.canvas,-x*3,-y*3);return o};
 const over=async(name,x,y,w,h,fn)=>{g=full();fn();const c=g;g=main;await save('a_'+name,crop(c,x,y,w,h))};
 skip=new Set(['Juwelen','ui_info']);
 state.category='-';state.area='-';state.draft='x';ids['-']='x';
 const iconsOff=new Set(book.categories.concat(book.areas).map(r=>r[0]));iconsOff.add('-');
 skip=new Set([...skip,...iconsOff]);
 page='report';mode='';state.roles=[];
 let desk;
 await plate('melden_still',()=>report());
 const bewegt=(c,id,x,y)=>{const s=landscape;c.save();c.translate(x,y);c.beginPath();c.rect(214,0,577,162);c.rect(910,31,98,101);c.clip();
   c.drawImage(s.still,0,0);c.save();c.clip(s.skyClip);c.drawImage(s.sky,0,0);c.restore();c.restore()};
 await plate('melden',()=>{report();desk=landscape;bewegt(g,'desk',36,216)});
 skip=new Set(['Juwelen','ui_info']);
 mode='category';await plate('wahl_art',()=>report());
 mode='area';await plate('wahl_bereich',()=>report());
 mode='';page='mine';
 await plate('meine',()=>{shell('x','x');btn(182,251,168,24,'x',()=>0,'gold','ui_stift')});
 const keep=state.mine;state.mine=[];
 await plate('leer_still',()=>mine());
 let work;await plate('leer',()=>{mine();work=landscape;bewegt(g,'workshop',36,291)});
 state.mine=keep;
 await plate('detail',()=>{shell('x','x');box(10,71,340,47);box(10,123,340,113);rule(21,145,318);btn(10,255,162,22,'x',()=>0,'dark','ui_zurueck')});
 page='hunters';
 const jaeger=()=>{shell('x','x');for(let i=0;i<3;i++)for(let j=0;j<2;j++)S0('podest_'+i+'_'+j,64+i*116,j?195:123,116,j?42:102);
  [180,96,264].forEach((x,i)=>{S0('platz'+(i+1),x,i?170.5:164.5,28,15);S0('schild'+(i+1),x,i?186.5:184,i?57:64,i?21:24)});
  for(let i=0;i<8;i++)box(i<4?9:182,218+(i%4)*15.5,169,14,i===7?'gold':'dark')};
 // Szene wie im Entwurf aus dem Bild der Seite aufbauen
 g=main;g.clearRect(0,0,1080,864);jaeger();
 const H=sunset.get('hunters');
 await plate('jaeger_still',()=>{jaeger();g.save();g.translate(0,225);garden.clean(g,H.orchard);g.restore()});
 const himmel=(c,s,t)=>{ // Grund des Himmels mit Maske
  const b=full();b.drawImage(s.sky.base,0,0);b.globalCompositeOperation='destination-in';b.drawImage(s.sky.mask,0,0);c.drawImage(b.canvas,0,0)};
 await plate('jaeger',()=>{jaeger();g.save();g.translate(0,225);garden.clean(g,H.orchard);
  g.beginPath();g.rect(36,8,1008,397);g.clip();
  for(const q of H.cloth)g.drawImage(q.plate,q.x,q.y);himmel(g,H);g.restore()});
 // Belohnungen: Grundbild wie im Entwurf
 page='rewards';g=main;g.clearRect(0,0,1080,864);skip=new Set();
 text=T0;rewards();text=()=>{};
 // die Szene liest Grundbild samt Schrift nur an Stellen ohne Text
 const R=sunset.get('rewards');
 // ---- Auflagen
 const row=r=>()=>{const [label,col,ic]=look(r),y=71;box(10,y,340,32,'tile');tint(11,y+1,158,30,col,.09);g.fillStyle=col;g.fillRect(42,3*y+14,6,68);
  A0(ic,31,y+16,23);line(250,y+5,250,y+27,'#667792',.8);arrow(340,y+16,-1)};
 const det=r=>()=>{const [label,col,ic]=look(r);box(10,71,340,47);tint(11,72,218,45,col,.14);A0(ic,36,94.5,35)};
 const kinds={offen:['offen',''],behoben:['behoben',''],doppelt:['doppelt',''],abgelehnt:['abgelehnt','']};
 for(const t of book.tiers)kinds[t[0]]=['bestaetigt',t[0]];
 for(const [k,[status,severity]] of Object.entries(kinds)){
  await over('zeile_'+k,7,68,346,38,row({status,severity}));
  await over('kopf_'+k,12,73,216,43,det({status,severity}));
 }
 for(const [list,mode_] of [[book.categories,'category'],[book.areas,'area']])for(const [i,[k]] of list.entries()){
  const cat=mode_==='category',h=cat?33:68;
  await over('gold_'+k,7,97,174,h+6,()=>{box(10,100,168,h,'gold');A0(k,10+(cat?17:36),100+h/2,cat?24:48)});
  await over('icon_'+k,12,146,30,30,()=>A0(k,27,161,23));
 }
 for(const [n,i] of [['links','ui_zurueck'],['rechts','ui_weiter']])for(const on of [0,1])
  await over('blatt_'+n+(on?'':'_aus'),8,250,29,26,()=>btn(11,253,23,20,'',on?()=>0:null,'dark',i));
 await over('taste_lohn',179,252,174,28,()=>btn(182,255,168,22,'x',()=>0,'dark','Juwelen'));
 await over('taste_warten',136,252,217,29,()=>btn(139,255,211,23,'x',null,'gold','ui_stift'));
 await over('juwel_gross',282,15,12,15,()=>S0('Juwelen',288,22.7,11,13.4));
 await over('juwel_klein',283,15,10,15,()=>S0('Juwelen',288,22.7,9,13.4));
 await over('juwel',95,95,10,10,()=>S0('Juwelen',100,100,9,10));
 await over('info',95,95,10,10,()=>S0('ui_info',100,100,9,9));
 // ---- Bewegungen: draw(c,tick) zeichnet in den Bildpunkten des Fensters
 const RATE=.65,DT=.05;
 async function folge(name,[x,y,w,h],n,draw,step=1){
  const c=can(w,h),k=c.getContext('2d',{willReadFrequently:true});const parts=[];
  for(let i=0;i<n;i+=step){k.setTransform(1,0,0,1,0,0);k.globalAlpha=1;k.globalCompositeOperation='source-over';k.clearRect(0,0,w,h);
   k.save();k.translate(-x,-y);draw(k,i);k.restore();parts.push(k.getImageData(0,0,w,h).data)}
  await post('f_'+name,new Blob(parts),'&x='+x+'&y='+y+'&w='+w+'&h='+h+'&n='+n+'&step='+step)
 }
 // Nacht: 27,7 s = 554 Ticks, Lage der Schreibtisch-Fassung
 const N=554,nx=36,ny=216,sc={...desk};
 const nacht=(name,[x,y,w,h],fn,sky=false,step=1)=>folge('n_'+name,[x+nx,y+ny,w,h],N,(c,i)=>{c.translate(nx,ny);c.beginPath();c.rect(214,0,577,162);c.rect(910,31,98,101);c.clip();if(sky)c.clip(sc.skyClip);fn(c,i/N)},step);
 await nacht('mond',[286,2,94,74],(c,u)=>haze(c,333,29,43,'#67baff',.16+.10*Math.sin(u*TAU*3)),true,2);
 const nurStern=(c,u,i)=>{const t=u*TAU,[x,y]=night.stars[i],v=.5+.5*Math.sin(t*(3+i%5)+i*2.39),a=.5+.5*Math.cos(t*(2+i%3)+i*1.35),flare=Math.pow(a*v,6),size=i<23?2:1;
  c.globalAlpha=.16+.75*v;c.fillStyle=i%4?'#b3dfff':'#8cb0fd';c.fillRect(x-size/2,y-size/2,size,size);
  if(flare>.035){c.globalAlpha=flare;haze(c,x,y,10,'#81ccff',.85);c.fillStyle='#bbecff';c.fillRect(x-4,y-1,8,2);c.fillRect(x-1,y-4,2,8);c.fillStyle='#ffffff';c.fillRect(x-1,y-1,3,3)}};
 for(let i=0;i<night.stars.length;i++){const [x,y]=night.stars[i];await nacht('stern'+i,[x-11,Math.max(0,y-11),22,y+11-Math.max(0,y-11)],(c,u)=>nurStern(c,u,i),true,2)}
 const m=night.meteor;
 await nacht('schnuppe',[420,2,270,66],(c,u)=>{const k=(u*night.period-m.at)/m.life;if(k<=0||k>=1)return;const a=Math.sin(Math.PI*k)**.68;
  for(let i=35;i>=0;i--){const f=k-i*.0085;if(f<0)continue;const x=Math.round(m.from[0]+(m.to[0]-m.from[0])*f),y=Math.round(m.from[1]+(m.to[1]-m.from[1])*f);
   c.globalAlpha=a*(1-i/36)**1.55;c.fillStyle=i>10?'#629aff':'#bdeaff';c.fillRect(x,y,3,2);if(i%6===0&&i>8)c.fillRect(x+3,y+3+(i%5),2,2);
   if(!i){haze(c,x,y,12,'#6dcaff',.76);c.fillStyle='#f9ffff';c.fillRect(x-1,y-1,4,4);c.fillRect(x,y-3,2,8)}}},true);
 await nacht('fahne0',[688,33,18,16],(c,u)=>castleFlags(c,u));
 await nacht('fahne1',[719,16,18,18],(c,u)=>castleFlags(c,u));
 await nacht('fluss',[508,128,64,34],(c,u)=>riverFlow(c,sc,u));
 for(const [i,q] of sc.crowns.entries())await nacht('baum'+i,[q.x-q.r-4,q.y-3,q.r*2+9,q.h+4],(c,u)=>{const move=Math.round(12*q.amp*windAt(u*TAU,q.x*.00094))/12;c.translate(q.x,q.y+q.h);c.rotate(move/q.h);c.drawImage(q.img,-q.r,-q.h)});
 await nacht('feder',[910,34,98,98],(c,u)=>{const q=night.quill,[x,y]=q.pivot,[l,t]=q.bounds;c.translate(x,y);c.rotate(Math.PI/180*Math.round(20*q.degrees*windAt(u*TAU,.95))/20);c.drawImage(sc.quill,l-x,t-y)});
 // Wolken der Nacht als Baender
 for(const [j,l] of night.clouds.entries()){const H0=30,b=can(l.span,H0),c=b.getContext('2d');
  for(const [i,tile] of sc.clouds[j].entries())for(const o of [-l.span,0,l.span])c.drawImage(tile,Math.round(l.tiles[i][0])+o,H0-4-tile.height+(i?4:0));
  await post('b_n_wolke'+j,await png(b),'&oben='+(l.y-H0+4)+'&deck='+[.41,.57,.46][j])}
 {const c=full();c.fillStyle='#fff';c.save();c.fill(sc.skyClip);c.restore();const o=can(1008,75);o.getContext('2d').drawImage(c.canvas,0,0);await save('b_n_maske',o)}
 // Lichter der Einzeleffekte
 const eff=(id,x,y,r,rate)=>{const ms=effects[id][2]/rate,n=Math.round(ms/50);return folge('e_'+id,[x-r,y-r,2*r,2*r],n,(c,i)=>{c.translate(x,y);drawEffect(c,id,i/n)})};
 await eff('lantern',902,274,36,RATE);await eff('lens',121,269,22,1);await eff('wing',195,323,13,1);
 await folge('e_sand',[93-10,3*71+48-14,20,28],54,(c,i)=>{c.translate(93,3*71+48);drawEffect(c,'sand',i/54)});
 {const [w,h]=effects.saved,x=53,y=3*71+48;await folge('e_saved',[x-26,y-48,52,96],19,(c,i)=>{c.translate(x,y);drawEffect(c,'saved',i/18.4)})}
 // Abend
 const abend=(s,name,[x,y,w,h],sek,fn,mask=false,step=1)=>{const n=Math.round(sek/RATE*20),oy=s.v.y;return folge((s.reward?'r_':'h_')+name,[x,y+oy,w,h],n,(c,i)=>{c.translate(0,oy);
   c.beginPath();c.rect(36,8,1008,s.reward?239:397);if(s.reward)c.rect(31,157,1018,90);c.clip();
   if(!mask)return fn(c,i/n*sek);
   const b=can(w,h),k=b.getContext('2d');k.translate(-x,-y);fn(k,i/n*sek);k.globalCompositeOperation='destination-in';k.drawImage(s.sky.mask,0,0);c.drawImage(b,x,y)},step)};
 for(const s of [H,R]){
  const sh=s.v.skyHeight;
  await abend(s,'schein',[360,Math.max(8,sh+19-190),380,Math.min(sh,sh+19+190)-Math.max(8,sh+19-190)],7.8,(c,t)=>haze(c,550,sh+19,190,'#ffb055',.09+.065*Math.cos(TAU*t/7.8)),true,2);
  for(const [i,b] of s.sky.bands.entries())await save('b_'+(s.reward?'r':'h')+'_wolke'+i,b.canvas);
  await save('b_'+(s.reward?'r':'h')+'_maske',s.sky.mask);await save('b_'+(s.reward?'r':'h')+'_himmel',s.sky.base);
  for(const [i,q] of s.metal.entries())await abend(s,'glanz'+i,[q.x,q.y,q.w,q.h],7.8,(c,t)=>sunset.gleam(c,q,t,(s.reward?[7.59,4.52]:[5.03,.37,2.13])[i],(s.reward?['#c3fbff','#f2dfff']:['#edfaff','#fff49d','#ffcd99'])[i]));
 }
 // Voegel einzeln je Schwarm: Umlauf 10,4 s
 await abend(H,'voegel',[36,8,1008,H.v.skyHeight-8],10.4,(c,t)=>air.flock(c,t),true);
 for(const q of H.cloth)await abend(H,'band'+q.index,[q.x,q.y,q.k,q.H],5.2,(c,t)=>sunset.flutter(c,q,t));
 for(const [i,q] of H.orchard.leaves.entries())await abend(H,'pflanze'+i,[q.x,q.y,q.w,q.h],5.2,(c,t)=>{const o=full();garden.sway(o,q,t);
   // nur was sich bewegt: Bildpunkte ausserhalb der Triebe sind gleich dem Grundbild
   const im=o.getImageData(q.x,q.y,q.w,q.h),d=im.data;for(let n=0;n<q.w*q.h;n++)if(!q.flex[n])d[4*n+3]=0;const b=can(q.w,q.h);b.getContext('2d').putImageData(im,0,0);c.drawImage(b,q.x,q.y)});
 for(const [i,q] of H.orchard.glass.entries()){const [cx,cy]=[q.cx,q.cy];
  await abend(H,'glas'+i,[q.x,q.y,q.w,q.h],5.2,(c,t)=>{const o=full();const hz=haze;haze=()=>{};garden.light(o,q,t);haze=hz;
    const im=o.getImageData(q.x,q.y,q.w,q.h),d=im.data,on=new Set(q.map.map(a=>a[0]));for(let n=0;n<q.w*q.h;n++)if(!on.has(4*n))d[4*n+3]=0;const b=can(q.w,q.h);b.getContext('2d').putImageData(im,0,0);c.drawImage(b,q.x,q.y)});
  const X=Math.max(36,cx-66),W2=Math.min(1044,cx+66)-X;
  await abend(H,'licht'+i,[X,cy-58,W2,190],5.2,(c,t)=>{const di=q.ctx.canvas,orig=c.drawImage;c.drawImage=function(im,...a){if(im!==di)orig.call(this,im,...a)};garden.light(c,q,t);delete c.drawImage},false,2)}
 for(const [i,f] of garden.flares.entries()){const one=garden.flares.slice();garden.flares.splice(0,garden.flares.length,f);
  const [x,y,r,,len]=f;await abend(H,'funke'+i,[x-26,y-36,52,68],len,(c,t)=>{ // Index i fuer den Versatz erhalten
   const age0=(t/len+f[3]),age=(age0-Math.floor(age0))/.57;if(age>1)return;const power=(Math.sin(Math.PI*age)**1.85)*(.9+.1*Math.sin(age*Math.PI*6));
   const X=Math.round(x+9*(age-.5)+3.6*Math.sin(i+5*age)),Y=Math.round(y+13-age*28);sunset.star(c,X,Y,Math.max(2,Math.round(r*(.55+.72*power))),power,true);
   if(r>8){c.save();c.globalAlpha=.73*power;c.fillStyle='#ffdc73';c.fillRect(X+Math.round(10*age),Y+Math.round(6+3*age),2,2);c.fillRect(X-6,Y+Math.round(11*age),2,2);c.restore()}});
  garden.flares.splice(0,garden.flares.length,...one)}
 // Belohnungen
 await abend(R,'schnuppe',[820,8,190,70],15.6,(c,t)=>sunset.meteor(c,t),true);
 for(const [i,q] of R.plants.entries())await abend(R,'pflanze'+i,[q.x,q.y,q.k,q.H],5.2,(c,t)=>meadow.draw(c,q,t));
 for(const [i,x] of [31,811].entries())await folge('r_grund'+i,[x,158+480,238,89],1,c=>{c.translate(0,480);for(const q of R.plants)c.drawImage(q.plate,q.x,q.y)});
 for(const [i,l] of R.v.lamps.entries()){const v={...R.v,lamps:[l]};await abend(R,'licht'+i,[l[0]-45,l[1]-45,90,Math.min(247,l[1]+49)-l[1]+45],2.6,(c,t)=>sunset.lamps(c,v,t),false,2)}
 await abend(R,'sterne',[238,56,628,106],3.9,(c,t)=>sunset.stars(c,R,t));
 await abend(R,'spur',[712,44,150,120],3.9,(c,t)=>sunset.trail(c,t));
 await post('ende','');
 }catch(e){await post('fehler',String(e&&e.stack||e))}
})();
