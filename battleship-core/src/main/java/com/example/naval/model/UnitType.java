package com.example.naval.model;

/**
 * Supported naval unit types with distinct combat mechanics.
 */
public enum UnitType {
    /** Agile vessel (size 2) that can submerge to evade standard surface shots. */
    SUBMARINE(2, true),
    /** Specialized vessel (size 2) capable of sweeping mines in a 3x3 sector. */
    MINESWEEPER(2, false),
    /** Hidden explosive device (size 1) triggered on contact or hit. */
    MINE(1, false);

    private final int size;
    private final boolean canSubmerge;

    UnitType(int size, boolean canSubmerge) {
        this.size = size;
        this.canSubmerge = canSubmerge;
    }

    /**
     * Returns how many board cells the unit occupies.
     *
     * @return cell footprint size
     */
    public int getSize() {
        return size;
    }

    /**
     * Indicates whether this unit type supports submerged stealth state.
     *
     * @return true if unit can submerge
     */
    public boolean canSubmerge() {
        return canSubmerge;
    }
}
