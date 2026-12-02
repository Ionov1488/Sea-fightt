package com.example.naval.events;

import com.example.naval.model.PlayerId;

/**
 * Base domain event emitted by the game engine during turn resolution.
 */
public sealed interface GameEvent
        permits ShotFiredEvent, UnitDamagedEvent, UnitSunkEvent,
                MineTriggeredEvent, MineSweptEvent, SubmarineDepthChangedEvent,
                GameOverEvent {

    int turnNumber();

    PlayerId actor();
}
