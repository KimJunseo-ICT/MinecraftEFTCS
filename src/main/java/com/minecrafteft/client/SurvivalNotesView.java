package com.minecrafteft.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import static com.minecrafteft.client.SurvivalNote.text;

/** The three panes own independent pixel scroll positions. Text and links use the same wrapped lines. */
final class SurvivalNotesView {
    private static final int TEXT=0xFFE2EBE9, MUTED=0xFFAABDBB, ACCENT=0xFFB7D3AC;
    private static final int GAP=4, ROW=26;
    private final Pane categories=new Pane(), entries=new Pane(), detail=new Pane();
    private List<SurvivalNote> matches=SurvivalNote.find("");
    private SurvivalNote selected=matches.get(0);
    private final List<Line> lines=new ArrayList<>();
    private Font font;
    private EditBox search;
    private Pane dragging;
    private double grab;
    private int dividerY=-1;
    private record Line(int x,int y,FormattedCharSequence text,int color) { }

    private static final class Pane {
        InventoryFrame.Bounds bounds;
        int scroll,total;
        void layout(int x,int y,int width,int height) {
            bounds=new InventoryFrame.Bounds(x,y,Math.max(1,width),Math.max(1,height));
        }
        void content(int height) { total=Math.max(bounds.height(),height); scrollTo(scroll); }
        void scrollTo(int value) { scroll=Math.max(0,Math.min(value,total-bounds.height())); }
        StashScrollbar bar() {
            return new StashScrollbar(bounds.right()-4,bounds.top()+1,3,Math.max(1,bounds.height()-2),total,bounds.height(),scroll);
        }
        void clip(GuiGraphics g) {
            g.enableScissor(bounds.left()+1,bounds.top()+1,bounds.right()-4,bounds.bottom()-1);
        }
        void frame(GuiGraphics g) {
            g.fill(bounds.left(),bounds.top(),bounds.right(),bounds.bottom(),0xFF657B78);
            InventoryFrame.grid(g,bounds.left()+1,bounds.top()+1,bounds.width()-2,bounds.height()-2);
        }
        void thumb(GuiGraphics g) {
            var b=bar();
            if(b.maxRow()>0) {
                g.fill(b.x(),b.y(),b.x()+b.width(),b.y()+b.height(),0xFF263A40);
                g.fill(b.x(),b.thumbY(),b.x()+b.width(),b.thumbY()+b.thumbHeight(),0xFF92AFAC);
            }
        }
    }

