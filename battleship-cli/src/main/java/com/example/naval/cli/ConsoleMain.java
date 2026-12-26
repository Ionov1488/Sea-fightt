package com.example.naval.cli;

import com.example.naval.bot.BotStrategy;
import com.example.naval.bot.RandomStrikeBot;
import com.example.naval.bot.TacticalBot;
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
import com.example.naval.sim.FleetFactory;
import com.example.naval.sim.MatchRecord;
import com.example.naval.sim.MatchRunner;
import com.example.naval.sim.SeededRng;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Single main entry point for the Naval Battleship console application.
 * Supports:
 * 1) Human vs Bot
 * 2) Human vs Human (hot-seat)
 * 3) Bot vs Bot match with full event log
 */
public class ConsoleMain {

    public static void main(String[] args) {
        runMenu(System.in, System.out);
    }

    public static void runMenu(InputStream in, PrintStream out) {
        Scanner scanner = new Scanner(in);
        out.println("==========================================");
        out.println("  МОРСКОЙ БОЙ: ПОДЛОДКИ, МИНЫ, ТРАЛЬЩИКИ");
        out.println("==========================================");
        out.println("Выберите режим игры:");
        out.println("  1 — Человек против Бота (PLAYER_ONE vs TacticalBot)");
        out.println("  2 — Человек против Человека (локально за одной консолью)");
        out.println("  3 — Бот против Бота (демонстрация партии с журналом)");
        out.println("  4 — Загрузить сохранение");
        out.println("  5 — Повторить журнал");
        out.println("  6 — Турнир ботов");
        out.println("  7 — Пошаговая партия ботов");
        out.println("В игре: save файл.json, log журнал.json, quit");
        out.print("Ваш выбор [1-7]: ");

        String choice = scanner.hasNextLine() ? scanner.nextLine().trim() : "3";
        if (choice.equals("4") || choice.equals("5")) {
            Session.open(choice, scanner, out);
            return;
        }
        long seed = askSeed(scanner, out, 42L);
        int boardSize = 6;
        int maxTurns = 120;

        switch (choice) {
            case "1" -> {
                GameState state = createMatchState(seed, boardSize, maxTurns);
                new HumanVsBotRunner().play(state, new TacticalBot(), seed, scanner, out);
            }
            case "2" -> {
                GameState state = createMatchState(seed, boardSize, maxTurns);
                playHumanVsHuman(state, scanner, out);
            }
            case "6" -> Session.tournament(seed, scanner, out);
            case "7" -> Session.bots(createMatchState(seed, boardSize, maxTurns), scanner, out);
            case "3" -> runBotVsBotDemo(seed, boardSize, maxTurns, out);
            default -> {
                out.println("Неизвестный пункт, запускаю режим 3 (Бот против Бота).");
                runBotVsBotDemo(seed, boardSize, maxTurns, out);
            }
        }
    }

    public static void runDemo(PrintStream out) {
        runBotVsBotDemo(42L, 6, 120, out);
    }

    private static long askSeed(Scanner scanner, PrintStream out, long defaultSeed) {
        out.print("Введите seed генератора (Enter = " + defaultSeed + "): ");
        if (!scanner.hasNextLine()) {
            return defaultSeed;
        }
        String raw = scanner.nextLine().trim();
        if (raw.isEmpty()) {
            return defaultSeed;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            out.println("Некорректное число, используется seed = " + defaultSeed);
            return defaultSeed;
        }
    }

    static void playHumanVsHuman(GameState state, Scanner scanner, PrintStream out) {
        TurnEngine engine = new TurnEngine();
        EventFormatter formatter = new EventFormatter();

        out.println("=== Режим: Человек против Человека ===");
        out.println("Команды: fire <A1> | sweep <A1> [ID_ТРАЛЬЩИКА] | dive <ID_ПОДЛОДКИ> <true|false>");

        while (state.getStatus() == GameStatus.IN_PROGRESS) {
            PlayerId current = state.getActivePlayer();
            out.println("\n--- Ход игрока " + current + " (ход #" + state.getTurnNumber() + ") ---");
            printUnits(state.boardOf(current), out);

            boolean applied = false;
            while (!applied && scanner.hasNextLine()) {
                out.print(current + " > ");
                String line = scanner.nextLine().trim();
                if (line.equals("quit")) return;
                if (Session.fileCommand(line, state, com.example.naval.io.GameFiles.Mode.HOTSEAT, out)) continue;
                if (line.isEmpty()) {
                    continue;
                }
                try {
                    TurnAction action = parseHumanCommand(line, current);
                    List<GameEvent> events = engine.applyAction(state, action);
                    for (GameEvent event : events) {
                        out.println(formatter.format(event));
                    }
                    applied = true;
                } catch (InvalidMoveException | IllegalArgumentException ex) {
                    out.println("Ошибка хода: " + ex.getMessage());
                }
            }
            if (!applied) {
                break;
            }
        }
    }

    private static TurnAction parseHumanCommand(String line, PlayerId actor) {
        String[] parts = line.split("\\s+");
        String cmd = parts[0].toLowerCase(Locale.ROOT);
        return switch (cmd) {
            case "fire", "f" -> {
                if (parts.length < 2) {
                    throw new IllegalArgumentException("Укажите координату: fire B3");
                }
                yield TurnAction.fire(actor, Coord.parse(parts[1]));
            }
            case "sweep", "s" -> {
                if (parts.length < 2) {
                    throw new IllegalArgumentException("Укажите координату центра: sweep C4 [SWP-ID]");
                }
                String sweeperId = parts.length >= 3 ? parts[2] : null;
                yield TurnAction.sweep(actor, Coord.parse(parts[1]), sweeperId);
            }
            case "dive", "d" -> {
                if (parts.length < 3) {
                    throw new IllegalArgumentException("Формат: dive <SUB-ID> <true|false>");
                }
                if (!parts[2].equalsIgnoreCase("true") && !parts[2].equalsIgnoreCase("false"))
                    throw new IllegalArgumentException("Нужно true или false");
                yield TurnAction.dive(actor, parts[1], Boolean.parseBoolean(parts[2]));
            }
            default -> throw new IllegalArgumentException("Неизвестная команда: " + parts[0]);
        };
    }

    private static void printUnits(Board board, PrintStream out) {
        for (NavalUnit u : board.getUnits()) {
            if (!u.isDestroyed() && !u.isNeutralized()) {
                String depth = u.getType() == UnitType.SUBMARINE ? " submerged=" + u.isSubmerged() : "";
                out.println("  * " + u.getId() + " (" + u.getType() + ") клетки=" + u.getCells() + depth);
            }
        }
    }

    private static void runBotVsBotDemo(long seed, int boardSize, int maxTurns, PrintStream out) {
        GameState state = createMatchState(seed, boardSize, maxTurns);
        EventFormatter formatter = new EventFormatter();
        BotStrategy p1 = new TacticalBot();
        BotStrategy p2 = new RandomStrikeBot();
        MatchRecord record = new MatchRunner().runMatch(state, p1, p2);

        out.println("=== Журнал партии Бот vs Бот (seed=" + seed + ") ===");
        for (GameEvent event : record.events()) {
            out.println(formatter.format(event));
        }
    }

    private static GameState createMatchState(long seed, int boardSize, int maxTurns) {
        return FleetFactory.standard(seed, boardSize, maxTurns);
    }
}
