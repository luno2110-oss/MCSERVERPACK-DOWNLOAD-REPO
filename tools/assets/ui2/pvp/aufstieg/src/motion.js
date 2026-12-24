const sheetData=__SHEETS__, fxCache=new Map(), fxCanvas=$('#shine'), ctxFx=fxCanvas.getContext('2d'),
      motion=matchMedia('(prefers-reduced-motion: reduce)'), shineBox=$('#shimmer'), particles=$('#particles');
ctxFx.imageSmoothingEnabled=false;
let fxTurn=0, fxTimer, active=[];
particles.checked=!motion.matches;shineBox.checked=false;
function stopFX(){
  ++fxTurn;
  cancelAnimationFrame(fxTimer);
  active=[];
  ctxFx.clearRect(0,0,1080,864);
}
function getScene(screen){
  let queue=[];
  let card=data[screen].layers, get=regex=>card.find(p=>regex.test(p[0]));
  const hero=get(/^rang\d_0$/), picked=get(/^row_klasse\d_1$/);
  const at=(key,x,y)=>queue.push([key,x,y]);
  const source=(i,cx,cy)=>at('a'+i,cx-16,cy-(i<=3?21:15));
  if(particles.checked){
    if(hero){
      at('h'+hero[0][4],116,86);
      source(0,42,181);source(1,318,181);
      const light=get(/^licht$/);
      if(light)source(4,light[1]+12,light[2]+12);
    }else if(picked){
      const n=picked[0][10];
      at('s'+n,14,203);at('c'+n,13+57*n,100);
    }else if(get(/^podest_0_0$/)){
      source(5,154,87);source(6,205,87);
      source(6,114,111);source(7,70,144);
      source(7,245,114);source(5,288,149);
      source(0,32,159);source(1,328,159);
    }else if(get(/^banner_0_0$/)){
      source(0,19,84);source(1,61,84);source(2,307,85);source(3,324,84);
    }else if(get(/^banner_1_0$/)){
      source(0,42,107);source(1,317,107);source(1,48,78);source(0,312,78);
    }
  }
  if(shineBox.checked){
    if(hero)at('gh'+hero[0][4],141,89);
    else if(picked)at('gs'+picked[0][10],22,207);
  }
  return queue;
}
function paintFX(tick){
  ctxFx.clearRect(0,0,1080,864);
  for(const [k,x,y,img] of active){
    let h=k[0]==='a'?30:k[0]==='h'?84:k[0]==='s'?56:k[0]==='c'?40:img.width;
    let i=tick%(img.height/h);
    if(k[0]==='g'){
      const step=Math.floor(tick/3)%92;
      if(step>=32)continue;
      i=1+step;
    }
    ctxFx.drawImage(img,0,i*h,img.width,h,3*x,3*y,img.width*3,h*3);
  }
}
async function startFX(screen){
  stopFX();
  if(panel.hidden||document.hidden)return;
  const token=fxTurn,queue=getScene(screen);
  if(!queue.length)return;
  const sources=await Promise.all(queue.map(async ([k,x,y])=>{
    if(!fxCache.has(k)){
      const im=new Image();im.src=sheetData[k];fxCache.set(k,im);
    }
    const im=fxCache.get(k);await im.decode();return [k,x,y,im];
  }));
  if(token!==fxTurn)return;
  active=sources;
  const base=performance.now();
  function paint(){
    if(token!==fxTurn)return;
    const time=performance.now()-base,tick=Math.floor(time*.06);
    paintFX(tick);
    fxTimer=requestAnimationFrame(paint);
  }
  paint();
}
function updateFX(){stopFX();if(!panel.hidden)draw(data[state]);}
shineBox.onchange=particles.onchange=updateFX;
motion.addEventListener('change',()=>{particles.checked=!motion.matches;shineBox.checked=false;updateFX()});
document.addEventListener('visibilitychange',updateFX);
