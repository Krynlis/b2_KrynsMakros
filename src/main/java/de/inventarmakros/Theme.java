package de.inventarmakros;

/** Palette entries use RGB. Existing opacity settings still control the panels. */
enum Theme {
    CLASSIC("Klassisch",0x232E37,0x30474B,0x36434C,0x255248,0x91E4C9,0xA7F4DA),
    ICE("IcePhoenix",0x101F32,0x19354E,0x20344A,0x255274,0x8CDBFF,0xC9EDFF),
    FOREST("Waldlicht",0x14251F,0x243E34,0x24372E,0x335C42,0xAADC96,0xD8FFC7),
    AMBER("Bernstein",0x271C1A,0x493027,0x3B2B28,0x694327,0xFFBD75,0xFFDEAC),
    AMETHYST("Amethyst",0x211A33,0x392E55,0x302840,0x514079,0xC4A8FF,0xEADFFF),
    GRAY("Graustufen",0x181818,0x323232,0x292929,0x505050,0xF4F4F4,0xFFFFFF),
    OCEAN("Tiefsee",0x061B29,0x0E3A49,0x113344,0x11576A,0x70F3F4,0xBEFFFF),
    ROSE("Kirschblüte",0x301E2A,0x552F45,0x432C3D,0x753A55,0xFFAACA,0xFFE2ED),
    DUNE("Sandstein",0x302920,0x504432,0x41382A,0x65532F,0xF3D69E,0xFFF0CE),
    NIGHT("Mitternacht",0x0E1125,0x222B54,0x202640,0x33458A,0x97ADFF,0xE4EDFF),
    MINT("Minze",0x0A2929,0x144C48,0x123E3C,0x10665A,0x64FBCF,0xBCFFEC),
    FIRE("Glut",0x291513,0x502622,0x42241F,0x772F24,0xFF987C,0xFFE6D7),
    ORCHID("Orchidee",0x28172E,0x492752,0x3C2443,0x68397A,0xE9A3FA,0xF7D8FF),
    MOSS("Moos",0x212714,0x3B4822,0x333D26,0x50602A,0xC9EC70,0xF0FFC5),
    COFFEE("Espresso",0x201815,0x392921,0x32251D,0x604230,0xD6B395,0xFFE7CF),
    GLACIER("Gletscher",0x1C2E39,0x314A59,0x2D404D,0x41637A,0xB7E4FF,0xF0FAFF),
    NEON("Neon",0x090F15,0x162131,0x141E28,0x274626,0xB4FF38,0xD9FF91),
    SUNSET("Abendrot",0x291D32,0x4B2D4D,0x3D2D47,0x733E42,0xFFAF83,0xFFE1CB),
    LAGOON("Lagune",0x072A36,0x164453,0x123845,0x166052,0x71EDB1,0xC4FFE1),
    CONTRAST("Kontrast",0x050609,0x1D2330,0x171C25,0x434121,0xFFDE41,0xFFF697);

    final String label;
    final int surface,control,button,active,accent,highlight;
    Theme(String label,int surface,int control,int button,int active,int accent,int highlight) {
        this.label=label;
        this.surface=surface;
        this.control=control;
        this.button=button;
        this.active=active;
        this.accent=accent;
        this.highlight=highlight;
    }

    int icon(boolean hovered) {
        return 0xFF000000 | (hovered?highlight:accent);
    }

    record ButtonStyle(int fill,int text) {}

    // Buttons sit on opaque dialogs as well as on tinted list rows. Never reuse the panel fill.
    ButtonStyle action(int label,boolean enabled,boolean hovered) {
        int fill,ink;
        if (!enabled) {
            fill=blend(button,0xFFFFFF,6);
            ink=Ui.MUTED;
        } else if (label==Ui.RED && this!=GRAY) {
            fill=blend(button,0xFF796F,hovered?41:22);
            ink=hovered?0xFFFFFFFF:0xFFFFCFCA;
        } else if (hovered) {
            fill=blend(button,accent,32);
            ink=0xFFFFFFFF;
        } else if (label==Ui.ACCENT || label==Ui.HIGHLIGHT) {
            fill=blend(button,accent,19);
            ink=0xFF000000 | highlight;
        } else {
            fill=blend(button,0xFFFFFF,14);
            ink=label==Ui.MUTED?0xFFDCE4E9:Ui.TEXT;
        }
        return new ButtonStyle(0xFF000000 | fill,color(ink));
    }

    int color(int argb) {
        if (this==CLASSIC) return argb;
        int rgb=switch (argb & 0xFFFFFF) {
            case 0x232E37,0x192128,0x132025,0x18232B,0x0F1519 -> surface;
            case 0x293840,0x30474B -> control;
            case 0x36434C,0x242E36,0x202B32 -> button;
            case 0x255248,0x28534B,0x356E5E,0x2E514A,0x285147,0x3A6057 -> active;
            case 0x39494E -> blend(control,accent,23);
            case 0x91E4C9 -> accent;
            case 0xA7F4DA,0xBAF3DD -> highlight;
            case 0x503337 -> this==GRAY?0x202020:0x503337;
            case 0xFFB8AF -> this==GRAY?0xD6D6D6:0xFFB8AF;
            default -> argb & 0xFFFFFF;
        };
        if (this==GRAY) {
            int light=(54*(rgb>>16)+183*((rgb>>8)&255)+19*(rgb&255))>>8;
            rgb=light*0x010101;
        }
        return (argb & 0xFF000000) | rgb;
    }

    private static int blend(int a,int b,int percent) {
        int out=0;
        for (int i=0;i<=16;i+=8)
            out|=((((a>>i)&255)*(100-percent)+((b>>i)&255)*percent)/100)<<i;
        return out;
    }
}
