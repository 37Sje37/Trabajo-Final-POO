package characters.playable;

import characters.GameCharacter;

public class Heathcliff extends GameCharacter {

    public Heathcliff(String name) {
        super(name, 150, 14, 12);
    }

    @Override
    public void specialAbility(GameCharacter target) {
        if (!canAttack) {
            System.out.println(name + " cannot use Immortal Object this turn!");
            return;
        }
        System.out.println(name + " activates IMMORTAL OBJECT!");
        heal(25);
        clearEffects();
    }
}
