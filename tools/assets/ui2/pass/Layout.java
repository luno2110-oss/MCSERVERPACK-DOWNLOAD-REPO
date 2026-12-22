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
    
    
    static final int AQUA=0x70eaff,RED=0xff8588,DIM=0xa7b4cb,PINK=0xeba4ff;
    static String num(long value){return String.format(Locale.GERMANY,"%,d",value);}
    record Profile(String rank,String next,long tokens,long target,double progress,int streak){}
    record Task(String id,String name,String text,String icon,int value,int goal,int coins,int tokens,String state){}
    record Area(String id,String name,String note,String detail,int tint,List<Task> tasks,int per,String bonus){}
    record Pass(int level,int xp,int next,int season,String remaining,int balance,boolean paid,int price,int cost,int buyable,int ready){}
    record Item(String icon,String name,int amount){}
    record Objective(String name,String icon,int value,int goal,int xp){}
    record Score(String name,int points){}
    record Info(String icon,String title,String desc){}
    static final String[] tabs={"Belohnungen","Aufgaben","Premium"};
    static final String[] help={"Start","Arten","Lohn","Rang"};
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
            sprite("base","rahmen",0,0);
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
            int c=xp?0x82e04a:key.equals("experience")||amount>=.999?0xffae20:0x22bbff;
            int n=(int)Math.round(Math.max(0,Math.min(1,amount))*(w-2));
            if(amount>0)n=Math.max(1,n);if(amount>=.999)n=w-2;
            int sx=x+1;
            for(int bit=128;bit>=1;bit/=2)if((n&bit)!=0){
                sprite(key+"."+bit,"fill_"+Integer.toHexString(c)+"_"+bit,sx,y+1);
                sx+=bit;
            }
        }
        void btn(String k,int x,int y,int w,int h,String kind,String icon,String text,int color,String action,String tip){
            int bh=h==36?28:23;int cy=y+h/2;
            sprite(k,"btn_"+w+"_"+bh+"_"+kind,x,cy-bh/2);
            int aw=icon.isEmpty()?0:cache.get(icon).getWidth()/3+3;
            int max=w-aw-10;
            String value=ell(text,5,max);
            int f=fitted(value,2,max);
            int start=k.equals("subscribe")?bannerStart(f,value,aw,cache.get(icon)):x+(w-aw-width(f,value)+1)/2;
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
                mid(k+".icon",a<0?"links":"rechts",x+10,y+h/2);
                hit(k,x,y,20,h,"paging["+(page+a)+"]",a<0?"Vorherige Seite":"Nächste Seite");
            }
        }
        
        void rowArt(String key,int w,int h,int x,int y){sprite(key,"row_"+w+"_"+h,x,y);}
        void qhead(Profile p,String subtitle){
            header("quests","q",subtitle,GOLD);
            mid("head.fire","fire15",238,17);wallet("head.streak",13,p.streak+" Tage",0xffac60);
            mid("tokens.icon","token15",238,36);wallet("tokens",32,num(p.tokens)+" Tokens",AQUA);
        }
        void back(){btn("back",13,252,105,27,"dark","ui_zurueck","Quests",CREAM,"overview","Zur Questübersicht");}
        void quests(Profile p,List<Area> areas,Task t,String trackedArea){
            qhead(p,"Rang "+p.rank+" · SMP");
            sprite("journey","row_trail_66",BANNER_X,55);
            if(t!=null){
                bannerLabel("track",61,trackedArea,7,158,GOLD);
                bannerLabel("task",73,t.name,1,160,WHITE);
                bannerLabel("summary",87,t.text,3,155,CREAM);
                // The meter and its live value share the same visual center as the title.
                String count=ell(t.value+" / "+t.goal,5,62);
                int face=fitted(count,2,62),dx=114;
                int start=bannerStart(face,count,dx,null);
                meter("bar",start,99,108,(double)t.value/t.goal,false);
                label("count",start+dx,99+(face==5?1:0),count,face,WHITE);
                String cash=ell(num(t.coins)+" $",5,71);
                int cashFace=fitted(cash,4,71);
                String tokens=t.tokens>0?ell("+"+t.tokens+" Token"+(t.tokens==1?"":"s"),5,65):"";
                int tokenFace=fitted(tokens,4,65);
                int tokenX=13+width(cashFace,cash)+10;
                int x=t.tokens>0?bannerStart(tokenFace,tokens,tokenX+12,cache.get("gold10"))
                                :bannerStart(cashFace,cash,13,cache.get("gold10"));
                mid("coin","gold10",x+5,112);
                label("coins",x+13,109+(cashFace==5?1:0),cash,cashFace,GOLD);
                if(t.tokens>0){
                    mid("pt","token10",x+tokenX+5,112);
                    label("pt.v",x+tokenX+12,109+(tokenFace==5?1:0),tokens,tokenFace,AQUA);
                }
            }else{
                bannerLabel("track",69,p.rank,1,160,WHITE);
                bannerLabel("next",85,p.next==null||p.next.isBlank()?"Höchster Rang":num(p.target-p.tokens)+" Tokens bis "+p.next,3,163,AQUA);
                meter("bar",AXIS-60,100,120,p.progress,false);
            }
            for(int i=0;i<8;i++){
                var a=areas.get(i);int x=10+i%4*86,y=125+(i/4)*60;String k="tile."+a.id;
                rowArt(k,82,56,x,y);int center=x+41;
                mid(k+".icon",a.id+"30",center,y+17);
                center(k+".text",center,y+33,a.name,2,77,CREAM);
                center(k+".count",center,y+44,a.note,4,77,a.tint);
                if(a.tasks.stream().anyMatch(v->v.state.equals("ready")))mid(k+".alert","hinweis",x+75,y+7);
                hit(k,x,i<4?126:180,82,i<4?54:63,a.id,a.name+" · "+a.detail);
            }
            btn("box",12,252,111,27,"dark","chest18","Abholbox",CREAM,"box","Abholbox öffnen");
            btn("streak",125,252,111,27,"dark","fire18","Serie",CREAM,"streak","Deine tägliche Serie");
            btn("help",238,252,111,27,"dark","help18","Hilfe",CREAM,"help","Hilfe öffnen");
        }
        void list(Profile p,List<Area> areas,int sel,int index){
            Area a=areas.get(sel);int n=a.tasks.size(),page=limitPage(index,n,a.per);
            qhead(p,a.name+" · "+a.detail);
            for(int i=0;i<6;i++){
                Area dest=areas.get(i);int x=10+i*57;String k="nav."+dest.id;
                sprite(k,"btn_55_23_"+(i==sel?"gold":"dark"),x,56);
                center(k+".text",x+28,64,dest.name,7,49,i==sel?GOLD:SOFT);
                if(i!=sel)hit(k,x,54,55,27,dest.id,dest.name+" · "+dest.note);
            }
            boolean team=a.id.equals("team");
            if(team){
                sprite("party","row_guild_66",BANNER_X,83);
                mid("party.icon","team30",AXIS,103);
                bannerLabel("party.title",120,"Teamquest",1,168,WHITE);
                bannerLabel("party.detail",135,n==0?a.detail:"Neue Aufgabe in 5 Tagen",4,164,CREAM);
            }
            if(n==0){
                if(team){
                    rowArt("empty",342,70,BANNER_X,158);
                    bannerLabel("empty.message",190,a.bonus,3,316,SOFT);
                }else emptyState(a.id,a.name,a.bonus);
                back();return;
            }
            int gap=a.per==2?72:45,h=a.per==2||team?62:42;
            for(int i=0;i<a.per&&i+page*a.per<n;i++){
                Task t=a.tasks.get(i+page*a.per);
                int y=82+(team?72:0)+i*gap,cy=y+h/2;
                String k="q."+t.id;
                rowArt(k+".row",342,h,9,y);
                mid(k+".icon",t.icon+(h>60?"39":"30"),35,cy);
                boolean done=t.state.equals("done"),locked=t.state.equals("locked"),ready=t.state.equals("ready"),tracked=t.state.equals("track");
                int accent=locked?DIM:done?GREEN:ready?GOLD:tracked?AQUA:CREAM;
                left(k+".title",59,cy-(h>60?22:15),144,t.name,2,accent);
                left(k+".desc",59,cy-(h>60?6:4),148,t.text,3,locked?DIM:SOFT);
                int by=cy+(h>60?12:8);
                if(!locked){
                    meter(k+".bar",59,by,96,(double)t.value/t.goal,done);
                    right(k+".progress",202,by-1,45,num(t.value)+"/"+num(t.goal),4,accent);
                }else left(k+".wait",59,by-1,143,"Erst die vorige Quest abholen",5,DIM);
                int shift=t.tokens>0?7:0;
                mid(k+".coin","gold12",217,cy-shift);left(k+".cash",226,cy-3-shift,42,num(t.coins)+" $",7,GOLD);
                if(t.tokens>0){mid(k+".token","token12",217,cy+7);left(k+".tokens",226,cy+4,42,"+"+t.tokens,7,AQUA);}
                if(locked||done){
                    mid(k+".status",done?"check15":"ui_schloss",305,cy-4);
                    center(k+".flag",305,cy+5,done?"Abgeholt":"Gesperrt",4,64,accent);
                }else{
                    String mode=ready?"Abholen":tracked?"Verfolgt":"Verfolgen";
                    btn(k,270,81+(team?72:0)+i*gap+(h>60?18:9),72,27,ready?"gold":tracked?"blue":"dark","",mode,ready?GOLD:tracked?AQUA:WHITE,
                        (ready?"claim:":"track:")+t.id,mode+" · "+t.name);
                }
            }
            if(!a.bonus.isBlank()){
                rowArt("banner",342,24,9,219);
                mid("bonus.icon","chest18",31,231);center("bonus.text",187,228,a.bonus,7,293,GOLD);
            }
            back();pager(180,252,27,page,n,a.per);
            right("total",341,262,100,a.note,2,a.tint);
        }
        void emptyState(String icon,String name,String message){
            rowArt("empty",342,150,9,88);
            mid("empty.icon",icon+"45",180,136);
            center("empty.head",180,168,name,1,310,WHITE);
            center("empty.message",180,190,message,3,320,SOFT);
        }
        void streak(Profile p,int best,int[] days,int[] tokens){
            qhead(p,"Tägliche Serie");sprite("streak.banner","row_trail_66",BANNER_X,55);
            bannerLabel("streak.head",69,p.streak+" Tage in Folge",1,150,WHITE);
            bannerLabel("streak.best",86,"Dein Rekord · "+best+" Tage",3,158,GOLD);
            bannerLabel("streak.tip",101,"Erledige jeden Tag eine Quest",4,183,CREAM);
            int next=0;
            for(int i=0;i<days.length;i++){
                int x=10+i%3*114,y=126+(i/3)*60;String k="stage."+i;
                boolean done=days[i]<=p.streak,first=!done&&next==0;if(first)next=days[i];
                rowArt(k,111,55,x,y);mid(k+".coin","token30",x+23,y+27);
                left(k+".head",x+43,y+11,64,days[i]+" Tage",2,done?GREEN:first?GOLD:WHITE);
                left(k+".count",x+43,y+24,64,"+"+tokens[i]+(tokens[i]==1?" Token":" Tokens"),4,AQUA);
                left(k+".desc",x+43,y+37,64,done?"Erreicht":"Noch "+(days[i]-p.streak)+" Tage",5,done?GREEN:DIM);
            }
            back();right("next",341,262,206,next>0?"Nächste Stufe in "+(next-p.streak)+" Tagen":"Alle Stufen erreicht",7,GOLD);
        }
        void ranking(Profile p,boolean month,List<Score> scores,String own){
            qhead(p,"Quest-Rangliste");
            btn("month",10,54,168,27,month?"gold":"dark","","Monat",month?GOLD:WHITE,month?null:"cup","Monatswertung");
            btn("all",182,54,168,27,month?"dark":"gold","","Gesamt",month?WHITE:GOLD,month?"all":null,"Gesamtwertung");
            for(int i=0;i<10;i++){
                int x=i<5?10:182,y=84+32*(i%5);String k="score."+i;
                int color=i==0?GOLD:i==1?SOFT:i==2?0xffab7a:DIM;
                rowArt(k,168,27,x,y);left(k+".nr",x+8,y+10,18,(i+1)+".",2,color);
                left(k+".user",x+25,y+10,88,i<scores.size()?scores.get(i).name:"Noch frei",7,CREAM);
                if(i<scores.size())right(k+".amount",x+159,y+10,44,num(scores.get(i).points),2,AQUA);
            }
            back();right("own",341,262,210,own,2,GOLD);
        }
        void help(Profile p,int index,List<Info> tips){
            qhead(p,"Hilfe · "+help[index]);
            for(int i=0;i<4;i++)btn("help."+i,9+i*86,54,84,27,index==i?"gold":"dark","",help[i],index==i?GOLD:WHITE,index==i?null:"help"+i,help[i]);
            for(int i=0;i<tips.size();i++){
                Info info=tips.get(i);int y=83+40*i;String k="info."+i;
                rowArt(k,342,34,9,y);mid(k+".icon",info.icon+"24",31,y+17);
                left(k+".title",52,y+7,280,info.title,2,CREAM);
                left(k+".text",52,y+20,287,info.desc,3,SOFT);
            }
            back();
        }

        // One axis for all 342-unit quest, guild and season panels.
        static final int BANNER_X=9, BANNER_W=342, AXIS=BANNER_X+BANNER_W/2, BAR_W=150;
        // Ignore the spacing after the final glyph. For the button the icon is part of the line.
        int bannerStart(int face,String text,int iconAdvance,BufferedImage icon){
            var sheet=atlas[face];int gw=sheet.getWidth()/16,gh=3*cell[face];
            int lo=icon==null && iconAdvance>0 ? 0 : Integer.MAX_VALUE,hi=0,cursor=iconAdvance*3;
            if(icon!=null)for(int y=0;y<icon.getHeight();y++)for(int x=0;x<icon.getWidth();x++)
                if((icon.getRGB(x,y)>>>24)>127)lo=Math.min(lo,x);
            for(char ch:text.toCharArray()){
                if(ch!=' '){
                    int n=index[ch],left=(n%16)*gw,top=(n/16)*gh;
                    for(int y=0;y<gh;y++)for(int x=0;x<gw;x++){
                        int p=sheet.getRGB(left+x,top+y);
                        if((p>>>24)<=127 || Math.max((p>>16)&255,Math.max((p>>8)&255,p&255))<100)continue;
                        lo=Math.min(lo,cursor+x);hi=Math.max(hi,cursor+x+1);
                    }
                }
                cursor+=adv[face][ch]*3;
            }
            return hi==0?AXIS-cursor/6:AXIS-Math.round((lo+hi)/6f);
        }
        void bannerLabel(String key,int y,String str,int face,int max,int color){
            int f=fitted(str,face,max);
            label(key,bannerStart(f,str,0,null),y+(face!=f?1:0),str,f,color);
        }
        void bhead(Pass p,int index){
            header("battlepass","bp","Season "+p.season+" · "+p.remaining,0xffd18c);
            sprite("badge","btn_90_16_"+(p.paid?"royal":"dark"),230,9);
            mid("badge.icon",p.paid?"bp_premium12":"bp_free12",240,17);
            center("badge.text",281,14,p.paid?"Premium-Pass":"Free-Pass",7,71,p.paid?GOLD:0xdce9fc);
            if(index!=2)hit("badge",230,9,90,18,"bp2","Premium-Pass ansehen");
            mid("wallet.icon","juwelen",238,36);wallet("wallet",32,num(p.balance),GREEN);
            for(int i=0;i<3;i++){
                btn("tab."+i,10+i*114,54,111,27,index==i?"gold":"dark","",tabs[i],index==i?GOLD:WHITE,i==index?null:"bp"+i,tabs[i]);
            }
        }
        void rewards(Pass p,int page,List<List<Item>> free,List<List<Item>> premium,Set<String> claimed){
            bhead(p,0);
            sprite("realm","row_vault_51",BANNER_X,82);
            bannerLabel("level",90,"Stufe "+p.level,1,160,0xffff68);
            meter("experience",AXIS-BAR_W/2,105,BAR_W,p.level>=100?1:(double)p.xp/p.next,false);
            bannerLabel("experience.text",117,p.level>=100?"Höchste Stufe erreicht":num(p.xp)+" / "+num(p.next)+" Pass-XP",2,151,CREAM);
            for(int i=0;i<2;i++){
                int y=137+i*63;
                mid("lane."+i,i==0?"bp_free30":"bp_premium30",31,y+13);
                center("lane."+i+".label",31,y+29,i==0?"Free":"Premium",7,43,i==0?0xdce9fc:GOLD);
            }
            int size=free.size();page=limitPage(page,size,7);
            int count=Math.min(size-7*page,7);int start=54;
            if(count<=2){
                int finalLevel=page*7+count;
                List<Item> gift=premium.get(finalLevel-1);
                rowArt("showcase",204,102,145,137);
                mid("shine","bp_premium24",247,151);
                center("special.title",247,165,"Premium · Stufe "+finalLevel,1,190,0xffff68);
                for(int j=0;j<Math.min(3,gift.size());j++){
                    Item extra=gift.get(j);int cx=247+65*j-65*(Math.min(3,gift.size())-1)/2;
                    mid("final.icon."+j,extra.icon+"39",cx,196);
                    center("final.count."+j,cx,216,num(extra.amount)+" ×",2,60,GOLD);
                    center("final.name."+j,cx,227,extra.name,4,62,j==0?SOFT:j==1?GREEN:GOLD);
                }
            }
            for(int i=0;i<count;i++){
                int n=page*7+i+1,x=start+i*42;
                if(i<count-1)sprite("join."+i,"hline",x+20,186);
                String lv="level."+n;
                sprite(lv,"btn_20_16_"+(n==p.level?"gold":n<p.level?"blue":"dark"),x+10,180);
                center(lv+".n",x+20,185,""+n,7,18,n==p.level?GOLD:n<p.level?AQUA:SOFT);
                for(int lane=0;lane<2;lane++){
                    boolean paid=lane==1;
                    String k=(paid?"premium.":"free.")+n;
                    int y=137+lane*63;
                    List<Item> items=(paid?premium:free).get(n-1);
                    boolean empty=items.isEmpty(),locked=n>p.level,off=paid&&!p.paid,done=claimed.contains(k),ready=!locked&&!off&&!done&&!empty;
                    String hue=empty?"off":ready?"gold":done?"green":paid?"royal":"dark";
                    sprite(k,"row_cell_40_"+hue,x,y);
                    if(empty){center(k+".empty",x+20,y+16,"–",2,22,0x8293ab);continue;}
                    var item=items.get(0);
                    mid(k+".item",item.icon+"24",x+20,y+15);
                    center(k+".value",x+20,y+28,items.size()>1?items.size()+" Extras":num(item.amount)+(item.icon.equals("ui_xp")?" XP":""),7,36,ready?GOLD:done?GREEN:CREAM);
                    if(!ready)mid(k+".status",done?"check10":"ui_schloss",x+34,y+6);
                    {
                        String tip=String.join(", ",items.stream().map(v->num(v.amount)+" × "+v.name).toList());
                        hit(k,x,135+lane*63,40,45,ready?"claimAll":off?"bp2":"tip","Stufe "+n+" · "+tip+(ready?" · Alle abholen":off?" · Premium öffnen":done?" · Abgeholt":" · Noch gesperrt"));
                    }
                }
            }
            left("range",15,262,102,"Stufen "+(page*7+1)+"–"+(page*7+count),7,SOFT);
            pager(180,252,27,page,size,7);
            btn("claim",238,252,111,27,p.ready>0?"gold":"off","chest18",p.ready>0?"Abholen ("+p.ready+")":"Abgeholt",p.ready>0?GOLD:SOFT,p.ready>0?"claimAll":null,"Alle verfügbaren Belohnungen abholen");
        }
        void missions(Pass p,List<Objective> day,List<Objective> week,String resetD,String resetW){
            bhead(p,1);
            for(int g=0;g<2;g++){
                List<Objective> list=g==0?day:week;
                int y=g==0?83:151;
                int tint=g==0?AQUA:GOLD;
                mid("group.icon."+g,(g==0?"daily":"weekly")+"12",21,y+5);
                left("group."+g,31,y+2,130,g==0?"Tagesaufgaben":"Wochenaufgaben",2,tint);
                right("reset."+g,345,y+2,155,"Neu in "+(g==0?resetD:resetW),4,SOFT);
                for(int i=0;i<list.size();i++){
                    Objective v=list.get(i);int x=10+i%2*172,ty=y+13+(i/2)*27;String k="objective."+g+"."+i;
                    boolean done=v.value>=v.goal;
                    rowArt(k,168,26,x,ty);mid(k+".art",v.icon+"18",x+15,ty+13);
                    left(k+".title",x+28,ty+4,90,v.name,7,done?GREEN:WHITE);
                    right(k+".xp",x+161,ty+4,46,"+"+num(v.xp)+" XP",4,done?GREEN:tint);
                    meter(k+".bar",x+28,ty+15,84,(double)v.value/v.goal,done);
                    right(k+".pct",x+161,ty+14,45,num(v.value)+"/"+num(v.goal),5,done?GREEN:SOFT);
                }
            }
            mid("quest.star","star18",86,265);center("quest.auto",189,262,"Pass-XP erhältst du automatisch",7,245,CREAM);
        }
        void premium(Pass p,int quantity,String armed,String perks,int base,int premium){
            bhead(p,2);
            sprite("realm","row_vault_80",BANNER_X,82);
            bannerLabel("premium.title",92,"Premium-Pass",1,168,0xffff68);
            bannerLabel("premium.perks",106,perks,3,179,CREAM);
            bannerLabel("premium.count",118,premium+" statt "+base+" Belohnungsstufen",4,178,0xffdbad);
            boolean yes="premium".equals(armed),confirm="levels".equals(armed);
            btn("subscribe",AXIS-BAR_W/2,126,BAR_W,27,p.paid?"green":yes?"gold":"royal",p.paid?"check12":"juwelen12",p.paid?"Premium aktiv":(yes?"Sicher? · ":"Freischalten · ")+num(p.price),p.paid?GREEN:yes?GOLD:CREAM,p.paid?null:"subscribe","Premium auch für bisherige Stufen · "+num(p.price)+" Juwelen");
            rowArt("offer",342,70,9,170);
            mid("offer.icon","star21",29,185);
            left("offer.title",45,181,137,"Stufen kaufen",2,CREAM);
            right("offer.price",340,181,150,num(p.cost)+" Juwelen pro Stufe",7,GREEN);
            int amount=Math.max(1,Math.min(p.buyable,quantity));
            int[] dx={17,48,150,181};
            for(int i=0;i<4;i++){
                int d=new int[]{-5,-1,1,5}[i];
                boolean ok=amount+d>=1&&amount+d<=p.buyable;
                String label=(d>0?"+":"")+d;
                btn("step."+i,dx[i],198,30,27,ok?"dark":"off","",label,ok?WHITE:DIM,ok?"amount:"+d:null,label+" Stufen");
            }
            center("qty",114,208,amount+(amount==1?" Stufe":" Stufen"),2,68,GOLD);
            btn("buy",216,198,126,27,confirm?"gold":"blue","juwelen12",(confirm?"Sicher? · ":"Kaufen · ")+num((long)p.cost*amount),confirm?GOLD:WHITE,"buy","Stufen kaufen · "+num((long)p.cost*amount)+" Juwelen");
            center("limit",180,227,"Heute noch "+p.buyable+" · Gekaufte Stufen geben keine XP",4,306,SOFT);
            center("confirm",180,262,yes||confirm?"Innerhalb von 8 Sekunden erneut klicken":"Premium gilt auch für bereits erreichte Stufen",7,318,yes||confirm?GOLD:CREAM);
        }
