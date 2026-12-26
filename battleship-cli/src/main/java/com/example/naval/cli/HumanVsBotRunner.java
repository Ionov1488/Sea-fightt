package com.example.naval.cli;

import com.example.naval.bot.BotStrategy;
import com.example.naval.events.GameEvent;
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
import com.example.naval.sim.SeededRng;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Interactive console runner for a human player (PLAYER_ONE) against a bot (PLAYER_TWO).
 */
public class HumanVsBotRunner {
    private final TurnEngine engine;
    private final EventFormatter formatter;

    public HumanVsBotRunner() {
        this(new TurnEngine(), new EventFormatter());
    }

    public HumanVsBotRunner(TurnEngine engine, EventFormatter formatter) {
        this.engine = engine;
        this.formatter = formatter;
    }

    public void play(GameState state, BotStrategy botStrategy, long botSeed, InputStream in, PrintStream out) {
        play(state, botStrategy, botSeed, new Scanner(in), out);
    }

    void play(GameState state, BotStrategy botStrategy, long botSeed, Scanner scanner, PrintStream out) {
        SeededRng botRng = SeededRng.decisions(botSeed, (int) state.getHistory().stream()
                .filter(a -> a.actor() == PlayerId.PLAYER_TWO).count());

        out.println("=== Режим: Человек (PLAYER_ONE) против бота (PLAYER_TWO) ===");
        printUnitsSummary(state.boardOf(PlayerId.PLAYER_ONE), out);

        while (state.getStatus() == GameStatus.IN_PROGRESS) {
            PlayerId current = state.getActivePlayer();
            if (current == PlayerId.PLAYER_ONE) {
                boolean turnApplied = false;
                while (!turnApplied && scanner.hasNextLine()) {
                    String line = scanner.nextLine().trim();
                    if (line.equals("quit")) return;
                    if (Session.fileCommand(line, state, com.example.naval.io.GameFiles.Mode.HUMAN_BOT, out)) continue;
                    if (line.isEmpty()) {
                        continue;
                    }
                    try {
                        TurnAction action = parseAction(line, PlayerId.PLAYER_ONE);
                        List<GameEvent> events = engine.applyAction(state, action);
                        for (GameEvent event : events) {
                            out.println(formatter.format(event));
                        }
                        turnApplied = true;
                    } catch (InvalidMoveException | IllegalArgumentException ex) {
                        out.println("Ошибка хода: " + ex.getMessage());
                        printHelp(out);
                    }
                }
                if (!turnApplied) {
                    break;
                }
            } else {
                TurnAction botAction = botStrategy.chooseAction(state, current, botRng.split());
                List<GameEvent> events = engine.applyAction(state, botAction);
                for (GameEvent event : events) {
                    out.println(formatter.format(event));
                }
            }
        }
    }

    private TurnAction parseAction(String line, PlayerId actor) {
        String[] parts = line.split("\\s+");
        String cmd = parts[0].toLowerCase(Locale.ROOT);
        return switch (cmd) {
            case "fire", "f" -> {
                if (parts.length < 2) {
                    throw new IllegalArgumentException("Укажи координату, например: fire B3");
                }
                yield TurnAction.fire(actor, Coord.parse(parts[1]));
            }
            case "sweep", "s" -> {
                if (parts.length < 2) {
                    throw new IllegalArgumentException("Укажи центр траления, например: sweep C4 [SWP-PLAYER_ONE-1]");
                }
                Coord center = Coord.parse(parts[1]);
                String unitId = parts.length >= 3 ? parts[2] : null;
                yield TurnAction.sweep(actor, center, unitId);
            }
            case "dive", "d" -> {
                if (parts.length < 3) {
                    throw new IllegalArgumentException("Формат: dive <UNIT_ID> <true|false>");
                }
                if (!parts[2].equalsIgnoreCase("true") && !parts[2].equalsIgnoreCase("false"))
                    throw new IllegalArgumentException("Нужно true или false");
                boolean submerge = Boolean.parseBoolean(parts[2]);
                yield TurnAction.dive(actor, parts[1], submerge);
            }
            default -> throw new IllegalArgumentException("Неизвестная команда: " + parts[0]);
        };
    }

    private void printUnitsSummary(Board ownBoard, PrintStream out) {
        out.println("Твои юниты:");
        for (NavalUnit u : ownBoard.getUnits()) {
            String extra = u.getType() == UnitType.SUBMARINE ? " [submerged=" + u.isSubmerged() + "]" : "";
            out.println("  - " + u.getId() + " (" + u.getType() + ") клетки=" + u.getCells() + extra);
        }
        printHelp(out);
    }

    private void printHelp(PrintStream out) {
        out.println("Команды хода: fire <A1> | sweep <A1> [ID_ТРАЛЬЩИКА] | dive <ID_ПОДЛОДКИ> <true|false>");
    }
}
