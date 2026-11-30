package characters.playable;

import characters.GameCharacter;
import effect.Paralysis;

public class Klein extends GameCharacter {

    public Klein(String name) {
        super(name, 110, 16, 6);
    }

    @Override
    public void specialAbility(GameCharacter target) {
        if (!canAttack) {
            System.out.println(name + " cannot use Iai Strike this turn!");
            return;
        }
        System.out.println(name + " draws his katana: IAI STRIKE!");
        target.takeDamage(baseDamage + 5);
        if (Math.random() < 0.5) {
            target.applyEffect(new Paralysis(2));
        }
    }
}
