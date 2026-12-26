package de.inventarmakros;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** One local receipt time per GUI message, shared by all chat views. */
public interface ChatTimestamp {
    DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm:ss",Locale.ROOT);

    LocalTime inventarmakros$receivedAt();
    default void inventarmakros$restore(LocalTime time) {}

    static LocalTime capture() {
        var mod=Inventarmakros.instance;
        return mod!=null && mod.active()?LocalTime.now():null;
    }

    static boolean enabled() {
        var mod=Inventarmakros.instance;
        return mod!=null && mod.active() && mod.settings.chatTimestamps;
    }

    default Component inventarmakros$display(Component content,boolean enabled) {
        if(!enabled) return content;
        LocalTime time=inventarmakros$receivedAt();
        if(time==null || content.getString().isBlank()) return content;
        // A neutral parent prevents the clock's color from leaking into the message.
        return Component.empty().append(Component.literal("["+CLOCK.format(time)+"] ").withColor(0x99AAB5))
            .append(content);
    }
}
