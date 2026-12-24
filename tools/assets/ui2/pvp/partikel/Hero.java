import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.Random;
import javax.imageio.ImageIO;

// The same PvP V2 crest generator without the frozen sparks.
class Hero {
    static final int[] jewel={0xff9543,0xcbddff,0xffb016,0x04ffda,0x00baff,0xd644ff};
    static BufferedImage blank(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    static Color col(int c,int a){return new Color(c>>16&255,c>>8&255,c&255,a);}
    static void glow(Graphics2D g,int x,int y,int rx,int ry,int c,int a){
        var old=g.getTransform();g.translate(x,y);g.scale(rx,ry);
        g.setPaint(new RadialGradientPaint(0f,0f,1f,new float[]{0f,.46f,1f},new Color[]{col(c,a),col(c,a/2),col(c,0)}));
        g.fillRect(-1,-1,2,2);g.setTransform(old);
    }
    static BufferedImage scale(BufferedImage src,int w,int h){
        var b=blank(w,h);var g=b.createGraphics();
        g.drawImage(src.getScaledInstance(w,h,Image.SCALE_AREA_AVERAGING),0,0,null);g.dispose();
        return b;
    }
    static BufferedImage cast(BufferedImage b,int pad,int dy,int radius,int opacity){
        int w=b.getWidth()+2*pad,h=b.getHeight()+2*pad;
        var dst=blank(w,h);var g=dst.createGraphics();
        int[] sum=new int[(w+1)*(h+1)];
        for(int j=0;j<h;j++)for(int i=0,v=0;i<w;i++){
            int u=i-pad,t=j-pad-dy;
            if(u>=0&&u<b.getWidth()&&t>=0&&t<b.getHeight())v+=b.getRGB(u,t)>>>24;
            sum[(j+1)*(w+1)+i+1]=sum[j*(w+1)+i+1]+v;
        }
        for(int j=0;j<h;j++)for(int i=0;i<w;i++){
            int x0=Math.max(0,i-radius),x1=Math.min(w,i+radius+1),y0=Math.max(0,j-radius)*(w+1),y1=Math.min(h,j+radius+1)*(w+1);
            int k=sum[y1+x1]-sum[y0+x1]-sum[y1+x0]+sum[y0+x0];
            int a=k*opacity/(255*(2*radius+1)*(2*radius+1));
            dst.setRGB(i,j,a<<24|0x000205);
        }
        g.drawImage(b,pad,pad,null);g.dispose();
        return dst;
    }
    static BufferedImage fit(BufferedImage b,int w,int h,int pad){
        double t=Math.min((w-2.*pad)/b.getWidth(),(h-2.*pad)/b.getHeight());
        var v=scale(b,(int)Math.round(t*b.getWidth()),(int)Math.round(t*b.getHeight()));
        var d=blank(w,h);var g=d.createGraphics();
        g.drawImage(v,(w-v.getWidth())/2,(h-v.getHeight())/2,null);g.dispose();
        return d;
    }
    static BufferedImage read(String f)throws Exception{return ImageIO.read(new File(f+".png"));}
    static void crest(int t)throws Exception{
        int c=jewel[t];var b=blank(390,294);var g=b.createGraphics();
        glow(g,195,147,195,147,c,142);glow(g,195,147,149,121,c,157);
        Random random=new Random(345);
        for(int i=0;i<48;i++){
            double a=2*Math.PI*random.nextDouble(),tx=Math.cos(a),ty=Math.sin(a);
            int x=195+(int)(tx*105),y=147+(int)(ty*91),r=18+random.nextInt(45);
            int x2=x+(int)(tx*r),y2=y+(int)(ty*r*.67);
            g.setPaint(new GradientPaint(x,y,col(c,66),x2,y2,col(c,0)));
            g.fillPolygon(new int[]{x-5,x2,x+6},new int[]{y-5,y2,y+7},3);
        }
        var high=read("art/wappen"+t);
        g.drawImage(cast(fit(high,225,225,1),12,6,6,230),71,23,null);g.dispose();
        for(int i=0;i<2;i++)ImageIO.write(b.getSubimage(i*195,0,195,294),"png",Path.of("basis","rang"+t+"_"+i+".png").toFile());
    }
}
