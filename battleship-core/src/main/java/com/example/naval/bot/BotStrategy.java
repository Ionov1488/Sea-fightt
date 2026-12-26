package com.example.naval.bot;

import com.example.naval.model.GameState;
import com.example.naval.model.PlayerId;
import com.example.naval.model.TurnAction;
import com.example.naval.sim.SeededRng;

/**
 * Strategy interface for automated naval commanders.
 */
@FunctionalInterface
public interface BotStrategy {

    /**
     * Chooses the next action for the specified player given current game state and seeded RNG.
     *
     * @param state current game state
     * @param self player acting as bot
     * @param rng deterministic random generator
     * @return chosen turn action
     */
    TurnAction chooseAction(GameState state, PlayerId self, SeededRng rng);

    /** Uses a surviving unit when all enemy cells have been targeted during dives. */
    static TurnAction afterLastShot(GameState state, PlayerId self) {
        for (var unit : state.boardOf(self).getUnits()) {
            if (unit.isDestroyed()) continue;
            switch (unit.getType()) {
                case SUBMARINE -> { return TurnAction.dive(self, unit.getId(), !unit.isSubmerged()); }
                case MINESWEEPER -> { return TurnAction.sweep(self, new com.example.naval.model.Coord(0, 0), unit.getId()); }
                default -> { }
            }
        }
        throw new IllegalStateException("No active vessel");
    }
}
