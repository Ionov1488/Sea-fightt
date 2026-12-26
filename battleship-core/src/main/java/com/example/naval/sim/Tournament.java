package com.example.naval.sim;

import com.example.naval.bot.*;
import com.example.naval.model.PlayerId;
import java.util.List;

/** Paired matches between the stateless tactical and random bots. */
public final class Tournament {
    private Tournament() {}
    /** Score from the perspective of the named strategies, independent of seat. */
    public record Score(int tactical, int random, int draws, long turns) {}

    /** Plays each seed twice, reversing seats. Uses the existing bounded worker pool. */
    public static Score play(long seed, int pairs, int threads) {
        if (pairs < 1 || pairs > 10000 || threads < 1 || threads > 64)
            throw new IllegalArgumentException("Pairs: 1..10000, threads: 1..64");
        var batch = new BatchSimulation();
        int wins = 0, draws = 0;
        long turns = 0;
        for (PlayerId seat : PlayerId.values()) {
            BotStrategy first = seat == PlayerId.PLAYER_ONE ? new TacticalBot() : new RandomStrikeBot();
            BotStrategy second = seat == PlayerId.PLAYER_TWO ? new TacticalBot() : new RandomStrikeBot();
            for (int offset = 0; offset < pairs; offset += 256) {
                int count = Math.min(256, pairs - offset);
                List<MatchRecord> games = threads == 1
                        ? batch.runSequential(seed + offset, count, 6, 120, first, second)
                        : batch.runParallel(seed + offset, count, 6, 120, Math.min(count, threads), first, second);
                for (MatchRecord game : games) {
                    turns += game.totalTurns();
                    if (game.winner() == null) draws++;
                    else if (game.winner() == seat) wins++;
                }
            }
        }
        return new Score(wins, 2 * pairs - wins - draws, draws, turns);
    }
}