    void init(Font font,InventoryFrame.Bounds area) {
        this.font=font;
        String previous=search==null?"":search.getValue();
        int x=area.left()+2,y=area.top()+2,h=Math.max(1,area.height()-4),w=area.width()-4;
        int left=w*22/100, middle=w*26/100;
        categories.layout(x,y,left,h);
        int listX=x+left+GAP;
        entries.layout(listX,y+18,middle,h-18);
        detail.layout(listX+middle+GAP,y,w-left-middle-2*GAP,h);
        search=new EditBox(font,listX+2,y+2,middle-4,14,text("search"));
        search.setMaxLength(96);
        search.setHint(text("search").withStyle(style->style.withColor(0x93AAA9)));
        search.setValue(previous);
        search.setResponder(this::filter);
        categories.content(ROW+6);
        entries.content(matches.size()*ROW+6);
        rebuildDetail();
        dragging=null;
    }
    private void filter(String query) {
        matches=SurvivalNote.find(query);
        entries.scrollTo(0);
        entries.content(matches.size()*ROW+6);
        select(matches.contains(selected)?selected:matches.stream().findFirst().orElse(null));
    }
    private void select(SurvivalNote next) {
        selected=next;
        detail.scrollTo(0);
        rebuildDetail();
    }
    private int paragraph(Component content,int x,int y,int color) {
        for(var line:font.split(content,Math.max(10,detail.bounds.width()-x-9))) {
            lines.add(new Line(x,y,line,color));
            y+=font.lineHeight+2;
        }
        return y;
    }
    private int section(String key,int y) {
        return paragraph(text(key).withStyle(s->s.withBold(true)),7,y+7,ACCENT)+2;
    }
    private void rebuildDetail() {
        lines.clear();
        dividerY=-1;
        int y=7;
        if(selected!=null) {
            int titleBottom=paragraph(Component.literal(selected.title()).withStyle(s->s.withBold(true)),52,12,TEXT);
            var meta=Component.empty().append(text("type")).append(" · ").append(text("category")).append(" › ").append(text(selected.group));
            if(selected.risk!=SurvivalNote.Risk.NONE) meta.append("  |  ").append(text("risk")).append(" · ")
                    .append(Component.literal(selected.risk.label).withStyle(s->s.withColor(selected.risk.color)));
            y=Math.max(57,paragraph(meta,52,Math.max(26,titleBottom+2),MUTED)+9);
            y=paragraph(selected.field("desc"),7,y,TEXT);
            dividerY=y+8;
            y=dividerY+1;
            y=paragraph(selected.field("cause"),7,section("cause",y),TEXT);
            y=paragraph(selected.field("duration"),7,section("duration",y),TEXT);
            y=section("details",y);
            for(String line:selected.field("details").getString().split("\n"))
                y=paragraph(SurvivalNote.linkedText(line),line.startsWith("→")?16:7,y,TEXT)+3;
        }
        detail.content(y+8);
    }
    void render(GuiGraphics g,int mx,int my,float partial) {
        categories.frame(g);entries.frame(g);detail.frame(g);
        categories.clip(g);
        button(g,categories,0,"status_effect",text("category").getString(),true,mx,my);
        g.disableScissor();categories.thumb(g);
        search.render(g,mx,my,partial);
        entries.clip(g);
        for(int i=0;i<matches.size();i++) {
            var note=matches.get(i);
            button(g,entries,i,note.icon,note.label(),note==selected,mx,my);
        }
        if(matches.isEmpty()) {
            int y=entries.bounds.top()+7;
            for(var line:font.split(text("empty"),Math.max(1,entries.bounds.width()-12))) {
                g.drawString(font,line,entries.bounds.left()+5,y,MUTED,false);y+=font.lineHeight+1;
            }
        }
        g.disableScissor();entries.thumb(g);
        detail.clip(g);
        int x=detail.bounds.left(),base=detail.bounds.top()-detail.scroll;
        if(selected!=null && base+46>=detail.bounds.top()) StatusPresentation.icon(g,selected.icon,x+8,base+8,38,1);
        if(dividerY>=0) {
            int lineY=base+dividerY;
            if(lineY>=detail.bounds.top() && lineY<detail.bounds.bottom())
                g.fill(x+6,lineY,detail.bounds.right()-7,lineY+1,0xFFD6E5E1);
        }
        for(var line:lines) {
            int y=base+line.y;
            if(y+font.lineHeight>=detail.bounds.top() && y<detail.bounds.bottom())
                g.drawString(font,line.text,x+line.x,y,line.color,false);
        }
        g.disableScissor();detail.thumb(g);
    }
    private void button(GuiGraphics g,Pane pane,int index,String icon,String label,boolean active,int mx,int my) {
        var b=pane.bounds;
        int top=b.top()+3+index*ROW-pane.scroll, bottom=top+ROW-2;
        if(bottom<=b.top() || top>=b.bottom()) return;
        boolean hover=b.contains(mx,my) && my>=top && my<bottom;
        int x=b.left()+3,right=b.right()-5;
        g.fill(x,top,right,bottom,active?0xFF8CA99F:0xFF52696B);
        g.fill(x+1,top+1,right-1,bottom-1,active?0xFF304A49:hover?0xFF294045:0xFF182B33);
        if(active) g.fill(x,top,x+2,bottom,ACCENT);
        StatusPresentation.icon(g,icon,x+3,top+3,17,1);
        int available=Math.max(1,right-x-24);
        float scale=Math.min(.85F,available/(float)Math.max(1,font.width(label)));
        LoadoutPanel.small(g,label,x+22,top+(int)((ROW-2-font.lineHeight*scale)/2),scale,TEXT);
    }
    boolean click(double x,double y,int button) {
        boolean field=search.isMouseOver(x,y);
        search.setFocused(field);
        if(field) return search.mouseClicked(x,y,button);
        if(button!=0) return false;
        for(var pane:List.of(categories,entries,detail)) {
            var b=pane.bar();
            if(b.contains(x,y)) {
                dragging=pane;grab=b.onThumb(y)?y-b.thumbY():b.thumbHeight()/2D;
                pane.scrollTo(b.rowAt(y,grab));return true;
            }
        }
        if(categories.bounds.contains(x,y) && y>=categories.bounds.top()+3-categories.scroll
                && y<categories.bounds.top()+ROW+1-categories.scroll) {
            search.setValue("");return true;
        }
        if(entries.bounds.contains(x,y)) {
            int offset=(int)Math.floor(y-entries.bounds.top()-3+entries.scroll);
            if(offset>=0 && offset/ROW<matches.size() && offset%ROW<ROW-2) select(matches.get(offset/ROW));
            return true;
        }
        if(detail.bounds.contains(x,y)) {
            for(var line:lines) {
                int dx=(int)Math.floor(x-detail.bounds.left()-line.x);
                double dy=y-detail.bounds.top()+detail.scroll-line.y;
                if(dy<0 || dy>=font.lineHeight || dx<0 || dx>=font.width(line.text)) continue;
                var style=font.getSplitter().componentStyleAtWidth(line.text,dx);
                if(style!=null && style.getInsertion()!=null) {
                    var target=SurvivalNote.valueOf(style.getInsertion());
                    if(!matches.contains(target)) search.setValue("");
                    select(target);
                    int row=matches.indexOf(target)*ROW;
                    if(row<entries.scroll || row+ROW+6>entries.scroll+entries.bounds.height()) entries.scrollTo(row);
                    break;
                }
            }
            return true;
        }
        return false;
    }
    boolean scroll(double x,double y,double amount) {
        for(var pane:List.of(categories,entries,detail)) {
            if(pane.bounds.contains(x,y) || pane==entries && search.isMouseOver(x,y)) {
                pane.scrollTo(pane.scroll-(int)Math.round(amount*18));return true;
            }
        }
        return false;
    }
    boolean drag(double y) {
        if(dragging==null) return false;
        dragging.scrollTo(dragging.bar().rowAt(y,grab));return true;
    }
    void release() { dragging=null; }
    void blur() { release();search.setFocused(false); }
    void tick() { search.tick(); }
    boolean keyPressed(int key,int scan,int modifiers) {
        if(!search.isFocused()) return false;
        if(key==GLFW.GLFW_KEY_ESCAPE || key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER) search.setFocused(false);
        else search.keyPressed(key,scan,modifiers);
        return true;
    }
    boolean charTyped(char c,int modifiers) { return search.isFocused() && search.charTyped(c,modifiers); }
}
