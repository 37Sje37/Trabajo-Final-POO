package characters.enemies.factory;

import characters.enemies.Enemy;
import characters.enemies.world1.IllfangKoboldLord;
import characters.enemies.world1.KoboldArcher;
import characters.enemies.world1.RuinKoboldSentinel;
import characters.enemies.world1.Kobold;

public class World1EnemyFactory extends EnemyFactory {

    @Override
    protected Enemy createEnemy(EnemyRole role, int level, int index) {
        return switch (role) {
            case TANK     -> index == 1 ? new Kobold(level) : new RuinKoboldSentinel(level, index);
            case BACKLINE -> new KoboldArcher(level);
            case BOSS     -> new IllfangKoboldLord(level);
        };
    }
}