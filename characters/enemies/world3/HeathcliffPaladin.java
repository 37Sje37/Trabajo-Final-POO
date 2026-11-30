package characters.enemies.world3;

import characters.GameCharacter;
import characters.enemies.BossEnemy;
import effect.Paralysis;

public class HeathcliffPaladin extends BossEnemy {

    public HeathcliffPaladin(int level) {
        super("Heathcliff, The Paladin", 300, 26, 25, 300, level);
    }

    @Override
    protected void useSignatureSkill(GameCharacter target) {
        int damage = (int) Math.round(baseDamage * 1.45);
        System.out.println(name + " strikes with the Holy Sword for " + damage + " damage!");
        target.takeDamage(damage);
        target.applyEffect(new Paralysis(1));
    }

    @Override
    protected void useUltimateAbility(GameCharacter target) {
        int damage = (int) Math.round(baseDamage * 2.25);
        System.out.println(name + " unleashes Divine Judgement for " + damage + " damage!");
        target.takeDamage(damage);
    }
}
