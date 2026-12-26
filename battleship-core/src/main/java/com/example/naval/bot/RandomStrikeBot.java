package com.example.naval.bot;

import com.example.naval.model.Board;
import com.example.naval.model.Coord;
import com.example.naval.model.GameState;
import com.example.naval.model.PlayerId;
import com.example.naval.model.TurnAction;
import com.example.naval.sim.SeededRng;
import java.util.ArrayList;
import java.util.List;

/**
 * Baseline bot that picks uniformly among unprobed enemy coordinates using {@link SeededRng}.
 */
public class RandomStrikeBot implements BotStrategy {

    @Override
    public TurnAction chooseAction(GameState state, PlayerId self, SeededRng rng) {
        Board enemyBoard = state.boardOf(self.opponent());
        List<Coord> candidates = new ArrayList<>();
        for (int r = 0; r < enemyBoard.getSize(); r++) {
            for (int c = 0; c < enemyBoard.getSize(); c++) {
                Coord coord = new Coord(r, c);
                if (!enemyBoard.isProbed(coord)) {
                    candidates.add(coord);
                }
            }
        }
        if (candidates.isEmpty()) {
            return BotStrategy.afterLastShot(state, self);
        }
        Coord chosen = candidates.get(rng.nextInt(candidates.size()));
        return TurnAction.fire(self, chosen);
    }
}
