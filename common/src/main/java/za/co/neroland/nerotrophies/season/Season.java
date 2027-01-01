package za.co.neroland.nerotrophies.season;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** One running season: world data, no player in it. */
public record Season(int number, long startedAt, int days, List<ChallengeDefinition> challenges) {

    public static final Codec<Season> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 999_999).fieldOf("number").forGetter(Season::number),
            Codec.LONG.fieldOf("started_at").forGetter(Season::startedAt),
            Codec.intRange(SeasonRules.MIN_DAYS, SeasonRules.MAX_DAYS).fieldOf("days").forGetter(Season::days),
            ChallengeDefinition.CODEC.listOf().fieldOf("challenges").forGetter(Season::challenges))
            .apply(i, Season::new));

    public Season {
        challenges = List.copyOf(challenges.size() > SeasonRules.CHALLENGES
                ? challenges.subList(0, SeasonRules.CHALLENGES) : challenges);
    }

    public long endsAt() {
        return SeasonRules.endsAt(startedAt, days);
    }

    public boolean over(long now) {
        return now >= endsAt();
    }

    public long opensAt(int index) {
        return SeasonRules.opensAt(startedAt, days, index);
    }

    public boolean open(int index, long now) {
        return now >= opensAt(index);
    }

    /** How many challenges are open. */
    public int openCount(long now) {
        int n = 0;
        while (n < challenges.size() && open(n, now)) {
            n++;
        }
        return n;
    }
}
