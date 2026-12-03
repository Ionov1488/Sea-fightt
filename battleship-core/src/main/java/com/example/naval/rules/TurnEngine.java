package com.example.naval.rules;

import com.example.naval.events.GameEvent;
import com.example.naval.events.GameOverEvent;
import com.example.naval.events.MineSweptEvent;
import com.example.naval.events.MineTriggeredEvent;
import com.example.naval.events.ShotFiredEvent;
import com.example.naval.events.SubmarineDepthChangedEvent;
import com.example.naval.events.UnitDamagedEvent;
import com.example.naval.events.UnitSunkEvent;
import com.example.naval.model.Board;
import com.example.naval.model.Coord;
import com.example.naval.model.GameState;
import com.example.naval.model.NavalUnit;
import com.example.naval.model.PlayerId;
import com.example.naval.model.TurnAction;
import com.example.naval.model.UnitType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Executes validated actions, mutates {@link GameState}, and returns emitted {@link GameEvent}s.
 * Contains no console output.
 */
public class TurnEngine {
    private final MoveValidator validator;
    private final VictoryCondition victoryCondition;

    public TurnEngine() {
        this(new MoveValidator(), VictoryCondition.allCombatVesselsDestroyed());
    }

    public TurnEngine(MoveValidator validator, VictoryCondition victoryCondition) {
        this.validator = Objects.requireNonNull(validator, "validator must not be null");
        this.victoryCondition = Objects.requireNonNull(victoryCondition, "victoryCondition must not be null");
    }

    /**
     * Validates and applies a turn action to the game state.
     *
     * @param state match state to mutate
     * @param action action to execute
     * @return ordered list of domain events produced by this turn
     * @throws InvalidMoveException if the action is illegal
     */
    public List<GameEvent> applyAction(GameState state, TurnAction action) {
        validator.validate(state, action);

        List<GameEvent> events = new ArrayList<>();
        int turn = state.getTurnNumber();
        PlayerId actor = action.actor();
        PlayerId opponent = actor.opponent();
        Board ownBoard = state.boardOf(actor);
        Board enemyBoard = state.boardOf(opponent);

        switch (action.type()) {
            case FIRE -> resolveFire(state, enemyBoard, ownBoard, actor, opponent, turn, action.target(), events);
            case SWEEP -> resolveSweep(ownBoard, enemyBoard, actor, turn, action.target(), action.unitId(), events);
            case DIVE -> resolveDive(ownBoard, actor, turn, action.unitId(), action.submerge(), events);
        }

        state.recordAction(action);

        Optional<PlayerId> winner = victoryCondition.evaluateWinner(state);
        if (winner.isPresent()) {
            state.finishWithWinner(winner.get());
            events.add(new GameOverEvent(turn, actor, state.getStatus(), winner.get()));
        } else if (turn >= state.getMaxTurns()) {
            state.finishAsDraw();
            events.add(new GameOverEvent(turn, actor, state.getStatus(), null));
        } else {
            state.setActivePlayer(opponent);
            state.incrementTurnNumber();
        }

        return List.copyOf(events);
    }

    private void resolveFire(
            GameState state,
            Board enemyBoard,
            Board ownBoard,
            PlayerId actor,
            PlayerId opponent,
            int turn,
            Coord target,
            List<GameEvent> events
    ) {
        enemyBoard.markProbed(target);
        Optional<NavalUnit> unitOpt = enemyBoard.unitAt(target);
        if (unitOpt.isEmpty()) {
            events.add(new ShotFiredEvent(turn, actor, opponent, target, false, false));
            return;
        }

        NavalUnit unit = unitOpt.get();
        if (unit.isDestroyed() || unit.isNeutralized()) {
            events.add(new ShotFiredEvent(turn, actor, opponent, target, false, false));
            return;
        }

        // Submerged submarines evade standard surface FIRE
        if (unit.getType() == UnitType.SUBMARINE && unit.isSubmerged()) {
            events.add(new ShotFiredEvent(turn, actor, opponent, target, false, true));
            return;
        }

        events.add(new ShotFiredEvent(turn, actor, opponent, target, true, false));

        if (unit.getType() == UnitType.MINE) {
            unit.registerHit(target);
            events.add(new MineTriggeredEvent(turn, actor, opponent, unit.getId(), target));
            applyMineBlastToActor(state, ownBoard, actor, turn, target, events);
            return;
        }

        boolean newlyHit = unit.registerHit(target);
        if (newlyHit) {
            if (unit.isDestroyed()) {
                events.add(new UnitSunkEvent(turn, actor, opponent, unit.getId(), unit.getType()));
            } else {
                events.add(new UnitDamagedEvent(
                        turn, actor, opponent, unit.getId(), unit.getType(), target, unit.remainingIntegrity()
                ));
            }
        }
    }

    private void applyMineBlastToActor(
            GameState state,
            Board ownBoard,
            PlayerId actor,
            int turn,
            Coord triggeredMineCoord,
            List<GameEvent> events
    ) {
        // Mine blast hits the attacker's corresponding coordinate if within bounds and occupied
        if (ownBoard.isWithinBounds(triggeredMineCoord)) {
            ownBoard.unitAt(triggeredMineCoord).ifPresent(ownUnit -> {
                if (!ownUnit.isDestroyed() && !ownUnit.isNeutralized() && ownUnit.registerHit(triggeredMineCoord)) {
                    if (ownUnit.isDestroyed()) {
                        events.add(new UnitSunkEvent(turn, actor, actor, ownUnit.getId(), ownUnit.getType()));
                    } else {
                        events.add(new UnitDamagedEvent(
                                turn, actor, actor, ownUnit.getId(), ownUnit.getType(),
                                triggeredMineCoord, ownUnit.remainingIntegrity()
                        ));
                    }
                }
            });
        }
    }

    private void resolveSweep(
            Board ownBoard,
            Board enemyBoard,
            PlayerId actor,
            int turn,
            Coord center,
            String unitId,
            List<GameEvent> events
    ) {
        String sweeperId = ownBoard.getUnits().stream()
                .filter(u -> u.getType() == UnitType.MINESWEEPER && !u.isDestroyed())
                .filter(u -> unitId == null || u.getId().equals(unitId))
                .map(NavalUnit::getId)
                .findFirst()
                .orElse("MINESWEEPER");

        List<Coord> neutralized = new ArrayList<>();
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                Coord cell = new Coord(center.row() + dr, center.col() + dc);
                if (!enemyBoard.isWithinBounds(cell)) {
                    continue;
                }
                enemyBoard.markSwept(cell);
                enemyBoard.unitAt(cell).ifPresent(unit -> {
                    if (unit.getType() == UnitType.MINE && !unit.isDestroyed() && !unit.isNeutralized()) {
                        unit.markNeutralized();
                        neutralized.add(cell);
                    }
                });
            }
        }
        events.add(new MineSweptEvent(turn, actor, sweeperId, center, List.copyOf(neutralized)));
    }

    private void resolveDive(
            Board ownBoard,
            PlayerId actor,
            int turn,
            String unitId,
            boolean submerge,
            List<GameEvent> events
    ) {
        NavalUnit sub = ownBoard.getUnits().stream()
                .filter(u -> u.getId().equals(unitId))
                .findFirst()
                .orElseThrow(() -> new InvalidMoveException("Submarine not found: " + unitId));
        sub.setSubmerged(submerge);
        events.add(new SubmarineDepthChangedEvent(turn, actor, sub.getId(), submerge));
    }
}
