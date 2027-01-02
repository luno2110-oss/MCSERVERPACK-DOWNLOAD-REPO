function licht(c,t,w,h){
 c.clearRect(0,0,w,h);
 const a=2*Math.PI*t/10;
 for(let x of [9,w-10])for(let y of [59,551]){
  const gain=.68-.28*Math.cos(2*a+x*.006+y*.002)-.04*Math.sin(5*a);
  const g=c.createRadialGradient(x,y,0,x,y,163);
  g.addColorStop(0,'rgba(255,157,49,'+(.31*gain)+')');
  g.addColorStop(.47,'rgba(255,142,51,'+(.09*gain)+')');
  g.addColorStop(1,'rgba(253,144,36,0)');
  c.fillStyle=g;c.fillRect(x-163,y-163,326,326);
 }
 let x=w*(.5-.72*Math.cos(a));
 let g=c.createLinearGradient(x-105,0,x+105,0);
 g.addColorStop(0,'rgba(98,184,255,0)');g.addColorStop(.5,'rgba(98,184,255,.089)');g.addColorStop(1,'rgba(98,184,255,0)');
 c.fillStyle=g;c.fillRect(0,0,w,h);
}