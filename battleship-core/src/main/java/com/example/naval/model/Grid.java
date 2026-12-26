package com.example.naval.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Generic 2D grid container for typed board cells.
 *
 * @param <T> element stored at each coordinate
 */
public final class Grid<T> {
    private final int size;
    private final List<List<T>> rows;

    /**
     * Constructs a square grid of given dimension using a supplier for initial values.
     *
     * @param size board dimension (size x size)
     * @param initialValueSupplier supplier invoked per cell
     */
    public Grid(int size, java.util.function.Supplier<T> initialValueSupplier) {
        if (size <= 0) {
            throw new IllegalArgumentException("Grid size must be positive: " + size);
        }
        Objects.requireNonNull(initialValueSupplier, "initialValueSupplier must not be null");
        this.size = size;
        this.rows = new ArrayList<>(size);
        for (int r = 0; r < size; r++) {
            List<T> row = new ArrayList<>(size);
            for (int c = 0; c < size; c++) {
                row.add(initialValueSupplier.get());
            }
            this.rows.add(Collections.unmodifiableList(row));
        }
    }

    /** Returns the side length in cells. */
    public int getSize() {
        return size;
    }

    /** Checks the cell against both grid dimensions. */
    public boolean contains(Coord coord) {
        return coord != null && coord.row() >= 0 && coord.row() < size
                && coord.col() >= 0 && coord.col() < size;
    }

    /** Returns the value at a valid cell. */
    public T get(Coord coord) {
        requireInBounds(coord);
        return rows.get(coord.row()).get(coord.col());
    }

    /** Replaces the value at a valid cell. */
    public void set(Coord coord, T value) {
        requireInBounds(coord);
        Objects.requireNonNull(value, "value must not be null");
        List<T> mutableRow = new ArrayList<>(rows.get(coord.row()));
        mutableRow.set(coord.col(), value);
        rows.set(coord.row(), Collections.unmodifiableList(mutableRow));
    }

    /**
     * Returns all coordinates on this grid in row-major order.
     *
     * @return list of all board coordinates
     */
    public List<Coord> allCoords() {
        List<Coord> result = new ArrayList<>(size * size);
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                result.add(new Coord(r, c));
            }
        }
        return Collections.unmodifiableList(result);
    }

    private void requireInBounds(Coord coord) {
        if (!contains(coord)) {
            throw new IndexOutOfBoundsException("Coordinate out of bounds (" + size + "x" + size + "): " + coord);
        }
    }
}
