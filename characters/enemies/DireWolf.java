package characters.enemies;

import characters.GameCharacter;
import effect.Bleed;

public class DireWolf extends TankEnemy {

    public DireWolf(int level) {
        super("Dire Wolf", 50, 10, 1, 20, level);
    }

    @Override
    protected void useStrike(GameCharacter target) {
        System.out.println(name + " bites savagely!");
        target.takeDamage(baseDamage);
        target.applyEffect(new Bleed(3, 6));
    }
}
