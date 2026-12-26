package com.example.naval.model;

import java.util.Objects;

/**
 * Immutable command representing a single player action during a turn.
 *
 * @param actor player performing the action
 * @param type action type
 * @param target target coordinate (used by FIRE and SWEEP; may be null for DIVE)
 * @param unitId optional unit identifier (used by DIVE or specific MINESWEEPER SWEEP)
 * @param submerge desired submerged state when type is DIVE
 */
public record TurnAction(
        PlayerId actor,
        ActionType type,
        Coord target,
        String unitId,
        boolean submerge
) {
    /** Requires a player and a command type. */
    public TurnAction {
        Objects.requireNonNull(actor, "actor must not be null");
        Objects.requireNonNull(type, "type must not be null");
    }

    /** Creates a shot at an enemy coordinate. */
    public static TurnAction fire(PlayerId actor, Coord target) {
        return new TurnAction(actor, ActionType.FIRE, Objects.requireNonNull(target), null, false);
    }

    /** Creates a sweep centered at the target. */
    public static TurnAction sweep(PlayerId actor, Coord center, String minesweeperId) {
        return new TurnAction(actor, ActionType.SWEEP, Objects.requireNonNull(center), minesweeperId, false);
    }

    /** Creates a change of depth for a named submarine. */
    public static TurnAction dive(PlayerId actor, String submarineId, boolean submerge) {
        return new TurnAction(actor, ActionType.DIVE, null, Objects.requireNonNull(submarineId), submerge);
    }
}
