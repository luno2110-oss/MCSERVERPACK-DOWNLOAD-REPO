// Kuby · Abendmarkt. All measurements refer to the unscaled 1008 × 336 illustration.
const Market = (() => {
  const W=1008,H=336,seconds=20,twopi=Math.PI*2;
  const {sin,cos,abs,min,max,round,exp}=Math;
  const surface=(w,h)=>{const a=can(w,h).getContext('2d',{willReadFrequently:true});a.imageSmoothingEnabled=false;return a};
  const tile=(a,x,y,w,h)=>{const q=surface(w,h);q.drawImage(a.canvas,x,y,w,h,0,0,w,h);return q};
  let source,back,front,dest,p,sky,fall,view;
  const pennants=[],stalls=[],lights=[],leaves=[];
  const loop=v=>v-Math.floor(v);
  function polygon(a,points){
    a.beginPath();for(const [x,y] of points)a.lineTo(x,y);a.closePath();
  }
  function shine(a,x,y,r,c,v){
    if(v<.002)return;
    const q=a.createRadialGradient(x,y,0,x,y,r);
    q.addColorStop(0,'rgba('+c+','+v+')');q.addColorStop(.4,'rgba('+c+','+v*.5+')');
    q.addColorStop(1,'rgba('+c+',0)');a.fillStyle=q;a.fillRect(x-r,y-r,2*r,2*r);
  }
  function wind(u,x=0){return sin(4*u-x*.009)+.48*sin(7*u+.7-x*.014)+.22*sin(13*u-x*.024)}
  // Restore the few texels hidden by each sprite from the adjacent background.
  // Masks are binary. No tinted patches or semitransparent boxes on the scene.
  function lift(x,y,w,h,mask,under){
    const a=tile(source,x,y,w,h),img=a.getImageData(0,0,w,h),d=img.data;
    const pad=back.getImageData(x,y,w,h),c=pad.data;
    for(let j=0;j<h;j++)for(let i=0;i<w;i++){
      const n=(j*w+i)*4;
      if(!mask(i,j,d[n],d[n+1],d[n+2])){d[n+3]=0;continue}
      const k=under(i,j,d);
      if(k>=0){c[n]=d[k];c[n+1]=d[k+1];c[n+2]=d[k+2]}
    }
    a.putImageData(img,0,0);back.putImageData(pad,x,y);return {a:a.canvas,x,y,w,h}
  }
  function prepareStalls(){
    for(const side of [0,1]){
      const x=side?967:2;
      pennants.push(lift(x,107,40,92,(i,j)=>{const a=abs(i-19.5);return i>=1&&i<39&&j<(a<3?75:a<8?80:a<12?84:89)},
        (i,j)=>4*(j*40+(i<20?0:39))));
      const edge=side?639:73,w=296,h=42,y=88;
      const fabric=tile(source,edge,y,w,h),d=fabric.getImageData(0,0,w,h).data;
      // Find the gilded hem, keeping the complete scallops and their original shape.
      const depths=[];
      for(let i=0;i<w;i++){
        let last=0;
        for(let j=17;j<h-1;j++){
          const n=(j*w+i)*4;
          if(d[n]>160&&d[n+1]>85&&d[n]>d[n+2]*1.3)last=j;
        }
        depths.push(last>0?min(41,last+3):depths[i-1]||26);
      }
      const shape=surface(w,h);
      for(let i=0;i<w;i++){
        const bottom=depths[i];
        shape.drawImage(fabric.canvas,i,0,1,bottom,i,0,1,bottom);
        back.drawImage(source.canvas,edge+i,y+bottom+2,1,1,edge+i,y+bottom-6,1,7);
      }
      stalls.push({x:edge,w,h,y,a:shape.canvas});
    }
  }
  function drawStalls(u){
    for(const {a,x,y,h,w} of pennants){
      for(let j=0;j<h;j++){
        const m=j/h,dx=round(m*(1.9*wind(u,x+j*.9)+1.2*sin(8*u-.1*j-x*.019)));
        p.drawImage(a,0,j,w,1,x+dx,y+j,w,1);
      }
    }
    for(const {a,x,y,h,w} of stalls){
      for(let i=0;i<w;i+=2){
        const dx=x+i,dy=round((.95*wind(u,dx)+1.25*sin(5*u-dx*.044)+.52*cos(9*u-dx*.076))*min(1,i/32,(w-i)/32));
        p.drawImage(a,i,0,2,h,dx,y,2,h+dy);
      }
    }
  }
  function prepareSky(){
    // The castle, trees and rooftops occlude the moving banks of clouds.
    const x0=324,w=360,h=68;
    const bg=tile(source,x0,0,w,h),base=bg.getImageData(0,0,w,h),d=base.data;
    const cloud=surface(w,h),pixels=cloud.createImageData(w,h),f=pixels.data;
    const original=d.slice();
    const banks=[[340,14,416,35],[414,6,484,26],[590,9,683,37],[562,42,602,56],[360,39,469,65],[602,47,642,62]];
    for(let y=0;y<h;y++)for(let i=0;i<w;i++){
      const n=(y*w+i)*4,x=i+x0;
      const left=y<36?331:y<53?351:y<65?363:401,right=y<22?672:y<35?656:y<52?640:628;
      const spire=(y>=28&&y<40&&x>=526&&x<529)||(y>=40&&abs(x-528)<max(3,(y-35)*.39))||(y>58&&abs(x-508)<5);
      const q=4*(y*w+483-x0);
      // A low-frequency colour field for the clean sky under the six original cloud shapes.
      const k=4*(y*w+502-x0);
      const red=original[q]+max(-1.6,min(1,(x-483)/26))*max(0,original[k]-original[q])*(y<59?1:0);
      const cl=banks.some(([a,b,c,e])=>x>=a&&x<c&&y>=b&&y<e);

      const inSky=x>left&&x<right&&!spire&&d[n+2]>147&&d[n+1]>52&&d[n]>35;
      if(!inSky)continue;
      if(cl&&d[n]>red+20&&d[n+1]>60){
        f[n]=d[n];f[n+1]=d[n+1];f[n+2]=d[n+2];f[n+3]=255;
      }
      // Fill the clear gradient across a whole row to avoid leaving cloud-shaped contours.
      if(y<65){
        const m=min(1,max(0,(y-63)/2)),k0=4*(y*w+(y<40?491:470)-x0);
        const mid=Math.max(0,1-abs(x-516)/73);
        for(let c=0;c<3;c++){
          let v=original[k0+c];
          if(y>=40){
            const glow=mid*Math.max(0,(y-40)/24);
            v+=glow*[59,14,-20][c];
            if(x<470||x>568)v-=Math.min(1,Math.max(470-x,x-568)/120)*(y-40)*[.9,.26,-.04][c];
          }
          d[n+c]=round(d[n+c]*m+(1-m)*v);
        }
      }
    }
    // Exclude isolated edge pixels where the distant roof meets a cloud.
    const visited=new Uint8Array(w*h);
    for(let i=0;i<visited.length;i++){
      if(visited[i]||f[4*i+3]===0)continue;
      const run=[i];visited[i]=1;
      for(let j=0;j<run.length;j++){
        const it=run[j];
        for(let pt of [it-1,it+1,it-w,it+w]){
          if(pt>=0&&pt<visited.length&&!visited[pt]&&f[4*pt+3]){run.push(pt);visited[pt]=1;}
        }
      }
      if(run.length<10)for(let pt of run)f[4*pt+3]=0;
    }
    cloud.putImageData(pixels,0,0);
    bg.putImageData(base,0,0);
    back.drawImage(bg.canvas,x0,0);
    const mask=surface(w,116),data=mask.createImageData(w,116),rgb=source.getImageData(x0,0,w,116).data;
    for(let y=0;y<116;y++)for(let i=0;i<w;i++){
      const n=(y*w+i)*4,x=i+x0;
      const l=y<36?331:y<53?351:y<65?363:400;
      const r=y<22?670:y<35?656:y<52?640:y<66?628:609;
      const exclude=y>=28&&y<=40&&x>=526&&x<=528 || y>=40&&y<=65&&abs(x-528)<max(3,(y-35)*.41);
      if(x>l&&x<r&&!exclude&&rgb[n+2]>124&&rgb[n+1]>54&&rgb[n]>=(y<50?34:y<65?69:145))data.data[n+3]=255;
    }
    mask.putImageData(data,0,0);
    sky={x0,w,h,cloud:cloud.canvas,mask:mask.canvas,a:surface(w,116),flags:[]};
    for(const [x,y,w,h] of [[529,30,16,8],[488,71,10,7],[554,70,10,7]]){
      const f=lift(x,y,w,h,(i,j,r,g,b)=>j>=1&&(y<40?g<65:r<180),(i,j)=>-1);
      const coord=x===529?548:x===488?499:565;
      if(y>40)back.drawImage(source.canvas,coord,y,1,h,x,y,w,h);else back.drawImage(bg.canvas,coord-x0,y,1,h,x,y,w,h);
      sky.flags.push(f);
    }
  }
  function drawSky(ms,u){
    const {x0,w,h,cloud,mask,a,flags}=sky;
    a.clearRect(0,0,w,116);
    const dx=round(w*loop(ms/60000));
    a.drawImage(cloud,dx,0);a.drawImage(cloud,dx-w,0);
    // Flock at three altitudes, briefly passing behind the castle.
    const t=loop(ms/20000+.048);
    for(const [i,xx,yy] of [[0,0,0],[1,-15,6],[2,-25,-6],[3,-39,3]]){
      const x=round(-45+570*t+xx),y=round(58+yy+8*sin(5*t+i*.15)+2*cos(24*t+i));
      const wing=sin(49*u-i*2.7+.7*cos(u*9+i));
      a.fillStyle=i%2?'#31225dda':'#21174ce0';a.fillRect(x-1,y,3,1);
      for(const s of [-1,1]){
        a.fillRect(x+s*2-1,y-round(wing),2,1);
        a.fillRect(x+s*3-1,y-round(wing*2),i%2?1:2,1);
      }
    }
    a.globalCompositeOperation='destination-in';a.drawImage(mask,0,0);a.globalCompositeOperation='source-over';
    p.drawImage(a.canvas,x0,0);
    for(const {a,x,y,w,h} of flags)for(let i=0;i<w;i++){
      const dy=round(i/w*(1.7*sin(u*13-i*.38+x)+.7*sin(u*21-i*.26)+.5*wind(u,x)));
      p.drawImage(a,i,0,1,h,x+i,y+dy,1,h);
    }
    p.globalCompositeOperation='screen';
    for(const [x,y,r] of [[492,105,6],[517,90,8],[533,102,6],[451,166,9],[443,143,5],[531,166,5],[561,213,7],[472,207,6],[394,190,8],[550,174,6],[448,236,10],[545,237,10],[507,212,5]]){
      shine(p,x,y,r,'255,149,43',.12+.2*(.5+.5*sin(u*(3+x%9)+x))**2);
    }
    p.globalCompositeOperation='source-over';
  }
  function prepareWater(){
    const a=tile(source,501,113,41,57),mask=a.getImageData(0,0,41,57),d=mask.data;
    for(let i=0;i<d.length;i+=4)d[i+3]=(d[i+2]>155&&d[i+1]>92&&d[i+1]-d[i]>30&&d[i+2]-d[i]>60)?255:0;
    a.putImageData(mask,0,0);fall={mask:a.canvas,a:surface(41,57)};
  }
  function drawWater(u){
    const a=fall.a;a.clearRect(0,0,41,57);
    // Short, independently timed ripples run over two lips of rock.
    for(const [x,y,w,h,b] of [[28,4,10,19,0],[12,26,10,28,1]]){
      for(let i=0;i<9;i++){
        const s=loop(u/twopi*(i%2?7:9)+i*.3819+b*.44);
        const j=x+(i*7%w)-round(s*2),k=y+round((h-4)*s);
        a.globalAlpha=.6*sin(Math.PI*s);
        a.fillStyle=i%3?'#a2edff':'#396adf';a.fillRect(j,k,2,2+i%4);
        a.globalAlpha*=.5;a.fillRect(j-1,k-2,1+i%3,2);
      }
      for(let i=0;i<6;i++){
        const s=loop(11*u/twopi+i*.34+b*.42);
        a.globalAlpha=.65*sin(Math.PI*s);a.fillStyle='#cef7ff';
        a.fillRect(x-2+(i*3%w)+round((i%2?3:-3)*s),y+h-2-round(sin(s*3.14)*(i%4)),2,1+i%2);
      }
    }
    for(let i=0;i<4;i++){
      const s=loop(8*u/twopi+i/4);
      a.fillStyle='#beefff';a.globalAlpha=.71*sin(Math.PI*s);
      a.fillRect(29-round(17*s),22+round(5*s),3,1+i%2);
    }
    a.globalAlpha=1;a.globalCompositeOperation='destination-in';a.drawImage(fall.mask,0,0);a.globalCompositeOperation='source-over';
    p.drawImage(a.canvas,501,113);
  }
  function prepareLights(){
    for(const x of [64,943]){
      const w=48,h=94,y=84;
      const shape=j=>j<29?4:j<42?8:j<48?8:j<54?11:j<64?18:j<82?15:j<89?17:j<92?12:0;
      const moved=lift(x-24,y,w,h,(i,j)=>abs(i-24)<shape(j),
        (i,j)=>4*(j*w+(i<24?24-shape(j)-2:24+shape(j)+1)));
      lights.push({...moved,pivot:x});
    }
  }
  function drawLights(u){
    let n=0;
    for(const {a,y,pivot:x} of lights){
      const theta=.054*sin(7*u-.004*x)+.022*sin(4*u-.008*x)+.009*cos(12*u-x);
      const pulse=.44+.21*sin(22*u+x)+.14*sin(37*u+.1*x)+.12*sin(14*u+x)+.07*sin(62*u+x);
      p.save();
      p.translate(x,y);p.rotate(-theta);
      p.drawImage(a,-24,0);
      // The emissive glass, grille and copper rim share one moving coordinate system.
      const k=n++?3:-3;
      p.fillStyle='rgba(149,37,0,'+(.34*(1-pulse))+')';p.fillRect(k-8,64,16,19);
      p.fillStyle='rgba(255,244,126,'+pulse*.59+')';p.fillRect(k-7,66,14,16);
      p.fillStyle='rgba(255,255,199,'+(pulse*.51+.1)+')';
      p.fillRect(k-3+round(sin(29*u+x)*2),72-round(pulse*5),6,9+round(pulse*4));
      p.globalCompositeOperation='screen';
      shine(p,0,73,36,'255,115,8',.22+pulse*.45);
      shine(p,0,73,16,'255,186,32',pulse*.4);
      p.restore();
      p.globalCompositeOperation='screen';
      shine(p,x+(k<0?15:-15)+round(theta*40),174,43,'248,119,24',.07+.17*pulse);
      p.globalCompositeOperation='source-over';
    }
    for(const x of [404,603]){
      const f=.5+.22*sin(32*u+x)+.18*cos(22*u-x)+.10*cos(43*u+x);
      p.fillStyle='rgba(155,47,10,'+((1-f)*.43)+')';p.fillRect(x-9,206,18,16);
      p.globalCompositeOperation='screen';
      shine(p,x,214,24,'255,141,13',.15+f*.56);
      shine(p,x+(x<500?14:-14),231,20,'255,147,36',.29*f);
      p.fillStyle='rgba(255,198,62,'+(.3*f)+')';
      for(let i=0;i<5;i++){
        const d=(i+1)*(x<500?1:-1);
        p.fillRect(x+4*d-6,295+i*2,8+i,1);
      }
      p.globalCompositeOperation='source-over';
    }
  }
  function prepareLeaves(){
    for(const [x,y,w,h] of [[11,34,31,43],[85,18,36,43],[884,18,36,44],[965,34,32,44],[0,206,20,53],[984,206,24,51],[370,250,31,57],[606,249,31,58],[85,261,32,23],[893,261,27,19]]){
      const green=(r,g,b)=>g>r*1.03&&g>b*1.2&&g>34;
      // Use the nearest non-leaf from the same material for tiny strips exposed by wind.
      leaves.push(lift(x,y,w,h,(i,j,r,g,b)=>green(r,g,b),(i,j,d)=>{
        for(let l=1;l<w;l++)for(const ix of [i-l,i+l]){
          const k=(j*w+ix)*4;if(ix>=0&&ix<w&&!green(d[k],d[k+1],d[k+2]))return k;
        }return -1;
      }));
    }
  }
  function drawLeaves(u){
    for(const {a,x,y,w,h} of leaves){
      const lower=y>200,top=lower&&x>30&&x<970;
      for(let i=0;i<h;i++){
        const f=top?1-i/h:i/h;
        const shift=round((lower ? .94 : 1.55)*f*(wind(u,x)+.63*sin(u*11-.11*i+x)));
        p.drawImage(a,0,i,w,1,x+shift,y+i,w,1);
      }
    }
    for(const [x,y,start,direction] of [[35,60,.19,1],[909,50,.62,1],[105,51,.9,-1]]){
      let t=loop(u/twopi-start)*4.7;
      if(t>=1)continue;
      const px=round(x+direction*(13*sin(12*t)+42*t)),py=round(y+t*170-4*sin(13*t));
      const size=round(2*cos(22*t));
      p.globalAlpha=min(1,t*18,(1-t)*9)*.92;
      p.fillStyle='#567113';p.fillRect(px,py,4,2);p.fillRect(px+size,py-2,3,2);
      p.fillStyle='#cbcf4f';p.fillRect(px+size,py-2,2,1);p.globalAlpha=1;
    }
  }
  function init(){
    if(back)return;
    source=surface(W,H);source.drawImage(IM.bazaar,0,0);
    back=tile(source,0,0,W,H);p=surface(W,H);
    prepareSky();prepareWater();prepareLeaves();prepareLights();prepareStalls();
  }
  function scene(ms){
    init();const u=twopi*loop(ms/(seconds*1000));
    p.drawImage(back.canvas,0,0);
    drawSky(ms,u);drawWater(u);drawStalls(u);drawLeaves(u);drawLights(u);
    return p.canvas;
  }
  function begin(){
    if(!$('#motion').checked)return;
    if(!front)front=surface(1080,864);
    front.clearRect(0,0,1080,864);dest=g;g=front;
  }
  function finish(){
    if(!dest)return;
    g=dest;dest=null;g.drawImage(front.canvas,0,0);
  }
  function draw(ms){
    if(!front||page!=='home'||dialog||!$('#motion').checked)return;
    g.save();g.clip(cut(12,57,336,100));g.imageSmoothingEnabled=false;
    g.drawImage(scene(ms),36,153);
    g.drawImage(front.canvas,36,171,1008,300,36,171,1008,300);g.restore();
  }
  function zoomUpdate(){
    if(!view||$('#focusView').hidden)return;
    for(const layer of [screenEl,fx.canvas])view.drawImage(layer,36,171,1008,300,0,0,1008,300);
  }
  function zoom(on){
    const c=$('#focusView'),btn=$('#enlarge');
    if(on&&!view){view=c.getContext('2d');view.imageSmoothingEnabled=false}
    $('main').classList.toggle('zoom',on);hitbox.inert=on;c.hidden=!on;
    btn.textContent=on?'Ganze Ansicht':'Bannerlupe';btn.setAttribute('aria-pressed',String(on));
    if(on){hideHint();zoomUpdate()}
  }
  function refresh(){
    const canZoom=page==='home'&&!dialog;
    $('#enlarge').hidden=!canZoom;
    if(!canZoom)zoom(false);else zoomUpdate()
  }
  $('#enlarge').onclick=()=>zoom($('#focusView').hidden);
  $('#focusView').onclick=()=>zoom(false);
  document.addEventListener('keydown',e=>{if(e.key==='Escape'&&!$('#focusView').hidden){e.preventDefault();e.stopImmediatePropagation();zoom(false)}},true);
  return {scene,begin,finish,draw,refresh,zoomUpdate,zoom};
})();
