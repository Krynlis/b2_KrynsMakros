package de.inventarmakros;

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
}
