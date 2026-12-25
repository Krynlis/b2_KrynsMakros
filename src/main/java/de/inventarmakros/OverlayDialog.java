package de.inventarmakros;

import net.minecraft.client.input.KeyEvent;

/** Input stays in the popup until it closes, even when drawn over a container. */
abstract class OverlayDialog {
    abstract boolean click(double x,double y);
    abstract boolean key(KeyEvent event);
    abstract void draw(Ui ui,int width,int height);
    Theme palette(Theme saved) { return saved; }
    void drag(double x) {}
    void release() {}
    void scroll(double delta) {}
}
