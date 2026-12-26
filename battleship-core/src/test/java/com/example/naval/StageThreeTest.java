package com.example.naval;

import com.example.naval.bot.*;
import com.example.naval.io.*;
import com.example.naval.model.*;
import com.example.naval.rules.*;
import com.example.naval.sim.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import static com.example.naval.model.PlayerId.*;
import static org.junit.jupiter.api.Assertions.*;

class StageThreeTest {
    @TempDir Path dir;
    final GameState game = FleetFactory.standard(42, 6, 120);
    final TurnEngine engine = new TurnEngine();

    private Path file() { return dir.resolve("сейв 1.json"); }

    private MatchRecord finish(GameState state) {
        return new MatchRunner().runMatch(state, new TacticalBot(), new RandomStrikeBot());
    }

    private GameState roundTrip(GameState state) throws IOException {
        GameFiles.save(file(), state, GameFiles.Mode.BOTS);
        var loaded = GameFiles.load(file());
        assertEquals(GameFiles.Mode.BOTS, loaded.mode());
        assertEquals(Journal.capture(state), Journal.capture(loaded.state()));
        return loaded.state();
    }

    @Test void initialPosition() throws IOException {
        assertEquals(1, roundTrip(game).getTurnNumber());
    }

    @Test void fixedResultAndNoConsoleOutput() {
        PrintStream old = System.out;
        var output = new ByteArrayOutputStream();
        try (var sink = new PrintStream(output)) {
            System.setOut(sink);
            var result = finish(game);
            assertEquals(64, result.totalTurns());
            assertEquals(PLAYER_TWO, result.winner());
        } finally { System.setOut(old); }
        assertEquals(0, output.size());
    }

    @Test void resumeAfterOddNumberOfMoves() throws IOException {
        var reference = finish(game);
        GameState partial = FleetFactory.standard(42, 6, 120);
        int prefix = 0;
        for (TurnAction a : game.getHistory().subList(0, 17)) prefix += engine.applyAction(partial, a).size();
        GameState copy = roundTrip(partial);
        var tail = finish(copy);
        assertEquals(reference.events().subList(prefix, reference.events().size()), tail.events());
        assertEquals(game.getHistory(), copy.getHistory());
    }

    @Test void replayWithoutSnapshot() throws IOException {
        var result = finish(game);
        GameFiles.log(file(), game);
        var replay = GameFiles.replay(file());
        assertEquals(result.events(), replay.events());
        assertEquals(game.getWinner(), replay.state().getWinner());
    }

    @Test void finishedCannotContinue() throws IOException {
        finish(game);
        var copy = roundTrip(game);
        assertThrows(InvalidMoveException.class, () -> engine.applyAction(copy,
                TurnAction.fire(copy.getActivePlayer(), new Coord(0, 0))));
    }

    @Test void turnLimitDraw() throws IOException {
        var shortGame = FleetFactory.standard(-10, 6, 1);
        finish(shortGame);
        assertEquals(GameStatus.DRAW, roundTrip(shortGame).getStatus());
    }

    @Test void depthAndEvasion() throws IOException {
        var sub = game.boardOf(PLAYER_ONE).getUnits().get(0);
        engine.applyAction(game, TurnAction.dive(PLAYER_ONE, sub.getId(), true));
        engine.applyAction(game, TurnAction.fire(PLAYER_TWO, sub.getCells().iterator().next()));
        var copy = roundTrip(game).boardOf(PLAYER_ONE).getUnits().get(0);
        assertTrue(copy.isSubmerged());
        assertTrue(copy.getHitCells().isEmpty());
    }

    @Test void mineSwept() throws IOException {
        var mine = game.boardOf(PLAYER_TWO).getUnits().get(3);
        engine.applyAction(game, TurnAction.sweep(PLAYER_ONE, mine.getCells().iterator().next(), null));
        assertTrue(roundTrip(game).boardOf(PLAYER_TWO).getUnits().get(3).isNeutralized());
    }

    @Test void tamperedPosition() throws IOException {
        roundTrip(game);
        Files.writeString(file(), Files.readString(file()).replace("\"turn\": 1", "\"turn\": 9"));
        assertThrows(IOException.class, () -> GameFiles.load(file()));
    }

    @Test void invalidJson() throws IOException {
        Files.writeString(file(), "{broken");
        assertThrows(IOException.class, () -> GameFiles.load(file()));
    }

    @Test void unsupportedVersion() throws IOException {
        roundTrip(game);
        Files.writeString(file(), Files.readString(file()).replace("\"version\": 1", "\"version\": 2"));
        assertThrows(IOException.class, () -> GameFiles.load(file()));
    }

    @Test void wrongPlayerInLog() {
        var log = Journal.capture(game);
        var bad = new Journal(42, 6, 120, PLAYER_ONE, log.fleet(),
                List.of(TurnAction.fire(PLAYER_TWO, new Coord(0, 0))));
        assertThrows(InvalidMoveException.class, bad::replay);
    }

    @Test void saveFailurePreservesOldFile() throws IOException {
        roundTrip(game);
        game.boardOf(PLAYER_ONE).markProbed(new Coord(1, 1));
        assertThrows(IOException.class, () -> GameFiles.save(file(), game, GameFiles.Mode.HOTSEAT));
        assertEquals(GameFiles.Mode.BOTS, GameFiles.load(file()).mode());
    }

    @Test void independentOfWorkerCount() {
        var serial = Tournament.play(203, 12, 1);
        assertEquals(serial, Tournament.play(203, 12, 4));
        assertEquals(24, serial.draws() + serial.tactical() + serial.random());
    }

    @Test void noRepeatedShotWhenSubmarinesEvade() {
        var enemy = game.boardOf(PLAYER_TWO);
        for (int i = 0; i < 36; i++) enemy.markProbed(new Coord(i / 6, i % 6));
        var move = new TacticalBot().chooseAction(game, PLAYER_ONE, new SeededRng(8));
        assertNotEquals(ActionType.FIRE, move.type());
        assertDoesNotThrow(() -> engine.applyAction(game, move));
    }

    @Test void rejectZeroThreads() {
        assertThrows(IllegalArgumentException.class, () -> Tournament.play(42, 5, 0));
    }
}
