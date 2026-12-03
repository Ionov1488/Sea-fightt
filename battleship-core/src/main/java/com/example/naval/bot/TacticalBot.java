package com.example.naval.bot;

import com.example.naval.model.Board;
import com.example.naval.model.Coord;
import com.example.naval.model.GameState;
import com.example.naval.model.NavalUnit;
import com.example.naval.model.PlayerId;
import com.example.naval.model.TurnAction;
import com.example.naval.model.UnitType;
import com.example.naval.sim.SeededRng;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Tactical bot using minesweeper sweeps on unswept zones and parity/adjacency targeting on enemy board.
 */
public class TacticalBot implements BotStrategy {

    @Override
    public TurnAction chooseAction(GameState state, PlayerId self, SeededRng rng) {
        Board ownBoard = state.boardOf(self);
        Board enemyBoard = state.boardOf(self.opponent());

        Optional<NavalUnit> activeSweeper = ownBoard.getUnits().stream()
                .filter(u -> u.getType() == UnitType.MINESWEEPER && !u.isDestroyed())
                .findFirst();

        if (activeSweeper.isPresent() && rng.nextInt(4) == 0) {
            List<Coord> sweepTargets = new ArrayList<>();
            for (int r = 0; r < enemyBoard.getSize(); r++) {
                for (int c = 0; c < enemyBoard.getSize(); c++) {
                    Coord coord = new Coord(r, c);
                    if (!enemyBoard.isSwept(coord)) {
                        sweepTargets.add(coord);
                    }
                }
            }
            if (!sweepTargets.isEmpty()) {
                Coord center = sweepTargets.get(rng.nextInt(sweepTargets.size()));
                return TurnAction.sweep(self, center, activeSweeper.get().getId());
            }
        }

        List<Coord> unprobed = new ArrayList<>();
        for (int r = 0; r < enemyBoard.getSize(); r++) {
            for (int c = 0; c < enemyBoard.getSize(); c++) {
                Coord coord = new Coord(r, c);
                if (!enemyBoard.isProbed(coord)) {
                    unprobed.add(coord);
                }
            }
        }
        if (unprobed.isEmpty()) {
            return TurnAction.fire(self, new Coord(0, 0));
        }

        // Prefer checkerboard parity cells when available
        List<Coord> parity = unprobed.stream()
                .filter(coord -> (coord.row() + coord.col()) % 2 == 0)
                .toList();
        List<Coord> pool = parity.isEmpty() ? unprobed : parity;
        return TurnAction.fire(self, pool.get(rng.nextInt(pool.size())));
    }
}
