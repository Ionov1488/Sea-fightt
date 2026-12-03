package com.example.naval.sim;

import com.example.naval.events.GameEvent;
import com.example.naval.model.GameStatus;
import com.example.naval.model.PlayerId;
import java.util.List;

/**
 * Immutable summary of a completed match.
 */
public record MatchRecord(
        long seed,
        int totalTurns,
        GameStatus status,
        PlayerId winner,
        List<GameEvent> events
) {
}
