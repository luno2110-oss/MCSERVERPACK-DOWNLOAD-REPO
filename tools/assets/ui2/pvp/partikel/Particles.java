import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import static java.lang.Math.*;

/** Kuby UI, 1 pixel per logical GUI unit. All emitters are deterministic and wrap in time. */
public class Particles {
    static Path sheets,fx=RankFX.FX;

    static final int[] accent={0xff5b22,0xbbd8ff,0xff9827,0x04f7cf,0x3784ff,0xbc32ff};
    static final int[] core  ={0xffc364,0xedfeff,0xffe752,0x55fffa,0x66eeff,0xff79ff};
    static int tiles;
    static double clip(double d){return min(1,max(0,d));}
    static double phase(double f){return f-floor(f);}
    static double soft(double x){return exp(-x*x);}
    static double wave(double x){return sin(2*PI*x);}
    static double gate(double u){return clip(u*5)*clip((1-u)*3.9);}
    static int mix(int a,int b,double t){
        int c=0;
        for(int i=0;i<24;i+=8)c|=((int)round((a>>i&255)*(1-t)+(b>>i&255)*t))<<i;
        return c;
    }
    static class Field {
        final String id;
        final int w,h,nx,ny,W,H,frames;
        final int[] px;
        final boolean[] occluded;
        Field(String id,int w,int h,int nx,int ny,int frames){
            this.id=id;this.w=w;this.h=h;this.nx=nx;this.ny=ny;W=nx*w;H=ny*h;
            this.frames=frames;px=new int[W*H];occluded=new boolean[W*H];
            if(w>32||h>30||(w&1)!=0||(h&1)!=0)throw new IllegalArgumentException();
        }
        void protect(BufferedImage icon,int ox,int oy){
            for(int y=0;y<H;y++)for(int x=0;x<W;x++){
                for(int j=-1;j<4;j++)for(int i=-1;i<4;i++){
                    int u=x*3+i-ox,v=y*3+j-oy;
                    if(u>=0&&v>=0&&u<icon.getWidth()&&v<icon.getHeight()&&(icon.getRGB(u,v)>>>24)>44)
                        occluded[y*W+x]=true;
                }
            }
        }
        void dot(int x,int y,int c,double opacity){
            if(x<0||x>=W||y<0||y>=H||occluded[y*W+x]||opacity<.012)return;
            double a=clip(opacity)*clip(.25*min(min(x,W-1-x),min(y,H-1-y)));
            if(a<=0)return;
            int k=y*W+x,p=px[k];
            double out=a+(p>>>24)/255.*(1-a);
            px[k]=((int)round(out*255)<<24)|(p==0?c:mix(p,c,a/out));
        }
        void halo(double cx,double cy,double r,int c,double a) {
            for(int y=(int)floor(cy-r);y<=cy+r;y++)for(int x=(int)floor(cx-r);x<=cx+r;x++){
                double k=1-((x-cx)*(x-cx)+(y-cy)*(y-cy))/(r*r);
                if(k>0)dot(x,y,c,a*k*k);
            }
        }
        void spark(double x,double y,int c,int tint,double strength,double size,int style) {
            if(strength<.04)return;
            int ix=(int)round(x), iy=(int)round(y);
            double b=clip(strength), r=size*(.35+.65*b);
            halo(x,y,1.9+r*1.9,c,b*(.28+size*.055));
            if(size>1.3)halo(x,y,1.2+r*.75,tint,.62*b);
            int white=mix(tint,0xffffff,.90);
            if(style==1){ // four-pointed sparkle
                for(int i=1;i<=r+.55;i++){
                    double a=b*clip(1.3-.90*i/r);
                    int col=mix(white,tint,clip(i/r));
                    dot(ix,iy-i,col,a);dot(ix,iy+i,col,a);
                    dot(ix-i,iy,col,a*.95);dot(ix+i,iy,col,a*.95);
                }
            }else if(style==2 && r>1){ // small hollow diamond
                int radius=(int)round(r*.60);
                for(int j=-radius;j<=radius;j++){
                    int z=radius-abs(j);
                    dot(ix-z,iy+j,tint,b*.97);dot(ix+z,iy+j,white,b*.7);
                }
            }else if(style==3){ // short ember trail
                for(int j=1;j<=r;j++)dot(ix,iy+j,c,.75*b*(1-j/(r+1)));
            }
            dot(ix,iy,size<1.6?mix(tint,0xffffff,.45):white,min(1,b*1.25));
        }
        void aura(int tier,int mode,double f) {
            double t=f/(double)frames;
            double scale=W/128.;
            int base=accent[tier], bright=core[tier];
            if(tier>=3){
              double size=W/128.;
              for(int side:new int[]{-1,1}){
                if(tier==3){
                  // Double helix of emerald filaments, moving out along each wing.
                  for(int ribbon=0;ribbon<2;ribbon++)for(int j=0;j<52;j++){
                    double a=phase(t*2+.48*ribbon-j*.006+.08*side);
                    double k=gate(a)*pow(1-j/52.,1.4);
                    double x=W*(.5+side*(.205+.196*sin(PI*a)+.038*wave(a*2+ribbon*.5)));
                    double y=H*(.925-.82*a);
                    dot((int)x,(int)y,ribbon==0?0x3dfbd9:0x98faff,k);
                    if(j%5==0)halo(x,y,4.6*size,0x04f7cf,k*.67);
                    if(j==0)spark(x,y,0x01fdce,0xcfffff,k,4*size,1);
                  }
                } else if(tier==4){
                  for(int j=0;j<5;j++){
                    double q=phase(t+j*.2+side*.055), a=gate(q);
                    double x=W*(.5+side*(.343+.064*wave(q+j*.2)));
                    double y=H*(.06+.87*q);
                    double r=(2.7+1.5*wave(q*2+j*.2))*size;
                    halo(x,y,9*size,0x0866ff,.5*a);
                    for(int dy=-(int)(1.55*r);dy<=1.55*r;dy++)for(int dx=-(int)r;dx<=r;dx++){
                       double d=abs(dx)+abs(dy)*.64;
                       if(d<r)dot((int)x+dx,(int)y+dy,d>r-1?0x91ffff:dx*side<0?0x36baff:0x3845fd,a);
                    }
                    spark(x,y-r*.8,0x229fff,0xfaffff,a*soft((q-.44)/.11),4*size,1);
                  }
                } else {
                  // Violet sparks and two successive gold lightning forks.
                  for(int k=0;k<3;k++){
                    double q=phase(t*2+k*.29+.065*side);
                    double a=gate(q)*soft((q-.25)/.24);
                    if(a<.03)continue;
                    for(int j=0;j<70;j++){
                      double v=j/70., bend=.03*wave(v*3+t*2+k*.2)+.016*wave(v*8+k*.24);
                      double x=W*(.5+side*(.16+.221*sin(PI*v)+k*.018+bend)),y=H*(.9-v*.79);
                      int c=k==0?0xffbc28:0xcd32ff;
                      double b=a*soft((v-1.42*q)/.31);
                      if(j%3==0)halo(x,y,7*size,c,b*.65);
                      dot((int)x,(int)y,c,b);dot((int)x+side,(int)y,k==0?0xffeda5:0xffddff,b*.96);
                      if(j%18==0)spark(x,y,c,0xffdfff,b,4*size,1);
                    }
                  }
                }
              }
            }

            int count=mode==0?44+tier*2:mode==1?23:15;
            Random rnd=new Random(4097+71*tier+mode*91);
            for(int side:new int[]{-1,1}){
                double a=t+(side==1?.36:0);
                halo(W*.5+side*.276*W,H*(.46+.085*wave(a)),W*.196,base,.175+.052*wave(a+.2));
            }
            for(int i=0;i<count;i++){
                double sign=(i&1)==0?-1:1;
                double u=phase(t+rnd.nextDouble());
                double life=.46+.53*rnd.nextDouble();
                double height=.29+.42*rnd.nextDouble(),offset=.70+.40*rnd.nextDouble();
                double radius=.264+rnd.nextDouble()*.16;
                double phi=rnd.nextDouble(),bend=.02+.055*rnd.nextDouble();
                double s=.6+rnd.nextDouble()*.86;
                int col=bright, glow=base, style=0;
                if(u>life)continue;
                double q=u/life;
                double y=offset-height*q;
                double x=radius+(.02+.032*q)*wave(phi+.56*q);
                if(tier==0){x+=.044*q;style=i%3==0?3:0;}
                if(tier==1){y=1-y; x+=.023*wave(1.27*q+phi);}
                if(tier==2){x+=.052*sin(PI*q);if(i%5==1)style=3;}
                if(tier==3){x+=bend*wave(phi*.27+q*.75);y-=.052*wave(.74*q+phi);}
                if(tier==4){x+=.034*wave(q*.45+phi);if(i%4==0){style=2;s=2.2;}}
                if(tier==5){x+=.056*wave(.65*q+phi);if(i%4==1){glow=0xff931c;col=0xffea65;}}
                if(i%6==1 && tier!=5)col=mix(col,0xffffff,.64);
                double v=gate(q)*(.56+.26*wave(2*q+phi)+.18*wave(q+phi));
                if(i%7==3){style=1;s=2.35;v=.83*gate(q)*(.64+.36*wave(q*2+phi));}
                spark(W*(.5+sign*x)-.5,H*y-.5,glow,col,v,s*max(.64,scale),style);
            }
            // Stagger the large glints and let the light drift between the rays.
            int num=mode==0?10:5;
            for(int i=0;i<num;i++){
                double q=phase(t+(i*.61803398875)+tier*.031+mode*.15);
                int side=(i%2==0?-1:1);
                double a=(i/2)*.215+.08;
                double y=.85-.67*a-.24*q;
                double x=.253+.107*sin(PI*(y+.04))+.043*wave(q*.6+i*.37);
                double shine=gate(q)*(.12+.88*soft((q-.49)/.19));
                int c=bright,g=base;
                if(tier==5 && (i==1||i==4||i==8)){g=0xff9726;c=0xffea88;}
                spark(W*(.5+side*x)-.5,H*y-.5,g,c,shine,(i%3==1?5:3.6)*max(.53,scale),i%4==0&&tier==4?2:1);
            }
            if(mode==0){
                for(int i=0;i<14;i++){
                    double q=phase(t+i*.381966);
                    double a=(i*.722+q*.038)*PI*2;
                    double radius=1+q*.5;
                    spark(W*.5+cos(a)*32*radius,H*.5+sin(a)*29*radius,base,bright,
                          gate(q)*.8,i%4==1?2.45:1.02,i%4==1?1:0);
                }
            }
        }

