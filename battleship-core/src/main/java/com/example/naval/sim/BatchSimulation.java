package com.example.naval.sim;

import com.example.naval.bot.BotStrategy;
import com.example.naval.model.GameState;
import com.example.naval.model.PlayerId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * Runs deterministic batches of matches sequentially or in parallel using derived seeds.
 */
public class BatchSimulation {

    /**
     * Runs {@code count} matches starting from {@code baseSeed}, deriving each match seed as {@code baseSeed + i}.
     */
    public List<MatchRecord> runSequential(
            long baseSeed,
            int count,
            int boardSize,
            int maxTurns,
            BotStrategy p1Strategy,
            BotStrategy p2Strategy
    ) {
        List<MatchRecord> results = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            results.add(runSingle(baseSeed + i, boardSize, maxTurns, p1Strategy, p2Strategy));
        }
        return List.copyOf(results);
    }

    /**
     * Runs {@code count} matches in parallel while preserving deterministic per-match seeds ({@code baseSeed + i}).
     */
    public List<MatchRecord> runParallel(
            long baseSeed,
            int count,
            int boardSize,
            int maxTurns,
            int threads,
            BotStrategy p1Strategy,
            BotStrategy p2Strategy
    ) {
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, threads));
        try {
            List<Callable<MatchRecord>> tasks = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                final long matchSeed = baseSeed + i;
                tasks.add(() -> runSingle(matchSeed, boardSize, maxTurns, p1Strategy, p2Strategy));
            }
            List<Future<MatchRecord>> futures = pool.invokeAll(tasks);
            List<MatchRecord> results = new ArrayList<>(count);
            for (Future<MatchRecord> future : futures) {
                results.add(future.get());
            }
            return List.copyOf(results);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Batch simulation interrupted", ex);
        } catch (ExecutionException ex) {
            throw new IllegalStateException("Batch simulation failed", ex.getCause());
        } finally {
            pool.shutdown();
        }
    }

    /**
     * Summarizes win counts per player sorted by win count descending using Stream API and Comparator.
     */
    public List<Map.Entry<PlayerId, Long>> winLeaderboard(List<MatchRecord> records) {
        Map<PlayerId, Long> counts = records.stream()
                .filter(r -> r.winner() != null)
                .collect(Collectors.groupingBy(MatchRecord::winner, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<PlayerId, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(e -> e.getKey().name()))
                .toList();
    }

    private MatchRecord runSingle(
            long seed,
            int boardSize,
            int maxTurns,
            BotStrategy p1Strategy,
            BotStrategy p2Strategy
    ) {
        GameState state = new GameState(seed, boardSize, maxTurns, PlayerId.PLAYER_ONE);
        SeededRng fleetRng = new SeededRng(seed ^ 0x9E3779B97F4A7C15L);
        FleetFactory.populateRandomFleet(state.boardOf(PlayerId.PLAYER_ONE), fleetRng.split(), 2, 1, 2);
        FleetFactory.populateRandomFleet(state.boardOf(PlayerId.PLAYER_TWO), fleetRng.split(), 2, 1, 2);
        return new MatchRunner().runMatch(state, p1Strategy, p2Strategy);
    }
}
