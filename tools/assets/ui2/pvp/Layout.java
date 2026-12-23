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
    
    static String compactCash(long v){
        String plain=num(v)+" $";if(width(5,plain)<=74)return plain;
        java.math.BigDecimal n=java.math.BigDecimal.valueOf(v);
        return n.movePointLeft(12).setScale(1,java.math.RoundingMode.DOWN).toPlainString().replace('.',',')+" Bio. $";
    }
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
            row("png",key,x,y,b.getWidth()/3,b.getHeight()/3,asset,"-","-");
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
            sprite("base",art.equals("turnier")?"rahmen":"rahmen_ohne_linie",0,0);
            mid("header.art",art,38,27);
            String ti="titel_"+title+"_";
            sprite("title.left",ti+"0",65,10);
            sprite("title.right",ti+"1",65+cache.get(ti+"0").getWidth()/3,10);
            left("subtitle",66,36,156,sub,7,tint);
            sprite("close","schliessen",326,17);sprite("close.icon","ui_schliessen",331,21);
            hit("close",326,18,20,18,"UiDialog.close","Schließen");
        }
        void meter(String key,int x,int y,int w,double amount,boolean xp){
            sprite(key,"rail_"+w,x,y);
            int c=0x22bbff;
            int n=(int)Math.round(Math.max(0,Math.min(1,amount))*(w-2));
            if(amount>0)n=Math.max(1,n);if(amount>=.999)n=w-2;
            int sx=x+1;
            for(int bit=128;bit>=1;bit/=2)if((n&bit)!=0){
                sprite(key+"."+bit,"fill_"+Integer.toHexString(c)+"_"+bit,sx,y+1);
                sx+=bit;
            }
        }
        void pager(int mid,int y,int h,int page,int size,int per){
            if(size<=per)return;
            int pages=(size+per-1)/per;
            center("page",mid,y+h/2-3,"Seite "+(page+1)+" / "+pages,3,68,SOFT);
            for(int a:new int[]{-1,1}){
                if(page+a>=pages||page+a<0)continue;
                int x=mid+44*a-10;String k=a<0?"prev":"next";
                sprite(k,"btn_20_16_dark",x,y+h/2-8);
                mid(k+".icon",a<0?"links":"rechts",x+10,y+h/2);
                hit(k,x,y,20,h,"paging["+(page+a)+"]",a<0?"Vorherige Seite":"Nächste Seite");
            }
        }
        void head(String key,String sub,long cash,long jewels){
            header(key,key,sub,SOFT);
            sprite("currency.coins","gold",229,11);wallet("coins",16,num(cash),GOLD);
            sprite("currency.jewels","juwelen",232,30);wallet("jewels",34,num(jewels),GREEN);
        }
        void scene(int id){
            for(int i=0;i<3;i++)sprite("banner."+i,"banner_"+id+"_"+i,6+i*116,51);
        }
        void action(String k,int x,int y,int w,int h,String type,String text,int color,String cmd){
            int bh=w==76?21:h==18?17:22;
            sprite(k,"btn_"+w+"_"+bh+"_"+type,x,y+(h-bh)/2);
            center(k+".label",x+w/2,y+h/2-4,text,2,w-8,color);
            if(cmd!=null)hit(k,x,y,w,h,cmd,text);
        }
        void saveTables(String name)throws Exception{
            g.dispose();
            Files.writeString(out.resolve("layouts/"+name+".tsv"),layers);
            Files.writeString(out.resolve("layouts/"+name+"-hits.tsv"),hits);
        }
        void save(String name)throws Exception{
            saveTables(name);
            ImageIO.write(panel,"png",out.resolve("refs/"+name+".png").toFile());
            System.out.println(name+" "+zones.size()+" Aktionen");
        }
    }


    static final String[] names={"SkyLevi","VioletFox","Mika_07","Knightfall","Lunaria","FuchsBau","Frosty","GreenByte","Kuro","IceNova","Explorer","Mochi","Blaze","HoneyBear","Elara","PixelBot","SilverMoon","Jay","Basti","Dusk","Mint","Toto","Kilian","Aria","Sam"};
    static final String[] league={"Bronze","Silber","Gold","Platin","Diamant","Champion"};
    static final int[] limit={0,100,300,700,1300,1800}, coins={0,1000,2500,5000,10000,20000},gems={0,0,5,15,40,60},tone={0xffac74,0xe3edff,0xffdb58,0x68ffcf,0x60e6ff,0xee93ff};
    static void duels(String file,int n,int page,String pending,boolean stress)throws Exception{
        var v=new Scene();v.head("duelle","Eins gegen eins",stress?123456789012L:1987906976L,stress?1234567:912);v.scene(0);
        if(pending==null){
            v.center("hero.title",180,64,"Wähle deinen Gegner",1,196,CREAM);
            v.center("hero.sub",180,81,"Klick für ein Duell ohne Einsatz",3,192,WHITE);
        }else{
            v.center("hero.title",180,60,pending+" fordert dich heraus!",2,221,WHITE);
            v.action("accept",131,72,98,18,"green","Annehmen",WHITE,"accept");
        }
        v.left("online",11,104,121,"Spieler online · "+n,2,AQUA);
        v.right("cmd",349,104,207,"Mit Einsatz · /duell Spieler Betrag",4,SOFT);
        for(int i=0;i<15&&page*15+i<n;i++){
            int j=i+page*15,x=9+i%3*115,y=117+i/3*27;
            boolean busy=j%5==3;String k="fighter."+j,who=stress?"WWWWWWWWWWWWWWWW":names[j%names.length];
            v.sprite(k,busy?"row_busy":"row_free",x,y+1);
            v.mid(k+".head","kopf"+j%16,x+14,y+13);
            v.left(k+".name",x+28,y+5,80,who,2,busy?SOFT:WHITE);
            v.left(k+".status",x+28,y+15,80,busy?"Im Duell":"Herausfordern",4,busy?RED:GREEN);
            if(!busy)v.hit(k,x,y,112,27,"challenge["+j+"]",who+" ohne Einsatz herausfordern");
        }
        if(n==0){v.mid("empty.icon","duelle",180,159);v.center("empty",180,189,"Gerade ist niemand sonst online.",2,307,WHITE);}
        v.pager(180,252,27,page,n,15);
        if(n<=15)v.center("single",180,261,"Duell ohne Einsatz",3,225,SOFT);
        v.save(file);
    }
    static void cup(String file,int n,int page,String state,boolean joined,boolean admin,boolean stress)throws Exception{
        var v=new Scene();v.head("turnier","K.-o.-Turnier · SMP",1987906976L,912);v.scene(1);
        boolean reg=state.equals("Anmeldung offen");
        v.center("state",180,61,state,1,199,reg?GREEN:n==0?SOFT:GOLD);
        v.center("reward",180,80,"Siegerpreis · "+num(stress?9876543210L:5000)+" $",1,200,GOLD);
        v.center("win",180,98,"+50 Trophäen je Sieg",2,194,WHITE);
        v.left("entrants",11,126,150,"Teilnehmer · "+n,2,CREAM);
        if(reg)v.action("toggle",252,117,98,27,joined?"red":"green",joined?"Abmelden":"Jetzt anmelden",WHITE,joined?"leave":"join");
        if(admin)v.action("admin",150,117,98,27,"violet","Verwaltung",WHITE,"admin");
        for(int i=0;i<12&&i+12*page<n;i++){
            int x=9+i%3*115,y=145+i/3*26,j=i+12*page;String key="entrant."+j;
            v.sprite(key,"row_player",x,y);
            v.mid(key+".head","klein"+(j%16),x+13,y+10);
            v.left(key+".name",x+26,y+7,81,stress?"WWWWWWWWWWWWWWWW":j==16&&joined?"JustKuby":names[j%names.length],2,WHITE);
        }
        if(n==0){
            v.mid("empty.icon","turnier",180,185);
            v.center("empty",180,212,reg?"Noch niemand angemeldet.":"Aktuell findet kein Turnier statt.",2,280,SOFT);
        }
        v.pager(180,252,27,page,n,12);
        if(n<=12)v.center("info",180,261,"Wer verliert, scheidet aus.",3,301,SOFT);
        v.save(file);
    }

    static final int[] demos={43,200,510,965,1580,1950};
    static final String[] tabs={"Mein Rang","Belohnungen","Rangliste"};
    static void mosaic(Scene v,String key,int x,int y,int ny){
        for(int i=0;i<3;i++)for(int j=0;j<ny;j++){
            String ref=key+"_"+i+"_"+j;
            v.sprite(ref,ref,x+116*i,y+j*102);
        }
    }
    static Scene top(int t,int points,boolean taken,int active,int kills,int deaths){
        var v=new Scene();
        v.head("trophaeen","Kills "+num(kills)+" · Tode "+num(deaths),1987906976L+(taken?coins[t]:0),912+(taken?gems[t]:0));
        for(int i=0;i<3;i++){
            int x=9+i*115;
            String k="tab"+i;
            v.sprite(k,i==active?"btn_tab":"btn_idle",x,54);
            v.center(k+".text",x+56,59,tabs[i],2,102,active==i?GOLD:WHITE);
            if(i!=active)v.hit(k,x,54,112,18,"tab["+i+"]",tabs[i]);
        }
        return v;
    }
    static void rank(Scene v,int t,int p){
        mosaic(v,"halle",6,74,2);
        for(int i=0;i<2;i++)v.sprite("hero."+i,"rang"+t+"_"+i,115+i*65,79);
        v.center("tier",180,170,league[t].toUpperCase(Locale.ROOT),0,146,tone[t]);
        String text=num(p)+" Trophäen";
        int f=v.fitted(text,1,160),a=180-(width(f,text)+17)/2;
        v.mid("cup","tinyCup",a+6,198);
        v.label("amount",a+17,193,text,f,WHITE);
        for(int i:new int[]{t-1,t+1})if(i>=0&&i<6){
            int x=i<t?85:275;String k="side"+i;
            v.mid(k,"nachbar"+i,x,135);
            v.center(k+".name",x,161,league[i],2,72,tone[i]);
            v.center(k+".min",x,174,"ab "+num(limit[i]),3,72,SOFT);
            v.hit(k,x-34,108,68,81,"inspect["+i+"]","Belohnung für "+league[i]+" ansehen");
        }
        if(t<5){
            int x=74,y=220;
            v.sprite("bar.left","rail0",x,y);v.sprite("bar.right","rail1",180,y);
            int n=(int)Math.round(210*(p-limit[t])/(double)(limit[t+1]-limit[t]));
            n=Math.min(209,Math.max(p==limit[t]?0:1,n));int sx=x+1;
            for(int bit=128;bit>=1;bit/=2)if((n&bit)!=0){v.sprite("fill."+bit,"fill_22bbff_"+bit,sx,y+1);sx+=bit;}
            if(n>0)v.mid("shine","licht",sx,224);
            v.right("floor",68,220,43,num(limit[t]),6,SOFT);
            v.left("ceil",292,220,43,num(limit[t+1]),6,SOFT);
            v.center("next",180,243,"Noch "+num(limit[t+1]-p)+" Trophäen bis "+league[t+1],2,294,CREAM);
        }else v.center("max",180,235,"Höchster Rang erreicht!",1,280,GOLD);
    }
    static void rewards(Scene v,int t,int p,boolean taken,int sel){
        for(int i=0;i<6;i++){
            int x=10+i*57,y=i==sel?79:84;
            String k="class"+i;
            boolean got=i<t||i==t&&taken;
            v.sprite(k,"row_klasse"+i+"_"+(i==sel?1:0),x,y);
            v.center(k+".name",x+27,y+8,league[i],2,50,tone[i]);
            v.mid(k+".crest","liga"+i,x+27,y+41);
            v.center(k+".threshold",x+27,y+64,"ab "+num(limit[i]),4,50,WHITE);
            v.center(k+".state",x+27,y+77,i==t?"Dein Rang":got?"Abgeholt":"Gesperrt",5,49,i==t?GOLD:got?GREEN:DIM);
            if(i!=sel)v.hit(k,x,81,54,90,"inspect["+i+"]",league[i]+" ansehen");
        }
        mosaic(v,"box",6,185,1);
        v.mid("crest","nachbar"+sel,46,231);
        v.left("rewardName",85,204,119,league[sel],1,tone[sel]);
        v.left("rewardLimit",85,221,122,"Ab "+num(limit[sel])+" Trophäen",3,SOFT);
        v.mid("prize.gold","gold",94,247);v.left("prize.value",108,243,62,num(coins[sel])+" $",2,GOLD);
        if(gems[sel]>0){
            v.mid("prize.gem","juwelen",172,247);v.left("prize.gems",184,243,29,num(gems[sel]),2,GREEN);
        }
        boolean got=sel<t||sel==t&&taken,free=sel==t&&!taken;
        String label=got?"Abgeholt":free?"Abholen":"Gesperrt";
        v.center("detail",287,211,got?"Schon erhalten":free?"Bereit für dich":"Noch "+num(limit[sel]-p)+" Trophäen",4,110,got?GREEN:free?GOLD:SOFT);
        v.sprite("claim",free?"btn_claim":"btn_block",239,231);
        v.center("claim.text",287,239,label,2,91,free?GOLD:got?GREEN:DIM);
        if(free)v.hit("claim",239,225,96,36,"claim["+sel+"]",league[sel]+" abholen");
    }
    record Player(String name,int points,boolean me){}
    static List<Player> leaders(int p,int mode){
        var list=new ArrayList<Player>();
        int[] values={2880,2540,2325,2120,1880,1530,1255,1100,900,740};
        for(int i=0;i<(mode==1?0:mode==2?1:10);i++)
            list.add(new Player(mode==3?"WWWWWWWWWWWWWWWW":names[i],mode==3?Integer.MAX_VALUE-i:values[i],false));
        if(mode!=1)list.add(new Player("JustKuby",p,true));
        list.sort(Comparator.comparingInt(Player::points).reversed());
        return list;
    }
    static void leaderboard(Scene v,int p,int mode){
        mosaic(v,"podest",6,73,2);
        var list=leaders(p,mode);
        int[] pos={180,96,264};
        for(int i=0;i<3;i++){
            Player player=i<list.size()?list.get(i):null;
            int x=pos[i],y=i==0?173:177;
            String k="top"+i, n=player==null?"Noch frei":player.name();
            v.mid(k+".number","platz"+(i+1),x,i==0?165:171);
            v.mid(k+".plate","schild"+(i+1),x,y+(i==0?12:10));
            int w=i==0?60:53;
            v.center(k+".name",x,y+(player==null?7:2),ell(n,5,w),2,w,player!=null&&player.me()?GOLD:WHITE);
            if(player!=null){
                String val=num(player.points());
                boolean cup=width(5,val)<=w-11;int f=v.fitted(val,6,cup?w-11:w);int a=x-(width(f,val)+(cup?11:0))/2;
                if(cup)v.mid(k+".cup","miniCup",a+4,y+(i==0?17:15));
                v.label(k+".amount",a+(cup?11:0),y+(i==0?13:11),val,f,GOLD);
            }
        }
        for(int i=3;i<11;i++){
            int x=i<7?11:182,y=217+(i-3)%4*15;
            String k="line"+i;boolean self=i==10;
            int idx=self?list.indexOf(new Player("JustKuby",p,true)):i;
            Player player=idx<0||idx>=list.size()?null:list.get(idx);
            for(int j=0;j<2;j++)v.sprite(k+"."+j,"list_"+(self?"gold":"dark")+j,x-3+86*j,y-3);
            if(self){
                String txt=idx<0?"Du · Noch kein Platz":"Du · Platz "+(idx+1);
                v.left(k+".self",x+8,y+3,101,txt,2,GOLD);
            }else{
                v.left(k+".number",x+7,y+3,19,(idx+1)+".",2,SOFT);
                v.left(k+".name",x+27,y+3,73,player==null?"–":player.name(),2,player!=null&&player.me()?GOLD:WHITE);
            }
            if(player!=null){
                String score=num(player.points());int f=v.fitted(score,6,47);
                v.mid(k+".cup","miniCup",x+152-width(f,score),y+7);
                v.right(k+".score",x+159,y+3,47,score,6,GOLD);
            }
        }
    }
    static void example(String name,int t,int points,boolean taken,int page,int select,int mode)throws Exception{
        var v=top(t,points,taken,page,points==0?0:347,points==0?0:62);
        if(page==0)rank(v,t,points);else if(page==1)rewards(v,t,points,taken,select);else leaderboard(v,points,mode);
        v.save(name);
    }
    public static void main(String[] args)throws Exception{
        prep();
        duels("Duelle",19,0,null,false);duels("Duelle2",19,1,null,false);duels("Anfrage",19,0,"VioletFox",false);duels("Anfrage2",19,1,"VioletFox",false);duels("Allein",0,0,null,false);duels("Langtest",15,0,"WWWWWWWWWWWWWWWW",true);
        for(int i=0;i<2;i++){
           String page=i==0?"":"2";
           cup("Turnier"+page,16,i,"Anmeldung offen",false,false,false);
           cup("Dabei"+page,17,i,"Anmeldung offen",true,false,false);
           cup("Runde"+page,16,i,"Runde 2",false,false,false);
        }
        cup("Vorbei",0,0,"Kein Turnier",false,false,false);cup("Admin",12,0,"Anmeldung offen",false,true,true);

        for(int i=0;i<6;i++)for(int q=0;q<2;q++){
            String stem="T"+i+q;
            example(stem+"R",i,demos[i],q==1,0,i,0);
            example(stem+"L",i,demos[i],q==1,2,i,0);
            for(int j=0;j<6;j++)example(stem+"B"+j,i,demos[i],q==1,1,j,0);
        }
        for(int j=1;j<=3;j++)example("Test"+j,3,965,false,2,3,j);
    }
}
