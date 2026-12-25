// Gibt die Bewegungen der beiden Battlepass-Banner aus (läuft in Edge ohne Fenster, zeichnet mit ui/vault.js des Entwurfs).
(async()=>{
 const post=(n,b,q='')=>fetch('/out?name='+n+q,{method:'POST',body:b});
 try{
 const W=1044,V=vault,O=[18,237],png=c=>new Promise(r=>c.toBlob(r,'image/png')),save=async(n,c)=>post(n,await png(c));
 const laden=async n=>{const i=new Image();i.src=BILD[n];await i.decode();return i};
 for(const large of [false,true]){
  const v=large?'q_':'p_',bild=await laden(large?'row_vault_80':'row_vault_51'),q=V.create(bild,large),a=q.a,H=a.height,s=a.s;
  // nur die beiden Seitenbereiche innerhalb der Kontur
  const clip=c=>{c.beginPath();for(const [x,y] of [[23,17],[1021,17],[1027,23],[1027,H-23],[1021,H-17],[23,H-17],[17,H-23],[17,23]])c.lineTo(x,y);c.closePath();c.clip();
   c.beginPath();for(const r of q.regions)c.rect(...r);c.clip()};
  const rand=([x,y,w,h])=>{const X=Math.max(17,Math.floor(x)),Y=Math.max(17,Math.floor(y));return [X,Y,Math.min(1027,Math.ceil(x+w))-X,Math.min(H-17,Math.ceil(y+h))-Y]};
  const senden=(name,[x,y,w,h],n,step,parts)=>post('f_'+v+name,new Blob(parts),'&x='+(x+O[0])+'&y='+(y+O[1])+'&w='+w+'&h='+h+'&n='+n+'&step='+step);
  // deckende Teile: 20 Bilder je Sekunde, fn(c,t) in den Bildpunkten des Banners
  const folge=async(name,box,n,fn,step=1)=>{
   box=rand(box);const [x,y,w,h]=box,k=V.makeCanvas(w,h),parts=[];
   for(let i=0;i<n;i+=step){k.clearRect(0,0,w,h);k.save();k.translate(-x,-y);clip(k);fn(k,i/20);k.restore();parts.push(k.getImageData(0,0,w,h).data)}
   await senden(name,box,n,step,parts)};
  // Licht: der Entwurf addiert. Der Untergrund ist bekannt, also Farbe und Deckkraft so wählen, dass normales Überblenden dasselbe
  // ergibt. Unter 28/255 zeigt der Text-Shader nichts.
  const licht=(R,B)=>{const o=new Uint8ClampedArray(R.length);
   for(let k=0;k<R.length;k+=4){let d=0,n=28/255;for(let j=0;j<3;j++){const e=R[k+j]-B[k+j];d=Math.max(d,e);if(e>0)n=Math.max(n,e/(255-B[k+j]))}
    if(d<2)continue;const A=Math.min(255,Math.ceil(n*255)),f=A/255;for(let j=0;j<3;j++)o[k+j]=Math.round(B[k+j]+(R[k+j]-B[k+j])/f);o[k+3]=A}
   return o};
  const grund=V.makeCanvas(W,H);                       // das Bild ohne Reflexe und Staub zur Zeit t
  const stand=(t,bis)=>{const c=grund;c.clearRect(0,0,W,H);c.drawImage(q.base.canvas,0,0);c.save();clip(c);
   for(const f of q.fabric)c.drawImage(V.weave(f,t),f.x,f.y);c.drawImage(V.velvet(q.curtain,t),q.curtain.x,q.curtain.y);
   if(bis)for(const l of q.lamps){V.spill(c,l,t);c.drawImage(V.flame(l,t),l.x,l.y)}
   c.restore();return c};
  await save('b_'+v+'grund',q.base.canvas);
  for(const [i,f] of q.fabric.entries())await folge('fahne'+i,[f.x,f.y,f.w,f.h],160,(c,t)=>c.drawImage(V.weave(f,t),f.x,f.y));
  await folge('vorhang',[q.curtain.x,q.curtain.y,q.curtain.w,q.curtain.h],160,(c,t)=>c.drawImage(V.velvet(q.curtain,t),q.curtain.x,q.curtain.y),2);
  for(const [i,l] of q.lamps.entries()){
   // Feuerschein: hängt nur von Glut und Luftzug ab, deshalb in Stufen statt 160 verschiedener Bilder
   const box=rand([l.cx-68*s,17,136*s,l.by+76*s-17]),[x,y,w,h]=box,ruhe=stand(0,false).getImageData(x,y,w,h).data,k=V.makeCanvas(W,H),stufen={},parts=[];
   for(let n=0;n<160;n++){const t=n/20,z=Math.round(V.heat(l,t)/.13)+'/'+Math.round(V.wind(l.cx,t)/.35);
    if(!stufen[z]){k.clearRect(0,0,W,H);k.drawImage(stand(0,false).canvas,0,0);k.save();clip(k);V.spill(k,l,t);k.restore();stufen[z]=licht(k.getImageData(x,y,w,h).data,ruhe)}
    parts.push(stufen[z])}
   await senden('schein'+i,box,160,1,parts);
   await folge('flamme'+i,[l.x,l.y,l.w,l.h],160,(c,t)=>c.drawImage(V.flame(l,t),l.x,l.y));
  }
  // Reflexe, Lichtsterne, Kette: über dem Bild zur selben Zeit
  const seiten=q.regions.map(()=>[]),k=V.makeCanvas(W,H),staub=[];
  // Weg jedes Staubkorns für seinen Ausschnitt
  for(let i=0;i<18;i++){const b=[1e9,1e9,-1e9,-1e9],p={set globalAlpha(v){},set fillStyle(v){},set globalCompositeOperation(v){},nur:i,
    fillRect(x,y,w,h){b[0]=Math.min(b[0],x);b[1]=Math.min(b[1],y);b[2]=Math.max(b[2],x+w);b[3]=Math.max(b[3],y+h)}};
   for(let n=0;n<320;n+=2)V.motes(p,a,n/20);
   const box=rand([b[0],b[1],b[2]-b[0],b[3]-b[1]]);staub.push(box[2]>0&&box[3]>0?{box,parts:[]}:null)}
  for(let n=0;n<320;n++){const t=n/20,g=stand(t,true);
   k.clearRect(0,0,W,H);k.drawImage(g.canvas,0,0);k.save();clip(k);V.accents(k,a,q.facets,t);k.restore();
   q.regions.forEach((r,i)=>seiten[i].push(licht(k.getImageData(...r).data,g.getImageData(...r).data)));
   if(n%2==0)for(const [i,m] of staub.entries())if(m){k.clearRect(0,0,W,H);k.drawImage(g.canvas,0,0);k.save();clip(k);k.nur=i;V.motes(k,a,t);k.restore();
    m.parts.push(licht(k.getImageData(...m.box).data,g.getImageData(...m.box).data))}}
  for(const [i,r] of q.regions.entries())await senden('glanz'+i,r,320,1,seiten[i]);
  for(const [i,m] of staub.entries())if(m)await senden('staub'+i,m.box,320,2,m.parts);
  for(const t of [0,1.9,3.6,7.35,9.95,13.9])await save('r_'+v+t,q.frame(t));
 }
 await post('ende','');
 }catch(e){await post('fehler',String(e&&e.stack||e))}
})();
