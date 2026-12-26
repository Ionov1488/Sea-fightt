package com.example.naval.sim;

import com.example.naval.bot.BotStrategy;
import com.example.naval.events.GameEvent;
import com.example.naval.model.GameState;
import com.example.naval.model.GameStatus;
import com.example.naval.model.PlayerId;
import com.example.naval.model.TurnAction;
import com.example.naval.rules.TurnEngine;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Runs a full deterministic match between two {@link BotStrategy} implementations.
 */
public class MatchRunner {
    private final TurnEngine engine;

    public MatchRunner() {
        this(new TurnEngine());
    }

    public MatchRunner(TurnEngine engine) {
        this.engine = Objects.requireNonNull(engine, "engine must not be null");
    }

    /**
     * Executes a complete match starting from the provided {@link GameState}.
     *
     * @param state initial game state
     * @param p1Strategy strategy for PLAYER_ONE
     * @param p2Strategy strategy for PLAYER_TWO
     * @return recorded match outcome and full event log
     */
    public MatchRecord runMatch(GameState state, BotStrategy p1Strategy, BotStrategy p2Strategy) {
        Objects.requireNonNull(state, "state must not be null");
        Objects.requireNonNull(p1Strategy, "p1Strategy must not be null");
        Objects.requireNonNull(p2Strategy, "p2Strategy must not be null");

        SeededRng rng = SeededRng.decisions(state.getSeed(), state.getHistory().size());
        List<GameEvent> allEvents = new ArrayList<>();

        while (state.getStatus() == GameStatus.IN_PROGRESS) {
            PlayerId current = state.getActivePlayer();
            BotStrategy strategy = current == PlayerId.PLAYER_ONE ? p1Strategy : p2Strategy;
            TurnAction action = strategy.chooseAction(state, current, rng.split());
            List<GameEvent> turnEvents = engine.applyAction(state, action);
            allEvents.addAll(turnEvents);
        }

        return new MatchRecord(
                state.getSeed(),
                state.getTurnNumber(),
                state.getStatus(),
                state.getWinner().orElse(null),
                List.copyOf(allEvents)
        );
    }
}