        void ambient(int variant,double f) {
            double t=f/(double)frames;
            boolean lamp=variant<4, icy=variant==2||variant==3, bar=variant==4;
            int edge=bar?0x15cfff:icy?0x048fff:variant==7?0xe07125:0xff7d10;
            int hot=bar||icy?0x83fcff:variant==7?0xffdb94:0xffe454;
            int cx=16,cy=lamp?21:15;
            var rnd=new Random(1228+variant*17);
            double beat=.68+.16*wave(2*t+.14*variant)+.10*wave(t*5+.119)+.055*wave(t*9);
            if(lamp){
                halo(cx,cy,9.3+2*beat,edge,.24*beat);
                halo(cx,cy,5.4,hot,.45*beat);
                halo(cx,cy-.5,3.8,0xfffee9,.49*beat);
            }else{
                double flare=soft((phase(t+(variant*.21))-.45)/.15);
                spark(cx,cy,edge,hot,.44+.56*flare,bar?4.7:5.8,1);
            }
            int amount=lamp?10:bar?12:9;
            for(int i=0;i<amount;i++) {
                double u=phase(t+rnd.nextDouble());
                double life=.44+rnd.nextDouble()*.49;
                double sign=i%2==0?1:-1;
                double reach=2+rnd.nextDouble()*9, drift=rnd.nextDouble(),length=7+rnd.nextDouble()*13;
                if(u>life)continue;
                double v=u/life;
                double x=cx+sign*reach*(.15+.87*v)+2.1*wave(drift+.69*v);
                double y=cy-v*length-1.6;
                if(bar){x=cx+sign*(v*reach+1);y=cy-sin(PI*v)*(4+drift*6)+v*3;}
                if(!lamp&&!bar){x=cx+sign*(3+reach*.67+2*wave(v*.7+drift));y=cy+7-17*v;}
                double am=gate(v)*(.63+.25*wave(v*1.6+drift));
                spark(x,y,edge,hot,am,(i%4==0?2.36:.97),i%4==0?(lamp&&!icy?3:1):0);
            }
        }
        void save(int tier,int mode,int variant)throws Exception{
            int first = variant>=0 ? 121+variant : switch(mode){
                case 0 -> 1+12*tier; case 1 -> 73+4*tier; default -> 97+4*tier;
            };
            var raw=new BufferedImage[ny*nx];var check=new BufferedImage[ny*nx];
            for(int i=0;i<raw.length;i++)raw[i]=new BufferedImage(32,32*frames,2);
            var expected=new int[W*H*frames];
            for(int f=0;f<frames;f++){
                Arrays.fill(px,0);
                if(variant<0)aura(tier,mode,f);else ambient(variant,f);
                for(int i=0;i<px.length;i++)if((px[i]>>>24)<26)px[i]=0;
                System.arraycopy(px,0,expected,W*H*f,W*H);
                for(int i=0;i<raw.length;i++){
                    int x0=i%nx*w,y0=i/nx*h;
                    for(int sy=0;sy<32;sy++)for(int sx=0;sx<32;sx++){
                        int u=(2*sx+1)*w/64,v=(2*sy+1)*(h+2)/64-1;
                        if(v>=0&&v<h)raw[i].setRGB(sx,32*f+sy,px[(y0+v)*W+x0+u]);
                    }
                    raw[i].setRGB(0,32*f,5,1,RankFX.tag(first+i,w,h+2),0,5);
                }
            }
            for(int i=0;i<raw.length;i++){
                String name=(first+i)+".png";
                ImageIO.write(raw[i],"png",fx.resolve(name).toFile());
                Files.writeString(fx.resolve(name+".mcmeta"),"{\"animation\":{\"frametime\":1,\"interpolate\":false}}\n");
                check[i]=ImageIO.read(fx.resolve(name).toFile());tiles++;
            }
            var preview=new BufferedImage(W,H*frames,2);int least=Integer.MAX_VALUE;
            for(int f=0;f<frames;f++){
                int count=0;
                for(int i=0;i<raw.length;i++){
                    int x0=i%nx*w,y0=i/nx*h;
                    int[] headers=RankFX.tag(first+i,w,h+2);
                    for(int z=0;z<headers.length;z++)if(check[i].getRGB(z,32*f)!=headers[z])throw new AssertionError(id);
                    for(int vy=-1;vy<=h;vy++)for(int vx=0;vx<w;vx++){
                        int sx=(2*vx+1)*16/w,sy=(2*vy+3)*16/(h+2);
                        int c=check[i].getRGB(sx,32*f+sy);if((c>>>24)<26)c=0;
                        if(vy<0||vy==h){if(c!=0)throw new AssertionError();continue;}
                        int idx=(vy+y0)*W+vx+x0;
                        if(c!=expected[f*W*H+idx]||(occluded[idx]&&c!=0))throw new AssertionError(id+" "+i);
                        if(c!=0)count++;
                        preview.setRGB(x0+vx,y0+vy+H*f,c);
                    }
                }
                least=min(count,least);
            }
            if(least==0)throw new AssertionError("no light "+id);
            if(sheets!=null){
                preview=new BufferedImage(W,H*frames*3,2);
                for(int f=0;f<frames*3;f++){
                   Arrays.fill(px,0);
                   if(variant<0)aura(tier,mode,f/3.);else ambient(variant,f/3.);
                   preview.setRGB(0,H*f,W,H,px,0,W);
                }
            }
            if(sheets!=null)ImageIO.write(preview,"png",sheets.resolve(id+".png").toFile());
            System.out.printf("%s %d frames. Min lit %d%n",id,frames,least);
        }
    }
    public static void main(String[] args)throws Exception{
        Files.createDirectories(Path.of("basis"));Files.createDirectories(fx);
        if(args.length>0)sheets=Files.createDirectories(Path.of(args[0]));
        for(int t=0;t<6;t++){
            Hero.crest(t);
            var neighbour=Hero.blank(234,177);
            var gg=neighbour.createGraphics();
            gg.drawImage(Hero.cast(Hero.fit(Hero.read("art/wappen"+t),138,138,1),6,4,4,198),42,13,null);gg.dispose();
            ImageIO.write(neighbour,"png",Path.of("basis","nachbar"+t+".png").toFile());
            var art=Hero.read("art/wappen"+t);
            var big=new Field("h"+t,32,28,4,3,64);
            big.protect(Hero.scale(art,223,223),81,15);
            big.save(t,0,-1);
            var detail=new Field("s"+t,32,28,2,2,56);
            detail.protect(Hero.scale(art,136,136),28,17);
            detail.save(t,1,-1);
            var card=new Field("c"+t,24,20,2,2,48);
            card.protect(Hero.read("art/liga"+t),12,0);
            card.save(t,2,-1);
        }
        for(int v=0;v<8;v++)new Field("a"+v,32,30,1,1,new int[]{61,56,52,63,45,57,51,60}[v]).save(0,0,v);
        System.out.println("Verified "+tiles+" particle sprites.");
    }
}
