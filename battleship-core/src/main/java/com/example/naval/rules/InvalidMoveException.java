package com.example.naval.rules;

/**
 * Thrown when an attempted {@link com.example.naval.model.TurnAction} violates game rules.
 */
public class InvalidMoveException extends RuntimeException {
    public InvalidMoveException(String message) {
        super(message);
    }
}
