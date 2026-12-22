package de.kuby.kubyplugins.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Anordnung der Homes-Seite, aus dem Archiv „Kuby-Homes“ übernommen (ChatGPT, 22.12.2026; nur das Package ergänzt).
 * Eine Vorlage für alle Homes. Maße in GUI-Einheiten, Seite und Indizes ab 0.
 * Gibt nur Layoutdaten aus. Alle Aktionen und Berechtigungen bleiben beim Server.
 */
public final class HomesLayout {
    public static final int WIDTH=360, HEIGHT=288, PER_PAGE=6;
    public record Entry(String name,String world,int x,int y,int z,boolean armed,boolean canRename){}
    public record View(List<Entry> homes,int limit,int page,String buy,List<String> info){}
    public record State(int page,int pages,int first,int count,int free,int additional){}
    public enum Action {CLOSE,ADD,BUY,TELEPORT,RENAME,DELETE,CONFIRM_DELETE,PAGE}
    public record Hit(String id,int x,int y,int w,int h,Action action,int index,String tip){}
    public sealed interface Draw permits Png,Text {}
    public record Png(String id,String asset,int x,int y) implements Draw {}
    /** y ist die sichtbare Versaloberkante für Aurora.place. */
    public record Text(String id,String face,int rgb,int x,int y,String value) implements Draw {}
    public record Result(State state,List<Draw> layers,List<Hit> hits){}
    public interface Metrics {int width(String face,String text);}
    public static State page(int n,int limit,int requested){
        int free=Math.max(0,Math.max(0,limit)-n);
        int shown=Math.min(free,n%2==1?3:2),cells=n+shown;
        int pages=Math.max(1,(cells+PER_PAGE-1)/PER_PAGE);
        int page=Math.max(0,Math.min(pages-1,requested)),first=page*PER_PAGE;
        return new State(page,pages,first,Math.min(PER_PAGE,cells-first),free,free-shown);
    }
    private final Metrics m;
    private final UnaryOperator<String> tr;
    private final List<Draw> layers=new ArrayList<>();
    private final List<Hit> hits=new ArrayList<>();
    private static final String B="FIGURE",L="LABEL",R="REGULAR",S="SMALL",C="COMPACT";
    private static final int GOLD=0xffdb70,CREAM=0xfff3d9,PALE=0xc4d1e4,GRAY=0x9baec9,WHITE=0xffffff,AQUA=0x74e9ff;
    private HomesLayout(Metrics m,UnaryOperator<String> t){this.m=m;this.tr=t;}
    public static Result build(View v,Metrics m,UnaryOperator<String> tr){
        return new HomesLayout(m,tr).render(v);
    }
    private void png(String id,String file,int x,int y){layers.add(new Png(id,file,x,y));}
    private void hit(String id,int x,int y,int w,int h,Action a,int index,String caption){
        hits.add(new Hit(id,x,y,w,h,a,index,caption));
    }
    private void tx(String id,String f,int color,int x,int y,String s){
        layers.add(new Text(id,f,color,x,y,s));
    }
    private String fit(String first,String str,int max){
        if(m.width(first,str)<=max)return first;
        if(!first.equals(S)&&m.width(C,str)<=max)return C;
        return S;
    }
    private String shorten(String f,String str,int max){
        if(m.width(f,str)<=max)return str;
        while(!str.isEmpty()&&m.width(f,str+"…")>max)str=str.substring(0,str.length()-1);
        return str.stripTrailing()+"…";
    }
    private void label(String id,String preferred,int rgb,int x,int y,int max,String s,boolean center){
        String font=fit(preferred,s,max);String str=shorten(font,s,max);
        tx(id,font,rgb,center?x-(m.width(font,str)-1)/2:x,y+(font.equals(preferred)?0:1),str);
    }
    private void header(int used,int limit){
        png("base","rahmen",0,0);
        png("header.art","homes",16,6);
        png("header.title","titel",66,11);
        label("header.hint",L,PALE,68,37,153,tr.apply("Zum Teleportieren anklicken"),false);
        label("counter",B,GOLD,275,11,83,used+" / "+limit,true);
        label("capacity",L,PALE,275,22,86,tr.apply("Plätze belegt"),true);
        png("meter","fassung",234,34);
        int fill=limit<=0?0:(int)Math.round(78.*Math.min(used,limit)/limit);
        for(int i=0;i<fill;i++)png("meter."+i,i>0&&i%8==0?"kerbe":"gold",236+i,36);
        png("close","schliessen",323,14);png("close.icon","ui_schliessen",331,21);
        hit("close",326,18,20,18,Action.CLOSE,-1,tr.apply("Schließen"));
    }
    private void control(boolean add,boolean wide,String text){
        String id=add?"create":"buy";
        int x=add?9:182,w=wide?342:169;
        png(id,wide?"neu_breit":add?"neu":"kaufen",x-2,55);
        String f=fit(B,text,w-32);String str=shorten(f,text,w-32);
        int left=x+(w-m.width(f,str)-22)/2;
        png(id+".icon",add?"ui_plus":"ui_xp",left,add?60:58);
        tx(id+".label",f,add?0xd9ffce:0xc2faff,left+22,65+(f.equals(B)?0:1),str);
        hit(id,x,54,w,27,add?Action.ADD:Action.BUY,-1,text);
    }
    private void tile(View view,int slot,int index){
        String id="cell."+slot;
        int x=slot%2==0?9:182,y=81+slot/2*36;
        if(index>=view.homes.size()){
            png(id,"frei",x-2,y);
            png(id+".art","ui_frei",x+5,y+4);
            label(id+".name",B,0xb5c4db,x+42,y+8,122,tr.apply("Freier Platz"),false);
            label(id+".hint",R,GRAY,x+42,y+22,122,tr.apply("Mit /sethome belegen"),false);
            return;
        }
        Entry e=view.homes.get(index);
        png(id,e.armed?"home_rot":"home",x-2,y);
        png(id+".art","ui_bett",x+4,y+3);
        label(id+".name",B,e.armed?0xffb392:CREAM,x+42,y+8,81,e.name,false);
        String location=e.world+" · "+e.x+", "+e.y+", "+e.z;
        if(e.armed){
            label(id+".location",C,0xffc7ba,x+42,y+22,122,tr.apply("Löschen? Erneut klicken"),false);
        }else{
            String[] parts={e.x+",",e.y+",",String.valueOf(e.z)};
            int dx=x+42;
            int color=switch(e.world){case "Nether"->0xff9a81;case "End"->0xddabff;default->0x88dffa;};
            int ww=m.width(S,e.world);
            String face=R;
            if(m.width(R,parts[0]+parts[1]+parts[2])+ww+10>122)face=S;
            int total=m.width(face,parts[0]+parts[1]+parts[2]);
            int gap=total+ww+10<=122?2:total+ww+8<=122?1:0;
            if(total+ww+6+2*gap<=122){
                tx(id+".world",S,color,dx,y+23,e.world);
                tx(id+".bar",S,0x8097b7,dx+ww+2,y+23,"|");
                dx+=ww+6;
            }else gap=2;
            for(int j=0;j<3;j++){
                tx(id+".xyz"+j,face,0xd1dcef,dx,y+(face.equals(R)?22:23),parts[j]);
                dx+=m.width(face,parts[j])+gap;
            }
        }
        hit(id,x,y,126,36,Action.TELEPORT,index,e.name+" · "+location);
        if(e.canRename){
            png(id+".rename","edit",x+129,y+4);png(id+".pencil","ui_stift",x+131,y+6);
            hit(id+".rename",x+127,y,18,18,Action.RENAME,index,tr.apply("Umbenennen")+" · "+e.name);
        }
        png(id+".delete",e.armed?"sicher":"loeschen",x+149,y+4);
        png(id+".delete.icon",e.armed?"hinweis":"ui_papierkorb",x+151,y+6);
        hit(id+".delete",x+147,y,18,18,e.armed?Action.CONFIRM_DELETE:Action.DELETE,index,
                tr.apply(e.armed?"Löschen bestätigen":"Löschen")+" · "+e.name);
    }
    private void pager(State st,boolean empty){
        if(empty){label("none",L,0xff9088,180,195,322,tr.apply("Kein Home-Platz verfügbar"),true);return;}
        label("page",B,CREAM,180,195,91,tr.apply("Seite")+" "+(st.page+1)+" / "+st.pages,true);
        if(st.pages<2)return;
        for(int d:new int[]{-1,1}){
            int x=d==1?231:101,dst=st.page+d;
            String id=d==1?"next":"prev";
            boolean enabled=dst>=0&&dst<st.pages;
            png(id,enabled?"pfeil":"aus",x,190);
            png(id+".arrow","ui_"+(d==1?"weiter":"zurueck")+(enabled?"":"_inaktiv"),x+10,192);
            if(enabled)hit(id,x,189,28,18,Action.PAGE,dst,tr.apply(d==1?"Weiter":"Zurück"));
        }
    }
    private void footer(State st,List<String> info){
        png("info","meer",9,207);
        label("info.heading",B,GOLD,21,217,72,tr.apply("Mehr Homes"),false);
        if(st.additional>0){
            String str="+"+st.additional+" "+tr.apply(st.additional==1?"weiterer freier Platz":"weitere freie Plätze");
            label("info.free",R,AQUA,97,218,122,str,false);
        }
        int count=info.size(),step=count<=2?15:12;
        for(int i=0;i<count&&i<3;i++){
            String line=info.get(i);
            label("info."+i,R,0xe3e9f8,21,(count<=2?239:235)+step*i,225,line,false);
        }
    }
    private Result render(View v){
        int used=v.homes.size();var state=page(used,v.limit,v.page);
        header(used,v.limit);
        control(true,v.buy==null,tr.apply("Neues Home hier"));
        if(v.buy!=null)control(false,false,v.buy);
        for(int i=0;i<state.count;i++)tile(v,i,state.first+i);
        pager(state,used==0&&state.free==0);
        footer(state,v.info);
        return new Result(state,List.copyOf(layers),List.copyOf(hits));
    }
}
