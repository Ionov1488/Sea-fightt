package com.example.naval.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Represents one player's board with units, revealed coordinates, and swept zones.
 */
public final class Board {
    private final PlayerId owner;
    private final int size;
    private final Map<String, NavalUnit> unitsById = new LinkedHashMap<>();
    private final Map<Coord, NavalUnit> unitAtCell = new LinkedHashMap<>();
    private final Set<Coord> probedCoords = new LinkedHashSet<>();
    private final Set<Coord> sweptCoords = new LinkedHashSet<>();

    /**
     * Creates an empty board of the specified size for a player.
     *
     * @param owner board owner
     * @param size square board dimension
     */
    public Board(PlayerId owner, int size) {
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
        if (size < 4 || size > 26) {
            throw new IllegalArgumentException("Board size must be between 4 and 26, got: " + size);
        }
        this.size = size;
    }

    /** Returns the player controlling this object. */
    public PlayerId getOwner() {
        return owner;
    }

    /** Returns the side length in cells. */
    public int getSize() {
        return size;
    }

    /** Checks whether a coordinate lies inside this board. */
    public boolean isWithinBounds(Coord coord) {
        return coord != null && coord.row() >= 0 && coord.row() < size
                && coord.col() >= 0 && coord.col() < size;
    }

    /**
     * Places a unit on this board after validating bounds and absence of overlap.
     *
     * @param unit unit to place
     * @throws IllegalArgumentException if out of bounds or overlapping existing unit
     */
    public void placeUnit(NavalUnit unit) {
        Objects.requireNonNull(unit, "unit must not be null");
        if (unit.getOwner() != owner) {
            throw new IllegalArgumentException("Unit owner does not match board owner");
        }
        if (unitsById.containsKey(unit.getId())) {
            throw new IllegalArgumentException("Duplicate unit id: " + unit.getId());
        }
        for (Coord c : unit.getCells()) {
            if (!isWithinBounds(c)) {
                throw new IllegalArgumentException("Unit cell out of bounds: " + c);
            }
            if (unitAtCell.containsKey(c)) {
                throw new IllegalArgumentException("Cell already occupied at " + c);
            }
        }
        unitsById.put(unit.getId(), unit);
        for (Coord c : unit.getCells()) {
            unitAtCell.put(c, unit);
        }
    }

    /** Finds the unit occupying a coordinate, including destroyed units. */
    public Optional<NavalUnit> unitAt(Coord coord) {
        return Optional.ofNullable(unitAtCell.get(coord));
    }

    /** Returns a read-only list in placement order. */
    public List<NavalUnit> getUnits() {
        return Collections.unmodifiableList(new ArrayList<>(unitsById.values()));
    }

    /** Records a shot even when a submarine evades it. */
    public void markProbed(Coord coord) {
        probedCoords.add(coord);
    }

    /** Checks whether the cell has already been targeted. */
    public boolean isProbed(Coord coord) {
        return probedCoords.contains(coord);
    }

    /** Returns the read-only set of targeted cells. */
    public Set<Coord> getProbedCoords() {
        return Collections.unmodifiableSet(probedCoords);
    }

    /** Records a cell covered by a sweep. */
    public void markSwept(Coord coord) {
        sweptCoords.add(coord);
    }

    /** Checks whether the cell has been swept. */
    public boolean isSwept(Coord coord) {
        return sweptCoords.contains(coord);
    }

    /** Returns a read-only view of swept cells. */
    public Set<Coord> getSweptCoords() {
        return Collections.unmodifiableSet(sweptCoords);
    }
}
