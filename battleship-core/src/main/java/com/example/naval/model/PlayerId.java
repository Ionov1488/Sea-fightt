package com.example.naval.model;

/**
 * Identifies one of the two sides in a match.
 */
public enum PlayerId {
    PLAYER_ONE,
    PLAYER_TWO;

    /**
     * Returns the opposing player identifier.
     *
     * @return opponent player id
     */
    public PlayerId opponent() {
        return this == PLAYER_ONE ? PLAYER_TWO : PLAYER_ONE;
    }
}
