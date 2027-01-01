package za.co.neroland.nerotrophies.season;

import java.util.Locale;

import za.co.neroland.nerolandcore.trophy.TrophyTier;

/** A season medal. The names are saved in trophy ids: append only. */
public enum Medal {
    BRONZE(8, TrophyTier.BRONZE),
    SILVER(18, TrophyTier.SILVER),
    GOLD(30, TrophyTier.GOLD);

    private final int points;
    private final TrophyTier tier;

    Medal(int points, TrophyTier tier) {
        this.points = points;
        this.tier = tier;
    }

    /** Points needed in a full season. */
    public int points() {
        return points;
    }

    public TrophyTier tier() {
        return tier;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Medal byId(String id) {
        for (Medal m : values()) {
            if (m.id().equals(id)) {
                return m;
            }
        }
        return null;
    }
}
