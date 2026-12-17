// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world;


/**
 * The old numeric dimension chain has a fixed order in this port.
 * Kept independent of Minecraft so the gate and return rules can be tested directly.
 */
public enum RealmRoute {
    OVERWORLD("minecraft:overworld"),
    ABYSSAL_WASTELAND("abyssalcraft:abyssal_wasteland"),
    DREADLANDS("abyssalcraft:dreadlands"),
    OMOTHOL("abyssalcraft:omothol"),
    DARK_REALM("abyssalcraft:dark_realm");

    private final String location;

    RealmRoute(String location) {
        this.location = location;
    }

    public String location() {
        return location;
    }

    public static RealmRoute byLocation(String location) {
        for (RealmRoute route : values())
            if (route.location.equals(location)) return route;
        return null;
    }

    /** Where a key of this tier is allowed to create a gate from this realm. */
    public RealmRoute destination(int tier) {
        if (tier < 0 || tier > 2) return null;
        return switch (this) {
            case OVERWORLD -> ABYSSAL_WASTELAND;
            case ABYSSAL_WASTELAND -> tier == 0 ? OVERWORLD : DREADLANDS;
            case DREADLANDS -> tier == 0 ? null : tier == 1 ? ABYSSAL_WASTELAND : OMOTHOL;
            case OMOTHOL -> tier == 2 ? DREADLANDS : null;
            case DARK_REALM -> tier == 2 ? OMOTHOL : null;
        };
    }

    public boolean isAdjacentTo(RealmRoute other) {
        return other != null && Math.abs(ordinal() - other.ordinal()) == 1;
    }
}
