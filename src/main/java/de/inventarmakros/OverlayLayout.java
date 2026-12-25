package de.inventarmakros;

import java.util.List;
import static de.inventarmakros.Settings.BUTTON_STEP;
import static de.inventarmakros.Ui.Box;

/** Fixed edge columns, with a split layout when all three would cover inventory slots. */
record OverlayLayout(int toolsX,int toolsWidth,int travelWidth,int chatWidth) {
    static OverlayLayout of(int width,int inventoryWidth) {
        int room=(width-inventoryWidth)/2-2;
        int chat=Math.clamp(room,72,228);
        if (room>=198) {
            int travel=room>=222?133:121;
            int tools=Math.min(88,room-travel-1);
            return new OverlayLayout(width-travel-1-tools,tools,travel,chat);
        }
        return new OverlayLayout(0,Math.clamp(room,70,88),room>=133?133:121,chat);
    }
    boolean grouped() { return toolsX>0; }
    int rightWidth() { return grouped()?toolsWidth+1+travelWidth:travelWidth; }
    int columnWidth() { return travelWidth/2; }

    record Action(Box box,String label,String command) {}
    record Controls(List<Action> actions,Box filters,int filterRows,int chatTop) {
        Action at(double x,double y) {
            for (Action action:actions) if (action.box.has(x,y)) return action;
            return null;
        }
    }

    private Box tool(int y) { return new Box(toolsX,y,toolsWidth,BUTTON_STEP-1); }
    private Box travel(int width,int row) {
        return new Box(width-travelWidth,row*BUTTON_STEP,travelWidth,BUTTON_STEP-1);
    }

    Controls controls(int width,int height,Settings cfg) {
        // On narrow screens the two storage buttons move above the inventory.
        // Keep four lines, the input and a small gap free for the chat below the tools.
        int storageRows=grouped()?2:0;
        int chatSpace=grouped()?0:InventoryChat.MIN_HEIGHT+2;
        int belowFilters=1+storageRows+3; // Quests, storage, workstations
        int available=height-Settings.FILTER_TOP-22-belowFilters*BUTTON_STEP-chatSpace;
        int rowHeight=cfg.rowHeight(15);
        int rows=Math.clamp(Math.min(120,available)/rowHeight,1,9);
        Box filters=new Box(toolsX,Settings.FILTER_TOP,toolsWidth,21+rows*rowHeight);
        int quests=filters.y()+filters.h()+1;
        int stations=quests+(1+storageRows)*BUTTON_STEP;
        Box backpack,ender;
        if (grouped()) {
            backpack=tool(quests+BUTTON_STEP);
            ender=tool(quests+2*BUTTON_STEP);
        } else {
            int right=width-travelWidth;
            int w=Math.min(72,(right-toolsWidth-4)/2);
            int x=Math.min(width/2-w-1,right-2*w-3);
            backpack=new Box(x,0,w,BUTTON_STEP-1);
            ender=new Box(x+w+2,0,w,BUTTON_STEP-1);
        }
        List<Action> actions=List.of(
            new Action(tool(0),"Magnet","invmag toggle"),
            new Action(tool(BUTTON_STEP),"Autotool","autotool"),
            new Action(tool(2*BUTTON_STEP),"Filter an/aus","invfilter toggle"),
            new Action(tool(quests),"Angenomme Quests","quests tagebuch"),
            new Action(backpack,"Rucksack","pv"),
            new Action(ender,"Enderchest","ec"),
            new Action(tool(stations),"Werkbank","wb"),
            new Action(tool(stations+BUTTON_STEP),"Stonecutter","sc"),
            new Action(tool(stations+2*BUTTON_STEP),"Smithingtable","st"),
            new Action(travel(width,0),"Spawn","spawn"),
            new Action(travel(width,1),"Farmwelt","warp farm"),
            new Action(travel(width,2),"Nether","warp nether"),
            new Action(travel(width,3),"Zurück","back"));
        return new Controls(actions,filters,rows,grouped()?0:stations+3*BUTTON_STEP+2);
    }
}
