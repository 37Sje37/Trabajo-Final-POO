package effect;

import characters.GameCharacter;

public class Fatigue extends Effect {

    public Fatigue(int remainingTurns) {
        super("Fatigue", remainingTurns);
    }

    @Override
    public void applyEffect(GameCharacter target) {
        target.setCanAttack(false);
        decreaseTurn();
    }
}
