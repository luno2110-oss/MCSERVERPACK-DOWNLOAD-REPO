import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

// JDK 21+, ohne Bibliotheken. Im entpackten Verzeichnis starten.
// java Check.java
// java Check.java Alltag client.png diff.png [PanelX PanelY [Toleranz]]
public class Check {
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
    static boolean fitting(int u,int v){
        return v<50&&u<(v<23?48:v<35?34:v<39?26:21);
    }
    static void checkPixels(BufferedImage a,BufferedImage ref,BufferedImage standard,String name){
        require(ref.getWidth()==W&&ref.getHeight()==H,name+" Größe");
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            int u=Math.min(W-1-x,x),v=Math.min(H-1-y,y);
            boolean gap=v<10&&u<16||v<20&&u<8;
            int pixel=a.getRGB(x,y);
            if((pixel>>>24)!=(gap?0:255)||pixel!=ref.getRGB(x,y))throw new AssertionError(name+" bei "+x+","+y);
            if(!gap&&fitting(u,v)&&(pixel!=a.getRGB(u,v)||(pixel>>16&255)<35))throw new AssertionError(name+" Ecke "+x+","+y+" "+Integer.toHexString(pixel)+" statt "+Integer.toHexString(a.getRGB(u,v)));
            boolean fixed=y<243||y>=735||x<17||x>=W-17;
            if(name.endsWith("-Lang")||name.endsWith("-Null")){
                if(x>=741&&x<=966&&y>=33&&y<=137||x>=199&&x<=658&&y>=98&&y<=148)fixed=false;
            }
            if(fixed&&pixel!=standard.getRGB(x,y))throw new AssertionError(name+" Anker "+x+","+y);
        }
    }
    static void selftest()throws Exception{
        init();
        String[] cases={"SMP","Alltag","Fortschritt","Alltag-Null","Alltag-Lang","Alltag-OhneHinweis","Alltag-11-Seite1","Alltag-11-Seite2"};
        int[] counts={20,21,18,21,21,21,22,13};
        var base=read("refs/Alltag.png");
        int total=0;
        for(int i=0;i<cases.length;i++){
            var n=cases[i];var ref=read("refs/"+n+".png");var a=compose(n);
            checkPixels(a,ref,base,n);
            total+=checkHits(n,counts[i]);
            System.out.printf("%s   OK    %d Klickflächen%n",n,counts[i]);
        }
        var actual=new BufferedImage(1920,1080,BufferedImage.TYPE_INT_RGB);
        var g=actual.createGraphics();g.setColor(Color.GREEN);g.fillRect(0,0,1920,1080);
        g.drawImage(base,420,111,null);g.dispose();
        int y=locateY(base,actual,420);
        require(y==111,"Ausrichtung");
        var c=actual.getSubimage(420,111,W,H);
        require(diff(base,c,null,4,false)==0,"Kontrollbild");
        for(int j=90;j<135;j++)for(int i=735;i>696;i--)c.setRGB(i,j,c.getRGB(i-1,j));
        int changed=diff(base,c,null,4,false);
        require(changed>0,"Verschobenes Juwel nicht erkannt");
        System.out.printf("%d Layouts, %d geprüfte Klickrechtecke, alle Bildpunkte stimmen. Testverschiebung um 1 px erkannt (%d Pixel).%n",cases.length,total,changed);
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
        String[] zones={"Rand und Goldbeschläge","Guthaben","Kopf","Schnellzugriff","Reiter","Karten","Fußleiste"};
        int[] changes=new int[zones.length];
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            int p=ref.getRGB(x,y),q=shot.getRGB(x,y);
            if((p>>>24)==0)continue;
            total++;
            int u=Math.min(x,W-1-x),v=Math.min(y,H-1-y);
            int k=u<17||v<18||fitting(u,v)?0:y<157?x>=684&&x<970?1:2:y<243?3:y<320?4:y<735?5:6;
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
        if(args.length==0){selftest();return;}
        if(args.length!=3&&args.length!=5&&args.length!=6)throw new IllegalArgumentException("java Check.java Alltag client.png diff.png [x y [Toleranz]]");
        var ref=read("refs/"+args[0]+".png");
        var shot=read(args[1]);
        require(shot.getWidth()>=W&&shot.getHeight()>=H,"Vollständiges Panel bei GUI 3 erforderlich");
        int x=args.length>=5?Integer.parseInt(args[3]):(shot.getWidth()-W)/2;
        int y=args.length>=5?Integer.parseInt(args[4]):locateY(ref,shot,x);
        int tolerance=args.length==6?Integer.parseInt(args[5]):4;
        require(tolerance>=0&&tolerance<=255,"Ungültige Toleranz");
        var part=shot.getSubimage(x,y,W,H);
        var heat=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);
        System.out.printf("Panel bei x=%d und y=%d%n",x,y);
        int changes=diff(ref,part,heat,tolerance,true);
        try(var os=Files.newOutputStream(Path.of(args[2]),StandardOpenOption.CREATE_NEW)){
            ImageIO.write(heat,"png",os);
        }
        if(changes!=0)System.exit(1);
    }
}
