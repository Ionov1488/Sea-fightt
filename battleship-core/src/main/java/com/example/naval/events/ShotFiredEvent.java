package com.example.naval.events;

import com.example.naval.model.Coord;
import com.example.naval.model.PlayerId;

/**
 * Emitted when a player fires at a target coordinate.
 */
public record ShotFiredEvent(
        int turnNumber,
        PlayerId actor,
        PlayerId targetOwner,
        Coord target,
        boolean hit,
        boolean evadedBySubmarine
) implements GameEvent {
}
