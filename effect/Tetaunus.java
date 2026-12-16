package effect;

import characters.GameCharacter;

public class Tetaunus extends Effect{

    public Tetaunus(){
        this(1);
    }

    public Tetaunus(int remainingTurns) {
        super("Tetanus", remainingTurns);
    }

    @Override
    public void applyEffect(GameCharacter target) {
        int i = 0;
        while ( i != 3){

            target.takeDamage(2);
            System.out.println("Tetanus gives u 2 pts of damage");
        }
        this.decreaseTurn();
    }
}
