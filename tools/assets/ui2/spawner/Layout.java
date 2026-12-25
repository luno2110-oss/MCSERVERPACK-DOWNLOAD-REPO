import java.awt.*;
import java.awt.image.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.zip.*;
import java.io.*;
import javax.imageio.ImageIO;

// Artwork compiler, with all public coordinates in the 360 x 288 server grid.
public class Layout {
    static final Path out=Path.of(".");
    static final int W=1080,H=864;
    static final String[] font={"TITLE","FEATURE","STRONG","REGULAR","COMPACT","SMALL","FIGURE","LABEL"};
    static final int[][] adv=new int[8][65536];
    static final int[] asc=new int[8],cell=new int[8],index=new int[65536];
    static final BufferedImage[] atlas=new BufferedImage[8];
    static final int WHITE=0xfffeff,CREAM=0xfff5dc,SOFT=0xc5cfe3,GOLD=0xffde69,GREEN=0x70ffa1;
    static final Map<String,BufferedImage> cache=new LinkedHashMap<>();
    static final Map<String,String> material=new LinkedHashMap<>();
    
    static final int AQUA=0x70eaff,RED=0xff8588, DIM=0xa7b4cb;
    static final int[] tints={0xfff5dc,0xdbe7ff,0xffdb64,0x77edff};
    static String num(long value){return String.format(Locale.GERMANY,"%,d",value);}
    static void prep()throws Exception{
        Files.createDirectories(out.resolve("layouts"));Files.createDirectories(out.resolve("refs"));
        try(var stream=Files.list(out.resolve("assets"))){
            for(var p:stream.filter(a->a.getFileName().toString().endsWith(".png")).toList()){
                cache.put(p.getFileName().toString().replace(".png",""),ImageIO.read(p.toFile()));
            }
        }
        var inv=ImageIO.read(new File("ui/Inventar.png"));
        for(var l:Files.readAllLines(Path.of("ui/Material.tsv")).stream().skip(1).toList()){
            String[] v=l.split("\t");
            material.put(v[0],v[1]);
            cache.put(v[0],inv.getSubimage(Integer.parseInt(v[2]),Integer.parseInt(v[3]),Integer.parseInt(v[4]),Integer.parseInt(v[5])));
        }
        for(int i=0;i<8;i++){atlas[i]=ImageIO.read(new File("font/type"+i+".png"));adv[i][' ']=4;}
        var lines=Files.readAllLines(Path.of("font/metrics.tsv"));
        for(String row:lines.subList(1,lines.size())){
            var f=row.split("\t");int i=List.of(font).indexOf(f[0]);int c=Integer.parseInt(f[4]);
            asc[i]=Integer.parseInt(f[1]);cell[i]=Integer.parseInt(f[2]);index[c]=Integer.parseInt(f[3]);adv[i][c]=Integer.parseInt(f[5]);
        }
        }
    static BufferedImage blank(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    static int width(int face,String text){
        int w=0;
        for(char c:text.toCharArray()){
            if(adv[face][c]==0)throw new AssertionError("Missing glyph "+c);
            w+=adv[face][c];
        }return w;
    }
    static void draw(Graphics2D g,int x,int y,int face,int rgb,String text){
        var t=atlas[face];int w=t.getWidth()/16,h=cell[face]*3;
        for(char c:text.toCharArray()){
            if(c!=' '){
                int n=index[c];var v=t.getSubimage(n%16*w,n/16*h,w,h);var dst=blank(w,h);
                for(int u=0;u<w;u++)for(int j=0;j<h;j++){
                    int p=v.getRGB(u,j),q=p&0xff000000;
                    for(int s=0;s<24;s+=8)q|=(p>>s&255)*(rgb>>s&255)/255<<s;
                    dst.setRGB(u,j,q);
                }
                g.drawImage(dst,x*3,(y-asc[face])*3,null);
            }
            x+=adv[face][c];
        }
    }
    
    record Row(String mob,String name,int q,int stack,int level,String store,double fill,String where){}
    record Offer(String mob,String name,String desc,long price,boolean ok){}
    record Stock(String icon,String name,long count){}
    record Drop(String icon,String name,boolean active){}
    record Detail(Row r,int max,String rate,String owner,String store,String xpStore,double xpFill,String premium,long upgrade,String refineTo,long refine,long value,boolean hopper){}
    static final String[] quality={"","Silber-","Gold-","Diamant-"};
    static String compactCash(long v){
        String plain=num(v)+" $";if(width(5,plain)<=74)return plain;
        java.math.BigDecimal n=java.math.BigDecimal.valueOf(v);
        return n.movePointLeft(12).setScale(1,java.math.RoundingMode.DOWN).toPlainString().replace('.',',')+" Bio. $";
    }
    static String shortValue(long v){
        int exp=v>=1000000000000L?12:v>=1000000000?9:v>=1000000?6:0;
        if(exp==0)return num(v)+" $";
        return java.math.BigDecimal.valueOf(v).movePointLeft(exp).setScale(1,java.math.RoundingMode.DOWN).stripTrailingZeros().toPlainString().replace('.',',')+
                (exp==6?" Mio. $":exp==9?" Mrd. $":" Bio. $");
    }
    static int limitPage(int i,int n,int per){return Math.max(0,Math.min(i,(n-1)/per));}
    static String ell(String str,int face,int space){
        if(width(face,str)<=space)return str;
        while(!str.isEmpty()&&width(face,str+"…")>space)str=str.substring(0,str.length()-1);
        return str.stripTrailing()+"…";
    }
    static class Scene{
        BufferedImage panel=blank(W,H);
        Graphics2D g=panel.createGraphics();
        StringBuilder layers=new StringBuilder("kind\tkey\tx\ty\tw\th\tasset_or_face\ttint\tcontent\n");
        StringBuilder hits=new StringBuilder("key\tx\ty\tw\th\taction\tlabel\n");
        ArrayList<Rectangle> zones=new ArrayList<>();
        void row(String k,String key,int x,int y,int w,int h,String ref,String tint,String text){
            if(x<0||y<0||w<=0||h<=0||x+w>360||y+h>288)throw new AssertionError("bounds "+key);
            layers.append(k+"\t"+key+"\t"+x+"\t"+y+"\t"+w+"\t"+h+"\t"+ref+"\t"+tint+"\t"+text+"\n");
        }
        void sprite(String key,String asset,int x,int y){
            var b=cache.get(asset);if(b==null)throw new AssertionError(asset);
            if(asset.equals("schliessen")||asset.startsWith("btn_")||asset.startsWith("row_")||asset.startsWith("mine_")){x-=3;y-=3;}
            g.drawImage(b,x*3,y*3,null);
            if(material.containsKey(asset))
                row("item",key,x,y,b.getWidth()/3,b.getHeight()/3,material.get(asset),"-",asset);
            else row("png",key,x,y,b.getWidth()/3,b.getHeight()/3,asset,"-","-");
        }
        void hit(String key,int x,int y,int w,int h,String action,String label){
            Rectangle rect=new Rectangle(x,y,w,h);
            if(y%9!=0||h%9!=0||!new Rectangle(360,288).contains(rect))throw new AssertionError("Hit "+key);
            for(var existing:zones)if(rect.intersects(existing))throw new AssertionError("Overlap "+key);
            zones.add(rect);hits.append(key+"\t"+x+"\t"+y+"\t"+w+"\t"+h+"\t"+action+"\t"+label+"\n");
        }
        int fitted(String str,int face,int max){
            for(int f:new int[]{face,4,5})if(width(f,str)<=max)return f;
            throw new AssertionError("too wide: "+str+" "+width(5,str)+"/"+max);
        }
        void label(String key,int x,int y,String str,int face,int color){
            draw(g,x,y,face,color,str);
            row("text",key,x,y-asc[face],width(face,str),cell[face],font[face],String.format("%06x",color),str);
        }
        void center(String key,int mid,int y,String str,int face,int max,int color){
            int f=fitted(str,face,max);
            label(key,mid-(width(f,str)-1)/2,y+(face!=f?1:0),str,f,color);
        }
        void wallet(String key,int y,String str,int color){
            int f=fitted(str,6,74);
            label(key,321-width(f,str),y+(f==6?0:1),str,f,color);
        }
        
        void left(String k,int x,int y,int max,String s,int face,int color){
            String str=ell(s,5,max);int f=fitted(str,face,max);
            label(k,x,y+(f==5?1:0),str,f,color);
        }
        void right(String k,int x,int y,int max,String s,int face,int color){
            String str=ell(s,5,max);int f=fitted(str,face,max);
            label(k,x-width(f,str),y+(f==5?1:0),str,f,color);
        }
        void mid(String k,String ref,int x,int y){
            var b=cache.get(ref);
            sprite(k,ref,x-b.getWidth()/6,y-b.getHeight()/6);
        }
        void header(String art,String title,String sub,int tint){
            sprite("base","rahmen",0,0);
            mid("header.art",art,38,27);
            String ti="titel_"+title+"_";
            sprite("title.left",ti+"0",65,10);
            sprite("title.right",ti+"1",65+cache.get(ti+"0").getWidth()/3,10);
            left("subtitle",66,36,156,sub,7,tint);
            sprite("close","schliessen",326,17);sprite("close.icon","control_close",331,21);
            hit("close",326,18,20,18,"UiDialog.close","Schließen");
        }
        void meter(String key,int x,int y,int w,double amount,boolean xp){
            sprite(key,"rail_"+w,x,y);
            int c=xp?0x82e04a:amount>=.999?0xffae20:0x22bbff;
            int n=(int)Math.round(Math.max(0,Math.min(1,amount))*(w-2));
            if(amount>0)n=Math.max(1,n);if(amount>=.999)n=w-2;
            int sx=x+1;
            for(int bit=128;bit>=1;bit/=2)if((n&bit)!=0){
                sprite(key+"."+bit,"fill_"+Integer.toHexString(c)+"_"+bit,sx,y+1);
                sx+=bit;
            }
        }
        void btn(String k,int x,int y,int w,int h,String kind,String icon,String text,int color,String action,String tip){
            int bh=h==36?28:23;int cy=y+h/2+(h==36&&y==243?1:0);
            sprite(k,"btn_"+w+"_"+bh+"_"+kind,x,cy-bh/2);
            int aw=icon.isEmpty()?0:cache.get(icon).getWidth()/3+3;
            int max=w-aw-10;
            String value=ell(text,5,max);
            int f=fitted(value,2,max);
            int start=x+(w-aw-width(f,value)+1)/2;
            if(aw>0)mid(k+".icon",icon,start+(aw-3)/2,cy);
            label(k+".text",start+aw,cy-(f==5?2:3),value,f,color);
            if(action!=null)hit(k,x,y,w,h,action,tip);
        }
        void pager(int mid,int y,int h,int page,int size,int per){
            if(size<=per)return;
            int pages=(size+per-1)/per;
            center("page",mid,y+h/2-3,"Seite "+(page+1)+" / "+pages,3,68,SOFT);
            for(int a:new int[]{-1,1}){
                if(page+a>=pages||page+a<0)continue;
                int x=mid+44*a-10;String k=a<0?"prev":"next";
                sprite(k,"btn_20_16_dark",x,y+h/2-8);
                mid(k+".icon",a<0?"control_prev":"control_next",x+10,y+h/2);
                hit(k,x,y,20,h,"paging["+(page+a)+"]",a<0?"Vorherige Seite":"Nächste Seite");
            }
        }
        void empty(int y,String s,String t){
            sprite("empty","mine_90",9,y);
            center("empty.head",180,y+29,s,1,266,CREAM);
            center("empty.copy",180,y+50,t,3,278,WHITE);
        }
        void spawnerBar(String k,int x,int y,double ratio){
            double f=Math.max(0,Math.min(1,ratio));
            sprite(k,"track",x,y);
            if(!(f>0))return;
            int len=f==1?108:Math.max(1,Math.min(107,(int)Math.round(f*108))),at=x+2;
            for(int bit=64;bit>0;bit>>=1)if((len&bit)!=0){
                sprite(k+"."+bit,"load_"+(f==1?1:0)+"_"+bit,at,y+2);
                at+=bit;
            }
            int percent=f==1?100:Math.min(99,(int)Math.round(100*f));
            String str=percent+"%";
            if(f>.8)sprite(k+".shadow", "pct_shade",x+85,y+1);
            right(k+".pct",x+108,y+1,23,str,5,WHITE);
        }
        void navOverview(int page,int size){
            int pages=Math.max(1,(size+5)/6);
            sprite("nav","btn_pager",142,190);
            center("page",180,194,"Seite "+(page+1)+" / "+pages,2,70,SOFT);
            for(int a:new int[]{-1,1}){
                boolean live=page+a>=0&&page+a<pages;
                int x=167+a*60;String id=a<0?"prev":"next";
                sprite(id,live?"btn_arrow":"btn_stop",x,190);
                mid(id+".icon",a<0?(live?"control_prev":"control_prev_off"):(live?"control_next":"control_next_off"),x+13,197);
                if(live)hit(id,x,189,26,18,"paging["+(page+a)+"]",a<0?"Vorherige Seite":"Nächste Seite");
            }
        }
        void overview(List<Row> rows,int stacks,long value,String slots,int p){
            header("cage_header","liste","Drops und Erfahrung landen im Spawner",SOFT);
            mid("amount.icon","cage_count",238,19);
            left("amount",248,15,73,num(stacks)+" Spawner",2,CREAM);
            mid("storage.icon","menu_gold",238,35);
            String cash=shortValue(value);
            int face=fitted("Lager: "+cash,2,73);
            label("storage.label",248,31,"Lager:",face,SOFT);
            right("value",321,31,73-width(face,"Lager: "),cash,face,GOLD);
            sprite("inset","row_tray",8,52);
            int page=limitPage(p,rows.size(),6),first=6*page;
            for(int j=0;j<6&&first+j<rows.size();j++){
                var r=rows.get(first+j);
                int x=13+j%2*169,y=54+45*(j/2);String key="row."+j;
                sprite(key,"row_box",x,y+2);
                mid(key+".mob","cage_"+r.q+"_"+r.mob,x+23,y+22);
                String title=quality[r.q]+r.name;
                String count=r.stack>1?" ×"+r.stack:"";
                left(key+".name",x+46,y+6,113,ell(title,5,113-width(5,count))+count,7,CREAM);
                left(key+".level",x+46,y+19,43,"Stufe "+r.level,3,SOFT);
                right(key+".store",x+158,y+19,68,r.store,2,GOLD);
                spawnerBar(key+".bar",x+46,y+30,r.fill);
                hit(key,x,y,165,45,"rows["+(first+j)+"].open",title+"-Spawner ×"+r.stack+" · "+r.where+" · "+r.store+" · "+slots);
            }
            if(rows.isEmpty())empty(76,"Noch keine Spawner","Hol dir im Spawner-Shop deinen ersten Spawner.");
            navOverview(page,rows.size());
            String sale="Alle verkaufen";
            int sx=180-(21+5+width(7,sale))/2;
            sprite("sellAll","btn_342_28_amber",9,211);
            sprite("sellAll.icon","control_cashbag",sx,215);
            label("sellAll.text",sx+26,221,sale,7,CREAM);
            hit("sellAll",9,207,342,36,"sellAll","Inhalt aller Lager verkaufen · "+num(value)+" $");
            btn("back",9,243,111,36,"dark","control_return","Menü",CREAM,"back","Zurück zum Menü");
            btn("upgradeAll",125,243,111,36,"dark","control_smith","Alle aufwerten",CREAM,"upgradeAll","Alle Spawner aufwerten · "+slots);
            btn("shop",240,243,111,36,"amber","control_market","Spawner-Shop",CREAM,"shop","Spawner-Shop öffnen · "+slots);
        }
        String shortDrops(String full){
            if(width(4,full)<=117)return full;
            String v=full.replace("Rohes Kaninchen, Kaninchenfell, Hasenpfote","Fleisch, Fell, Hasenpfote")
                .replace("Rohes Rindfleisch","Rind").replace("Rohes Hammelfleisch","Hammel").replace("Weiße Wolle","Wolle")
                .replace("Verrottetes Fleisch","Fleisch").replace("Eisenbarren","Eisen").replace("Kupferbarren","Kupfer")
                .replace("Nautilusschale","Schale").replace("Redstone-Staub","Redstone").replace("Glowstonestaub","Glowstone")
                .replace("Goldklumpen, Goldbarren","Nugget, Goldbarren").replace("Prismarinscherbe, Roher Kabeljau, Prismarinkristalle","Scherbe, Fisch, Kristalle")
                .replace("Witherskelettschädel","Witherschädel");
            return v;
        }
        void shop(List<Offer> offers,long coins,int p){
            header("shop","shop","Kaufen · Setzen · Stapeln · Einsammeln",SOFT);
            sprite("currency.coins","gold",229,11);wallet("coins",16,compactCash(coins),GOLD);
            right("money.label",321,34,87,"Dein Guthaben",3,SOFT);
            int page=limitPage(p,offers.size(),8),first=page*8;
            for(int j=0;j<8&&first+j<offers.size();j++){
                var o=offers.get(first+j);
                int x=9+173*(j%2),y=54+45*(j/2);String k="offer."+j;
                sprite(k,"row_0",x,y+2);
                mid(k+".mob","cage_0_"+o.mob,x+23,y+22);
                left(k+".name",x+46,y+6,117,width(5,o.name+"-Spawner")<=117?o.name+"-Spawner":o.name,7,CREAM);
                left(k+".desc",x+46,y+17,117,shortDrops(o.desc),4,SOFT);
                left(k+".price",x+46,y+29,66,num(o.price)+" $",6,o.ok?GOLD:RED);
                sprite(k+".button","btn_45_13_"+(o.ok?"gold":"off"),x+117,y+26);
                if(o.ok){
                    center(k+".label",x+139,y+29,"Kaufen",2,41,GOLD);
                    hit(k,x,y,169,45,"offers["+(first+j)+"].buy","1 "+o.name+"-Spawner kaufen · "+num(o.price)+" $ · "+o.desc);
                }else mid(k+".lock","control_lock",x+139,y+32);
            }
            if(offers.isEmpty())empty(99,"Keine Angebote","Aktuell sind keine Spawner im Angebot.");
            btn("back",9,252,111,27,"dark","control_prev","Meine Spawner",WHITE,"back","Zurück zu deinen Spawnern");
            pager(235,252,27,page,offers.size(),8);
        }

        void detail(Detail d,List<Stock> stock){
            if(stock.size()>9)throw new IllegalArgumentException("Nine stock slots in SpawnerScreen.View");
            Row r=d.r;
            String stats=" ×"+r.stack+" · Stufe "+r.level+"/"+d.max;
            String name=quality[r.q]+r.name;
            if(width(5,name+"-Spawner"+stats)<=156)name+="-Spawner";
            header("cage_"+r.q+"_"+r.mob,"lager",ell(name,5,156-width(5,stats))+stats,tints[r.q]);
            right("owner",321,16,90,width(5,d.owner)>90?d.owner.replaceFirst("^(Gehört |gehört )",""):d.owner,2,CREAM);
            right("rate",321,34,90,d.rate,3,AQUA);
            sprite("status","mine_51",9,55);
            left("capacity.label",20,62,54,"Lager",2,AQUA);
            right("capacity.value",246,62,172,d.store,3,r.fill>=.999?RED:WHITE);
            meter("capacity.fill",20,73,225,r.fill,false);
            left("xp.label",20,83,56,"Erfahrung",2,GREEN);
            right("xp.value",246,83,168,d.xpStore,3,WHITE);
            meter("xp.fill",20,94,225,d.xpFill,true);
            center("premium",180,111,ell(d.premium,5,333),3,333,SOFT);
            boolean dense=stock.size()>6;
            int cols=stock.size()>4?3:2, cw=cols==2?169:111, step=dense?18:27;
            int off=stock.size()<=cols?135:126;
            for(int j=0;j<stock.size();j++){
                var a=stock.get(j); String k="stock."+j;
                int x=9+j%cols*(cols==2?173:115), y=off+j/cols*step;
                int bh=dense?15:24;
                sprite(k,"btn_"+cw+"_"+bh+"_dark",x,y+1);
                mid(k+".icon",(dense?"small_":"item_")+a.icon,x+13,y+step/2);
                String qty=num(a.count);
                int f=fitted(qty,2,cols==2?68:47);
                left(k+".name",x+25,y+step/2-3,cw-34-width(f,qty),a.name,3,CREAM);
                right(k+".qty",x+cw-6,y+step/2-3,cols==2?68:47,qty,f,GOLD);
                hit(k,x,y,cw,step,"stock["+j+"].take",a.name+" ins Inventar nehmen");
            }
            if(stock.isEmpty()){
                center("empty",180,142,"Noch keine Drops",1,300,CREAM);
                center("hint",180,160,"Neue Drops landen hier im Lager.",3,300,SOFT);
            }
            btn("collect",9,189,111,27,"green","control_take","Einsammeln",WHITE,"collect","Abholbare Items einsammeln");
            btn("sell",125,189,111,27,"gold","",d.value>0?"Verkaufen "+num(d.value)+" $":"Verkaufen",GOLD,"sell","Lager verkaufen · "+num(d.value)+" $");
            btn("xp",240,189,111,27,"dark","control_elixir","Erfahrung",GREEN,"xp","Erfahrung einsammeln");
            btn("upgrade",9,216,169,27,d.upgrade>=0?"gold":"off",d.upgrade>=0?"control_level":"",d.upgrade>=0?"Upgrade · "+num(d.upgrade)+" $":"Höchste Stufe",d.upgrade>=0?GOLD:DIM,d.upgrade>=0?"doUpgrade":null,"Stufe erhöhen · "+num(d.upgrade)+" $");
            btn("refine",182,216,169,27,d.refineTo!=null?"violet":"off",d.refineTo!=null?"control_facet":"",d.refineTo==null?"Beste Qualität":"Veredeln · "+d.refineTo+" · "+num(d.refine),d.refineTo==null?DIM:WHITE,d.refineTo==null?null:"doRefine","Stapel veredeln · "+num(d.refine)+" Juwelen");
            btn("all",9,252,111,27,"dark","control_prev","Alle Spawner",WHITE,"all","Zurück zu allen deinen Spawnern");
            btn("filter",125,252,111,27,"dark","control_sieve","Drop-Filter",WHITE,"filter","Drops an- und ausschalten");
            btn("hopper",240,252,111,27,d.hopper?"green":"dark","","Trichter: "+(d.hopper?"an":"aus"),d.hopper?GREEN:SOFT,"toggleHopper","Trichter unter dem Spawner umschalten");
        }
        void filter(String mob,String name,int q,List<Drop> drops,boolean hopper){
            header("filtergross","filter",quality[q]+name+"-Spawner",tints[q]);
            right("count",321,16,87,drops.stream().filter(Drop::active).count()+" / "+drops.size()+" aktiv",2,GREEN);
            right("hopper",321,34,87,"Trichter: "+(hopper?"an":"aus"),3,hopper?AQUA:SOFT);
            if(drops.isEmpty())empty(96,"Nur Erfahrung","Bei diesem Spawner gibt es keine Drops zu filtern.");
            else{
                int rows=(drops.size()+1)/2;
                if(rows>5)throw new IllegalArgumentException("Additional filter rows need paging");
                boolean dense=rows>=4;
                int step=dense?27:36;
                int sh=rows<=2?90:dense?51:63;
                int y0=rows==5?108:rows==4?126:rows==3?126:162;
                int start=rows<3?59:55;
                sprite("banner","mine_"+sh,9,start);
                int tx=sh==51?126:180;
                center("filter.h",tx,start+sh/2-13,"Welche Drops behalten?",1,213,CREAM);
                center("filter.s",tx,start+sh/2+6,"Nur aktive Drops landen im Lager.",3,218,WHITE);
                for(int j=0;j<drops.size();j++){
                    var a=drops.get(j);int x=9+173*(j%2),y=y0+j/2*step;
                    String k="drop."+j;
                    sprite(k,"btn_169_"+(dense?"24":"32")+"_dark",x,y+(dense?1:2));
                    mid(k+".icon",(dense?"item_":"loot_")+a.icon,x+21,y+step/2);
                    left(k+".name",x+37,y+step/2-3,86,a.name,2,a.active?CREAM:SOFT);
                    sprite(k+".toggle","btn_34_14_"+(a.active?"green":"off"),x+126,y+step/2-7);
                    center(k+".state",x+143,y+step/2-3,a.active?"An":"Aus",2,30,a.active?GREEN:RED);
                    hit(k,x,y,169,step,"items["+j+"].toggle",a.name+(a.active?" ausschalten":" einschalten"));
                }
            }
            btn("back",9,252,111,27,"dark","control_prev","Zum Lager",WHITE,"back","Zurück zum Spawner");
            mid("hint.icon","hopper",147,265);
            left("hint",163,262,182,"Trichter im Lager umschalten",3,SOFT);
        }
        void save(String name)throws Exception{
            g.dispose();
            Files.writeString(out.resolve("layouts/"+name+".tsv"),layers);
            Files.writeString(out.resolve("layouts/"+name+"-hits.tsv"),hits);
            ImageIO.write(panel,"png",out.resolve("refs/"+name+".png").toFile());
            System.out.println(name+" "+zones.size()+" Aktionen");
        }
    }

    // Isolated fixture data only. Bind to the actual views in SpawnerScreen.
    static List<Offer> shopData(long balance){
        var list=new ArrayList<Offer>();
        list.add(new Offer("chicken","Huhn","Rohes Hühnchen, Feder",6000,balance>=6000));
        list.add(new Offer("pig","Schwein","Rohes Schweinefleisch",8000,balance>=8000));
        list.add(new Offer("sheep","Schaf","Rohes Hammelfleisch, Weiße Wolle",8000,balance>=8000));
        list.add(new Offer("squid","Tintenfisch","Tintenbeutel",8000,balance>=8000));
        list.add(new Offer("cow","Kuh","Rohes Rindfleisch, Leder",9000,balance>=9000));
        list.add(new Offer("rabbit","Kaninchen","Rohes Kaninchen, Kaninchenfell, Hasenpfote",10000,balance>=10000));
        list.add(new Offer("cave_spider","Höhlenspinne","Faden, Spinnenauge",12000,balance>=12000));
        list.add(new Offer("mooshroom","Pilzkuh","Rohes Rindfleisch, Leder, Roter Pilz",15000,balance>=15000));
        list.add(new Offer("zombie","Zombie","Verrottetes Fleisch, Eisenbarren, Karotte",15000,balance>=15000));
        list.add(new Offer("husk","Wüstenzombie","Verrottetes Fleisch, Eisenbarren, Sand",15000,balance>=15000));
        list.add(new Offer("skeleton","Skelett","Knochen, Pfeil",15000,balance>=15000));
        list.add(new Offer("spider","Spinne","Faden, Spinnenauge",15000,balance>=15000));
        list.add(new Offer("drowned","Ertrunkener","Verrottetes Fleisch, Kupferbarren, Nautilusschale",18000,balance>=18000));
        list.add(new Offer("stray","Eiswanderer","Knochen, Pfeil, Schneeball",18000,balance>=18000));
        list.add(new Offer("glow_squid","Leuchttintenfisch","Leuchttintenbeutel",20000,balance>=20000));
        list.add(new Offer("creeper","Creeper","Schwarzpulver",25000,balance>=25000));
        list.add(new Offer("slime","Schleim","Schleimball",30000,balance>=30000));
        list.add(new Offer("magma_cube","Magmawürfel","Magmacreme",40000,balance>=40000));
        list.add(new Offer("witch","Hexe","Redstone-Staub, Glowstonestaub, Zucker",50000,balance>=50000));
        list.add(new Offer("zombified_piglin","Zombifizierter Piglin","Verrottetes Fleisch, Goldklumpen, Goldbarren",50000,balance>=50000));
        list.add(new Offer("blaze","Lohe","Lohenrute",60000,balance>=60000));
        list.add(new Offer("enderman","Enderman","Enderperle",80000,balance>=80000));
        list.add(new Offer("guardian","Wächter","Prismarinscherbe, Roher Kabeljau, Prismarinkristalle",100000,balance>=100000));
        list.add(new Offer("wither_skeleton","Witherskelett","Kohle, Knochen, Witherskelettschädel",150000,balance>=150000));
        list.add(new Offer("iron_golem","Eisengolem","Eisenbarren, Mohn",250000,balance>=250000));
        return list;
    }
    static final List<Stock> zombie=List.of(new Stock("rotten_flesh","Verrottetes Fleisch",8130),new Stock("iron_ingot","Eisenbarren",198),
        new Stock("carrot","Karotte",72),new Stock("potato","Kartoffel",50));
    static Row row(String mob,String name,int q,int stack,int level,int amount,int max){
        return new Row(mob,name,q,stack,level,num(amount)+" Items",amount/(double)max,"Oberwelt");
    }
    static List<Row> mine=List.of(
        row("zombie","Zombie",0,16,7,8450,12288),row("iron_golem","Eisengolem",3,64,10,49848,307200),
        row("blaze","Lohe",2,32,8,56300,65536),row("skeleton","Skelett",1,8,6,4360,7680),
        row("witch","Hexe",0,4,5,205,2048),row("slime","Schleim",0,12,4,4608,4608),
        row("cow","Kuh",0,1,1,0,128));
    static Detail sampleDetail(boolean hopper){
        return new Detail(mine.get(0),10,"165,1 Mobs/Min","Gehört JustKuby","8.450 / 12.288 Items","13.045 / 36.864",13045./36864,
        "Der Spawner läuft, wenn jemand in der Nähe ist.",150000,"Silber",200,26480,hopper);
    }
    static List<Drop> filterData(int mask){
        List<Drop> list=new ArrayList<>();
        for(int i=0;i<zombie.size();i++){var s=zombie.get(i);list.add(new Drop(s.icon,s.name,(mask&(1<<i))!=0));}
        return list;
    }
    public static void main(String[] args)throws Exception{
        prep();Scene s;
        for(int j=0;j<2;j++){
            s=new Scene();s.overview(mine,137,2438000,"Plätze 4/7 · veredelt 3/3",j);
            s.save(j==0?"Uebersicht":"Uebersicht-Ende");
        }
        List<Row> golems=new ArrayList<>();
        for(int i=0;i<42;i++){
            boolean diamond=i==1||i==5;
            golems.add(row("iron_golem","Eisengolem",diamond?3:0,diamond?1:i<6?64:i==41?47:42,10,i==1?49848:i==5?49931:0,307200));
        }
        s=new Scene();s.overview(golems,golems.stream().mapToInt(Row::stack).sum(),2438000,"Plätze 42/42 · veredelt 2/3",0);s.save("Golemvergleich");
        s=new Scene();s.overview(List.of(),0,0,"Plätze 0/7 · veredelt 0/3",0);s.save("Uebersicht-Leer");
        for(int i=0;i<4;i++){s=new Scene();s.shop(shopData(12480),12480,i);s.save(i==0?"Shop":"Shop-"+(i+1));}
        s=new Scene();s.shop(shopData(1987906976),1987906976,0);s.save("Shop-Reich");
        s=new Scene();s.shop(shopData(0),0,0);s.save("Shop-Null");
        s=new Scene();s.shop(List.of(),0,0);s.save("Shop-Leer");
        s=new Scene();s.detail(sampleDetail(true),zombie);s.save("Details");
        s=new Scene();s.detail(sampleDetail(false),zombie);s.save("Details-Aus");
        s=new Scene();s.detail(new Detail(mine.get(6),10,"6 Mobs/Min","Ohne Besitzer","0 / 128 Items","0 / 384",0,
            "Der Spawner läuft, wenn jemand in der Nähe ist.",900,"Silber",200,0,false),List.of());s.save("Details-Leer");
        var extreme=new Detail(row("zombie","Zombie",3,64,10,307200,307200),10,"2.396,2 Mobs/Min","Gehört WWWWWWWWWWWWWWWW",
            "307.200 / 307.200 Items · 9.999.999 $","Geht direkt an den Besitzer (online)",1,
            "×3 Ertrag · Lager ×3 · läuft immer · Lager voll: verkauft, zahlt direkt aus",-1,null,-1,999999999,true);
        s=new Scene();s.detail(extreme,Collections.nCopies(9,new Stock("rotten_flesh","W".repeat(40),999999999)));s.save("Details-Max");
        s=new Scene();s.filter("zombie","Zombie",0,filterData(7),true);s.save("Filter");
        s=new Scene();s.filter("silverfish","Silberfischchen",0,List.of(),false);s.save("Filter-Leer");
        s=new Scene();s.filter("zombie","Zombie",2,Collections.nCopies(9,new Drop("iron_ingot","W".repeat(40),false)),false);s.save("Filter-Max");
        s=new Scene();s.filter("zombie","Zombie",0,filterData(8),false);s.save("Filter-Invers");
        if(limitPage(3,6,6)!=0||limitPage(4,7,6)!=1||limitPage(0,0,8)!=0||limitPage(3,8,8)!=0||limitPage(4,9,8)!=1)throw new AssertionError();
    }
}
