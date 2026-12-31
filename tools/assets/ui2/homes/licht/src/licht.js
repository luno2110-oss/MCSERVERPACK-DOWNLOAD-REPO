// Lokale Texturpixel, Zeit in Weltticks. m ist der Grauwert 0..255.
// Rückgabe in additiven sRGB-Stufen, Alpha bleibt gleich.
function licht(layer,x,y,tick,m){
 const a=2*Math.PI*(((tick+layer.offset)%layer.ticks+layer.ticks)%layer.ticks)/layer.ticks;
 const k=m/255;
 if(layer.kind==='sterne'){
   const v=k*Math.pow(.5+.5*Math.cos(a*2+x*.12+y*.05),4);
   return [52*v,60*v,66*v];
 }
 const row=Math.floor(y/2);
 const crest=Math.pow(.5+.5*Math.cos(.102*x+row*2.7-3*a),5);
 const drift=.5+.5*Math.sin(.041*x+row*.65+a);
 const glint=Math.exp(-Math.pow((x-597-5*Math.sin(a+row))/16,2));
 const v=k*crest*drift*(.55+.45*Math.sin(row*13.4))*(1+glint);
 return [22*v,26*v,46*v];
}
