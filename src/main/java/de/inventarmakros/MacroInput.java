package de.inventarmakros;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;

/** Minecraft 26.3 uses SDL mouse buttons. */
final class MacroInput {
    private MacroInput() {}

    static boolean left(MouseButtonEvent event) {
        return event.button()==InputConstants.MOUSE_BUTTON_LEFT;
    }

    static boolean right(MouseButtonEvent event) {
        return event.button()==InputConstants.MOUSE_BUTTON_RIGHT;
    }

    static boolean middle(MouseButtonEvent event) {
        return event.button()==InputConstants.MOUSE_BUTTON_MIDDLE;
    }

}
