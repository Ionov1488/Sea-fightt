package com.example.naval.events;

import com.example.naval.model.Coord;
import com.example.naval.model.PlayerId;
import com.example.naval.model.UnitType;

/**
 * Emitted when a unit takes non-lethal damage at a coordinate.
 */
public record UnitDamagedEvent(
        int turnNumber,
        PlayerId actor,
        PlayerId unitOwner,
        String unitId,
        UnitType unitType,
        Coord coord,
        int remainingIntegrity
) implements GameEvent {
}
