package com.example.naval.events;

import com.example.naval.model.Coord;
import com.example.naval.model.PlayerId;
import java.util.List;

/**
 * Emitted when a minesweeper sweeps a sector and neutralizes mines.
 */
public record MineSweptEvent(
        int turnNumber,
        PlayerId actor,
        String minesweeperId,
        Coord center,
        List<Coord> neutralizedMines
) implements GameEvent {
}
