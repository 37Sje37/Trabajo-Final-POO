package characters.enemies.world2;

import characters.GameCharacter;
import characters.enemies.BossEnemy;
import effect.Burn;

public class GleamEyes extends BossEnemy {

    public GleamEyes(int level) {
        super("The Gleam Eyes", 220, 20, 14, 180, level);
    }

    @Override
    protected void useSignatureSkill(GameCharacter target) {
        int damage = (int) Math.round(baseDamage * 1.45);
        System.out.println(name + " strikes with burning claws for " + damage + " damage!");
        target.takeDamage(damage);
        target.applyEffect(new Burn(3, 6));
    }

    @Override
    protected void useUltimateAbility(GameCharacter target) {
        int damage = (int) Math.round(baseDamage * 2.1);
        System.out.println(name + " unleashes Demonic Inferno for " + damage + " damage!");
        target.takeDamage(damage);
        target.applyEffect(new Burn(4, 10));
    }
}
