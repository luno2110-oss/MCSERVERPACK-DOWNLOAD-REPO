const el=s=>document.querySelector(s), sel=el('#state'), pauseButton=el('#play'), stillButton=el('#still'), slider=el('input'), statusLine=el('#status');
const canvas=el('canvas'), c=canvas.getContext('2d'), images={}, paths={};
for(const [state,layers] of Object.entries(PLAN.states)){
 sel.add(new Option(state,state));paths[state]='refs/'+state+'.png';
 for(const l of layers)if(l.mask)paths[l.mask]='masken/'+l.mask+'.png';
}
for(let i=0;i<80;i++)paths[i]='hinweis/'+String(i).padStart(2,'0')+'.png';
let still=matchMedia('(prefers-reduced-motion: reduce)').matches, paused=false, t=0, last=0;
function draw(){
 render(c,images,sel.value,t,still);
 slider.value=Math.round(t*20);el('output').value=t.toFixed(2).replace('.',',')+' s';
 stillButton.setAttribute('aria-pressed',still);pauseButton.textContent=paused?'Abspielen':'Pause';
 pauseButton.disabled=slider.disabled=still;
 statusLine.textContent=still?'Original':paused?'Angehalten':'20 Bilder/s';
}
function tick(now){
 if(!paused&&!still&&now-last>=50){
   const steps=Math.floor((now-last)/50);
   t=((Math.round(t*20)+steps)%24000)/20;last+=steps*50;draw();
 }
 requestAnimationFrame(tick);
}
async function start(){
 await Promise.all(Object.entries(paths).map(async ([key,url])=>{
   const img=images[key]=new Image();img.src=url;await img.decode();
 }));
 sel.onchange=draw;
 stillButton.onclick=()=>{still=!still;last=performance.now();draw()};
 pauseButton.onclick=()=>{paused=!paused;last=performance.now();draw()};
 slider.oninput=()=>{paused=true;t=slider.value/20;draw()};
 draw();last=performance.now();
 if(location.hash==='#test'){
   const report=[];
   for(const name of Object.keys(PLAN.states)){
     sel.value=name;sel.onchange();
     const snap=(time,off=false)=>{render(c,images,name,time,off);return canvas.toDataURL()};
     const original=snap(0,true);
     if(original===snap(2)||snap(0)!==snap(1200)||snap(7.25)!==snap(1207.25))throw Error(name);
     report.push(name);
   }
   statusLine.textContent='PASS '+report.length;return;
 }
 requestAnimationFrame(tick);
}
start().catch(e=>statusLine.textContent='Fehler '+e);
