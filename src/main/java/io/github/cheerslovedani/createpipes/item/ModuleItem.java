package io.github.cheerslovedani.createpipes.item;

import java.util.Locale;

import net.minecraft.world.item.Item;

/**
 * A card that gives a Logistics Chassis Pipe one job. A chassis holds up to four, so one pipe on
 * one chest can offer its contents, take in what belongs there and push out what does not.
 */
public class ModuleItem extends Item {
    public enum Kind {
        /** Offers what is in the inventory, like a provider pipe. */
        PROVIDER,
        /** Takes in loose items that match the chassis' filters, or anything if it has none. */
        SINK,
        /** Takes in loose items of kinds the inventory already holds. */
        POLYMORPHIC,
        /** Takes in loose items from the same mods as the chassis' filters. */
        MOD,
        /** Pushes out whatever in the inventory another pipe on the network wants. */
        EXTRACTOR;

        public String id() {
            return name().toLowerCase(Locale.ROOT) + "_module";
        }
    }

    private final Kind kind;

    public ModuleItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
