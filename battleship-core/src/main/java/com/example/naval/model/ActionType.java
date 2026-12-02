package com.example.naval.model;

/**
 * Available turn actions in the naval battle mechanic.
 */
public enum ActionType {
    /** Standard attack against an enemy coordinate. */
    FIRE,
    /** Minesweeper action that neutralizes mines in a 3x3 area around target coordinate. */
    SWEEP,
    /** Submarine action toggling submerged stealth state. */
    DIVE
}
