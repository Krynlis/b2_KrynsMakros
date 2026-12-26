package de.inventarmakros;

import java.util.*;
import java.time.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.*;
import static de.inventarmakros.Ui.*;
import static de.inventarmakros.SuiteData.*;

final class Dashboard {
    private static final int GOAL_HEIGHT=12;
    record Line(String name,String value,double fraction,String task,List<Objective> objectives,String title) {
        Line(String name,String value,double fraction,String task,List<Objective> objectives){this(name,value,fraction,task,objectives,name);}
        Line(String name,String value,double fraction,String task){this(name,value,fraction,task,List.of());}
        Line(String name,String value){this(name,value,-1,"");}
        Line(String name,String value,double fraction){this(name,value,fraction,"");}
        int height(){return objectives.isEmpty()?(task.isEmpty()?13:21):11+GOAL_HEIGHT*objectives.size();}
    }
    // Page boundaries always fall between quests. Keep the panel stable while pages rotate.
    record QuestPage(int start,int end,int height,float zoom,String title){}
    static QuestPage questPage(List<Line> lines,int pixels,float zoom,long now){
        int tallest=0;
        for(var line:lines)tallest=Math.max(tallest,line.height());
        zoom=Math.min(zoom,pixels/(float)(18+tallest));
        int available=Math.max(tallest,(int)(pixels/zoom)-18);
        var starts=new ArrayList<Integer>();
        starts.add(0);
        int height=0,used=0;
        for(int i=0;i<lines.size();i++){
            int next=lines.get(i).height();
            if(used+next>available){starts.add(i);used=0;}
            used+=next;
            height=Math.max(height,used);
        }
        int count=starts.size(),page=Math.floorMod(now/10000L,count);
        String title=count==1?"Quests":"Quests · "+(page+1)+"/"+count;
        return new QuestPage(starts.get(page),page+1<count?starts.get(page+1):lines.size(),18+height,zoom,title);
    }
    private static void drawObjectives(Ui ui,McMmoHud.Bars bars,Box row,Line line){
        ui.fit(row.part(0,0,row.w(),10),line.title,TEXT,CAPTION);
        int y=10,index=0;
        for(var goal:line.objectives){
            var box=row.part(0,y,row.w(),GOAL_HEIGHT-2);
            String value=goal.value();
            int right=Math.max(26,value.length()*4);
            ui.fit(box.part(0,0,box.w()-right-2,8),goal.task(),MUTED,0.55f);
            ui.right(box.part(box.w()-right,0,right,8),value,ACCENT,0.55f);
            bars.draw(ui,"objective:"+line.name+":"+index++,box,0,box.w(),goal.fraction(),ACCENT);
            y+=GOAL_HEIGHT;
        }
    }
    final Inventarmakros mod;
    final Settings cfg;
    final boolean editing;
    int w,h,grabX,grabY,slider;
    String selected="mcMMO",moving;
    Box tools;
    final LinkedHashMap<String,Box> positions=new LinkedHashMap<>();
    Dashboard(Inventarmakros mod,Settings cfg,boolean editor){
        this.mod=mod;this.cfg=cfg;editing=editor;
    }
    Tile tile(String key){
        var t=cfg.suite.tile(key);
        return key.equals("mcMMO")?new Tile(t.visible(),cfg.mcScale,cfg.mcOpacity,cfg.mcPosition):t;
    }
    void change(Tile t){
        cfg.suite.put(selected,t);
        if(selected.equals("mcMMO")){
            cfg.mcPosition=t.pos();cfg.mcScale=t.zoom();cfg.mcOpacity=t.opacity();
            if(t.visible()&&!cfg.mcLevels&&!cfg.mcCooldowns)cfg.mcLevels=true;
        }
    }
    private static String two(long n){return n<10?"0"+n:Long.toString(n);}
    static String delay(long millis){
        if(millis<=0)return "Bereit";
        long seconds=Math.ceilDiv(millis,1000L);
        String days=seconds>=86400?seconds/86400+" T ":"";
        return "in "+days+two(seconds/3600%24)+":"+two(seconds/60%60)+":"+two(seconds%60);
    }
    static String questTitle(String name,Quest q,long wallTime){
        if(q.ready()>0)return name+" · "+delay(q.ready()-wallTime);
        if(q.days()<=0)return name;
        return name+" · "+q.days()+(q.days()==1?" Tag":" Tage");
    }
    private static Line questLine(String name,Quest q,long wallTime){
        String title=questTitle(name,q,wallTime);
        if(q.ready()>0)return new Line(name,"",-1,"",List.of(),title);
        if(!q.objectives().isEmpty())return new Line(name,"",-1,"",q.objectives(),title);
        if(q.total()<=0)return new Line(name,"Aktiv",-1,q.task(),List.of(),title);
        return new Line(name,q.done()+"/"+q.total(),q.done()/(double)q.total(),q.task(),List.of(),title);
    }
    static String gameTime(long ticks){
        int minutes=(Math.floorMod(ticks,24000)+6000)%24000*60/1000;
        int hour=minutes/60,minute=minutes%60;
        return (hour<10?"0":"")+hour+":"+(minute<10?"0":"")+minute;
    }
    static List<Line> jobLines(Sidebar board,boolean editing){
        var rows=new ArrayList<Line>(2);
        for(String job:List.of("Miner","Woodcutter")){
            var xp=board.jobs.get(job);
            if(xp!=null)rows.add(new Line(job+" · "+xp.level(),xp.xp(),xp.fraction()));
            else if(editing)rows.add(new Line(job,"—"));
        }
        return rows;
    }
    static List<Line> serverLines(Sidebar board,String flight,long balance,boolean editing,String time){
        var rows=new ArrayList<Line>(5);
        rows.add(new Line("Ingamezeit",time));
        var play=board.values.get("Spielzeit");
        var rent=board.values.get("Shopregion");
        if(play!=null||editing)rows.add(new Line("Spielzeit",play==null?"—":play));
        if(rent!=null||editing)rows.add(new Line("Mietdauer Shop",rent==null?"—":rent));
        if(flight.isEmpty())flight=board.values.getOrDefault("Flugzeit","");
        if(!flight.isEmpty()||editing)rows.add(new Line("Flugzeit",flight.isEmpty()?"—":flight));
        if(balance>=0||editing)rows.add(new Line("Guthaben",balance<0?"—":money(balance)));
        return rows;
    }
    static boolean serverDivider(List<Line> lines,int i){
        if(i==1)return true; // Clock above the first available server row.
        if(i>1){
            String label=lines.get(i).name;
            return label.equals("Flugzeit") || label.equals("Guthaben")&&!lines.get(i-1).name.equals("Flugzeit");
        }
        return false;
    }
    static int serverHeight(List<Line> lines){
        int height=6+13*lines.size();
        for(int i=1;i<lines.size();i++)if(serverDivider(lines,i))height+=5;
        return height;
    }
    List<Line> lines(String name,long now){
        var d=cfg.suite;
        var rows=new ArrayList<Line>();
        switch(name){
            case "Quests"->{
                long wallTime=System.currentTimeMillis();
                for(var entry:d.quests.entrySet()){
                    var q=entry.getValue();
                    if(!q.pinned()||q.ready()<0)continue;
                    rows.add(questLine(entry.getKey(),q,wallTime));
                }
                if(rows.isEmpty()&&editing)rows.add(questLine("Der Erzfarmer",new Quest(4,16,0,1,true,"Tiefenschiefer-Diamanterz abbauen"),wallTime));
            }
            case "Server"->{
                var level=Minecraft.getInstance().level;
                String time=level==null?"12:00":gameTime(level.dimensionType().defaultClock().isPresent()
                    ?level.getDefaultClockTime():level.getOverworldClockTime());
                return serverLines(mod.suite.sidebar,mod.flightBalance.value(now),
                    mod.suite.firstBalance<0?-1:d.balance,editing,time);
            }
            case "Finanzen"->{
                rows.add(new Line("Saldo",d.balance<0?"/bal":money(d.balance),d.goal>0&&d.balance>=0?Math.min(1,d.balance/(double)d.goal):-1));
                var day=LocalDate.now();
                rows.add(new Line("Heute",money(d.total(day,true)+d.total(day,false))));
                if(mod.suite.firstBalance>=0)rows.add(new Line("Pro Stunde",money(mod.suite.hourly(d.balance-mod.suite.firstBalance))));
                d.jobs.forEach((job,level)->rows.add(new Line(job,"Lv. "+level)));
            }
            case "Flugzeit"->{
                String time=mod.flightBalance.value(now);
                if(!time.isEmpty()||editing)rows.add(new Line("Guthaben",time.isEmpty()?"/tempfly bal":time));
            }
            case "Werkzeug"->{
                var player=Minecraft.getInstance().player;
                if(player!=null&&player.getMainHandItem().isDamageableItem()){
                    var stack=player.getMainHandItem();
                    int left=stack.getMaxDamage()-stack.getDamageValue();
                    rows.add(new Line(stack.getHoverName().getString(),""+left,left/(double)stack.getMaxDamage()));
                }else if(editing)rows.add(new Line("Beispiel","123",0.45));
            }
            case "Votes"->rows.add(new Line("Heute",d.votes.size()+" markiert"));
        }
        return rows;
    }
    void draw(GuiGraphicsExtractor g,Ui ui,int mx,int my,long now){
        w=g.guiWidth();h=g.guiHeight();positions.clear();
        if(editing)g.fill(0,0,w,h,0x99050910);
        var order=editing?new ArrayList<>(WIDGETS):WIDGETS;
        if(editing){order.remove(selected);order.add(selected);}
        for(String name:order){
            var t=tile(name);
            if(!t.visible()&&!(editing&&selected.equals(name)))continue;
            Box b;
            if(name.equals("Jobs")){
                var reward=editing?JobRewards.SAMPLE:mod.suite.rewards.current(now);
                var jobs=jobLines(mod.suite.sidebar,editing);
                if(reward==null&&jobs.isEmpty())continue;
                var mc=Minecraft.getInstance();
                boolean occupied=mc.player!=null && (mc.player.getMainArm()==HumanoidArm.RIGHT
                    ?!mc.player.getOffhandItem().isEmpty():mc.options.attackIndicator().get()==AttackIndicatorStatus.HOTBAR);
                var frame=JobRewards.frame(w,h,t,occupied,jobs.size(),reward!=null);
                b=frame.box();
                var pose=g.pose();pose.pushMatrix();
                try{
                    // Snap the bottom edge so payouts cannot nudge the XP bars by a pixel.
                    pose.translate(b.x(),b.y()+b.h()-frame.height()*frame.zoom()).scale(frame.zoom());
                    ui.rounded(new Box(0,0,JobRewards.WIDTH,frame.height()),(Math.round(t.opacity()*2.55f)<<24)|0x192128);
                    if(reward!=null)JobRewards.draw(ui,reward,!jobs.isEmpty());
                    drawStats(ui,g,jobs,JobRewards.WIDTH,false,frame.height()-3-jobs.size()*13);
                }finally{pose.popMatrix();}
            }else if(name.equals("mcMMO")){
                if(!editing){McMmoHud.draw(g,cfg,mod.mmo.data,mod.mmo.defaultTop(Minecraft.getInstance()),now);continue;}
                var editor=new McMmoEditor(cfg,mod.mmo.data,mod.mmo.defaultTop(Minecraft.getInstance()),w,h,now,false);
                editor.sample(g,ui);
                b=editor.bounds();
            }else{
                var list=lines(name,now);
                if(list.isEmpty())continue;
                float zoom=t.zoom()/100f;
                int width=134,height=18,rows=0,start=0;
                String title=name;
                boolean server=name.equals("Server");
                if(server){
                    height=serverHeight(list);
                }else if(name.equals("Quests")){
                    var page=questPage(list,Math.max(1,h-28),zoom,editing?0:now);
                    width=166;
                    height=page.height;zoom=page.zoom;
                    start=page.start;rows=page.end;title=page.title;
                }else{
                    int available=(int)((h-28)/zoom);
                    for(var line:list){
                        if(rows>0&&height+line.height()>available)break;
                        height+=line.height();
                        rows++;
                    }
                    if(list.size()>rows)title+=" · +"+(list.size()-rows);
                }
                int bw=(int)Math.ceil(width*zoom),bh=(int)Math.ceil(height*zoom);
                var p=t.pos();
                b=new Box((int)Math.round(p.x()*(w-bw)),(int)Math.round(p.y()*(h-bh)),bw,bh);
                var pose=g.pose();pose.pushMatrix();
                try{
                    pose.translate(b.x(),b.y()).scale(zoom);
                    ui.rounded(new Box(0,0,width,height),(Math.round(t.opacity()*2.55f)<<24)|0x192128);
                    if(server)drawStats(ui,g,list,width,true,3);
                    else drawLines(ui,g,list,name,title,width,start,rows);
                }finally{pose.popMatrix();}
            }
            if(editing){
                positions.put(name,b);
                if(ui.over(b))ui.hand();
                if(selected.equals(name))g.outline(b.x(),b.y(),b.w(),b.h(),cfg.theme.color(ACCENT));
            }
        }
        if(!editing){
            if(mod.suite.noticeEnd>now){
                int width=Math.min(w-8,216);
                var banner=new Box((w-width)/2,6,width,16);
                ui.rounded(banner,PANEL);ui.caption(banner,mod.suite.notice,HIGHLIGHT);
            }
            mod.suite.sync.draw(ui,w,h,now,mod.suite.noticeEnd>now);
            preview(g,ui);return;
        }
        if(moving!=null)return;
        Box target=positions.get(selected);
        if(slider==0||tools==null)tools=toolBox(w,h,target);
        ui.dialog(tools,controlsY()+60);
        ui.fit(tools.part(6,2,128,14),"HUD · "+PROFILES.get(cfg.suite.profile),ACCENT,TITLE);
        for(int i=0;i<WIDGETS.size();i++)ui.choice(pick(i),WIDGETS.get(i),selected.equals(WIDGETS.get(i)));
        var t=tile(selected);
        ui.setting(visibility(),"Sichtbar",t.visible());
        for(int i=1;i<=2;i++){
            int v=i==1?t.zoom():t.opacity();
            Box track=track(i);
            ui.fit(track.part(0,0,80,11),i==1?"Größe":"Deckkraft",MUTED,CAPTION);
            ui.right(track.part(80,0,48,11),v+" %",TEXT,CAPTION);
            ui.fill(track.part(0,13,128,2),ROW);
            int x=Math.round(124*(i==1?(v-50)/100f:(v-20)/80f));
            ui.fill(track.part(0,13,x,2),ACCENT);ui.rounded(track.part(x,11,4,6),TEXT);
            if(ui.over(track))ui.hand();
        }
        ui.button(resetButton(),"Zurücksetzen");
        ui.button(doneButton(),"Fertig");
    }
    private static void drawStats(Ui ui,GuiGraphicsExtractor g,List<Line> lines,int width,boolean server,int y){
        var bars=McMmoHud.Bars.of(g);
        for(int i=0;i<lines.size();i++){
            if(server&&serverDivider(lines,i)){
                ui.fill(new Box(5,y+2,width-10,1),BORDER);
                y+=5;
            }
            var line=lines.get(i);
            var row=new Box(6,y,width-12,11);
            boolean money=line.name.equals("Guthaben");
            int left=money?41:60;
            ui.fit(row.part(0,0,left,10),line.name,TEXT,CAPTION);
            ui.right(row.part(left+1,0,row.w()-left-1,10),line.value,ACCENT,money?BODY:CAPTION);
            if(line.fraction>=0)bars.draw(ui,(server?"server:":"job:")+line.name,row,0,left,line.fraction,ACCENT);
            y+=13;
        }
    }
    private static void drawLines(Ui ui,GuiGraphicsExtractor g,List<Line> list,String widget,String title,int width,int start,int rows){
        ui.fit(new Box(6,1,width-12,13),title,ACCENT,BODY);
        ui.fill(new Box(5,14,width-10,1),BORDER);
        var bars=McMmoHud.Bars.of(g);
        int y=16;
        for(int i=start;i<rows;i++){
            var l=list.get(i);
            var row=new Box(6,y,width-12,l.height()-2);
            y+=l.height();
            if(!l.objectives.isEmpty()){
                drawObjectives(ui,bars,row,l);
                continue;
            }
            int left=l.value.isEmpty()?row.w():row.w()-(widget.equals("Quests")&&l.value.length()<=7?34:54);
            ui.fit(row.part(0,0,left,10),l.title,TEXT,CAPTION);
            if(!l.value.isEmpty())ui.right(row.part(left+1,0,row.w()-left-1,10),l.value,ACCENT,CAPTION);
            if(!l.task.isEmpty())ui.fit(row.part(0,10,row.w(),8),l.task,MUTED,0.55f);
            if(l.fraction>=0)bars.draw(ui,widget+":"+l.name,row,0,l.task.isEmpty()?left:row.w(),l.fraction,ACCENT);
        }
    }
    static int controlsY(){return 18+15*Math.ceilDiv(WIDGETS.size(),2);}
    static Box toolBox(int w,int h,Box target){
        int height=controlsY()+83;
        int x=target==null||target.x()+target.w()/2>=w/2?5:w-145;
        int y=5;
        if(target!=null && target.x()<x+140 && target.x()+target.w()>x && target.y()<5+height
                && target.y()+target.h()/2<h/2)y=Math.max(5,h-height-5);
        return new Box(x,y,140,height);
    }
    Box pick(int i){return tools.control(6+65*(i%2),18+15*(i/2),i%2==0&&i==WIDGETS.size()-1?128:63);}
    Box visibility(){return tools.control(6,controlsY(),128);}
    Box track(int i){return tools.part(6,controlsY()+15+21*(i-1),128,19);}
    Box resetButton(){return tools.control(6,controlsY()+65,61);}
    Box doneButton(){return tools.control(70,controlsY()+65,64);}
    boolean click(double x,double y){
        if(tools==null)return false;
        if(tools.has(x,y)){
            for(int i=0;i<WIDGETS.size();i++)if(pick(i).has(x,y)){selected=WIDGETS.get(i);return false;}
            var t=tile(selected);
            if(visibility().has(x,y))change(new Tile(!t.visible(),t.zoom(),t.opacity(),t.pos()));
            for(int i=1;i<=2;i++)if(track(i).has(x,y)){slider=i;drag(x,y);}
            if(resetButton().has(x,y)){
                cfg.suite.layouts.getOrDefault(cfg.suite.profile,new HashMap<>()).remove(selected);
                if(selected.equals("mcMMO")){cfg.mcPosition=Settings.DEFAULT_MC_POSITION;cfg.mcScale=Settings.DEFAULT_HUD_SCALE;cfg.mcOpacity=Settings.DEFAULT_HUD_OPACITY;}
            }
            return doneButton().has(x,y);
        }
        for(var name:positions.sequencedKeySet().reversed()){
            var b=positions.get(name);
            if(b!=null&&b.has(x,y)){
                selected=moving=name;grabX=(int)x-b.x();grabY=(int)y-b.y();break;
            }
        }
        return false;
    }
    static int snap(int at,int size,int limit,List<Box> others,boolean horizontal){
        int max=limit-size;
        if(at<=4)return 0;
        if(at>=max-4)return max;
        for(var other:others){
            int p=horizontal?other.x():other.y(),s=horizontal?other.w():other.h();
            for(int n:new int[]{p,p+s-size,p+s+3,p-size-3})if(Math.abs(n-at)<=3&&n>=0&&n<=max)return n;
        }
        return at;
    }
    void drag(double x,double y){
        var t=tile(selected);
        if(slider!=0){
            double f=(x-track(slider).x()-2)/124;
            change(new Tile(t.visible(),slider==1?Settings.slider(f):t.zoom(),slider==2?Settings.opacitySlider(f):t.opacity(),t.pos()));
        }else if(moving!=null){
            Box b=positions.get(selected);if(b==null)return;
            var others=positions.entrySet().stream().filter(e->!e.getKey().equals(selected)).map(Map.Entry::getValue).toList();
            int left=snap((int)x-grabX,b.w(),w,others,true),top=snap((int)y-grabY,b.h(),h,others,false);
            change(new Tile(true,t.zoom(),t.opacity(),McMmoHud.Position.at(w,h,b,left,top)));
        }
    }
    void release(){moving=null;slider=0;}
    void preview(GuiGraphicsExtractor g,Ui ui){
        var mc=Minecraft.getInstance();
        if(!cfg.suite.preview||mod.suite.mb!=ServerToggles.State.ON||
           !(mc.hitResult instanceof BlockHitResult hit)||hit.getType()!=HitResult.Type.BLOCK)return;
        int[] dims=dimensions(cfg.suite.size);
        var face=hit.getDirection().getAxis();
        var pos=hit.getBlockPos();
        int ox=(w-6*dims[0])/2,oy=h/2+18;
        ui.rounded(new Box(ox-4,oy-3,6*dims[0]+8,6*dims[1]+6),PANEL);
        for(int y=0;y<dims[1];y++)for(int x=0;x<dims[0];x++){
            int a=x-dims[0]/2,b=dims[1]/2-y;
            var p=switch(face){case X->pos.offset(0,b,a);case Y->pos.offset(a,0,b);case Z->pos.offset(a,b,0);};
            boolean solid=!mc.level.getBlockState(p).isAir();
            ui.fill(new Box(ox+x*6,oy+y*6,5,5),a==0&&b==0?TEXT:solid?ACCENT:ROW);
        }
        ui.caption(new Box(w/2-57,oy+6*dims[1]+4,114,11),"Vorschau · "+cfg.suite.size,TEXT);
    }
    static int[] dimensions(String size){
        if(!size.matches("[1-9]x[1-9](x[1-9])?"))return new int[]{1,1,1};
        return new int[]{size.charAt(0)-48,size.charAt(2)-48,size.length()==5?size.charAt(4)-48:1};
    }
}
