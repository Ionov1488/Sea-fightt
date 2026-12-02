package com.example.naval.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Complete snapshot of a match state, including boards, turn counter, seed, and action history.
 */
public final class GameState {
    private final long seed;
    private final int maxTurns;
    private final Map<PlayerId, Board> boards;
    private final List<TurnAction> history = new ArrayList<>();
    private PlayerId activePlayer;
    private int turnNumber;
    private GameStatus status;
    private PlayerId winner;

    /**
     * Initializes a new match state.
     *
     * @param seed deterministic seed used for this match
     * @param boardSize board dimension
     * @param maxTurns maximum turns before draw evaluation
     * @param startingPlayer first player to act
     */
    public GameState(long seed, int boardSize, int maxTurns, PlayerId startingPlayer) {
        this.seed = seed;
        if (maxTurns <= 0) {
            throw new IllegalArgumentException("maxTurns must be positive: " + maxTurns);
        }
        this.maxTurns = maxTurns;
        this.boards = new EnumMap<>(PlayerId.class);
        this.boards.put(PlayerId.PLAYER_ONE, new Board(PlayerId.PLAYER_ONE, boardSize));
        this.boards.put(PlayerId.PLAYER_TWO, new Board(PlayerId.PLAYER_TWO, boardSize));
        this.activePlayer = Objects.requireNonNull(startingPlayer, "startingPlayer must not be null");
        this.turnNumber = 1;
        this.status = GameStatus.IN_PROGRESS;
    }

    public long getSeed() {
        return seed;
    }

    public int getMaxTurns() {
        return maxTurns;
    }

    public Board boardOf(PlayerId player) {
        return boards.get(Objects.requireNonNull(player, "player must not be null"));
    }

    public PlayerId getActivePlayer() {
        return activePlayer;
    }

    public void setActivePlayer(PlayerId activePlayer) {
        this.activePlayer = Objects.requireNonNull(activePlayer);
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public void incrementTurnNumber() {
        this.turnNumber++;
    }

    public GameStatus getStatus() {
        return status;
    }

    public void finishWithWinner(PlayerId winner) {
        this.status = GameStatus.FINISHED;
        this.winner = Objects.requireNonNull(winner);
    }

    public void finishAsDraw() {
        this.status = GameStatus.DRAW;
        this.winner = null;
    }

    public Optional<PlayerId> getWinner() {
        return Optional.ofNullable(winner);
    }

    public void recordAction(TurnAction action) {
        history.add(Objects.requireNonNull(action));
    }

    public List<TurnAction> getHistory() {
        return Collections.unmodifiableList(history);
    }
}
