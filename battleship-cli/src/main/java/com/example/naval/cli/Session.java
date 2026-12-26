package com.example.naval.cli;

import com.example.naval.bot.*;
import com.example.naval.io.GameFiles;
import com.example.naval.io.GameFiles.Mode;
import com.example.naval.model.*;
import com.example.naval.rules.*;
import com.example.naval.sim.*;
import java.io.*;
import java.nio.file.*;
import java.util.Scanner;

/** File commands never consume a turn or a random decision. */
final class Session {
    private Session() {}

    static boolean fileCommand(String line, GameState state, Mode mode, PrintStream out) {
        String[] parts = line.split("\\s+", 2);
        boolean save = parts[0].equalsIgnoreCase("save");
        if (!save && !parts[0].equalsIgnoreCase("log")) return false;
        try {
            if (parts.length != 2) throw new IOException("Укажи имя файла");
            Path path = Path.of(parts[1]);
            if (save) GameFiles.save(path, state, mode);
            else GameFiles.log(path, state);
            out.println("Записано: " + path);
        } catch (IOException | InvalidPathException e) {
            out.println("Ошибка записи: " + e.getMessage());
        }
        return true;
    }

    static void open(String choice, Scanner input, PrintStream out) {
        out.print("Путь к JSON: ");
        if (!input.hasNextLine()) return;
        try {
            Path path = Path.of(input.nextLine().trim());
            if (choice.equals("5")) {
                var replay = GameFiles.replay(path);
                var formatter = new EventFormatter();
                replay.events().forEach(e -> out.println(formatter.format(e)));
                out.println("Ходов: " + replay.state().getHistory().size() + ", " + replay.state().getStatus());
                return;
            }
            var game = GameFiles.load(path);
            out.println("Ход " + game.state().getTurnNumber() + ", " + game.state().getStatus()
                    + ", победитель: " + game.state().getWinner().map(Enum::name).orElse("—"));
            if (game.state().getStatus() != GameStatus.IN_PROGRESS) return;
            switch (game.mode()) {
                case HOTSEAT -> ConsoleMain.playHumanVsHuman(game.state(), input, out);
                case HUMAN_BOT -> new HumanVsBotRunner().play(game.state(), new TacticalBot(),
                        game.state().getSeed(), input, out);
                case BOTS -> bots(game.state(), input, out);
            }
        } catch (IOException | InvalidPathException e) {
            out.println("Ошибка чтения: " + e.getMessage());
        }
    }

    static void bots(GameState state, Scanner input, PrintStream out) {
        var rng = SeededRng.decisions(state.getSeed(), state.getHistory().size());
        var engine = new TurnEngine();
        var formatter = new EventFormatter();
        var tactical = new TacticalBot();
        var random = new RandomStrikeBot();
        out.println("Enter — ход, auto — до конца, save файл, log файл, quit");
        boolean auto = false;
        while (true) {
            if (!auto) {
                if (!input.hasNextLine()) return;
                String line = input.nextLine().trim();
                if (line.equals("quit")) return;
                if (fileCommand(line, state, Mode.BOTS, out)) continue;
                if (state.getStatus() != GameStatus.IN_PROGRESS) return;
                if (line.equals("auto")) auto = true;
                else if (!line.isEmpty()) { out.println("Неизвестная команда"); continue; }
            }
            PlayerId player = state.getActivePlayer();
            BotStrategy bot = player == PlayerId.PLAYER_ONE ? tactical : random;
            var action = bot.chooseAction(state, player, rng.split());
            engine.applyAction(state, action).forEach(e -> out.println(formatter.format(e)));
            if (state.getStatus() != GameStatus.IN_PROGRESS) {
                auto = false;
                out.println("Партия завершена. save файл, log файл или Enter для выхода");
            }
        }
    }

    static void tournament(long seed, Scanner input, PrintStream out) {
        out.print("Число пар и потоков через пробел: ");
        if (!input.hasNextLine()) return;
        String[] args = input.nextLine().trim().split("\\s+");
        try {
            if (args.length != 2) throw new IllegalArgumentException("Нужны два числа");
            var score = Tournament.play(seed, Integer.parseInt(args[0]), Integer.parseInt(args[1]));
            out.printf("TacticalBot: %d | RandomStrikeBot: %d | Ничьи: %d | Ходы: %d%n",
                    score.tactical(), score.random(), score.draws(), score.turns());
        } catch (IllegalArgumentException e) { out.println("Ошибка: " + e.getMessage()); }
    }
}
