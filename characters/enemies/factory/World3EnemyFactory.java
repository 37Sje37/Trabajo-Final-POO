package characters.enemies.factory;

import characters.enemies.Enemy;
import characters.enemies.world3.HeathcliffPaladin;
import characters.enemies.world3.RoyalPaladinGuard;
import characters.enemies.world3.SkullReaper;
import characters.enemies.ForestSpider;

public class World3EnemyFactory extends EnemyFactory {

    @Override
    protected Enemy createEnemy(EnemyRole role, int level, int index) {
        return switch (role) {
            case TANK     -> new RoyalPaladinGuard(level, index);
            case BACKLINE -> level % 2 == 1 ? new ForestSpider(level) : new SkullReaper(level);
            case BOSS     -> new HeathcliffPaladin(level);
        };
    }
}