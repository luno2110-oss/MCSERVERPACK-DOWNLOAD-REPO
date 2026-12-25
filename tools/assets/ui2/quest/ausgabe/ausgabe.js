// Gibt Himmel und Bewegungen der beiden Questbanner aus (läuft in Edge ohne Fenster, zeichnet mit ui/wind.js des Entwurfs).
(async()=>{
 const post=(n,b,q='')=>fetch('/out?name='+n+q,{method:'POST',body:b});
 try{
 const W=1044,H=216,Q=questWind,png=c=>new Promise(r=>c.toBlob(r,'image/png')),save=async(n,c)=>post(n,await png(c));
 const laden=async n=>{const i=new Image();i.src=BILD[n];await i.decode();return i};
 const klar=c=>{c.setTransform(1,0,0,1,0,0);c.globalAlpha=1;c.globalCompositeOperation='source-over'};
 for(const night of [false,true]){
  const v=night?'g_':'a_',o=night?[18,240]:[18,156],bild=await laden(night?'row_guild_66':'row_trail_66'),q=Q.create(bild,night),sky=q.sky;
  const clip=c=>{c.beginPath();for(const [x,y] of [[23,17],[1021,17],[1027,23],[1027,193],[1021,199],[23,199],[17,193],[17,23]])c.lineTo(x,y);c.closePath();c.clip()};
  // n Ticks (20 je Sekunde), fn(c,t) in den Bildpunkten des Banners; maske: nur Himmel
  const folge=async(name,[x,y,w,h],n,fn,step=1,maske=false)=>{
   x=Math.max(17,Math.floor(x));y=Math.max(17,Math.floor(y));w=Math.min(1027-x,Math.ceil(w));h=Math.min(199-y,Math.ceil(h));
   const k=Q.makeCanvas(w,h),parts=[];
   for(let i=0;i<n;i+=step){klar(k);k.clearRect(0,0,w,h);k.save();k.translate(-x,-y);clip(k);fn(k,i/20);k.restore();klar(k);
    if(maske){k.globalCompositeOperation='destination-in';k.drawImage(sky.mask,-x,-y);klar(k)}
    parts.push(k.getImageData(0,0,w,h).data)}
   await post('f_'+v+name,new Blob(parts),'&x='+(x+o[0])+'&y='+(y+o[1])+'&w='+w+'&h='+h+'&n='+n+'&step='+step)};
  // Himmel ohne Wolken; die Sonne in ihrer schwächsten Stufe, das Atmen kommt als Bewegung darüber
  const b=Q.makeCanvas(W,105);b.drawImage(sky.airMap,0,0);
  if(!night){Q.grad(b,897,89,67,'#fff125',.26-.066);Q.grad(b,897,89,33,'#fffa8a',.41-.09);b.fillStyle='#fffec0';b.fillRect(883,79,28,24)}
  await save('b_'+v.trim()+'himmel',b.canvas);await save('b_'+v+'maske',sky.mask);
  for(const [i,t] of sky.layers.entries())await post('b_'+v+'wolke'+i,await png(t),'&oben=0&deck='+((i?.81:.56)*(night?.93:1)).toFixed(4));
  if(!night){
   await folge('sonne',[897-67,89-67,134,134],480,(c,t)=>{Q.grad(c,897,89,67,'#fff125',.066*(1+Math.sin(2*Math.PI*t/12)));Q.grad(c,897,89,33,'#fffa8a',.09*(1+Math.sin(2*Math.PI*t/8)))},8,true);
   for(const [i,[s,l,x,y,w]] of [[1.8,11,770,40,192],[15,9,92,26,186],[25,13,770,30,256],[39,8,84,20,170]].entries())
    await folge('vogel'+i,[x,y,w,42],960,(c,t)=>{if(t>=s&&t<s+l)Q.birds(c,t)},1,true);
   await folge('fleck',[155,154,11,14],1,c=>c.drawImage(bild,166,154,11,14,155,154,11,14));
  }else{
   for(const [i,s] of sky.stars.entries()){const k=6+Math.floor(s[2]*10),n=Math.round(960/k);
    await folge('stern'+i,[s[0]-6,s[1]-6,13,13],n,(c,t)=>Q.nightLights(c,{stars:[s]},48+t*(48/k)/(n/20)),1,true)}
   for(const [i,[s,x,y]] of [[3.1,259,17],[18.7,894,19],[38.3,251,19]].entries())
    await folge('schnuppe'+i,[x-124,y-6,132,48],960,(c,t)=>{if(t>=s&&t<s+1.5)Q.nightLights(c,{stars:[]},t)},1,true);
  }
  for(const [i,f] of q.flags.entries())await folge('fahne'+i,[f[0]-1,f[1]-8,f[2]+5,f[3]+18],160,(c,t)=>Q.flag(c,f,t));
  for(const [i,f] of q.falls.entries())await folge('wasser'+i,[f.x,f.y,f.w,f.h],f.far?80:40,(c,t)=>Q.water(c,f,t));
  for(const [i,f] of q.plants.entries())await folge('pflanze'+i,[f.x,f.y,f.w,f.h],160,(c,t)=>Q.rustle(c,f,t),2);
  for(const [i,f] of q.cloth.entries())await folge('stoff'+i,[f.x,f.y,f.w,f.h],160,(c,t)=>Q.billow(c,f,t));
  for(const [i,f] of q.lights.entries()){const r=f.r,R=Math.ceil(r*(f.hero?2.45:2.05));
   const nurKern=c=>{c.beginPath();c.rect(f.x-r,f.y-r,2*r+1,2*r+1);c.clip()};
   // Kern (deckt) und Schein (nur Licht) getrennt: der Schein braucht viel weniger Bilder
   await folge('schein'+i,[f.x-R,f.y-R,2*R,2*R],160,(c,t)=>{const im=f.out.canvas,orig=c.drawImage;c.drawImage=function(b,...a){if(b!==im)orig.call(this,b,...a)};Q.light(c,f,t);delete c.drawImage},2);
   await folge('kern'+i,[f.x-r,f.y-r,2*r+1,2*r+1],160,(c,t)=>{nurKern(c);const fr=c.fillRect;c.fillRect=()=>{};Q.light(c,f,t);delete c.fillRect})}
  await folge('klinge',[q.blade.x,q.blade.y,q.blade.a.width,q.blade.a.height],120,(c,t)=>Q.steel(c,q.blade,t));
  if(night)for(const [i,[x,y]] of [[86,150],[115,158],[72,164],[100,164],[135,180],[61,138]].entries())
   await folge('funke'+i,[x-9,y-9,19,19],240,(c,t)=>Q.treasure(c,t));
  else for(const [i,[x,y]] of [[158,171],[68,83],[183,142],[85,65],[221,166],[822,163],[874,121],[828,141]].entries()){
   // jeder Funke für sich: die anderen liegen außerhalb oder kommen mit eigener Folge
   await folge('funke'+i,[x-24,y-33,38,44],240,(c,t)=>{const a=((t+1.28*i+2)%12)/6;if(a>1)return;
    Q.pixelStar(c,x-13*a+4*Math.sin(2*Math.PI*a+i),y-23*a+3*Math.cos(2*Math.PI*a+i),a>.4&&a<.65?1:0,Math.sin(a*Math.PI)**1.5*.85,'#ffe85e')})}
  for(const t of [0,3.6,20.3,44.05])await save('r_'+v+t,q.frame(t));
 }
 await post('ende','');
 }catch(e){await post('fehler',String(e&&e.stack||e))}
})();
