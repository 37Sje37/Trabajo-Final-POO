package effect;

import characters.GameCharacter;

import static ornaments.Colors.*;

public abstract class Effect {
    protected final String name;
    protected int remainingTurns;

    public Effect(String name, int remainingTurns) {
        this.name = name;
        this.remainingTurns = remainingTurns;
    }

    public abstract void applyEffect(GameCharacter target);

    public void decreaseTurn() {
        this.remainingTurns--;
    }

    public boolean isExpired() {
        return this.remainingTurns <= 0;
    }

    public String getName() {
        return name;
    }

    public int getRemainingTurns() {
        return remainingTurns;
    }

    @Override
    public String toString() {
        return GRAY + "Name: " + VIOLET + this.name +
                GRAY + " | Remaining turns: " + GOLD + this.remainingTurns + RESET;
    }
}