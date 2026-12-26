package de.inventarmakros;

import java.util.List;
import static de.inventarmakros.Ui.Box;
import static de.inventarmakros.Ui.Icon;
import static de.inventarmakros.Ui.BUTTON_H;
import static de.inventarmakros.Ui.GAP;

/** GUI coordinates shared by drawing, hit-testing, scroll tracks and keyboard suggestions. */
record OverlayLayout(int toolsX,int toolsWidth,int travelWidth,int chatWidth) {
    static final int HEADER=21;
    static OverlayLayout of(int width,int inventoryWidth) {
        int room=(width-inventoryWidth)/2-2;
        int chat=Math.clamp(room,72,232);
        if (room>=198) {
            int rail=Math.min(238,room);
            int travel=Math.clamp(rail*132/238,116,132);
            return new OverlayLayout(width-rail,rail-travel,travel,chat);
        }
        // Split the controls on small screens and in extra-wide inventories.
        return new OverlayLayout(0,Math.clamp(room,70,106),Math.clamp(room,112,132),chat);
    }
    boolean grouped() { return toolsX>0; }
    int rightWidth() { return grouped()?toolsWidth+travelWidth:travelWidth; }
    int homesWidth() { return travelWidth/2-3; }

    record Metrics(int pad,int gap) {
        int step() { return BUTTON_H+gap; }
        int footer() { return BUTTON_H+2*pad; }
        int top() { return pad+5*step()+GAP; }
        int listHeight(int h) { return h-top()-footer(); }
    }
    static Metrics metrics(int height) {
        if (height<300) return new Metrics(3,GAP);
        if (height<380) return new Metrics(4,GAP);
        return new Metrics(6,3);
    }

    record Action(Box box,Icon icon,String label,String command) {}
    record Pets(Box compactMenu,Box rail,List<Action> actions) {
        boolean menuAt(double x,double y) {
            return compactMenu!=null && compactMenu.has(x,y);
        }
        Action at(double x,double y) {
            for (var a:actions) if (a.box.has(x,y)) return a;
            return null;
        }
    }

    Pets pets(int height) {
        // On split layouts the switches already occupy the upper left corner.
        if (!grouped()) return new Pets(new Box(toolsWidth+2,14,30,BUTTON_H),null,List.of());
        var m=metrics(height);
        int pad=m.pad(),step=m.step(),gap=m.gap(),w=84;
        var rail=new Box(0,0,2*w+2*pad+gap,2*pad+3*step+BUTTON_H);
        return new Pets(null,rail,List.of(
            new Action(rail.part(pad+w+gap,pad,w,BUTTON_H),Icon.HOME,"Petshop","petshop"),
            new Action(rail.part(pad,pad+step,w,BUTTON_H),Icon.FLAG,"Rufen","petcall"),
            new Action(rail.part(pad+w+gap,pad+step,w,BUTTON_H),Icon.UNDO,"Wegschicken","petsa"),
            new Action(rail.part(pad,pad+2*step,w,BUTTON_H),Icon.BOOK,"Status","petinfo"),
            new Action(rail.part(pad+w+gap,pad+2*step,w,BUTTON_H),Icon.BAG,"Inventar","petinventory"),
            new Action(rail.part(pad,pad+3*step,w,BUTTON_H),Icon.CHEST,"Lager","psw"),
            new Action(rail.part(pad+w+gap,pad+3*step,w,BUTTON_H),Icon.PLANT,"Skilltree","pcst")));
    }

    record Controls(List<Action> actions,Box filters,int filterRows,int filterHeight,int chatTop,
                    Box mixSwitch,
                    Box homes,Box warps,Box rail,Box tools,Ui.Links links,Box settings,int storageY,int questsY,int stationsY) {
        Action at(double x,double y) {
            for (Action action:actions) if (action.box.has(x,y)) return action;
            return null;
        }
    }

