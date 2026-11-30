package characters.enemies;

import characters.GameCharacter;
import effect.Paralysis;

public class ForestSpider extends BacklineEnemy {

    public ForestSpider(int level) {
        super("Forest Spider", 45, 7, 0, 16, 0.30, level);
    }

    @Override
    protected void useRangedSkill(GameCharacter target) {
        System.out.println(name + " spits paralyzing venom!");
        target.takeDamage(baseDamage);
        target.applyEffect(new Paralysis(1));
    }
}
