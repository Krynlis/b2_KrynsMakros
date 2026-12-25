package de.inventarmakros;

import java.util.List;

enum InventoryKind {
    PLAYER("Spielerinventar"), CREATIVE("Kreativinventar"),
    CHEST("Truhe"), DOUBLE_CHEST("Große Truhe"),
    COPPER("Kupfertruhe"), DOUBLE_COPPER("Große Kupfertruhe"),
    TRAPPED("Redstone-Truhe"), DOUBLE_TRAPPED("Große Redstone-Truhe"),
    BARREL("Fass (Barrel)"), ENDER("Endertruhe"),
    SHULKER("Shulkerkiste"), CRAFTING("Werkbank"),

    FURNACE("Ofen"), BLAST("Schmelzofen"),
    SMOKER("Räucherofen"), CRAFTER("Werker"),
    SMITH("Schmiedetisch"), STONE("Steinsäge"),
    ANVIL("Amboss"), GRIND("Schleifstein"),
    ENCHANT("Zaubertisch"), BREW("Braustand"),
    LOOM("Webstuhl"), MAP("Kartentisch"),

    HOPPER("Trichter"), DISPENSER("Werfer"),
    DROPPER("Spender"), BEACON("Leuchtfeuer"),
    LECTERN("Lesepult"), MERCHANT("Dorfbewohner"),
    TRADER("Fahrender Händler"), CHEST_CART("Güterlore"),
    HOPPER_CART("Trichterlore"), CHEST_BOAT("Truhenboot"),
    CHEST_RAFT("Truhenfloß"), BACKPACK("Rucksack (/pv)"),

    HORSE("Pferd"), DONKEY("Esel"),
    MULE("Maultier"), CAMEL("Dromedar"),
    CAMEL_HUSK("Zombiedromedar"), LLAMA("Lama"),
    TRADER_LLAMA("Händlerlama"), SKELETON_HORSE("Skelettpferd"),
    ZOMBIE_HORSE("Zombiepferd"), NAUTILUS("Nautilus"),
    ZOMBIE_NAUTILUS("Zombie-Nautilus"), QUESTS("Questtagebuch"),

    ROW_1("Servermenü · 1 Reihe"), ROW_2("Servermenü · 2 Reihen"),
    ROW_3("Servermenü · 3 Reihen"), ROW_4("Servermenü · 4 Reihen"),
    ROW_5("Servermenü · 5 Reihen"), ROW_6("Servermenü · 6 Reihen"),
    OTHER("Sonstige Inventare");

    static final List<InventoryKind> ALL=List.of(values());
    final String label;

    InventoryKind(String label) { this.label=label; }

    static InventoryKind storage(int rows, String clicked, String title) {
        // Several different blocks send the exact same ChestMenu and title.
        if (clicked.equals("/pv")) return BACKPACK;
        if (clicked.equals("/ec")) return ENDER;
        if (clicked.equals("/quests")) return QUESTS;
        if (rows==3 || rows==6) {
            boolean large=rows==6;
            if (clicked.endsWith("copper_chest")) return large?DOUBLE_COPPER:COPPER;
            if (clicked.equals("trapped_chest")) return large?DOUBLE_TRAPPED:TRAPPED;
            if (clicked.equals("chest")) return large?DOUBLE_CHEST:CHEST;
            if (!large) {
                if (clicked.equals("barrel")) return BARREL;
                if (clicked.equals("ender_chest")) return ENDER;
                if (clicked.equals("chest_minecart")) return CHEST_CART;
                if (clicked.endsWith("_chest_boat")) return CHEST_BOAT;
                if (clicked.endsWith("_chest_raft")) return CHEST_RAFT;
            }
            if (title.endsWith("copper_chest")) return large?DOUBLE_COPPER:COPPER;
            switch (title) {
                case "container.chest", "container.chestDouble", "block.minecraft.chest":
                    return large?DOUBLE_CHEST:CHEST;
                case "block.minecraft.trapped_chest": return large?DOUBLE_TRAPPED:TRAPPED;
                case "container.barrel", "block.minecraft.barrel": return BARREL;
                case "container.enderchest", "block.minecraft.ender_chest": return ENDER;
                case "entity.minecraft.chest_minecart": return CHEST_CART;
            }
        }
        return switch (rows) {
            case 1 -> ROW_1;
            case 2 -> ROW_2;
            case 3 -> ROW_3;
            case 4 -> ROW_4;
            case 5 -> ROW_5;
            case 6 -> ROW_6;
            default -> OTHER;
        };
    }

    static InventoryKind mount(String id) {
        return switch (id) {
            case "horse" -> HORSE;
            case "donkey" -> DONKEY;
            case "mule" -> MULE;
            case "llama" -> LLAMA;
            case "trader_llama" -> TRADER_LLAMA;
            case "camel" -> CAMEL;
            case "camel_husk" -> CAMEL_HUSK;
            case "skeleton_horse" -> SKELETON_HORSE;
            case "zombie_horse" -> ZOMBIE_HORSE;
            case "nautilus" -> NAUTILUS;
            case "zombie_nautilus" -> ZOMBIE_NAUTILUS;
            default -> OTHER;
        };
    }
}
