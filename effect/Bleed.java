package effect;

import characters.GameCharacter;

import static ornaments.Colors.RED;

public class Bleed extends Effect{

    private final double healthPercentage; //este efecto quita en funcion de vida maxima

    public Bleed(int remainingTurns, int healthPercentage){
        super("Bleed",remainingTurns);
        this.healthPercentage = (double) healthPercentage /100 ;
    }

    public double getHealthPorcentage(){
        return this.healthPercentage;
    }

    @Override
    public void applyEffect(GameCharacter target) {
        int damage = (int) Math.ceil(target.getCurrentHealth() * this.healthPercentage);
        damage = Math.max(1, damage);
        System.out.println(target.getName() + " loses " + damage + " HP from Bleed.");
        target.setCurrentHealth(target.getCurrentHealth() - damage);
        decreaseTurn();
    }

    @Override
    public String toString(){
        return super.toString() + RED + "\t Burning Damage: " + this.healthPercentage;
    }

}


