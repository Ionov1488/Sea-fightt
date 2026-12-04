package com.example.naval.cli;

import com.example.naval.events.GameEvent;
import com.example.naval.events.GameOverEvent;
import com.example.naval.events.MineSweptEvent;
import com.example.naval.events.MineTriggeredEvent;
import com.example.naval.events.ShotFiredEvent;
import com.example.naval.events.SubmarineDepthChangedEvent;
import com.example.naval.events.UnitDamagedEvent;
import com.example.naval.events.UnitSunkEvent;

/**
 * Formats domain {@link GameEvent} objects into human-readable log lines for the CLI layer.
 */
public class EventFormatter {

    public String format(GameEvent event) {
        if (event instanceof ShotFiredEvent e) {
            return String.format(
                    "[Ход %d] %s стреляет в %s по %s -> %s",
                    e.turnNumber(), e.actor(), e.targetOwner(), e.target().toNotation(),
                    e.evadedBySubmarine() ? "УКЛОНЕНИЕ ПОДЛОДКИ" : (e.hit() ? "ПОПАДАНИЕ" : "МИМО")
            );
        }
        if (event instanceof UnitDamagedEvent e) {
            return String.format(
                    "[Ход %d] Повреждён %s (%s) у %s в %s, прочность: %d",
                    e.turnNumber(), e.unitId(), e.unitType(), e.unitOwner(),
                    e.coord().toNotation(), e.remainingIntegrity()
            );
        }
        if (event instanceof UnitSunkEvent e) {
            return String.format(
                    "[Ход %d] Уничтожен %s (%s) у %s",
                    e.turnNumber(), e.unitId(), e.unitType(), e.unitOwner()
            );
        }
        if (event instanceof MineTriggeredEvent e) {
            return String.format(
                    "[Ход %d] Детонация мины %s у %s в %s!",
                    e.turnNumber(), e.mineId(), e.mineOwner(), e.coord().toNotation()
            );
        }
        if (event instanceof MineSweptEvent e) {
            return String.format(
                    "[Ход %d] %s провёл траление вокруг %s (%s), обезврежено мин: %d",
                    e.turnNumber(), e.actor(), e.minesweeperId(), e.center().toNotation(),
                    e.neutralizedMines().size()
            );
        }
        if (event instanceof SubmarineDepthChangedEvent e) {
            return String.format(
                    "[Ход %d] Подводная лодка %s перешла в состояние submerged=%s",
                    e.turnNumber(), e.submarineId(), e.submerged()
            );
        }
        if (event instanceof GameOverEvent e) {
            return String.format(
                    "[Ход %d] Партия завершена: статус=%s, победитель=%s",
                    e.turnNumber(), e.status(), e.winner()
            );
        }
        return event.toString();
    }
}
