package characters.enemies.world1;

import characters.GameCharacter;
import characters.enemies.TankEnemy;
import effect.Fatigue;

public class Kobold extends TankEnemy {

    public Kobold(int level) {
        super("Ruin Kobold Sentinel", 60, 8, 2, 18, level);
    }

    @Override
    protected void fortify() {
        super.fortify();
    }

    public void useHeavyAxe(GameCharacter target) {
        System.out.println(name + " swings its heavy axe!");
        target.takeDamage(baseDamage);
        target.applyEffect(new Fatigue(2));
    }
}
