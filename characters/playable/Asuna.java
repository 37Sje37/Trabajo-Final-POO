package characters.playable;

import characters.GameCharacter;
import effect.Bleed;

public class Asuna extends GameCharacter {

    public Asuna(String name) {
        super(name, 100, 15, 4);
    }

    @Override
    public void specialAbility(GameCharacter target) {
        if (!canAttack) {
            System.out.println(name + " cannot use Flash Penetrator this turn!");
            return;
        }
        System.out.println(name + " uses FLASH PENETRATOR!");
        target.takeDamage(baseDamage * 2);
        target.applyEffect(new Bleed(3, 8));
    }
}
