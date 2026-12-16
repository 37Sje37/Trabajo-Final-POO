package effect;

import characters.GameCharacter;

import static ornaments.Colors.GREEN;

public class Heal extends Effect{

    private int heal;

    public Heal(){
        this(1, 50);
    }

    public Heal(int remainingTurns, int heal) {
        super("Heal", remainingTurns);
        this.heal = heal;
    }

    public int getHeal() {
        return this.heal;
    }

    @Override
    public void applyEffect(GameCharacter target) {
        target.setCurrentHealth((int) (target.getCurrentHealth() +this.heal));
    }

    @Override
    public String toString() {
        return super.toString() + GREEN + "\tHeals:" + this.heal ;
    }
}
