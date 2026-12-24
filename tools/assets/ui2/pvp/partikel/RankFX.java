import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import static java.lang.Math.*;

/** Kuby-PvP V2. Run: java RankFX.java [optional path to preview sheets]. */
public class RankFX {
    static final int RUN=32, PAUSE=60, EDGE=32;
    static int[] tag(int uid,int w,int h) {
        if(uid<1 || uid>206)throw new IllegalArgumentException("Invalid tag");
        return new int[]{0x01ff00fd | uid<<8,0x0180ff00,0x01030000,0x01000000|w<<16|h<<8,0x01ffffff};
    }
    static final int[] LIGHT={0xffd69f,0xe3f6ff,0xffef99,0xadffef,0xb7ecff,0xffc7ea};
    static final Path FX=Path.of("pack/assets/kuby/textures/block/fx/motes");
    static final int TYPE=BufferedImage.TYPE_INT_ARGB;
    static double soft(double x) { return exp(-x*x); }
    static int tint(int rgb,double white) {
        int result=0;
        for(int shift=0;shift<24;shift+=8) {
            int v=rgb>>shift & 255;
            result|=(int)round(v+(255-v)*white)<<shift;
        }
        return result;
    }
    // Same resampling, offset and padding as V2's original art, excluding the drop shadow.
    static double[][] matte(int rank,boolean small,int n) throws Exception {
        var src=ImageIO.read(Path.of("art","wappen"+rank+".png").toFile());
        int side=small?136:223;
        var im=new BufferedImage(n*3,n*3,TYPE);
        var g=im.createGraphics();
        g.drawImage(src.getScaledInstance(side,side,Image.SCALE_AREA_AVERAGING),small?4:6,small?5:6,null);
        g.dispose();
        double[][] mask=new double[n][n];
        for(int y=0;y<n;y++) for(int x=0;x<n;x++) {
            int lo=255;
            double sum=0;
            for(int j=0;j<3;j++) for(int i=0;i<3;i++) {
                int p=im.getRGB(3*x+i,3*y+j);
                lo=min(lo,p>>>24);
                sum+=max((p>>16)&255,max((p>>8)&255,p&255))/9.;
            }
            if(lo>=205 && sum>74) mask[y][x]=.15+.85*min(1,(sum-74)/142);
        }
        return mask;
    }
    static double flash(int x,int y,int n,double pos,double u,double v) {
        int dx=abs(x-(int)(u*n)),dy=abs(y-(int)(v*n));
        double t=soft((pos-u-.48*v)/.082);
        if(dx*dy!=0) return 0;
        return t*max(0,1.15-(dx+dy)/(.058*n));
    }
    static int light(int rank,int x,int y,int n,int f,double gain) {
        if(f==0 || gain==0) return 0;
        double pos=(f-1)*1.72/(RUN-1)-.12;
        double d=(x+.5+.48*(y+.5))/n-pos;
        double narrow=soft(d/.030), edge=soft((d+.116)/.015);
        double spec=flash(x,y,n,pos,.443,.464)+flash(x,y,n,pos,.69,.32)*.86;
        double a=min(.9,(.26*soft(d/.094)+.49*narrow+.26*edge)*gain+spec);
        int alpha=(int)round(a*255);
        if(alpha<26) return 0;
        return alpha<<24 | tint(LIGHT[rank],min(1,.14+.72*narrow+spec));
    }
    static void check(boolean value,String msg) {
        if(!value) throw new IllegalStateException(msg);
    }
    static String animation(){
        var s=new StringBuilder("{\"animation\":{\"interpolate\":false,\"frames\":[{\"index\":0,\"time\":"+PAUSE+"}");
        for(int i=1;i<=RUN;i++) s.append(",").append(i);
        return s.append("]}}\n").toString();
    }
    static void build(int rank,boolean small,Path preview) throws Exception {
        int grid=small?2:3, w=small?24:26,h=w+2,n=w*grid;
        String suffix=small?"s":"h";
        double[][] mask=matte(rank,small,n);
        var sheet=new BufferedImage(n,n*(RUN+1),TYPE);
        int lit=0, brightest=0;
        for(int i=0;i<grid*grid;i++) {
            int x0=i%grid*w,y0=i/grid*w;
            var image=new BufferedImage(EDGE,EDGE*(RUN+1),TYPE);
            int uid=(small ? 183+4*rank : 129+9*rank)+i;
            final int[] HEADER=tag(uid,w,h);
            String name=uid+".png";
            for(int f=0;f<=RUN;f++) {
                int top=f*EDGE;
                for(int sy=0;sy<EDGE;sy++) for(int sx=0;sx<EDGE;sx++) {
                    int vx=(2*sx+1)*w/(2*EDGE),vy=(2*sy+1)*h/(2*EDGE)-1;
                    if(vy<0||vy>=w) continue;
                    int x=x0+vx,y=y0+vy;
                    image.setRGB(sx,top+sy,light(rank,x,y,n,f,mask[y][x]));
                }
                image.setRGB(0,top,HEADER.length,1,HEADER,0,HEADER.length);
            }
            Path png=FX.resolve(name);
            ImageIO.write(image,"png",png.toFile());
            Files.writeString(FX.resolve(name+".mcmeta"),animation());
            // Reconstruct from the actual file by sampling the centers used by the type-3 shader.
            var disk=ImageIO.read(png.toFile());
            for(int f=0;f<=RUN;f++) {
                int top=f*EDGE;
                for(int k=0;k<HEADER.length;k++) check(disk.getRGB(k,top)==HEADER[k],name);
                for(int vy=-1;vy<=w;vy++) for(int vx=0;vx<w;vx++) {
                    int sx=(2*vx+1)*EDGE/(2*w),sy=(2*(vy+1)+1)*EDGE/(2*h);
                    int pixel=disk.getRGB(sx,top+sy);
                    if((pixel>>>24)<26) pixel=0;
                    if(vy<0||vy==w) { check(pixel==0,name);continue; }
                    int x=x0+vx,y=y0+vy;
                    check(pixel==light(rank,x,y,n,f,mask[y][x]),name);
                    if(pixel!=0){
                        check(mask[y][x]>0 && f>0,name);
                        lit++;brightest=max(brightest,pixel>>>24);
                    }
                    sheet.setRGB(x,y+f*n,pixel);
                }
            }
        }
        System.out.println("count = "+lit+" peak = "+brightest);
        check(lit>0 && brightest>155,"empty or weak layer");
        if(preview!=null) ImageIO.write(sheet,"png",preview.resolve(suffix+rank+".png").toFile());
        System.out.printf("%s%d: %d lit samples, %d tiles OK%n",suffix,rank,lit,grid*grid);
    }
    public static void main(String[] args) throws Exception {
        Path preview=args.length>0?Files.createDirectories(Path.of(args[0])):null;
        Files.createDirectories(FX);
        for(int rank=0;rank<6;rank++){build(rank,false,preview);build(rank,true,preview);}
    }
}
