package com.example.naval;

import com.example.naval.bot.RandomStrikeBot;
import com.example.naval.bot.TacticalBot;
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
import com.example.naval.model.GameStatus;
import com.example.naval.model.NavalUnit;
import com.example.naval.model.PlayerId;
import com.example.naval.model.TurnAction;
import com.example.naval.model.UnitType;
import com.example.naval.rules.InvalidMoveException;
import com.example.naval.rules.TurnEngine;
import com.example.naval.sim.BatchSimulation;
import com.example.naval.sim.FleetFactory;
import com.example.naval.sim.MatchRecord;
import com.example.naval.sim.MatchRunner;
import com.example.naval.sim.SeededRng;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MechanicsTest {

    private GameState emptyState(long seed, int size, int maxTurns) {
        return new GameState(seed, size, maxTurns, PlayerId.PLAYER_ONE);
    }

    @Test
    void test01_coordParseAndNotation() {
        Coord c = Coord.parse("C4");
        assertEquals(new Coord(2, 3), c);
        assertEquals("C4", c.toNotation());
    }

    @Test
    void test02_coordParseInvalidThrows() {
        assertThrows(IllegalArgumentException.class, () -> Coord.parse(""));
        assertThrows(IllegalArgumentException.class, () -> Coord.parse("1A"));
        assertThrows(IllegalArgumentException.class, () -> Coord.parse("A0"));
    }

    @Test
    void test03_wrongPlayerTurnThrowsInvalidMove() {
        GameState state = emptyState(1L, 6, 50);
        TurnEngine engine = new TurnEngine();
        assertThrows(InvalidMoveException.class,
                () -> engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_TWO, new Coord(0, 0))));
    }

    @Test
    void test04_outOfBoundsTargetThrowsInvalidMove() {
        GameState state = emptyState(1L, 6, 50);
        TurnEngine engine = new TurnEngine();
        assertThrows(InvalidMoveException.class,
                () -> engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(6, 0))));
        assertThrows(InvalidMoveException.class,
                () -> engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(-1, 2))));
    }

    @Test
    void test05_duplicateFireOnSameCoordThrowsInvalidMove() {
        GameState state = emptyState(1L, 6, 50);
        TurnEngine engine = new TurnEngine();
        engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(1, 1)));
        engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_TWO, new Coord(0, 0)));
        assertThrows(InvalidMoveException.class,
                () -> engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(1, 1))));
    }

    @Test
    void test06_actionAfterGameFinishedThrowsInvalidMove() {
        GameState state = emptyState(1L, 6, 50);
        state.boardOf(PlayerId.PLAYER_ONE).placeUnit(
                new NavalUnit("SWP-1", PlayerId.PLAYER_ONE, UnitType.MINESWEEPER, Set.of(new Coord(5, 5)))
        );
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(
                new NavalUnit("SWP-2", PlayerId.PLAYER_TWO, UnitType.MINESWEEPER, Set.of(new Coord(0, 0)))
        );
        TurnEngine engine = new TurnEngine();
        engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(0, 0)));
        assertEquals(GameStatus.FINISHED, state.getStatus());
        assertThrows(InvalidMoveException.class,
                () -> engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_TWO, new Coord(1, 1))));
    }

    @Test
    void test07_missEmitsShotFiredWithoutHitAndAdvancesTurn() {
        GameState state = emptyState(1L, 6, 50);
        TurnEngine engine = new TurnEngine();
        List<GameEvent> events = engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(2, 2)));
        assertEquals(1, events.size());
        assertInstanceOf(ShotFiredEvent.class, events.get(0));
        ShotFiredEvent shot = (ShotFiredEvent) events.get(0);
        assertFalse(shot.hit());
        assertFalse(shot.evadedBySubmarine());
        assertEquals(PlayerId.PLAYER_TWO, state.getActivePlayer());
        assertEquals(2, state.getTurnNumber());
    }

    @Test
    void test08_twoCellUnitDamagedThenSunk() {
        GameState state = emptyState(1L, 6, 50);
        state.boardOf(PlayerId.PLAYER_ONE).placeUnit(
                new NavalUnit("SWP-1", PlayerId.PLAYER_ONE, UnitType.MINESWEEPER, Set.of(new Coord(5, 5)))
        );
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(
                new NavalUnit("SWP-2", PlayerId.PLAYER_TWO, UnitType.MINESWEEPER,
                        Set.of(new Coord(1, 1), new Coord(1, 2)))
        );
        TurnEngine engine = new TurnEngine();

        List<GameEvent> e1 = engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(1, 1)));
        assertTrue(e1.stream().anyMatch(ev -> ev instanceof UnitDamagedEvent d && d.remainingIntegrity() == 1));

        engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_TWO, new Coord(0, 0)));

        List<GameEvent> e2 = engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(1, 2)));
        assertTrue(e2.stream().anyMatch(ev -> ev instanceof UnitSunkEvent s && s.unitId().equals("SWP-2")));
        assertEquals(GameStatus.FINISHED, state.getStatus());
        assertEquals(PlayerId.PLAYER_ONE, state.getWinner().orElse(null));
    }

    @Test
    void test09_submergedSubmarineEvadesSurfaceShot() {
        GameState state = emptyState(1L, 6, 50);
        NavalUnit p2Sub = new NavalUnit("SUB-2", PlayerId.PLAYER_TWO, UnitType.SUBMARINE,
                Set.of(new Coord(3, 3), new Coord(3, 4)));
        p2Sub.setSubmerged(true);
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(p2Sub);

        TurnEngine engine = new TurnEngine();
        List<GameEvent> events = engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(3, 3)));
        ShotFiredEvent shot = (ShotFiredEvent) events.get(0);
        assertFalse(shot.hit());
        assertTrue(shot.evadedBySubmarine());
        assertEquals(2, p2Sub.remainingIntegrity());
    }

    @Test
    void test10_submarineDiveAndSurfaceEvents() {
        GameState state = emptyState(1L, 6, 50);
        state.boardOf(PlayerId.PLAYER_ONE).placeUnit(
                new NavalUnit("SUB-1", PlayerId.PLAYER_ONE, UnitType.SUBMARINE,
                        Set.of(new Coord(0, 0), new Coord(0, 1)))
        );
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(
                new NavalUnit("SWP-2", PlayerId.PLAYER_TWO, UnitType.MINESWEEPER, Set.of(new Coord(4, 4)))
        );
        TurnEngine engine = new TurnEngine();

        List<GameEvent> diveEvents = engine.applyAction(state, TurnAction.dive(PlayerId.PLAYER_ONE, "SUB-1", true));
        assertTrue(diveEvents.stream().anyMatch(ev -> ev instanceof SubmarineDepthChangedEvent d && d.submerged()));

        engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_TWO, new Coord(5, 5)));

        List<GameEvent> surfaceEvents = engine.applyAction(state, TurnAction.dive(PlayerId.PLAYER_ONE, "SUB-1", false));
        assertTrue(surfaceEvents.stream().anyMatch(ev -> ev instanceof SubmarineDepthChangedEvent d && !d.submerged()));
    }

    @Test
    void test11_diveByNonSubmarineThrowsInvalidMove() {
        GameState state = emptyState(1L, 6, 50);
        state.boardOf(PlayerId.PLAYER_ONE).placeUnit(
                new NavalUnit("SWP-1", PlayerId.PLAYER_ONE, UnitType.MINESWEEPER,
                        Set.of(new Coord(0, 0), new Coord(0, 1)))
        );
        TurnEngine engine = new TurnEngine();
        assertThrows(InvalidMoveException.class,
                () -> engine.applyAction(state, TurnAction.dive(PlayerId.PLAYER_ONE, "SWP-1", true)));
    }

    @Test
    void test12_mineDetonatesAndDamagesCorrespondingOwnCoord() {
        GameState state = emptyState(1L, 6, 50);
        state.boardOf(PlayerId.PLAYER_ONE).placeUnit(
                new NavalUnit("SWP-1", PlayerId.PLAYER_ONE, UnitType.MINESWEEPER,
                        Set.of(new Coord(2, 2), new Coord(2, 3)))
        );
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(
                new NavalUnit("MIN-2", PlayerId.PLAYER_TWO, UnitType.MINE, Set.of(new Coord(2, 2)))
        );
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(
                new NavalUnit("SWP-2", PlayerId.PLAYER_TWO, UnitType.MINESWEEPER, Set.of(new Coord(5, 5)))
        );

        TurnEngine engine = new TurnEngine();
        List<GameEvent> events = engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(2, 2)));
        assertTrue(events.stream().anyMatch(ev -> ev instanceof MineTriggeredEvent));
        assertTrue(events.stream().anyMatch(ev -> ev instanceof UnitDamagedEvent d
                && d.unitOwner() == PlayerId.PLAYER_ONE && d.remainingIntegrity() == 1));
    }

    @Test
    void test13_sweepNeutralizesMinesIn3x3Area() {
        GameState state = emptyState(1L, 6, 50);
        state.boardOf(PlayerId.PLAYER_ONE).placeUnit(
                new NavalUnit("SWP-1", PlayerId.PLAYER_ONE, UnitType.MINESWEEPER, Set.of(new Coord(0, 0)))
        );
        NavalUnit mineA = new NavalUnit("MIN-A", PlayerId.PLAYER_TWO, UnitType.MINE, Set.of(new Coord(1, 1)));
        NavalUnit mineB = new NavalUnit("MIN-B", PlayerId.PLAYER_TWO, UnitType.MINE, Set.of(new Coord(2, 2)));
        NavalUnit mineOutside = new NavalUnit("MIN-C", PlayerId.PLAYER_TWO, UnitType.MINE, Set.of(new Coord(4, 4)));
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(mineA);
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(mineB);
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(mineOutside);

        TurnEngine engine = new TurnEngine();
        List<GameEvent> events = engine.applyAction(state, TurnAction.sweep(PlayerId.PLAYER_ONE, new Coord(1, 1), "SWP-1"));
        MineSweptEvent swept = events.stream()
                .filter(ev -> ev instanceof MineSweptEvent)
                .map(ev -> (MineSweptEvent) ev)
                .findFirst()
                .orElseThrow();

        assertEquals(2, swept.neutralizedMines().size());
        assertTrue(mineA.isNeutralized());
        assertTrue(mineB.isNeutralized());
        assertFalse(mineOutside.isNeutralized());
    }

    @Test
    void test14_sweepWithoutActiveMinesweeperThrowsInvalidMove() {
        GameState state = emptyState(1L, 6, 50);
        state.boardOf(PlayerId.PLAYER_ONE).placeUnit(
                new NavalUnit("SUB-1", PlayerId.PLAYER_ONE, UnitType.SUBMARINE, Set.of(new Coord(0, 0)))
        );
        TurnEngine engine = new TurnEngine();
        assertThrows(InvalidMoveException.class,
                () -> engine.applyAction(state, TurnAction.sweep(PlayerId.PLAYER_ONE, new Coord(2, 2), null)));
    }

    @Test
    void test15_maxTurnsReachesDraw() {
        GameState state = emptyState(1L, 6, 2);
        state.boardOf(PlayerId.PLAYER_ONE).placeUnit(
                new NavalUnit("SWP-1", PlayerId.PLAYER_ONE, UnitType.MINESWEEPER, Set.of(new Coord(0, 0)))
        );
        state.boardOf(PlayerId.PLAYER_TWO).placeUnit(
                new NavalUnit("SWP-2", PlayerId.PLAYER_TWO, UnitType.MINESWEEPER, Set.of(new Coord(5, 5)))
        );
        TurnEngine engine = new TurnEngine();
        engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(1, 1)));
        List<GameEvent> turn2Events = engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_TWO, new Coord(1, 2)));

        assertEquals(GameStatus.DRAW, state.getStatus());
        assertTrue(state.getWinner().isEmpty());
        assertTrue(turn2Events.stream().anyMatch(ev -> ev instanceof GameOverEvent go && go.status() == GameStatus.DRAW));
    }

    @Test
    void test16_overlappingUnitPlacementThrows() {
        Board board = new Board(PlayerId.PLAYER_ONE, 6);
        board.placeUnit(new NavalUnit("U1", PlayerId.PLAYER_ONE, UnitType.SUBMARINE,
                Set.of(new Coord(1, 1), new Coord(1, 2))));
        assertThrows(IllegalArgumentException.class, () -> board.placeUnit(
                new NavalUnit("U2", PlayerId.PLAYER_ONE, UnitType.MINESWEEPER,
                        Set.of(new Coord(1, 2), new Coord(2, 2)))
        ));
    }

    @Test
    void test17_fullMatchReproducibleFromSeed() {
        MatchRecord r1 = runSeededMatch(777L);
        MatchRecord r2 = runSeededMatch(777L);

        assertEquals(r1.totalTurns(), r2.totalTurns());
        assertEquals(r1.status(), r2.status());
        assertEquals(r1.winner(), r2.winner());
        assertEquals(r1.events(), r2.events());
    }

    @Test
    void test18_differentSeedsProduceDistinctMatchOutcomesOrTrajectories() {
        MatchRecord r1 = runSeededMatch(101L);
        MatchRecord r2 = runSeededMatch(202L);
        assertNotEquals(r1.events(), r2.events());
    }

    @Test
    void test19_batchSimulationSequentialMatchesParallel() {
        BatchSimulation sim = new BatchSimulation();
        List<MatchRecord> seq = sim.runSequential(
                500L, 12, 6, 120, new TacticalBot(), new RandomStrikeBot()
        );
        List<MatchRecord> par = sim.runParallel(
                500L, 12, 6, 120, 3, new TacticalBot(), new RandomStrikeBot()
        );

        assertEquals(seq.size(), par.size());
        for (int i = 0; i < seq.size(); i++) {
            assertEquals(seq.get(i).seed(), par.get(i).seed());
            assertEquals(seq.get(i).totalTurns(), par.get(i).totalTurns());
            assertEquals(seq.get(i).status(), par.get(i).status());
            assertEquals(seq.get(i).winner(), par.get(i).winner());
            assertEquals(seq.get(i).events(), par.get(i).events());
        }
    }

    @Test
    void test20_coreMechanicsProduceZeroConsoleOutputDuringFullMatch() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer));
        try {
            MatchRecord record = runSeededMatch(999L);
            assertNotEquals(GameStatus.IN_PROGRESS, record.status());
            assertEquals("", buffer.toString());
        } finally {
            System.setOut(originalOut);
        }
    }

    @Test
    void test21_historyRecordsAllAcceptedActions() {
        GameState state = emptyState(1L, 6, 50);
        TurnEngine engine = new TurnEngine();
        engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_ONE, new Coord(0, 0)));
        engine.applyAction(state, TurnAction.fire(PlayerId.PLAYER_TWO, new Coord(0, 1)));
        assertEquals(2, state.getHistory().size());
        assertEquals(new Coord(0, 0), state.getHistory().get(0).target());
    }

    @Test
    void test22_leaderboardSortsByWinsDescending() {
        BatchSimulation sim = new BatchSimulation();
        List<MatchRecord> records = sim.runSequential(
                1200L, 15, 6, 120, new TacticalBot(), new RandomStrikeBot()
        );
        var leaderboard = sim.winLeaderboard(records);
        assertFalse(leaderboard.isEmpty());
        for (int i = 1; i < leaderboard.size(); i++) {
            assertTrue(leaderboard.get(i - 1).getValue() >= leaderboard.get(i).getValue());
        }
    }

    private MatchRecord runSeededMatch(long seed) {
        GameState state = new GameState(seed, 6, 120, PlayerId.PLAYER_ONE);
        SeededRng fleetRng = new SeededRng(seed ^ 0x9E3779B97F4A7C15L);
        FleetFactory.populateRandomFleet(state.boardOf(PlayerId.PLAYER_ONE), fleetRng.split(), 2, 1, 2);
        FleetFactory.populateRandomFleet(state.boardOf(PlayerId.PLAYER_TWO), fleetRng.split(), 2, 1, 2);
        return new MatchRunner().runMatch(state, new TacticalBot(), new RandomStrikeBot());
    }
}
