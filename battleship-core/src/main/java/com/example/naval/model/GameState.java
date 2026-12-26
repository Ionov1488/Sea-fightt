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

    /** Returns the original match seed. */
    public long getSeed() {
        return seed;
    }

    /** Returns the turn limit for a draw. */
    public int getMaxTurns() {
        return maxTurns;
    }

    /** Returns the specified player’s board. */
    public Board boardOf(PlayerId player) {
        return boards.get(Objects.requireNonNull(player, "player must not be null"));
    }

    /** Returns the player whose turn it is. */
    public PlayerId getActivePlayer() {
        return activePlayer;
    }

    /** Changes the player to act. */
    public void setActivePlayer(PlayerId activePlayer) {
        this.activePlayer = Objects.requireNonNull(activePlayer);
    }

    /** Returns the one-based current or final turn. */
    public int getTurnNumber() {
        return turnNumber;
    }

    /** Advances the turn counter after a nonterminal move. */
    public void incrementTurnNumber() {
        this.turnNumber++;
    }

    /** Returns the current match status. */
    public GameStatus getStatus() {
        return status;
    }

    /** Ends the match with a named winner. */
    public void finishWithWinner(PlayerId winner) {
        this.status = GameStatus.FINISHED;
        this.winner = Objects.requireNonNull(winner);
    }

    /** Ends the match without a winner. */
    public void finishAsDraw() {
        this.status = GameStatus.DRAW;
        this.winner = null;
    }

    /** Returns the winner if the match ended in victory. */
    public Optional<PlayerId> getWinner() {
        return Optional.ofNullable(winner);
    }

    /** Appends an accepted command to the replay history. */
    public void recordAction(TurnAction action) {
        history.add(Objects.requireNonNull(action));
    }

    /** Returns accepted commands in chronological order. */
    public List<TurnAction> getHistory() {
        return Collections.unmodifiableList(history);
    }
}
