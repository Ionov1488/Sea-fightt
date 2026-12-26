package com.example.naval.io;

import com.example.naval.events.GameEvent;
import com.example.naval.model.*;
import com.example.naval.rules.TurnEngine;
import java.util.*;

/** Starting fleets and accepted commands. Replay never consults a bot. */
public record Journal(long seed, int size, int limit, PlayerId first,
                      List<Vessel> fleet, List<TurnAction> moves) {
    /** Initial placement, including the depth before the first command. */
    public record Vessel(PlayerId owner, String id, UnitType type, List<Coord> cells, boolean deep) {
        /** Copies the ordered list so the journal cannot change after capture. */
        public Vessel { cells = List.copyOf(cells); }
    }

    /** Position and all domain events in chronological order. */
    public record Replay(GameState state, List<GameEvent> events) {}

    /** Freezes the journal and checks the basic dimensions. */
    public Journal {
        fleet = List.copyOf(fleet);
        moves = List.copyOf(moves);
        if (size < 1 || limit < 1 || moves.size() > limit) throw new IllegalArgumentException("Invalid dimensions");
        Objects.requireNonNull(first);
    }

    /** Captures a match started with intact fleets. The first dive reverses initial depth. */
    public static Journal capture(GameState state) {
        var moves = state.getHistory();
        var fleet = new ArrayList<Vessel>();
        for (PlayerId p : PlayerId.values()) {
            for (NavalUnit u : state.boardOf(p).getUnits()) {
                boolean deep = moves.stream()
                        .filter(a -> a.actor() == p && a.type() == ActionType.DIVE && u.getId().equals(a.unitId()))
                        .findFirst().map(a -> !a.submerge()).orElse(u.isSubmerged());
                fleet.add(new Vessel(p, u.getId(), u.getType(), List.copyOf(u.getCells()), deep));
            }
        }
        PlayerId first = moves.isEmpty() ? state.getActivePlayer() : moves.get(0).actor();
        return new Journal(state.getSeed(), state.boardOf(first).getSize(), state.getMaxTurns(), first, fleet, moves);
    }

    /** Applies commands through the same validator and engine as live play. */
    public Replay replay() {
        var state = new GameState(seed, size, limit, first);
        for (Vessel v : fleet) {
            var cells = new LinkedHashSet<>(v.cells());
            if (cells.size() != v.cells().size()) throw new IllegalArgumentException("Duplicate cell");
            var unit = new NavalUnit(v.id(), v.owner(), v.type(), cells);
            if (v.deep()) unit.setSubmerged(true);
            state.boardOf(v.owner()).placeUnit(unit);
        }
        var engine = new TurnEngine();
        var events = new ArrayList<GameEvent>();
        for (TurnAction move : moves) events.addAll(engine.applyAction(state, move));
        return new Replay(state, List.copyOf(events));
    }
}
