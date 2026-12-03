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
}
