package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.ui.Aurora;
import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.I18n;
import java.util.*;
import java.util.function.*;
import org.bukkit.entity.Player;
import static de.kuby.kubyplugins.ui.Aurora.Face.*;
import static de.kuby.kubyplugins.beta.BugScreen.num;

/** 360 x 288 GUI units, origin at the upper left gold corner. No text is baked into the artwork. */
public final class RewardPanel {
    private static final int CREAM=0xfff0ce, WHITE=0xf5f8ff, MUTED=0xbfcade, CYAN=0x6ef3ff, GOLD=0xffdf71;
    private static final int[] TIER={0x8be2ff,0xffdb63,0xff9b58,0xff5d7b,0xf2a4ff};
    private static final int[] MID={44,112,181,249,318};
    private static final int[] LEFT={14,98,182,266}, TAB_WIDTH={80,80,81,81};
    private static final int[] PRIZES={100,180,262};
    private static final String[] NAMES={"Beta-Tester","Beta-Kappe","Beta-Funken"}, TYPES={"Titel","Hut","Spur"};
    private final Canvas c=new Canvas(Aurora.WIDTH).heading("Belohnungen",net.kyori.adventure.text.format.TextColor.color(CYAN));
    private static String tr(String s){return Aurora.letters(I18n.ctx(s));}
    private void label(int mid,int y,int max,String s,Aurora.Face face,int color){
        Aurora.place(c,mid,y,max,true,s,face,color);
    }
    private static String shortNum(long n){
        if(n<1000000L)return num(n);
        String[] scales={"","k","M","Mrd.","Bio.","Brd.","Tr."};
        double a=n;int i=0;
        while(a>=1000&&i<scales.length-1){a/=1000;i++;}
        return String.format(Locale.GERMANY,a>=100?"%.0f%s":"%.1f%s",a,scales[i]);
    }
    private void header(BugScreen.View v,Function<BugScreen.Tab,Consumer<Player>> nav){
        Aurora.place(c,62,8,209,false,tr("Belohnungen").toUpperCase(Locale.ROOT),TITLE,0xffffff);
        Aurora.place(c,62,28,206,false,tr(v.live()?"Ausgezahlte Juwelen je Bug":"Juwelen je bestätigtem Bug"),LABEL,MUTED);
        String wallet=num(v.jewels());
        if(SMALL.width(wallet)>32){
            wallet=shortNum(v.jewels());
            c.action(279,13,44,19,null,tr(v.live()?"Ausgezahlt":"Deine Juwelen")+" · "+num(v.jewels()));
        }
        boolean big=FIGURE.width(wallet)<=22;
        c.auroraSymbol(big?283:280,big?16:18,big?1:0);
        label(big?308:305,big?19:20,big?23:32,wallet,big?FIGURE:COMPACT,GOLD);
        c.auroraSymbol(334,17,3);
        if(nav!=null)c.auroraHit(329,18,19,UiDialog::close,"Schließen");
        var tabs=BugScreen.Tab.values();
        for(int i=0;i<tabs.length;i++){
            var tab=tabs[i];
            boolean active=tab==BugScreen.Tab.BELOHNUNG;
            String name=tr(tab.label);
            if(tab==BugScreen.Tab.MEINE&&!v.mine().isEmpty())name+=" ("+v.mine().size()+")";
            label(LEFT[i]+TAB_WIDTH[i]/2,49,TAB_WIDTH[i]-5,name,STRONG,active?GOLD:WHITE);
            if(!active&&nav!=null)c.auroraHit(LEFT[i],45,TAB_WIDTH[i],nav.apply(tab),tab.label);
        }
    }
    private void cards(BugScreen.View v){
        var tiers=BugBounty.Severity.tiers();
        if(tiers.size()!=5)throw new IllegalStateException("Expected 5 severity tiers");
        for(int i=0;i<5;i++){
            var tier=tiers.get(i);
            int x=MID[i];
            label(x,113,62,tr(tier.label),STRONG,TIER[i]);
            String val=num(i<v.rewards().length?v.rewards()[i]:tier.def);
            var f=Aurora.fit(FIGURE,val,51);
            int left=x-(f.width(val)+12)/2;
            c.auroraSymbol(left,123,0);
            Aurora.place(c,left+12,125,51,false,val,f,WHITE);
        }
    }
    private void bonus(int x,int value,String text){
        String n="+"+num(value), suffix=tr(text);
        var f=STRONG.width(n)+REGULAR.width(suffix)>156?SMALL:STRONG;
        var body=f==SMALL?SMALL:REGULAR;
        int left=x-(f.width(n)+4+body.width(suffix))/2;
        Aurora.place(c,left,143,90,false,n,f,x>=180?GOLD:CYAN);
        Aurora.place(c,left+f.width(n)+4,143,115,false,suffix,body,WHITE);
    }
    private void detail(BugScreen.View v,long money){
        if(v.areaBonus()>0){
            bonus(99,v.areaBonus(),"für deine Aufgabe");
            label(180,143,10,"|",REGULAR,0x65768c);
        }
        bonus(v.areaBonus()>0?260:180,v.dup(),"für Doppelfunde");
        String roles=v.roles().isEmpty()?tr("noch keine"):String.join(", ",v.roles().stream().map(BugBounty::areaLabel).map(RewardPanel::tr).toList());
        String task=tr("Deine Aufgabe")+": "+roles;
        if(v.cap()>0)task+="   ·   "+tr("Limit")+" "+num(v.cap());
        label(180,153,338,task,REGULAR,MUTED);
        String badge=tr(v.live()?"Deine Abzeichen · erhalten":"Exklusiv für alle Tester");
        if(FEATURE.width(badge)<=177){
            c.auroraSymbol(35,168,4);
            c.auroraSymbol(276,168,4);
        }
        label(180,167,250,badge,FEATURE,0xffffff);
        for(int i=0;i<3;i++){
            label(PRIZES[i],216,76,tr(NAMES[i]),STRONG,i==1?0xf9a8ff:CYAN);
            label(PRIZES[i],228,62,tr(TYPES[i]),REGULAR,MUTED);
        }
        String award=tr("Top 3 der Bug-Jäger")+": "+tr("Titel")+" Epic Tester "+tr("und")+" "+num(money)+" $";
        var face=Aurora.fit(STRONG,award,298);
        int start=180-(face.width(award)+28)/2;
        c.auroraSymbol(start,255,2);
        Aurora.place(c,start+28,258,298,false,award,face,GOLD);
    }
    public static Canvas render(BugScreen.View v,long money,Function<BugScreen.Tab,Consumer<Player>> nav){
        RewardPanel panel=new RewardPanel();
        panel.c.auroraSurface();
        panel.header(v,nav); panel.cards(v); panel.detail(v,money);
        return panel.c;
    }
}
