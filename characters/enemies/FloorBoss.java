package characters.enemies;

import characters.GameCharacter;
import effect.Bleed;
import effect.Fatigue;

public class FloorBoss extends BossEnemy {

    public FloorBoss(String name, int level) {
        super(name, 150 + 50 * level, 14 + 4 * level, 6 + 2 * level, 100 + 20 * level, level);
    }

    @Override
    protected void useSignatureSkill(GameCharacter target) {
        System.out.println(name + " unleashes a devastating strike!");
        target.takeDamage(baseDamage * 2);
        target.applyEffect(new Bleed(3, 6));
    }

    @Override
    protected void useUltimateAbility(GameCharacter target) {
        System.out.println(name + " roars and breaks all defenses!");
        target.takeDamage(baseDamage * 2);
        target.applyEffect(new Fatigue(2));
    }
}
