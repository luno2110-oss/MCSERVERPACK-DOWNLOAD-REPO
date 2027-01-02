import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

// JDK 21+, ohne Bibliotheken. Im entpackten Verzeichnis starten.
// java Check.java
// java Check.java Alltag client.png diff.png [PanelX PanelY [Toleranz]]
public class BankLayout {
    static final int W=1080,H=864;
    static final List<String> FACES=List.of("TITLE","FEATURE","STRONG","REGULAR","COMPACT","SMALL","FIGURE","LABEL");
    static final int[][] advance=new int[8][65536];
    static final int[] index=new int[65536],cells=new int[8];
    static final BufferedImage[] sheets=new BufferedImage[8];
    static final Map<String,BufferedImage> art=new HashMap<>();
    static List<String[]> rows(String path)throws Exception{
        return Files.readAllLines(Path.of(path)).stream().skip(1).map(s->s.split("\t",-1)).toList();
    }
    static BufferedImage read(String path)throws Exception{
        var img=ImageIO.read(Path.of(path).toFile());
        if(img==null)throw new IllegalArgumentException(path);
        return img;
    }
    static void init()throws Exception{
        for(int i=0;i<8;i++){
            sheets[i]=read("font/type"+i+".png");
            advance[i][' ']=4;
        }
        for(var f:rows("font/metrics.tsv")){
            int a=FACES.indexOf(f[0]),ch=Integer.parseInt(f[4]);
            cells[a]=Integer.parseInt(f[2]);index[ch]=Integer.parseInt(f[3]);
            advance[a][ch]=Integer.parseInt(f[5]);
        }
    }
    static void require(boolean ok,String msg){if(!ok)throw new IllegalStateException(msg);}
    static Rectangle rect(String[] row,int p){
        return new Rectangle(Integer.parseInt(row[p]),Integer.parseInt(row[p+1]),Integer.parseInt(row[p+2]),Integer.parseInt(row[p+3]));
    }
    static BufferedImage compose(String name)throws Exception{
        var image=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);
        var g=image.createGraphics();
        Set<String> keys=new HashSet<>();
        for(var r:rows("layouts/"+name+".tsv")){
            var b=rect(r,2);
            require(new Rectangle(360,288).contains(b)&&keys.add(r[1]),r[1]);
            if(r[0].equals("png")){
                if(!art.containsKey(r[6]))art.put(r[6],read("assets/"+r[6]+".png"));
                var a=art.get(r[6]);
                require(a.getWidth()==3*b.width&&a.getHeight()==3*b.height,r[6]);
                g.drawImage(a,b.x*3,b.y*3,null);
            }else{
                require(r[0].equals("text"),r[0]);
                int f=FACES.indexOf(r[6]),rgb=Integer.parseInt(r[7],16),x=b.x;
                var sheet=sheets[f];int gw=sheet.getWidth()/16,gh=3*cells[f];
                require(b.height==cells[f],r[6]);
                for(char ch:r[8].toCharArray()){
                    require(advance[f][ch]>0,"Zeichen "+ch);
                    if(ch!=' '){
                        int idx=index[ch];
                        var tile=sheet.getSubimage(idx%16*gw,idx/16*gh,gw,gh);
                        var tinted=new BufferedImage(gw,gh,BufferedImage.TYPE_INT_ARGB);
                        for(int j=0;j<gh;j++)for(int i=0;i<gw;i++){
                            int q=tile.getRGB(i,j);
                            int r1=(q>>16&255)*(rgb>>16&255)/255;
                            int g1=(q>>8&255)*(rgb>>8&255)/255;
                            int b1=(q&255)*(rgb&255)/255;
                            tinted.setRGB(i,j,(q&0xff000000)|(r1<<16)|(g1<<8)|b1);
                        }
                        g.drawImage(tinted,3*x,3*b.y,null);
                    }
                    x+=advance[f][ch];
                }
                require(x==b.x+b.width,"Textbreite "+r[8]);
                if(r[1].equals("coins")||r[1].equals("jewels"))require(x==321&&b.x>=247,"Währung");
            }
        }
        g.dispose();return image;
    }
    static int checkHits(String name,int total)throws Exception{
        List<Rectangle> list=new ArrayList<>();
        var layout=new HashMap<String,Rectangle>();
        for(var r:rows("layouts/"+name+".tsv"))layout.put(r[1],rect(r,2));
        Set<String> keys=new HashSet<>();
        for(var r:rows("layouts/"+name+"-hits.tsv")){
            var b=rect(r,1);
            require(new Rectangle(360,288).contains(b)&&b.y%9==0&&b.height%9==0&&keys.add(r[0]),r[0]);
            for(var c:list)require(!c.intersects(b),"Überlappung bei "+r[0]);
            var sprite=layout.get(r[0]);
            require(b.contains(sprite.getCenterX(),sprite.getCenterY()),"Zuordnung "+r[0]);
            list.add(b);
        }
        require(list.size()==total,name+" Klickflächen");
        return list.size();
    }
    public static void main(String[] args)throws Exception{
        init();
        int n=0,hits=0;
        try(var stream=Files.list(Path.of("layouts"))){
            for(var p:stream.sorted().toList()){
                String file=p.getFileName().toString();
                if(file.endsWith("-hits.tsv")||!file.endsWith(".tsv"))continue;
                String name=file.substring(0,file.length()-4);
                hits+=checkHits(name, rows("layouts/"+name+"-hits.tsv").size());
                var a=compose(name);
                String path="refs/"+name+".png";
                if(args.length==1&&args[0].equals("--render"))ImageIO.write(a,"png",Path.of(path).toFile());
                var b=read(path);
                require(b.getWidth()==W&&b.getHeight()==H,name);
                for(int y=0;y<H;y++)for(int x=0;x<W;x++)if(a.getRGB(x,y)!=b.getRGB(x,y))
                   throw new AssertionError(name+" "+x+" "+y);
                n++;
            }
        }
        require(n==28,"28 refs");
        System.out.println(n+" refs OK, "+hits+" hits OK");
    }
}
