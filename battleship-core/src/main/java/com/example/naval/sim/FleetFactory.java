package com.example.naval.sim;

import com.example.naval.model.Board;
import com.example.naval.model.Coord;
import com.example.naval.model.NavalUnit;
import com.example.naval.model.Orientation;
import com.example.naval.model.PlayerId;
import com.example.naval.model.UnitType;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Factory for populating boards with standard naval fleets (submarines, minesweepers, and mines).
 */
public final class FleetFactory {

    /** Builds the standard starting position from one seed and two fleet substreams. */
    public static com.example.naval.model.GameState standard(long seed, int size, int limit) {
        var state = new com.example.naval.model.GameState(seed, size, limit, PlayerId.PLAYER_ONE);
        var root = new SeededRng(seed);
        for (PlayerId player : PlayerId.values()) {
            populateRandomFleet(state.boardOf(player), root.split(), 2, 1, 2);
        }
        return state;
    }

    private FleetFactory() {
    }

    /**
     * Populates a player's board deterministically using the supplied {@link SeededRng}.
     *
     * @param board target board
     * @param rng seeded random source
     * @param submarines count of submarines
     * @param minesweepers count of minesweepers
     * @param mines count of mines
     */
    public static void populateRandomFleet(
            Board board,
            SeededRng rng,
            int submarines,
            int minesweepers,
            int mines
    ) {
        PlayerId owner = board.getOwner();
        int size = board.getSize();
        int counter = 1;

        for (int i = 0; i < submarines; i++) {
            NavalUnit unit = placeMultiCell(board, rng, owner, "SUB-" + owner.name() + "-" + (counter++),
                    UnitType.SUBMARINE, size);
            board.placeUnit(unit);
        }
        for (int i = 0; i < minesweepers; i++) {
            NavalUnit unit = placeMultiCell(board, rng, owner, "SWP-" + owner.name() + "-" + (counter++),
                    UnitType.MINESWEEPER, size);
            board.placeUnit(unit);
        }
        for (int i = 0; i < mines; i++) {
            Coord coord = findFreeSingleCell(board, rng, size);
            board.placeUnit(new NavalUnit(
                    "MIN-" + owner.name() + "-" + (counter++),
                    owner,
                    UnitType.MINE,
                    Set.of(coord)
            ));
        }
    }

    private static NavalUnit placeMultiCell(
            Board board,
            SeededRng rng,
            PlayerId owner,
            String id,
            UnitType type,
            int size
    ) {
        int len = type.getSize();
        for (int attempt = 0; attempt < 500; attempt++) {
            Orientation orientation = rng.nextBoolean() ? Orientation.HORIZONTAL : Orientation.VERTICAL;
            int maxRow = orientation == Orientation.VERTICAL ? size - len : size - 1;
            int maxCol = orientation == Orientation.HORIZONTAL ? size - len : size - 1;
            int r = rng.nextInt(maxRow + 1);
            int c = rng.nextInt(maxCol + 1);

            Set<Coord> cells = new LinkedHashSet<>();
            boolean fits = true;
            for (int k = 0; k < len; k++) {
                Coord coord = orientation == Orientation.HORIZONTAL
                        ? new Coord(r, c + k)
                        : new Coord(r + k, c);
                if (board.unitAt(coord).isPresent()) {
                    fits = false;
                    break;
                }
                cells.add(coord);
            }
            if (fits) {
                return new NavalUnit(id, owner, type, cells);
            }
        }
        throw new IllegalStateException("Unable to place " + type + " on " + size + "x" + size + " board");
    }

    private static Coord findFreeSingleCell(Board board, SeededRng rng, int size) {
        for (int attempt = 0; attempt < 500; attempt++) {
            Coord c = new Coord(rng.nextInt(size), rng.nextInt(size));
            if (board.unitAt(c).isEmpty()) {
                return c;
            }
        }
        throw new IllegalStateException("Unable to place MINE on " + size + "x" + size + " board");
    }
}
