package com.example.naval.rules;

import com.example.naval.model.GameState;
import com.example.naval.model.PlayerId;
import com.example.naval.model.UnitType;
import java.util.Optional;

/**
 * Strategy interface for determining match completion and winner.
 */
@FunctionalInterface
public interface VictoryCondition {

    /**
     * Evaluates whether a decisive winner exists.
     *
     * @param state current game state
     * @return winning player if decisive victory achieved
     */
    Optional<PlayerId> evaluateWinner(GameState state);

    /**
     * Default condition: player wins when all enemy combat vessels (SUBMARINE and MINESWEEPER) are destroyed,
     * provided that combat vessels existed on the boards.
     *
     * @return standard victory rule
     */
    static VictoryCondition allCombatVesselsDestroyed() {
        return state -> {
            long p1Total = totalCombatVessels(state, PlayerId.PLAYER_ONE);
            long p2Total = totalCombatVessels(state, PlayerId.PLAYER_TWO);
            if (p1Total == 0 && p2Total == 0) {
                return Optional.empty();
            }
            boolean p1Alive = hasActiveCombatVessels(state, PlayerId.PLAYER_ONE);
            boolean p2Alive = hasActiveCombatVessels(state, PlayerId.PLAYER_TWO);
            if (p2Total > 0 && !p2Alive && p1Alive) {
                return Optional.of(PlayerId.PLAYER_ONE);
            }
            if (p1Total > 0 && !p1Alive && p2Alive) {
                return Optional.of(PlayerId.PLAYER_TWO);
            }
            if (!p1Alive && !p2Alive && !state.getHistory().isEmpty()) {
                return Optional.of(state.getHistory().get(state.getHistory().size() - 1).actor());
            }
            return Optional.empty();
        };
    }

    private static long totalCombatVessels(GameState state, PlayerId player) {
        return state.boardOf(player).getUnits().stream()
                .filter(u -> u.getType() == UnitType.SUBMARINE || u.getType() == UnitType.MINESWEEPER)
                .count();
    }

    private static boolean hasActiveCombatVessels(GameState state, PlayerId player) {
        return state.boardOf(player).getUnits().stream()
                .filter(u -> u.getType() == UnitType.SUBMARINE || u.getType() == UnitType.MINESWEEPER)
                .anyMatch(u -> !u.isDestroyed());
    }
}
