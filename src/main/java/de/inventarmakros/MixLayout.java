package de.inventarmakros;

import static de.inventarmakros.Ui.Box;

/** Place the slider below the label at high GUI scales so the names stay readable. */
record MixLayout(Box area, int rows) {
    static MixLayout of(int width,int height) {
        boolean compact=width<426;
        int w=compact?306:426;
        return new MixLayout(new Box((width-w)/2,(height-228)/2,w,228),compact?4:6);
    }

    Box row(int i) {
        int step=120/rows;
        return area.part(8,58+step*i,area.w()-21,step-1);
    }
    Box material(int i) { return row(i).part(0,0,183,18); }
    Box percent(int i) { return row(i).control(area.w()-121,3,55); }
    Box rest(int i) { return row(i).control(area.w()-63,3,40); }
    Box slider(int i) {
        return rows==4?row(i).part(12,18,269,11):row(i).part(185,0,118,19);
    }
    static int thumb(Box bar,double share) {
        return bar.x()+5+(int)Math.round((bar.w()-10)*share/MixPlan.TOTAL);
    }
    static int percentAt(Box bar,double x) {
        double ratio=Math.clamp((x-bar.x()-5)/(bar.w()-10),0,1);
        return (int)Math.round(100*ratio);
    }
}
