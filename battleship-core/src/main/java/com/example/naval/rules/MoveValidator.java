package com.example.naval.rules;

import com.example.naval.model.Board;
import com.example.naval.model.Coord;
import com.example.naval.model.GameState;
import com.example.naval.model.GameStatus;
import com.example.naval.model.NavalUnit;
import com.example.naval.model.TurnAction;
import com.example.naval.model.UnitType;
import java.util.Optional;

/**
 * Validates turn actions against current match state and unit capabilities.
 */
public class MoveValidator {

    /**
     * Validates an action for the given game state.
     *
     * @param state current match state
     * @param action candidate action
     * @throws InvalidMoveException if action is illegal
     */
    public void validate(GameState state, TurnAction action) {
        if (state == null || action == null) {
            throw new InvalidMoveException("State and action must not be null");
        }
        if (state.getStatus() != GameStatus.IN_PROGRESS) {
            throw new InvalidMoveException("Match is already finished with status: " + state.getStatus());
        }
        if (action.actor() != state.getActivePlayer()) {
            throw new InvalidMoveException("Not " + action.actor() + "'s turn; active player is " + state.getActivePlayer());
        }

        Board ownBoard = state.boardOf(action.actor());
        Board enemyBoard = state.boardOf(action.actor().opponent());

        switch (action.type()) {
            case FIRE -> validateFire(enemyBoard, action.target());
            case SWEEP -> validateSweep(ownBoard, enemyBoard, action.target(), action.unitId());
            case DIVE -> validateDive(ownBoard, action.unitId(), action.submerge());
        }
    }

    private void validateFire(Board enemyBoard, Coord target) {
        if (target == null || !enemyBoard.isWithinBounds(target)) {
            throw new InvalidMoveException("Fire target out of bounds: " + target);
        }
        if (enemyBoard.isProbed(target)) {
            throw new InvalidMoveException("Coordinate already targeted: " + target);
        }
    }

    private void validateSweep(Board ownBoard, Board enemyBoard, Coord center, String unitId) {
        if (center == null || !enemyBoard.isWithinBounds(center)) {
            throw new InvalidMoveException("Sweep center out of bounds: " + center);
        }
        boolean hasActiveSweeper = ownBoard.getUnits().stream()
                .filter(u -> u.getType() == UnitType.MINESWEEPER && !u.isDestroyed())
                .anyMatch(u -> unitId == null || u.getId().equals(unitId));
        if (!hasActiveSweeper) {
            throw new InvalidMoveException("No active MINESWEEPER available for sweep (unitId=" + unitId + ")");
        }
    }

    private void validateDive(Board ownBoard, String unitId, boolean submerge) {
        if (unitId == null || unitId.isBlank()) {
            throw new InvalidMoveException("Submarine unitId is required for DIVE");
        }
        Optional<NavalUnit> unitOpt = ownBoard.getUnits().stream()
                .filter(u -> u.getId().equals(unitId))
                .findFirst();
        if (unitOpt.isEmpty()) {
            throw new InvalidMoveException("Unknown unitId for actor: " + unitId);
        }
        NavalUnit unit = unitOpt.get();
        if (unit.getType() != UnitType.SUBMARINE) {
            throw new InvalidMoveException("Only SUBMARINE can DIVE, got: " + unit.getType());
        }
        if (unit.isDestroyed()) {
            throw new InvalidMoveException("Submarine is already destroyed: " + unitId);
        }
        if (unit.isSubmerged() == submerge) {
            throw new InvalidMoveException("Submarine is already in submerged=" + submerge + " state");
        }
    }
}
