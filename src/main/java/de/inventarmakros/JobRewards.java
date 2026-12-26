package de.inventarmakros;

import java.util.regex.Pattern;
import static de.inventarmakros.Ui.*;

/** A short-lived snapshot of the last Jobs payout, never a second account ledger. */
final class JobRewards {
    private static final String AMOUNT="([+\\-−]?\\h*\\d{1,12}(?:[.,]\\d{1,6}){0,3})\\h*";
    private static final String GAP="\\h*(?:[|·•]\\h*)?";
    private static final Pattern PAYOUT=Pattern.compile("(?iu)(?:\\[Jobs]\\h*)?"
        +AMOUNT+"(?:\\$|BT)"+GAP+AMOUNT+"E?XP"+GAP+AMOUNT+"(?:pts?\\.?|Punkte)");
    private static final int DURATION=3500;

    record Reward(String money,String xp,String points) {}
    static final Reward SAMPLE=new Reward("+53,84","+45,99","+53,84");
    private Reward latest;
    private long until;

    boolean accept(String message,long now) {
        if(message.length()>256) return false;
        // Only consume complete payouts. Leave other plugins' hints and mixed messages intact.
        var m=PAYOUT.matcher(WarpReader.plain(message));
        if(!m.matches()) return false;
        latest=new Reward(m.group(1),m.group(2),m.group(3));
        until=now+DURATION;
        return true;
    }

    Reward current(long now) { return now<until?latest:null; }
    void reset() { latest=null; until=0; }

    static final int WIDTH=134;
    record Frame(Box box,float zoom,int height) {}
    static Frame frame(int w,int h,SuiteData.Tile tile,boolean leftOccupied,int rows,boolean payout) {
        float zoom=tile.zoom()/100f;
        int height=6+13*rows+(payout?(rows>0?24:20):0);
        var p=tile.pos();
        int right=w/2-91-6, bottom=h-3;
        if(p==null) {
            // Leave room for a shield or attack meter. On narrow screens sit above it.
            if(leftOccupied) {
                if(right-28>=70) right-=28;
                else bottom-=26;
            }
            zoom=Math.min(zoom,(right-3)/(float)WIDTH);
        }
        int bw=(int)Math.ceil(WIDTH*zoom),bh=(int)Math.ceil(height*zoom);
        int x=p==null?right-bw:(int)Math.round(p.x()*(w-bw));
        int y=p==null?bottom-bh:(int)Math.round(p.y()*(h-bh));
        return new Frame(new Box(x,y,bw,bh),zoom,height);
    }

    static void draw(Ui ui,Reward reward,boolean divider) {
        column(ui,0,"Geld",reward.money());
        column(ui,1,"Job-XP",reward.xp());
        column(ui,2,"Punkte",reward.points());
        if(divider)ui.fill(new Box(5,24,WIDTH-10,1),BORDER);
    }

    private static void column(Ui ui,int index,String label,String amount) {
        int x=6+index*42;
        ui.fit(new Box(x,2,38,10),label,MUTED,CAPTION);
        ui.fit(new Box(x,12,38,10),amount,ACCENT,BODY);
    }
}
