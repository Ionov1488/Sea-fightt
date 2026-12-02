package com.example.naval.events;

import com.example.naval.model.PlayerId;
import com.example.naval.model.UnitType;

/**
 * Emitted when a ship or submarine is completely destroyed.
 */
public record UnitSunkEvent(
        int turnNumber,
        PlayerId actor,
        PlayerId unitOwner,
        String unitId,
        UnitType unitType
) implements GameEvent {
}
