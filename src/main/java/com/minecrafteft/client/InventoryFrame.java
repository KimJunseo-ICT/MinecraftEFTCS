package com.minecrafteft.client;

import com.minecrafteft.MinecraftEFTMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Shared tablet housing in screen coordinates. Slot input uses the same inner display as rendering. */
public final class InventoryFrame {
    private static final ResourceLocation GRID=ResourceLocation.fromNamespaceAndPath(MinecraftEFTMod.MOD_ID,"textures/gui/tablet_grid.png");
    private InventoryFrame() { }

    public record Bounds(int left,int top,int width,int height) {
        public boolean contains(double x,double y) {
            return x>=left && x<left+width && y>=top && y<top+height;
        }
        public int right() { return left+width; }
        public int bottom() { return top+height; }
        Bounds inset(int pad) { return new Bounds(left+pad,top+pad,Math.max(1,width-pad*2),Math.max(1,height-pad*2)); }
    }
    public record Placement(double scale,double offsetX,double offsetY) { }
    public static Bounds bounds(int width,int height) {
        int left=Math.max(2,(int)Math.round(width*.006)),top=Math.max(2,(int)Math.round(height*.015));
        return new Bounds(left,top,Math.max(1,width-left*2),Math.max(1,(int)Math.round(height*.93)-top));
    }
    private static int rim(int height) { return Math.max(5,Math.min(10,(int)Math.round(height*.024))); }
    public static Bounds glass(int width,int height) { return bounds(width,height).inset(rim(height)+1); }
    public static Bounds content(int width,int height,boolean tabs) {
        var b=glass(width,height).inset(2);
        int header=tabs?18:0;
        return new Bounds(b.left,b.top+header,b.width,Math.max(1,b.height-header));
    }
    public static Placement fit(int width,int height,int contentWidth,int contentHeight,int leftPos,int topPos) {
        return fit(content(width,height,false),contentWidth,contentHeight,leftPos,topPos);
    }
    public static Placement fit(Bounds area,int contentWidth,int contentHeight,int leftPos,int topPos) {
        double scale=Math.max(.01,Math.min(area.width/(double)contentWidth,area.height/(double)contentHeight));
        return new Placement(scale,area.left+area.width/2D-(leftPos+contentWidth/2D)*scale,
                area.top+area.height/2D-(topPos+contentHeight/2D)*scale);
    }
    private static void bevel(GuiGraphics g,Bounds b,int cut,int color) {
        cut=Math.max(0,Math.min(cut,Math.min(b.width,b.height)/2));
        g.fill(b.left,b.top+cut,b.right(),b.bottom()-cut,color);
        for(int i=0;i<cut;i++) {
            int trim=cut-i;
            g.fill(b.left+trim,b.top+i,b.right()-trim,b.top+i+1,color);
            g.fill(b.left+trim,b.bottom()-i-1,b.right()-trim,b.bottom()-i,color);
        }
    }
    public static void grid(GuiGraphics g,int x,int y,int w,int h) {
        g.blit(GRID,x,y,w,h,0F,0F,w,h,96,96);
    }
    public static void panel(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x,y,x+w,y+h,0xFF637A7B);
        if(w>=72 && h>=64) grid(g,x+1,y+1,w-2,h-2);
        else g.fill(x+1,y+1,x+w-1,y+h-1,0xFF182931);
    }
    public static void draw(GuiGraphics g,int width,int height) {
        var b=bounds(width,height);
        int rim=rim(height);
        bevel(g,b,rim,0xFF141711);
        bevel(g,b.inset(1),rim-1,0xFF777B61);
        bevel(g,b.inset(2),rim-2,0xFF4A4B3B);
        bevel(g,b.inset(rim-2),3,0xFF292E26);
        bevel(g,b.inset(rim),2,0xFF71827A);
        var display=glass(width,height);
        grid(g,display.left,display.top,display.width,display.height);
        // Rubber guards wrap the four corners. The metal strip and fastener stay outside the glass.
        for(int side=0;side<2;side++) for(int end=0;end<2;end++) {
            int x=side==0?b.left:b.right()-rim*4,y=end==0?b.top:b.bottom()-rim;
            bevel(g,new Bounds(x,y,rim*4,rim),3,0xFF202522);
            g.fill(x+4,y+1,x+rim*4-4,y+2,0xFF474C42);
            int pin=side==0?x+rim:x+rim*3-3;
            g.fill(pin,y+rim/2-1,pin+3,y+rim/2+2,0xFF758075);
            g.fill(pin,y+rim/2,pin+2,y+rim/2+1,0xFF292D28);
        }
        int ledX=b.right()-rim*6-11,ledY=b.bottom()-(rim+2)/2;
        g.fill(ledX-1,ledY-1,ledX+10,ledY+3,0xFF292E25);
        g.fill(ledX,ledY,ledX+4,ledY+2,0xFFACCE8A);
        g.fill(ledX+6,ledY,ledX+9,ledY+2,0xFF827B4D);
    }
}