    Controls controls(int width,int height,Settings cfg) {
        Metrics m=metrics(height);
        int right=width-travelWidth, left=width-rightWidth();
        int pad=m.pad(), step=m.step(), bh=BUTTON_H, gap=m.gap();
        int half=(rightWidth()-2*pad-2*gap)/2;
        int tw=grouped()?half:toolsWidth-2*pad;
        int tx=toolsX+pad, rx=grouped()?tx+tw+2*gap:right+pad;
        int rw=width-rx-pad;

        // The switches align with travel. Storage, quests and crafting have their own dividers.
        int groupGap=pad*2, storage=grouped()?2*step+groupGap:0;
        int end=height-(grouped()?m.footer():Chat.MIN_HEIGHT+2);
        int available=end-m.top()-HEADER-storage-2*groupGap-4*step;
        int filterHeight=Math.max(1,Math.min(available,cfg.rowHeight(20)));
        int rows=Math.clamp(available/filterHeight,1,9);
        Box filters=new Box(toolsX,m.top(),toolsWidth,HEADER+rows*filterHeight);
        int storageY=filters.y()+filters.h()+groupGap;
        int quests=filters.y()+filters.h()+storage+groupGap;
        int stations=quests+step+groupGap;
        int belowWidth=toolsWidth-2*pad;
        Box backpack,ender;
        if (grouped()) {
            backpack=new Box(tx,storageY,belowWidth,bh);
            ender=new Box(tx,storageY+step,belowWidth,bh);
        } else {
            int w=Math.min(78,(right-toolsWidth-4)/2);
            int x=Math.min(width/2-w-1,right-2*w-3);
            backpack=new Box(x,1,w,bh);
            ender=new Box(x+w+2,1,w,bh);
        }

        List<Action> actions=List.of(
            new Action(new Box(tx,pad,tw,bh),Icon.MAGNET,"Magnet",ServerToggles.MAGNET),
            new Action(new Box(tx,pad+step,tw,bh),Icon.PICK,"Autotool",ServerToggles.TOOL),
            new Action(new Box(tx,pad+2*step,tw,bh),Icon.FILTER,"Filter",ServerToggles.FILTER),
            new Action(new Box(tx,pad+4*step,tw,bh),Icon.WING,"Fliegen",ServerToggles.FLY),
            new Action(backpack,Icon.BAG,"Rucksack","pv"),
            new Action(ender,Icon.CHEST,"Enderchest","ec"),
            new Action(new Box(tx,quests,belowWidth,bh),Icon.BOOK,"Angenommene Quests","quests tagebuch"),
            new Action(new Box(tx,stations,belowWidth,bh),Icon.BENCH,"Werkbank","wb"),
            new Action(new Box(tx,stations+step,belowWidth,bh),Icon.SAW,"Stonecutter","sc"),
            new Action(new Box(tx,stations+2*step,belowWidth,bh),Icon.SMITHING,"Smithingtable","st"),
            new Action(new Box(rx,pad,rw,bh),Icon.FLAG,"Spawn","spawn"),
            new Action(new Box(rx,pad+step,rw,bh),Icon.PLANT,"Farmwelt","warp farm"),
            new Action(new Box(rx,pad+2*step,rw,bh),Icon.FIRE,"Nether","warp nether"),
            new Action(new Box(rx,pad+3*step,rw,bh),Icon.UNDO,"Zurück","back"),
            new Action(new Box(rx,pad+4*step,rw,bh),Icon.CLOCK,"Flugzeit",FlightBalance.COMMAND));

        int linkY=height-m.footer()+pad;
        int side=grouped()?18:13;
        int icons=width-pad-4*side-3*GAP;
        Box settings=new Box(icons,linkY,side,bh);
        Ui.Links links=new Ui.Links(new Box(left+pad,linkY,Math.min(80,icons-left-pad-GAP),bh),
            new Box(icons+side+GAP,linkY,side,bh),new Box(icons+2*(side+GAP),linkY,side,bh),
            new Box(width-pad-side,linkY,side,bh));
        int mixY=pad+3*step;
        Box mixSwitch=new Box(tx,mixY,tw,bh);
        int chatTop=grouped()?pets(height).rail().h()+gap:stations+3*step+2;
        return new Controls(actions,filters,rows,filterHeight,chatTop,mixSwitch,
            new Box(right,m.top(),homesWidth(),m.listHeight(height)),
            new Box(right+homesWidth(),m.top(),travelWidth-homesWidth(),m.listHeight(height)),
            new Box(left,0,rightWidth(),height),grouped()?null:new Box(0,0,toolsWidth,chatTop-2),
            links,settings,grouped()?storageY:-1,quests,stations);
    }

    Chat chat(int height,int top,Settings settings) {
        return Chat.of(chatWidth,height,top,settings.chatScale,settings.chatLines);
    }

    record Chat(Box panel,Box history,Box input,Box send,int rows,int lineHeight,int heading,float zoom) {
        static final int MIN_HEIGHT=59;
        static Chat of(int width,int height,int top,int percent,int requestedLines) {
            float zoom=percent/100f;
            int available=height-top;
            boolean compact=available<125;
            int pad=compact?2:6, inputHeight=Math.max(compact?15:19,(int)Math.ceil(12*zoom)+2);
            int heading=available<82?0:compact?17:21;
            int normal=compact?10:12, space=compact?2:4;
            int line=Math.max(1,Math.round(normal*zoom));
            int y=height-pad-inputHeight;
            // Only constrain the current view. The desired number of lines survives smaller windows.
            int rows=Math.clamp(requestedLines,1,Math.max(1,(y-top-heading-space)/line));
            // Even a single tiny line must leave room for a status message or one Tab suggestion.
            int minHistory=Math.max(13,(int)Math.ceil(12*zoom));
            int start=y-Math.max(minHistory,rows*line+space);
            int sendWidth=width<118?Math.min(36,width/3):50;
            Box input=new Box(pad,y,width-2*pad-sendWidth-3,inputHeight);
            Box send=new Box(width-pad-sendWidth,y+(inputHeight-BUTTON_H)/2,sendWidth,BUTTON_H);
            return new Chat(new Box(0,start-heading,width,height-start+heading),
                new Box(0,start,width,y-start),input,send,rows,line,heading,zoom);
        }
        float textScale() { return 0.75f*zoom; }
        int fieldWidth() { return Math.max(1,(int)Math.floor((input.w()-8)/zoom)); }
        int anchorX() { return input.x()+4; }
        int anchorY(boolean suggestions) { return input.y()+(suggestions?0:input.h()/2); }
        double widgetX(double x) { return anchorX()+(x-anchorX())/zoom; }
        double widgetY(double y,boolean suggestions,int height) {
            int origin=anchorY(suggestions);
            return origin+(y-origin)/zoom+(suggestions?suggestionShift(height):0);
        }
        int suggestionShift(int height) { return height-15-input.y(); }
    }
}
