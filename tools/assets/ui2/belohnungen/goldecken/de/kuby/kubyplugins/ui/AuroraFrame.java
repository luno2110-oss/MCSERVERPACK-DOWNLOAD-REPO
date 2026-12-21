package de.kuby.kubyplugins.ui;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Composes the mirrored gold fittings of the 1080 x 864 Aurora frame at build time. */
public final class AuroraFrame {
    private AuroraFrame() {}
    public static final int WIDTH=1080, HEIGHT=864, CW=48, CH=50;
    // UV breakpoints of the separate transparent gold sprite. Keep step edges on whole texels.
    private static final int[] U = {65,233,394,503,758,1189}, X = {0,8,16,23,34,48};
    private static final int[] U2 = {65,325,503,758,1189}, X2 = {0,21,26,34,48};
    private static final int[] V = {65,240,415,604,836,1189}, Y = {0,10,20,35,39,50};
    private static final int[] V2 = {65,402,604,836,1189}, Y2 = {0,23,35,39,50};
    private static int uv(int i,int[] a,int[] b) {
        int n=1;
        while(i>a[n]) n++;
        return b[n-1]+Math.round((float)(i-a[n-1])*(b[n]-b[n-1])/(a[n]-a[n-1]));
    }
    private static int interp(int a,int b,int i,int start,int end) {
        return a+Math.round((float)(b-a)*Math.max(0,Math.min(end-start,i-start))/(end-start));
    }
    private static int sx(int x,int y) { return interp(uv(x,X,U),uv(x,X2,U2),y,20,35); }
    private static int sy(int x,int y) { return interp(uv(y,Y,V),uv(y,Y2,V2),x,16,34); }
    private static int sample(BufferedImage src,int x,int y) throws IOException {
        int x0=sx(x,y), x1=sx(x+1,y), y0=sy(x,y), y1=sy(x,y+1);
        long r=0,g=0,b=0,w=0;
        for(int j=y0;j<y1;j++) for(int i=x0;i<x1;i++) {
            int p=src.getRGB(i,j), alpha=p>>>24;
            r+=(p>>16&255)*alpha;
            g+=(p>>8&255)*alpha;
            b+=(p&255)*alpha;
            w+=alpha;
        }
        if(w==0) throw new IOException("Empty gold sprite cell "+x+","+y);
        return 0xff000000 | (int)((r+w/2)/w)<<16 | (int)((g+w/2)/w)<<8 | (int)((b+w/2)/w);
    }
    public static boolean transparent(int x,int y) {
        return (y<10 && x<16) || (y<20 && x<8);
    }
    public static boolean gold(int x,int y) {
        return !transparent(x,y) && y<CH && x<(y<23?CW:y<35?34:y<39?26:21);
    }
    public static BufferedImage fitting(Path sprite) throws IOException {
        BufferedImage src=ImageIO.read(sprite.toFile());
        if(src==null || src.getWidth()!=1254 || src.getHeight()!=1254 || !src.getColorModel().hasAlpha())
            throw new IOException("Expected the original Aurora corner sprite");
        BufferedImage tile=new BufferedImage(CW,CH,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<CH;y++) for(int x=0;x<CW;x++) if(gold(x,y)){
            int v=sample(src,x,y);
            tile.setRGB(x,y,v);
        }
        return tile;
    }
    public static void apply(BufferedImage wall,BufferedImage tile) throws IOException {
        if(wall.getWidth()!=WIDTH || wall.getHeight()!=HEIGHT || !wall.getColorModel().hasAlpha() ||
                tile.getWidth()!=CW || tile.getHeight()!=CH) throw new IOException("Unexpected frame format");
        // Preserve the full ink width of all six columns. Continue the blue rails into the
        // old baked-in black matte so even the last column has opaque pixels on every row of tiles.
        for(int y=0;y<HEIGHT;y++) for(int x=0;x<WIDTH;x++){
            int u=Math.min(x,WIDTH-1-x),v=Math.min(y,HEIGHT-1-y);
            int color;
            if(transparent(u,v)) color=0;
            else if(gold(u,v)) color=tile.getRGB(u,v);
            else if(u<3) color=switch(u) {case 0 -> 0xff0a1020;case 1 -> 0xff101b32;default -> 0xff172441;};
            else if(y==0) color=0xff0a1020;
            else if(y>=HEIGHT-4) color=switch(v) {case 0 -> 0xff080e1d;case 1 -> 0xff0c162b;case 2 -> 0xff101c34;default -> 0xff152441;};
            else continue;
            wall.setRGB(x,y,color);
        }
        verify(wall);
    }
    public static void verify(BufferedImage wall) throws IOException {
        for(int y=0;y<HEIGHT;y++) for(int x=0;x<WIDTH;x++){
            int u=Math.min(x,WIDTH-1-x),v=Math.min(y,HEIGHT-1-y);
            int value=wall.getRGB(x,y);
            if((value>>>24)!=(transparent(u,v)?0:255)) throw new IOException("Unexpected alpha at "+x+","+y);
            if(gold(u,v) && (value!=wall.getRGB(u,v) || (value>>16&255)<35))
                throw new IOException("Asymmetric or missing gold at "+x+","+y);
        }
        for(int y=0;y<HEIGHT;y+=108) for(int x=0;x<WIDTH;x+=180){
            boolean ink=false;
            for(int j=y;j<y+108;j++) ink|=(wall.getRGB(x+179,j)>>>24)>0;
            if(!ink) throw new IOException("Changed glyph width at "+x+","+y);
        }
    }
    /** Standalone clean build from the UI2-B test atlas. Inputs are never overwritten. */
    public static void main(String[] args) throws Exception {
        if(args.length!=3)throw new IllegalArgumentException("Expected original PNG, sprite PNG, new PNG");
        byte[] raw=java.nio.file.Files.readAllBytes(Path.of(args[0]));
        var digest=java.security.MessageDigest.getInstance("SHA-256");
        String old=java.util.HexFormat.of().formatHex(digest.digest(raw));
        if(!"cf3e4b57e95a16aa402509011348813a1b1def74abd89b5d52c641a4fe519bcc".equals(old))
            throw new IOException("Unexpected source. Check whether a newer layout is present.");
        var sheet=ImageIO.read(new java.io.ByteArrayInputStream(raw));
        apply(sheet,fitting(Path.of(args[1])));
        try(var out=java.nio.file.Files.newOutputStream(Path.of(args[2]),java.nio.file.StandardOpenOption.CREATE_NEW)){
            if(!ImageIO.write(sheet,"png",out))throw new IOException("PNG writer missing");
        }
    }
}
