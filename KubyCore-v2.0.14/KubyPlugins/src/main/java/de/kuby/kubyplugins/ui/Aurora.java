package de.kuby.kubyplugins.ui;

import java.util.*;
import net.kyori.adventure.text.format.TextColor;

/** Metrics shared by the artwork compiler and the server. All coordinates in GUI pixels. */
public final class Aurora {
    private Aurora(){}
    public static final int WIDTH=360, HEIGHT=288, TILE=0xF7B0, BASE=0xE600, ICON=0xEA00;
    public static final int[] ICON_W={8,11,22,10,49}, ICON_H={10,14,14,10,8};
    static final Map<Character,int[]> LETTERS=new LinkedHashMap<>(KubyType.GLYPHS);
    static final String ABC;
    static {
        add('(',"000002040808080402"); add(')',"000008040202020408");
        add(',',"000000000000000102");add('%',"0000191a0204080b13");
        add('–',"00000000001f000000");add('•',"000000000606000000");
        add('=',"000000001f001f0000");add('&',"00000c12140c15120d");
        add('\'',"000001010000000000");add('…',"000000000000000015");
        add('[',"000007040404040407");add(']',"000007010101010107");
        add('0',"00000e11111111110e"); add('1',"0000040c040404040e");
        add('j',"000001000101010106"); add('k',"000010101214181412");
        add('I',"000007020202020207"); add('J',"00000702020202120c");
        add('g',"000000000f11110f01");add('t',"000004041f04040403");
        add('|',"000001010101010101");add('l',"000002020202020201");
        add('m',"00000000362d212121");
        add('w',"000000002121212d12");add('u',"00000000111111110f");
        add('ü',"00000a00111111110f");add('r',"000000000b0c080808");
        add('€',"000007081e081e0807");add('’',"000001010000000000");
        add('#',"00000a0a1f0a1f0a0a");
        StringBuilder abc=new StringBuilder(); LETTERS.keySet().forEach(abc::append);
        ABC=abc.toString();
        if (ABC.length()>128) throw new IllegalStateException("charset");
    }
    private static void add(char ch,String code){
        int[] bits=new int[9];
        for(int i=0;i<9;i++)bits[i]=Integer.parseInt(code.substring(2*i,2*i+2),16);
        LETTERS.put(ch,bits);
    }
    public enum Face {
        TITLE(37,12,5,0), FEATURE(27,8,2,1), STRONG(20,6,1,2), REGULAR(18,5,0,2),
        COMPACT(18,5,1,2), SMALL(15,4,0,2), FIGURE(21,6,3,2), LABEL(21,6,1,2);
        final int cap,normal,weight,palette;
        public final int asc,cell;
        Face(int px,int advance,int thick,int palette){
            this.cap=px;this.normal=advance;this.weight=thick;this.palette=palette;
            asc=(px*2+20)/21;cell=asc+(px+px/6+6)/3;
        }
        public int code(char ch){return BASE+128*ordinal()+ABC.indexOf(ch);}
        public int advance(char ch){
            if(ch==' ')return 4;
            int n=KubyType.ink(LETTERS.get(ch));
            if(ch=='1')n=5;
            if(ch=='I' && this==TITLE)n=3;
            if(ch=='i'||ch=='l')return this==SMALL?2:3;
            if(ch=='|')return 2;
            if(ch=='t'&&normal==6)return 5;
            if(ch=='.'||ch==':'||ch=='!')return Math.max(2,normal/2);
            return Math.max(2,(int)Math.round(1+(normal-1)*n/5.0));
        }
        public int width(String s){int w=0; for(char c:s.toCharArray())w+=advance(c);return w;}
        public String encode(String s){
            var b=new StringBuilder();
            for(char c:s.toCharArray()) b.append((char)(c==' '?KubyType.SPACE:code(c)));
            return b.toString();
        }
    }
    public static String letters(String in){
        var b=new StringBuilder();
        for(char c:in.toCharArray())b.append(c==' '||ABC.indexOf(c)>=0?c:'?');
        return b.toString();
    }
    public static Face fit(Face requested,String s,int max){
        if(requested.width(s)<=max)return requested;
        if(Face.COMPACT.width(s)<=max)return Face.COMPACT;
        return Face.SMALL;
    }
    public static int place(Canvas c,int x,int y,int max,boolean centered,String text,Face initial,int rgb){
        String s=letters(text);
        Face f=fit(initial,s,max);
        if(f.width(s)>max){
            while(!s.isEmpty()&&f.width(s+"…")>max)s=s.substring(0,s.length()-1);
            s=s.stripTrailing()+"…";
        }
        int w=f.width(s);
        int start=centered?x-(w-1)/2:x;
        if(start<0||start+w>WIDTH+1||y-f.asc<0||y-f.asc+f.cell>HEIGHT)
            throw new IllegalArgumentException("Text bounds "+s);
        c.auroraLabel(start,y-f.asc,w,f.cell,f.encode(s),s,TextColor.color(rgb));
        return w;
    }
}
