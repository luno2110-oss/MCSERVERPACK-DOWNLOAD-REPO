package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.ui.Aurora;
import de.kuby.kubyplugins.ui.BugUi;
import de.kuby.kubyplugins.ui.Canvas;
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
    private static final int[] PRIZES={100,180,262};
    private static final String[] NAMES={"Beta-Tester","Beta-Kappe","Beta-Funken"}, TYPES={"Titel","Hut","Spur"};
    private final Canvas c;
    private RewardPanel(Canvas c){this.c=c;}
    private static String tr(String s){return Aurora.letters(I18n.ctx(s));}
    private void label(int mid,int y,int max,String s,Aurora.Face face,int color){
        Aurora.place(c,mid,y,max,true,s,face,color);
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
    /** motions: ein zweiter Himmel mit ziehenden Wolken, bewegte Pflanzen und Lichter über der Platte (Archiv „Kuby-Bugmenue“). */
    public static Canvas render(BugScreen.View v,long money,Function<BugScreen.Tab,Consumer<Player>> nav,Consumer<Player> close,boolean motions){
        BugUi u=BugScreen.page(v,"Belohnungen","Belohnungen",v.live()?"Ausgezahlte Juwelen je Bug":"Juwelen je bestätigtem Bug",
            de.kuby.kubyplugins.ui.JewelUi.SOFT,BugScreen.Tab.BELOHNUNG,nav,close);
        u.plate("lohn",false);
        if(motions)u.scene("lohn",0,15);
        RewardPanel panel=new RewardPanel(u.canvas());
        panel.cards(v); panel.detail(v,money);
        return panel.c;
    }
}
