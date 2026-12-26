package com.example.naval.io;

import com.example.naval.model.*;
import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Versioned UTF-8 files. No reflection into mutable model internals. */
public final class GameFiles {
    private GameFiles() {}
    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT)
            .serializeNulls().setPrettyPrinting().create();

    /** Determines the controllers and the decision stream used after loading. */
    public enum Mode { HUMAN_BOT, HOTSEAT, BOTS }
    /** Validated game ready for continuation. */
    public record Loaded(Mode mode, GameState state) {}
    private record Damage(String id, List<Coord> hits, boolean deep, boolean neutralized) {}
    private record Field(List<Coord> probes, List<Coord> swept, List<Damage> damage) {}
    private record Position(int turn, PlayerId active, GameStatus status, PlayerId winner, List<Field> fields) {}
    private record Save(int version, Mode mode, Journal journal, Position position) {}
    private record Log(int version, Journal journal) {}

    private static Position snapshot(GameState state) {
        var fields = new ArrayList<Field>();
        for (PlayerId p : PlayerId.values()) {
            Board b = state.boardOf(p);
            var damage = b.getUnits().stream().map(u -> new Damage(u.getId(), List.copyOf(u.getHitCells()),
                    u.isSubmerged(), u.isNeutralized())).toList();
            fields.add(new Field(List.copyOf(b.getProbedCoords()), List.copyOf(b.getSweptCoords()), damage));
        }
        return new Position(state.getTurnNumber(), state.getActivePlayer(), state.getStatus(),
                state.getWinner().orElse(null), fields);
    }

    /** Writes a snapshot only if replay reproduces every mutable field. */
    public static void save(Path path, GameState state, Mode mode) throws IOException {
        var data = new Save(1, Objects.requireNonNull(mode), Journal.capture(state), snapshot(state));
        restore(data);
        write(path, data);
    }

    /** Restores the game and rejects a damaged or incompatible file. */
    public static Loaded load(Path path) throws IOException {
        return restore(read(path, Save.class));
    }

    private static Loaded restore(Save data) throws IOException {
        if (data.version != 1 || data.mode == null) throw new IOException("Invalid save version or mode");
        GameState state = checkedReplay(data.journal).state();
        if (!snapshot(state).equals(data.position)) throw new IOException("Snapshot differs from journal");
        return new Loaded(data.mode, state);
    }

    /** Writes the initial layout and commands without a final snapshot. */
    public static void log(Path path, GameState state) throws IOException {
        write(path, new Log(1, Journal.capture(state)));
    }

    /** Rebuilds a position and the event stream from a separate command log. */
    public static Journal.Replay replay(Path path) throws IOException {
        var log = read(path, Log.class);
        if (log.version != 1) throw new IOException("Unknown journal version");
        return checkedReplay(log.journal);
    }

    private static Journal.Replay checkedReplay(Journal journal) throws IOException {
        try { return journal.replay(); }
        catch (RuntimeException e) { throw new IOException("Invalid fleet or move", e); }
    }

    private static <T> T read(Path path, Class<T> type) throws IOException {
        try (Reader reader = Files.newBufferedReader(path)) {
            JsonElement tree = JSON.fromJson(reader, JsonElement.class);
            T result = Objects.requireNonNull(JSON.fromJson(tree, type));
            if (!JSON.toJsonTree(result).equals(tree)) throw new IOException("Missing or unexpected JSON fields");
            return result;
        } catch (RuntimeException e) { throw new IOException("Invalid JSON", e); }
    }

    private static void write(Path path, Object data) throws IOException {
        Path tmp = Files.createTempFile(path.toAbsolutePath().getParent(), ".naval-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(tmp)) { JSON.toJson(data, writer); }
            catch (JsonIOException e) { throw new IOException("Cannot write JSON", e); }
            try { Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(tmp); }
    }
}
