const book=__BOOK__,up=$('#cinema'), g=up.getContext('2d'), vfx=makeCanvas(360,288), z=vfx.getContext('2d');
const $play=$('#pause'),$seek=$('#seek'),$info=$('#info'),$pick=$('#choose');
const num=n=>n.toLocaleString('de-DE'), frameKey=i=>'T'+i+'0R';
const cacheImgs={}, atlas={}, loadedUp={}, previews=[];
const getPng=async (k,url)=>{if(!cacheImgs[k]){const n=new Image();n.src=url;cacheImgs[k]=n}await cacheImgs[k].decode();return cacheImgs[k]};
const txtPalette=['#ffac74','#e3edff','#ffdb58','#68ffcf','#60e6ff','#ee93ff'];
function drawText(ctx,s,center,top,col,font=1,icon=false){
  const key=font+'-'+col;
  if(!atlas[key]){
    let raw=cacheImgs['font'+font],canvas=makeCanvas(raw.width,raw.height);
    let b=canvas.getContext('2d');b.drawImage(raw,0,0);
    const q=b.getImageData(0,0,raw.width,raw.height),rgb=parseInt(col.slice(1),16);
    for(let i=0;i<q.data.length;i+=4)for(let j=0;j<3;j++)q.data[i+j]=Math.floor(q.data[i+j]*((rgb>>((2-j)*8))&255)/255);
    b.putImageData(q,0,0);atlas[key]=canvas;
  }
  const glyph=book.metrics[font],img=atlas[key],w=img.width/16, h=glyph.height*3;
  const adv=ch=>ch===' '?4:glyph.table[ch]?.[1]||5;
  let left=ri(center-([ ...s ].reduce((v,ch)=>v+adv(ch),0)+(icon?17:0))/2);
  if(icon){ctx.drawImage(cacheImgs.tinyCup,3*left,3*(top+2));left+=17}
  for(const ch of s){const a=glyph.table[ch];if(ch!==' '&&a)ctx.drawImage(img,(a[0]%16)*w,Math.floor(a[0]/16)*h,w,h,left*3,top*3,w,h);left+=adv(ch)}
}
function still(n){
  if(loadedUp[n])return loadedUp[n];
  return loadedUp[n]=(async()=>{
    const page=frameKey(n), layers=data[page].layers;
    const skip=/^(hero\.|amount$|cup$|tier$|next$|fill\.|shine$|max$)/;
    let base=makeCanvas(1080,864),badge=makeCanvas(390,294);
    let imgs=await Promise.all(layers.map(([k])=>getPng(k,images['still_'+k]||images[k])));
    let b=base.getContext('2d'),w=badge.getContext('2d'),title;
    for(let j=0;j<layers.length;j++){
      const [k,x,y]=layers[j],role=book.role[n][j];
      if(role==='tier')title=[imgs[j],3*x,3*y];
      if(role.startsWith('hero.'))w.drawImage(imgs[j],3*(x-115),3*(y-79));
      if(!skip.test(role))b.drawImage(imgs[j],x*3,y*3);
    }
    await Promise.all(['h'+n,'a0','a1','a4'].map(k=>getPng('fx'+k,sheetData[k])));
    await Promise.all([0,1,2].map(i=>getPng('font'+i,book.font[i])));
    return {base,badge,title};
  })();
}
const packPair=async i=>Promise.all([still(i),still(i+1)]);
function drawTick(ctx,k,x,y,t,h){
  const img=cacheImgs['fx'+k],f=Math.floor(t*60)%(img.height/h);
  ctx.drawImage(img,0,f*h,img.width,h,3*x,3*y,img.width*3,h*3);
}
function moment(t,i,pair,particlesOn=true){
  const next=i+1,v=ascentState(t,i,next),{tier,hit,scale,bar,count}=v;
  let page=pair[+hit],dt=t-CUT;
  g.clearRect(0,0,1080,864);g.drawImage(page.base,0,0);
  g.save();
  const black=.20*ramp(t,1.56,2.85)*(1-ramp(t,CUT,CUT+1.01));
  if(black>0){g.fillStyle='rgba(2,5,21,'+black+')';g.fillRect(40,245,1000,566)}
  g.imageSmoothingEnabled=false;
  if(particlesOn){drawTick(g,'a0',26,160,t,30);drawTick(g,'a1',302,160,t,30)}
  if(tier<5){
    let left=bar-75,x=225;
    for(let bit=128;bit;bit>>=1)if(left&bit){
      g.drawImage(cacheImgs['fill_22bbff_'+bit],x,663);x+=bit*3;
    }
    if(left>0){g.drawImage(cacheImgs.licht,x-36,636);if(particlesOn)drawTick(g,'a4',bar-16,209,t,30)}
  }
  const jitter=peak(t,3.04,.17);
  let mx=ri(540+4*jitter*Math.sin(t*129)),my=ri(384+3*jitter*Math.cos(t*126));
  function showCrest(){
    g.save();g.translate(mx,my);g.scale(scale,scale);g.imageSmoothingEnabled=Math.abs(scale-1)>.0005;
    g.drawImage(page.badge,-195,-147);g.restore();
    if(particlesOn)drawTick(g,'h'+tier,116,86,t,84);
  }
  if(dt>=-.26&&dt<1.91){
    drawEnergy(z,t,i,next,v);
    g.drawImage(vfx,0,0,1080,864);showCrest();
    const flash=peak(dt,.003,.126);
    if(flash>.012){
      let aura=g.createRadialGradient(mx,my,0,mx,my,180);
      aura.addColorStop(0,'#ffffff');aura.addColorStop(.42,'#eaffff');aura.addColorStop(.65,cold[next]+'a2');aura.addColorStop(1,hue[next]+'00');
      g.globalAlpha=flash;g.fillStyle=aura;g.fillRect(mx-180,my-180,360,360);
      g.fillStyle='#fffef1';g.fillRect(mx-252*flash,my-2,504*flash,5);g.globalAlpha=1;
    }
  }else{
    showCrest();drawEnergy(z,t,i,next,v);g.drawImage(vfx,0,0,1080,864);
  }
  g.save();g.globalAlpha=hit?ramp(dt,.02,.28):1-ramp(t,3.03,3.21);
  g.drawImage(...page.title);g.restore();
  drawText(g,num(count)+' Trophäen',180,190,'#fffeff',1,true);
  if(!hit){
    if(t<1.94)drawText(g,'Noch '+num(limits[next]-count)+' Trophäen bis '+ranks[next],180,241,'#fff5dc',2);
    else drawText(g,'Rangaufstieg bereit',180,239,'#ffda56',1);
  }else if(dt<1.54){
    let a=ramp(dt,0,.24)*(1-ramp(dt,1.28,1.54));g.globalAlpha=a;
    drawText(g,'RANGAUFSTIEG',180,235+ri(5*(1-a)),'#ffdd71',0);
  }else if(tier===5)drawText(g,'Höchster Rang erreicht!',180,232,'#ffde69',1);
  else drawText(g,'Noch '+num(limits[tier+1]-count)+' Trophäen bis '+ranks[tier+1],180,241,'#fff5dc',2);
  g.restore();
}
let serial=0,request,from=3,pair=null,intent=null,playTime=0,running=false,archiving=false;
const events=[
  ['h3','Platin','Türkise Lichtflügel','T30R','liga3'],
  ['gh2','Wappenglanz','Lichtreflex auf Metall','T20R','liga2'],
  ['h4','Diamant','Kristallsplitter','T40R','liga4'],
  ['h5','Champion','Kronenblitze','T50R','liga5'],
  ['c5','Auswahl','Belohnung und Rangkarte','T50B5','liga5'],
  ['a5','Pokalfunkeln','Gold, Silber und Bronze','T30L','trophaeen'],
  ['a3','Feuer und Eis','Duelle · Banner','Duelle','duelle'],
  ['a0','Flammenspiel','Turnier · Banner','Turnier','turnier'],
  ['a4','Energiespitze','Fortschrittsbalken','T10R','liga1']
];
function syncUI(){
  $('#ascent').hidden=archiving;$('#archive').hidden=!archiving;$('#timeline').hidden=archiving;
  $('#ascentMode').classList.toggle('active',!archiving);$('#archiveMode').classList.toggle('active',archiving);
  $('#ascentMode').setAttribute('aria-pressed',String(!archiving));$('#archiveMode').setAttribute('aria-pressed',String(archiving));
  $('#again').textContent=running?'Von vorn starten':'Aufstieg abspielen';
}
function configure(i){
  from=i;pair=null;$pick.value=String(i);
  for(let n=i;n<=i+1;n++){
    let bin=$(n===i?'#before':'#after');
    bin.innerHTML='<img alt="" src="'+images['liga'+n]+'"><b style="color:'+txtPalette[n]+'">'+ranks[n]+'</b><em>'+num(demo[n])+' Trophäen</em>';
  }
  $('#key').textContent='Aufstieg ab '+num(limits[i+1])+' Trophäen';
}
function updateBar(){
  $play.textContent=running?'Pause':playTime>=LENGTH?'Nochmal':'Start';
  $seek.value=ri(playTime*1000);$('#clock').textContent=playTime.toFixed(1).replace('.',',')+' s';
  $seek.disabled=!isTarget()||panel.hidden;
  $('#phase').textContent=intent?.waiting?'Bereit':playTime<1.97?'Aufladen':playTime<2.82?'Überladung':playTime<CUT?'Energiefluss':playTime<4.8?'Aufstieg':ranks[from+1];
}
function cancelAnimation(){
  ++serial;cancelAnimationFrame(request);running=false;up.hidden=true;updateBar();syncUI();
}
function completed(){
  playTime=LENGTH;intent=null;cancelAnimation();
  $info.textContent='Jetzt '+ranks[from+1]+' mit '+num(demo[from+1])+' Trophäen. Die Belohnung kannst du separat abholen.';
  if(!panel.hidden)startFX(state);
}
function rewind(){
  if(archiving||panel.hidden||!isTarget()||!pair||playTime>=LENGTH)return begin(from);
  const mark=++serial,base=performance.now()-1000*playTime;
  stopFX();up.hidden=false;running=true;syncUI();
  function loop(now){
    if(serial!==mark)return;
    playTime=Math.max(0,(now-base)/1000);
    if(playTime>=LENGTH)return completed();
    moment(playTime,from,pair,particles.checked);updateBar();request=requestAnimationFrame(loop);
  }
  loop(performance.now());
}
function isTarget(){return state==='T'+(from+1)+'0R'||state==='T'+(from+1)+'1R'}
function pendingEntry(){
  updateBar();if(!intent||archiving||!isTarget()||panel.hidden)return false;
  const ticket=++serial;
  intent.waiting=false;playTime=0;
  $info.textContent='Die Leiste lädt sich bis '+num(limits[from+1])+' auf. Danach zählen die übrigen Trophäen für '+ranks[from+1]+'.';
  stopFX();up.hidden=false;
  if(pair){moment(0,from,pair,particles.checked);rewind()}
  else packPair(from).then(p=>{if(ticket===serial){pair=p;rewind()}});
  return true;
}
async function begin(i,manual=false,quiet=false){
  cancelAnimation();archiving=false;configure(i);playTime=0;syncUI();
  const token=++serial;
  intent=null;updateBar();
  const result=await packPair(i);if(serial!==token)return;
  pair=result;
  intent=quiet?null:{to:i+1,waiting:manual};
  if(manual){
    $info.textContent='Du hast jetzt '+num(demo[i+1])+' Trophäen. Klicke im Menü auf „Mein Rang“, um den Aufstieg auszulösen.';
  }else if(quiet){$info.textContent='Automatische Bewegung ist aus. Du kannst den Aufstieg selbst starten.'}
  updateBar();
  show(manual?'T'+(i+1)+'0B'+(i+1):frameKey(i+1));
}
function playExample(j){
  intent=null;cancelAnimation();archiving=true;syncUI();
  [...$('#collection').children].forEach((el,k)=>el.classList.toggle('active',j===k));
  particles.checked=j!==1;shineBox.checked=j===1;show(events[j][3]);
}
$('#brand').src=images.trophaeen;
for(let i=0;i<5;i++)$pick.add(new Option(ranks[i]+' → '+ranks[i+1],i));
for(const [j,row] of events.entries()){
  let b=document.createElement('button');b.className='example';b.onclick=()=>playExample(j);
  b.innerHTML='<img alt="" src="'+images[row[4]]+'"><span>'+row[1]+'<em>'+row[2]+'</em></span>';
  $('#collection').append(b);
}
$('#ascentMode').onclick=()=>{particles.checked=!motion.matches;shineBox.checked=false;begin(from,false,motion.matches)};
$('#archiveMode').onclick=()=>playExample(0);
$pick.onchange=()=>begin(+$pick.value);
$('#arm').onclick=()=>begin(from,true);
$('#again').onclick=()=>begin(from);
$play.onclick=()=>{
  if(running){cancelAnimationFrame(request);running=false;updateBar();syncUI()}else rewind();
};
$seek.oninput=async()=>{
  if(panel.hidden||!isTarget()||archiving||!pair)return;
  ++serial;running=false;cancelAnimationFrame(request);stopFX();playTime=+$seek.value/1000;up.hidden=false;
  if(playTime>=LENGTH)return completed();
  moment(playTime,from,pair,particles.checked);updateBar();syncUI();
};
document.addEventListener('visibilitychange',()=>{
 if(document.hidden&&running){running=false;cancelAnimationFrame(request);syncUI();updateBar()}
});
motion.addEventListener('change',()=>{if(motion.matches&&!up.hidden)completed()});
reopen.onclick=()=>show(state);
document.onkeydown=e=>{if(e.key==='Escape'&&e.target!==cases&&e.target!==$pick)closePanel()};
begin(3,false,motion.matches);
