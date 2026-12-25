package de.inventarmakros;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** Minecraft 26.3 uses SDL mouse buttons and separate key and keycode values. */
final class MacroInput {
    private MacroInput() {}

    static boolean left(MouseButtonEvent event) {
        return event.button()==InputConstants.MOUSE_BUTTON_LEFT;
    }

    static boolean right(MouseButtonEvent event) {
        return event.button()==InputConstants.MOUSE_BUTTON_RIGHT;
    }

    static KeyEvent enter() {
        return new KeyEvent(InputConstants.KEY_RETURN,InputConstants.KEYCODE_RETURN,0);
    }
}
