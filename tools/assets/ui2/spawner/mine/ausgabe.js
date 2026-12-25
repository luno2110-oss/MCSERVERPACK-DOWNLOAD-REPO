// Zerlegt die Kristallmine (ui/mine.js des Entwurfs) in das, was der Text-Shader braucht, und zeichnet Vergleichsbilder.
(async()=>{
 const post=(n,b)=>fetch('/out?name='+n,{method:'POST',body:b}),png=c=>new Promise(r=>c.toBlob(r,'image/png')),save=async(n,c)=>post(n,await png(c));
 const laden=async s=>{const i=new Image();i.src=s;await i.decode();return i};
 try{
 for(const ref of ['mine_90','mine_63','mine_51']){
  const bild=await laden(BILD[ref]),q=mine.create(bild,ref),{w,h,off}=q;
  // Grundbild: im Inneren ohne Flamme und Laternen, der Rand aus dem Original
  const g=mine.canvas(w,h);g.drawImage(bild,0,0);g.clearRect(17,17,w-34,h-34);g.drawImage(q.base.canvas,17,17,w-34,h-34,17,17,w-34,h-34);
  await save(ref+'_grund',g.canvas);
  // Licht je Bildpunkt (R, G, B doppelt, damit halbe Stufen bleiben) und in der Deckkraft die Kristallflächen (255 minus Stärke)
  const l=g.createImageData(w,h),d=l.data;for(let i=3;i<d.length;i+=4)d[i]=255;
  const setze=(x,y,f)=>{if(x>=0&&y>=0&&x<w&&y<h)f(4*(y*w+x))};
  for(const m of [q.iron,q.timber])if(m)m.indices.forEach((n,i)=>setze(m.x+n/4%m.w,m.y+Math.floor(n/4/m.w),p=>{for(let c=0;c<3;c++)d[p+c]=Math.round(2*m.values[3*i+c])}));
  for(const f of q.facets)f.coords.forEach((n,i)=>setze(f.x+n/4%f.w,f.y+Math.floor(n/4/f.w),p=>{d[p+3]=Math.min(d[p+3],255-Math.round(255*f.alpha[i]))}));
  // roh, weil ein Canvas die Farben unter einer Deckkraft verändert
  await post(ref+'_licht.raw',new Blob([d]));
  for(const [i,z] of q.lamps.entries())await save(ref+'_laterne'+i,z.spr.canvas);
  for(const t of ZEITEN)await save('r_'+ref+'_'+t,q.frame(t));
 }
 for(const [ref,slot] of KAEFIGE){
  const lese=async s=>{const i=await laden(s),c=mine.canvas(i.width,i.height);c.drawImage(i,0,0);return c.getImageData(0,0,i.width,i.height)};
  const a=await lese(BILD[ref]),b=await lese(BILD['glut_'+ref]),fx=embers.create(embers.prepare(b.data,a.width),ref,slot),k=a.data.slice();
  for(const t of ZEITEN){fx.paint(k,t);await post('k_'+ref+'_'+slot+'_'+t+'.raw',new Blob([k.slice()]))}
 }
 await post('ende','');
 }catch(e){await post('fehler',String(e&&e.stack||e))}
})();