void save(String name)throws Exception{
            g.dispose();
            if(name.startsWith("~")){
                Path dir=out.resolve("layouts/demo");Files.createDirectories(dir);
                Files.writeString(dir.resolve(name.substring(1)+".tsv"),layers);
                Files.writeString(dir.resolve(name.substring(1)+"-hits.tsv"),hits);return;
            }
            Files.writeString(out.resolve("layouts/"+name+".tsv"),layers);
            Files.writeString(out.resolve("layouts/"+name+"-hits.tsv"),hits);
            ImageIO.write(panel,"png",out.resolve("refs/"+name+".png").toFile());
            System.out.println(name+" "+zones.size()+" Aktionen");
        }
    }

    
    // Isolated fixture data. In game, pass current player data and the original callbacks.
    static List<Area> areas(){
        return List.of(
            new Area("event","Event","Gerade keins","Aktuell",DIM,List.of(),3,"Zurzeit läuft kein Event."),
            new Area("daily","Täglich","1 / 4 erledigt","Neu in 5 Std.",GOLD,List.of(
                new Task("monster","Nachtwache","Besiege 25 Monster","zombie",25,25,400,0,"ready"),
                new Task("diamant","Glitzer","Baue 3 Diamanterze ab","diamond",2,3,600,0,"open"),
                new Task("duell","Duellant","Gewinne 2 Duelle","swords",0,2,600,0,"open"),
                new Task("apfel","Goldreserve","Stelle 2 goldene Äpfel her","apple",1,2,500,0,"open")),2,"Tagesbonus · 400 $ + 2 Tokens + 1 Vote-Key"),
            new Area("weekly","Wöchentlich","1 / 3 erledigt","Neu in 5 Tagen",AQUA,List.of(
                new Task("w_duell","Arena-Champion","Gewinne 15 Duelle","swords",15,15,4500,3,"done"),
                new Task("w_erz","Bergwerk","Baue 250 Erze ab","pick",187,250,3500,2,"open"),
                new Task("w_monster","Monsterjäger","Besiege 300 Monster","skeleton",88,300,3500,2,"open")),3,"Wochenbonus · 1.500 $ + 5 Tokens + 1 Kampf-Key"),
            new Area("main","Hauptquests","4 / 14 erledigt","Quest 5 von 14",GREEN,List.of(
                new Task("s1","Bewaffnet","Stelle ein Eisenschwert her","swords",1,1,300,0,"done"),
                new Task("s2","Gepanzert","Stelle einen Eisenbrustpanzer her","knight",1,1,400,0,"done"),
                new Task("s3","Erstes Blut","Besiege einen Spieler","blade",1,1,600,1,"done"),
                new Task("s4","Herausforderung","Gewinne ein Duell (/duell)","team",1,1,600,1,"done"),
                new Task("s5","Diamanten","Baue 8 Diamanterze ab","diamond",5,8,1000,1,"track"),
                new Task("s6","Magie","Verzaubere 5 Gegenstände","star",0,5,800,1,"locked"),
                new Task("s7","Notfallplan","Stelle 4 goldene Äpfel her","apple",0,4,800,1,"locked"),
                new Task("s8","Aufsteiger","Erreiche 300 Trophäen","cup",0,300,1500,2,"locked"),
                new Task("s9","Kopfgeld","Kassiere ein Kopfgeld (/bounty)","secret",0,1,1500,2,"locked"),
                new Task("s10","Arena","Gewinne eine Turnierrunde (/turnier)","event",0,1,2000,2,"locked"),
                new Task("s11","Kampfmaschine","Besiege insgesamt 50 Spieler","swords",0,50,3000,3,"locked"),
                new Task("s12","Netherit","Baue 4 antike Trümmer ab","ingot",0,4,3000,3,"locked"),
                new Task("s13","Champion","Gewinne ein Turnier","crown",0,1,5000,4,"locked"),
                new Task("s14","Legende des SMP","Erreiche 1.000 Trophäen","cup",0,1000,8000,5,"locked")),3,"Du schaltest die nächste Quest beim Abholen frei."),
            new Area("mile","Meilensteine","5 / 26 Stufen","6 Ziele",0xffc68c,List.of(
                new Task("kills","Krieger II","Besiege 50 Spieler","swords",38,50,1000,4,"open"),
                new Task("trophy","Trophäensammler I","Sammle 250 Trophäen","cup",163,250,500,2,"open"),
                new Task("xp","Kampferfahrung II","Sammle 5.000 SMP-XP","ui_xp",2189,5000,800,4,"open"),
                new Task("time","Stammgast II","Spiele 3.000 Minuten","rad_uhr",845,3000,800,4,"open"),
                new Task("quests","Questmeister II","Erledige 50 Quests","main",23,50,800,4,"open"),
                new Task("serie","Treue II","Erreiche 30 Tage in Folge","fire",12,30,1200,6,"open")),3,"Jede erreichte Stufe zählt dauerhaft."),
            new Area("team","Team","64 %","Wochenquest",AQUA,List.of(new Task("t_erz","Tiefbau","Baut zusammen 500 Erze ab","ironpick",320,500,2500,2,"open")),3,"Das gesamte Team trägt zum Fortschritt bei."),
            new Area("secret","Geheim","2 / 6 gefunden","Im Chat ansehen",PINK,List.of(),3,""),
            new Area("cup","Rangliste","Platz 4","Monatswertung",GOLD,List.of(),3,"")
        );
    }
    static List<List<Item>> prizes(boolean premium){
        var rows=new ArrayList<List<Item>>();
        String[] f={"vote","crate_selten","crate_kampf","keyall"},p={"crate_selten","crate_kampf","crate_episch","crate_kosmetik"};
        String[] icons="ironpick apple diamond pearl pick totem blade ingot apple darkpick rod shell wings".split(" ");
        String[] names={"Eisenspitzhacke","Goldener Apfel","Diamant","Enderperle","Diamantspitzhacke","Totem","Diamantschwert","Netheritbarren","Goldener Apfel","Netheritspitzhacke","Lohenrute","Shulkerschale","Elytren"};
        int[] counts={1,4,8,16,1,1,1,1,8,1,16,4,1};
        int j=0;
        for(int n=1;n<=100;n++){
            List<Item> a=new ArrayList<>();rows.add(a);
            if(!premium){
                if(n%20==0)a.add(new Item("juwelen","Juwelen",10));
                else if(n%4==2)a.add(new Item("ui_xp","XP",n*20));
                else if(n%4==0)a.add(key(f[(n/4-1)%4]));
            }else{
                if(n==50)a.add(key("crate_legendaer"));
                if(n==100){
                    a.add(new Item("ingot","Netheritbarren",5));a.add(new Item("juwelen","Juwelen",100));a.add(new Item("crate_legendaer","Legendär-Key",2));
                }else if(n%10==0)a.add(new Item("juwelen","Juwelen",25));
                else switch((n-1)%7){
                    case 0,2,6 -> a.add(new Item("ui_xp","XP",n*30));
                    case 5 -> {int k=((n-1)/7)%13;a.add(new Item(icons[k],names[k],counts[k]));}
                    default -> a.add(key(p[j++%4]));
                }
            }
        }
        return rows;
    }
    static Item key(String id){
        String n=id.replace("crate_","").replace("aer","är");
        return new Item(id,Character.toUpperCase(n.charAt(0))+n.substring(1)+"-Key",1);
    }
    static void export(String name,java.util.function.Consumer<Scene> f)throws Exception{
        var v=new Scene();f.accept(v);v.save(name);
    }
    public static void main(String[] args)throws Exception{
        prep();Profile profile=new Profile("Abenteurer","Veteran",126,150,46./70,8);
        var regions=areas();
        export("Quests",v->v.quests(profile,regions,regions.get(3).tasks.get(4),"Hauptquest · 5 / 14"));
        export("~OhneTracker",v->v.quests(profile,regions,null,""));
        String[] ids={"Event","Tag","Woche","Story","Meilensteine","Team"};
        for(int i=0;i<6;i++){
            int index=i;
            var a=regions.get(i);
            for(int j=0;j<=limitPage(999,a.tasks.size(),a.per);j++){
                int page=j;
                export(j==(i==3?1:0)?ids[i]:"~"+ids[i]+j,v->v.list(profile,regions,index,page));
            }
        }
        export("Serie",v->v.streak(profile,12,new int[]{3,7,14,30,60,100},new int[]{1,3,5,10,15,25}));
        String[] users={"Blockfuchs","Feli","Kieselkeks","JustKuby","Nox","Eislicht","Mika","Kaktus","Raven","Toni"};
        for(int i=0;i<2;i++){
            boolean month=i==0;
            int[] nums=month?new int[]{158,149,127,83,79,71,55,49,46,43}:new int[]{701,587,412,126,101,93,85,79,64,52};
            List<Score> scores=new ArrayList<>();for(int k=0;k<10;k++)scores.add(new Score(users[k],nums[k]));
            export(month?"Rangliste":"~Gesamt",v->v.ranking(profile,month,scores,"Platz 4 · "+nums[3]+" Tokens"));
        }
        export("Abholbox",v->{v.qhead(profile,"Abholbox");v.emptyState("chest","Deine Abholbox ist leer","Im Inventar sind noch 16 Plätze frei.");v.back();});
        List<List<Info>> guides=List.of(
            List.of(new Info("main","Quests entdecken","Wähle einen Bereich und schau dir deine Aufgaben an."),
                new Info("spawn","Verfolgen","Dein Fortschritt erscheint oben im Spiel."),
                new Info("pick","Aufgaben erledigen","Viele Ziele zählen beim Spielen automatisch mit."),
                new Info("chest","Abholen","Klicke bei einer fertigen Quest auf Abholen.")),
            List.of(new Info("daily","Täglich und wöchentlich","Jeden Tag gibt es 4 Aufträge, jeden Montag 3 neue Wochenquests."),
                new Info("main","Hauptquests","Schließe alle 14 Aufgaben der Reihe nach ab."),
                new Info("team","Team und Meilensteine","Spiele mit dem Team und sammle dauerhafte Fortschritte."),
                new Info("secret","Geheime Quests","Unter Geheim siehst du deine Entdeckungen im Chat.")),
            List.of(new Info("gold","Coins und Tokens","Coins landen auf deinem Konto. Tokens zählen für den Rang."),
                new Info("daily","Tagesbonus","Alle 4 Aufträge bringen zusammen noch 400 $, 2 Tokens und einen Vote-Key."),
                new Info("weekly","Wochenbonus","Alle 3 Aufträge bringen noch 1.500 $, 5 Tokens und einen Kampf-Key."),
                new Info("fire","Serie","Schau unter Serie nach deiner nächsten Belohnung.")),
            List.of(new Info("token","Dein Rang","Erledigte Quests bringen dir Tokens für den Aufstieg."),
                new Info("knight","Neuling, Lehrling und Entdecker","Du startest als Neuling. Mit 15 und 40 Tokens steigst du auf."),
                new Info("swords","Abenteurer, Veteran und Held","Diese Ränge erreichst du mit 80, 150 und 250 Tokens."),
                new Info("cup","Legende","Mit 400 Tokens erreichst du den höchsten Rang.")));
        for(int i=0;i<4;i++){int j=i;export(i==0?"Hilfe":"~Hilfe"+i,v->v.help(profile,j,guides.get(j)));}
        var bp=new Pass(12,165,250,1,"noch 8 Tage",1250,false,1000,100,88,2);
        var paid=new Pass(12,165,250,1,"noch 8 Tage",250,true,1000,100,88,14);
        var free=prizes(false);var prem=prizes(true);
        var taken=Set.of("free.2","free.4","free.6","free.8");
        for(int j=0;j<15;j++){
            int page=j;export(j==1?"Battlepass":j==14?"Finale":"~Pass"+j,v->v.rewards(bp,page,free,prem,taken));
            export(j==1?"Freigeschaltet":"~Plus"+j,v->v.rewards(paid,page,free,prem,taken));
        }
        var last=new Pass(100,0,250,1,"noch 8 Tage",1234567,true,1000,100,0,0);
        Set<String> everything=new HashSet<>();
        for(int i=1;i<=100;i++){everything.add("free."+i);everything.add("premium."+i);}
        export("~Max",v->v.rewards(last,14,free,prem,everything));
        export("~KeinTeam",v->{var r=new ArrayList<>(regions);r.set(5,new Area("team","Team","0 %","Kein Team",SOFT,List.of(),3,"Tritt einem SMP-Team bei, um Teamquests zu spielen.")); v.list(profile,r,5,0);});
        var daily=List.of(new Objective("Spinnenfänger","swords",20,20,100),new Objective("Bergmann","ironpick",31,40,120),
            new Objective("Knochenbrecher","skeleton",9,20,100),new Objective("Wanderer","spawn",1,3,100));
        var weekly=List.of(new Objective("Endjäger","enderman",42,100,700),new Objective("Duellant","blade",2,5,800),
            new Objective("Erz-Magnat","pick",228,500,700),new Objective("Kistenjäger","chest",11,15,600),
            new Objective("XP-Jäger","ui_xp",34,50,700),new Objective("Dauerbrenner","rad_uhr",478,600,800));
        export("Aufgaben",v->v.missions(bp,daily,weekly,"5 Std.","5 Tagen"));
        export("~AufgabenPlus",v->v.missions(paid,daily,weekly,"5 Std.","5 Tagen"));
        for(String state:new String[]{"","premium","levels","active"}){
            String name=switch(state){case "premium"->"Bestaetigen";case "levels"->"~Stufenwahl";case "active"->"~Aktiv";default->"Premium";};
            export(name,v->v.premium(state.equals("active")?paid:bp,1,state,"Ausrüstung, Spawner und Kosmetik",50,100));
        }
    }
}
