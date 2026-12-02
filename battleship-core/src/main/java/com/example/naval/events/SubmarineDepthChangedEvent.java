package com.example.naval.events;

import com.example.naval.model.PlayerId;

/**
 * Emitted when a submarine changes its submerged state.
 */
public record SubmarineDepthChangedEvent(
        int turnNumber,
        PlayerId actor,
        String submarineId,
        boolean submerged
) implements GameEvent {
}
