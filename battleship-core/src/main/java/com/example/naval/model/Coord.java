package com.example.naval.model;

import java.util.Objects;

/**
 * Immutable coordinate on a square naval board (0-based row and column).
 */
public record Coord(int row, int col) implements Comparable<Coord> {

    /**
     * Parses a coordinate string such as "A1", "B5", or "J10" (1-based column).
     *
     * @param notation coordinate string in row-letter + 1-based column format
     * @return parsed coordinate
     * @throws IllegalArgumentException if notation is null or malformed
     */
    public static Coord parse(String notation) {
        if (notation == null) {
            throw new IllegalArgumentException("Coordinate notation must not be null");
        }
        String trimmed = notation.trim().toUpperCase();
        if (trimmed.length() < 2) {
            throw new IllegalArgumentException("Invalid coordinate notation: " + notation);
        }
        char rowChar = trimmed.charAt(0);
        if (rowChar < 'A' || rowChar > 'Z') {
            throw new IllegalArgumentException("Row must be A-Z: " + notation);
        }
        int row = rowChar - 'A';
        int col;
        try {
            col = Integer.parseInt(trimmed.substring(1)) - 1;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid column number in coordinate: " + notation, ex);
        }
        if (col < 0) {
            throw new IllegalArgumentException("Column must be >= 1: " + notation);
        }
        return new Coord(row, col);
    }

    /**
     * Returns standard notation such as "A1".
     *
     * @return formatted coordinate string
     */
    public String toNotation() {
        return "" + (char) ('A' + row) + (col + 1);
    }

    /**
     * Returns Manhattan distance to another coordinate.
     *
     * @param other target coordinate
     * @return non-negative Manhattan distance
     */
    public int manhattanDistance(Coord other) {
        Objects.requireNonNull(other, "other coordinate must not be null");
        return Math.abs(this.row - other.row) + Math.abs(this.col - other.col);
    }

    /** Orders coordinates by row, then column. */
    @Override
    public int compareTo(Coord o) {
        int cmp = Integer.compare(this.row, o.row);
        return (cmp != 0) ? cmp : Integer.compare(this.col, o.col);
    }
}
