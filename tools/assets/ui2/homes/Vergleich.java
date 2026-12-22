import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

public class Vergleich {
    static final int W=1080,H=864;
    static BufferedImage read(String path)throws Exception{
        var img=ImageIO.read(Path.of(path).toFile());
        if(img==null)throw new IllegalArgumentException(path);
        return img;
    }
    static void require(boolean ok,String msg){if(!ok)throw new IllegalStateException(msg);}
    static boolean fitting(int u,int v){
        return v<50&&u<(v<23?48:v<35?34:v<39?26:21);
    }
    static int delta(int a,int b){
        return Math.max(Math.abs((a&255)-(b&255)),Math.max(Math.abs((a>>16&255)-(b>>16&255)),Math.abs((a>>8&255)-(b>>8&255))));
    }
    // Horizontale Verschiebungen bleiben sichtbar. Nur die vertikale Position des Dialogs variiert.
    static int locateY(BufferedImage ref,BufferedImage shot,int x){
        long best=Long.MAX_VALUE;int by=0;
        for(int y=0;y<=shot.getHeight()-H;y++){
            long sum=0;
            for(int j=0;j<50;j+=3)for(int i=0;i<48;i+=3)if(fitting(i,j)&&(ref.getRGB(i,j)>>>24)>0)
                for(int l=0;l<4;l++){
                    int u=l%2==0?i:W-1-i,v=l<2?j:H-1-j;
                    sum+=delta(ref.getRGB(u,v),shot.getRGB(x+u,y+v));
                }
            if(sum<best){best=sum;by=y;}
        }
        return by;
    }
    static int diff(BufferedImage ref,BufferedImage shot,BufferedImage heat,int tolerance,boolean verbose){
        int total=0,count=0;
        String[] zones={"Rand und Goldbeschläge","Belegung","Kopf","Home anlegen und Kauf","Home-Karten","Seitenwahl","Mehr Homes"};
        int[] changes=new int[zones.length];
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            int p=ref.getRGB(x,y),q=shot.getRGB(x,y);
            if((p>>>24)==0)continue;
            total++;
            int u=Math.min(x,W-1-x),v=Math.min(y,H-1-y);
            int k=u<17||v<18||fitting(u,v)?0:y<157?x>=684&&x<970?1:2:y<243?3:y<567?4:y<621?5:6;
            boolean wrong=delta(p,q)>tolerance||(q>>>24)!=255;
            if(wrong){changes[k]++;count++;}
            if(heat!=null)heat.setRGB(x,y,wrong?0xffff27a3:0xff000000|((p&0xfcfcfc)>>>2));
        }
        if(verbose){
            System.out.printf(Locale.GERMANY,"%.5f %% Übereinstimmung. %d von %d sichtbaren Pixeln außerhalb der Toleranz %d.%n",100.*(total-count)/total,count,total,tolerance);
            for(int i=0;i<zones.length;i++)System.out.println(zones[i]+"   "+changes[i]);
        }
        return count;
    }
    public static void main(String[] args)throws Exception{
        
        if(args.length!=2&&args.length!=4&&args.length!=5)throw new IllegalArgumentException("java Vergleich.java client.png diff.png [x y [Toleranz]]");
        var ref=read("Kuby-Homes.png");
        var shot=read(args[0]);
        require(shot.getWidth()>=W&&shot.getHeight()>=H,"Vollständiges Panel bei GUI 3 erforderlich");
        int x=args.length>=4?Integer.parseInt(args[2]):(shot.getWidth()-W)/2;
        int y=args.length>=4?Integer.parseInt(args[3]):locateY(ref,shot,x);
        int tolerance=args.length==5?Integer.parseInt(args[4]):4;
        require(tolerance>=0&&tolerance<=255,"Ungültige Toleranz");
        var part=shot.getSubimage(x,y,W,H);
        var heat=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);
        System.out.printf("Panel bei x=%d und y=%d%n",x,y);
        int changes=diff(ref,part,heat,tolerance,true);
        try(var os=Files.newOutputStream(Path.of(args[1]),StandardOpenOption.CREATE_NEW)){
            ImageIO.write(heat,"png",os);
        }
        if(changes!=0)System.exit(1);
    }
}
