package game.save;

import characters.GameCharacter;
import characters.enemies.Enemy;
import items.shop.ShopItem;

import java.util.List;

public class LoadedGame {
    public final List<GameCharacter> party;
    public final List<Enemy> enemies;
    public final int world;
    public final int stage;
    public final boolean inCombat;
    public final int actorIndex;
    public final boolean effectsProcessed;
    public final int gold;
    public final boolean shopOpen;
    public final List<ShopItem> shopStock;

    protected LoadedGame(List<GameCharacter> party, List<Enemy> enemies, int world, int stage,
                         boolean inCombat, int actorIndex, boolean effectsProcessed, int gold,
                         boolean shopOpen, List<ShopItem> shopStock) {
        this.party = party;
        this.enemies = enemies;
        this.world = world;
        this.stage = stage;
        this.inCombat = inCombat;
        this.actorIndex = actorIndex;
        this.effectsProcessed = effectsProcessed;
        this.gold = gold;
        this.shopOpen = shopOpen;
        this.shopStock = shopStock;
    }
}
