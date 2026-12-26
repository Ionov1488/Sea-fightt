package com.example.naval.model;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Mutable runtime representation of a ship or mine on a player's board.
 */
public final class NavalUnit {
    private final String id;
    private final PlayerId owner;
    private final UnitType type;
    private final Set<Coord> cells;
    private final Set<Coord> hitCells = new LinkedHashSet<>();
    private boolean submerged;
    private boolean neutralized;

    /**
     * Creates a naval unit occupying the specified non-empty set of coordinates.
     *
     * @param id unique unit identifier within a match
     * @param owner owning player
     * @param type unit type
     * @param cells occupied coordinates
     */
    public NavalUnit(String id, PlayerId owner, UnitType type, Set<Coord> cells) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(cells, "cells must not be null");
        if (cells.isEmpty()) {
            throw new IllegalArgumentException("NavalUnit must occupy at least one cell");
        }
        this.cells = Collections.unmodifiableSet(new LinkedHashSet<>(cells));
    }

    /** Returns the unit identifier on this board. */
    public String getId() {
        return id;
    }

    /** Returns the player controlling this object. */
    public PlayerId getOwner() {
        return owner;
    }

    /** Returns the vessel or mine type. */
    public UnitType getType() {
        return type;
    }

    /** Returns the occupied coordinates. */
    public Set<Coord> getCells() {
        return cells;
    }

    /** Returns the damaged coordinates. */
    public Set<Coord> getHitCells() {
        return Collections.unmodifiableSet(hitCells);
    }

    /** Reports whether a submarine is underwater. */
    public boolean isSubmerged() {
        return submerged;
    }

    /** Reports whether a mine was swept. */
    public boolean isNeutralized() {
        return neutralized;
    }

    /**
     * Toggles submerged state for units that support diving.
     *
     * @param submerged target submerged flag
     * @throws IllegalStateException if unit type cannot submerge or is already destroyed/neutralized
     */
    public void setSubmerged(boolean submerged) {
        if (!type.canSubmerge()) {
            throw new IllegalStateException("Unit type " + type + " cannot submerge");
        }
        if (isDestroyed() || neutralized) {
            throw new IllegalStateException("Destroyed unit cannot change depth");
        }
        this.submerged = submerged;
    }

    /**
     * Marks a mine as swept/neutralized without detonating it.
     */
    public void markNeutralized() {
        this.neutralized = true;
    }

    /**
     * Records a hit on one of this unit's coordinates.
     *
     * @param coord hit coordinate
     * @return true if coordinate belonged to this unit and was newly hit
     */
    public boolean registerHit(Coord coord) {
        if (!cells.contains(coord) || neutralized) {
            return false;
        }
        return hitCells.add(coord);
    }

    /**
     * Returns whether every cell of the unit has been hit or the mine has detonated/been neutralized.
     *
     * @return true if unit is no longer active
     */
    public boolean isDestroyed() {
        if (type == UnitType.MINE) {
            return neutralized || !hitCells.isEmpty();
        }
        return hitCells.containsAll(cells);
    }

    /**
     * Returns remaining unhit cell count for scoring and sorting.
     *
     * @return remaining health points in cells
     */
    public int remainingIntegrity() {
        if (isDestroyed()) {
            return 0;
        }
        return Math.max(0, cells.size() - hitCells.size());
    }
}
