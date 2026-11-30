package characters.playable;

import characters.GameCharacter;
import effect.Fatigue;

public class Kirito extends GameCharacter {

    public Kirito(String name) {
        super(name, 120, 18, 5);
    }

    @Override
    public void specialAbility(GameCharacter target) {
        if (!canAttack) {
            System.out.println(name + " cannot use Starburst Stream this turn!");
            return;
        }
        System.out.println(name + " unleashes STARBURST STREAM!");
        for (int i = 0; i < 4; i++) {
            target.takeDamage(baseDamage / 2);
        }
        applyEffect(new Fatigue(2));
    }
}
