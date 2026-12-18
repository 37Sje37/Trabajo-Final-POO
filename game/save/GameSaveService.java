package game.save;

import characters.GameCharacter;
import characters.enemies.Enemy;
import items.shop.ShopItem;

import java.io.File;
import java.util.List;

public interface GameSaveService {
    int MAX_GOLD = 1_000_000;

    void save(File file, char[] password, List<GameCharacter> party, int world, int stage,
              boolean inCombat, List<Enemy> enemies, int actorIndex, boolean effectsProcessed,
              int gold, boolean shopOpen, List<ShopItem> shopStock) throws SaveException;

    LoadedGame load(File file, char[] password) throws SaveException;

    boolean hasBackup(File file);

    LoadedGame loadBackup(File file, char[] password) throws SaveException;
}
