package effect;

import characters.GameCharacter;
import static ornaments.Colors.*;

public class Paralysis extends Effect{


    public Paralysis(int remainingTurns){
        super("Paralysis",remainingTurns);
    }

     @Override
        public void applyEffect(GameCharacter target) {
         target.setCanAttack(false);
         this.decreaseTurn();
     }

    @Override
    public String toString() {
        return super.toString() + GRAY + " | Effect: " + BRIGHT_YELLOW + "Prevents movement/attack" + RESET;
    }
}
