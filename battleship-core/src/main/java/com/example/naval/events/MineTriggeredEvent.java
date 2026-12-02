package com.example.naval.events;

import com.example.naval.model.Coord;
import com.example.naval.model.PlayerId;

/**
 * Emitted when a mine detonates on hit or contact.
 */
public record MineTriggeredEvent(
        int turnNumber,
        PlayerId actor,
        PlayerId mineOwner,
        String mineId,
        Coord coord
) implements GameEvent {
}
