package com.example.naval.events;

import com.example.naval.model.GameStatus;
import com.example.naval.model.PlayerId;

/**
 * Emitted when the match reaches a terminal status.
 */
public record GameOverEvent(
        int turnNumber,
        PlayerId actor,
        GameStatus status,
        PlayerId winner
) implements GameEvent {
}
