package de.inventarmakros;

import java.util.List;

/** Cursor into Minecraft's oldest-first sent history. Depth zero is the unsent draft. */
final class ChatHistory {
    private int depth;
    private String draft="";

    void reset() {
        depth=0;
        draft="";
    }

    boolean browsing() { return depth!=0; }

    String move(List<String> sent,String current,int step) {
        int next=Math.clamp(depth+step,0,sent.size());
        if (next==depth) return null;
        if (depth==0) draft=current;
        depth=next;
        return depth==0 ? draft : sent.get(sent.size()-depth);
    }
}
