package characters.enemies.world1;

import characters.GameCharacter;
import characters.enemies.BossEnemy;
import effect.Bleed;

public class IllfangKoboldLord extends BossEnemy {

    public IllfangKoboldLord(int level) {
        super("Illfang the Kobold Lord", 160, 15, 10, 100, level);
    }

    @Override
    protected void useSignatureSkill(GameCharacter target) {
        int damage = (int) Math.round(baseDamage * 1.4);
        System.out.println(name + " slashes with its talwar for " + damage + " damage!");
        target.takeDamage(damage);
        target.applyEffect(new Bleed(3, 8));
    }

    @Override
    protected void useUltimateAbility(GameCharacter target) {
        int damage = (int) Math.round(baseDamage * 2.0);
        System.out.println(name + " unleashes Kobold Lord's Fury for " + damage + " damage!");
        target.takeDamage(damage);
    }
}
