package game;

import characters.GameCharacter;
import characters.enemies.Enemy;
import game.save.LoadedGame;
import game.save.SaveException;
import game.save.GameSaveService;
import items.shop.ShopItem;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

final class GameEngine {


    final Scanner scanner;
    final List<GameCharacter> party = new ArrayList<>(); //Lista de los peronsajes que formarán la party
    final GameSaveService saveManager;
    List<Enemy> currentEnemies = new ArrayList<>();
    final List<ShopItem> shopStock = new ArrayList<>();

    //Mundo y sector dnd se encuentra la party
    int currentWorld = 1;
    int currentStage = 1;
    int gold;
    boolean inCombat;
    boolean shopOpen;
    int combatActorIndex;
    boolean combatEffectsProcessed;
    boolean saveAndExit;

    private final GameStartController startController;
    private final GameSaveController saveController;
    private final GameAdventureController adventureController;
    private final GameShopController shopController;
    private final GameCombatController combatController;

    GameEngine(GameSaveService saveManager) {
        this.scanner = new Scanner(System.in);
        this.saveManager = saveManager;
        this.startController = new GameStartController(this);
        this.saveController = new GameSaveController(this);
        this.adventureController = new GameAdventureController(this);
        this.shopController = new GameShopController(this);
        this.combatController = new GameCombatController(this);
    }

    public void start() { startController.start(); }
    char[] askSavePassword(boolean confirm) { return saveController.askSavePassword(confirm); }
    File chooseSaveFile() { return saveController.chooseSaveFile(); }
    File getSaveDirectory() { return saveController.getSaveDirectory(); }
    boolean isValidSaveName(String name) { return saveController.isValidSaveName(name); }
    LoadedGame loadSavedGame() { return saveController.loadSavedGame(); }
    LoadedGame loadBackup(File saveFile) { return saveController.loadBackup(saveFile); }
    boolean saveAndQuit() { return saveController.saveAndQuit(); }
    void restoreGame(LoadedGame loaded) { saveController.restoreGame(loaded); }
    void playAdventure() { adventureController.playAdventure(); }
    int calculateStageXpReward(boolean isBossStage) { return shopController.calculateStageXpReward(isBossStage); }
    int addGold(int amount) { return shopController.addGold(amount); }
    void awardGoldForDefeatedEnemy(Enemy enemy) { shopController.awardGoldForDefeatedEnemy(enemy); }
    void collectDefeatedEnemyGold(List<Enemy> enemies) { shopController.collectDefeatedEnemyGold(enemies); }
    void prepareShop(int world) { shopController.prepareShop(world); }
    int getShopItemLevel(int world) { return shopController.getShopItemLevel(world); }
    void addShopOffers(int world, int level, List<ShopItem> common, List<ShopItem> rare) { shopController.addShopOffers(world, level, common, rare); }
    void addOffer(List<ShopItem> offers, Object item, int world, boolean rare) { shopController.addOffer(offers, item, world, rare); }
    boolean runShop() { return shopController.runShop(); }
    void buyShopItem(int itemIndex) { shopController.buyShopItem(itemIndex); }
    List<GameCharacter> getCharactersWithCrystalSpace() { return shopController.getCharactersWithCrystalSpace(); }
    String itemName(Object item) { return shopController.itemName(item); }
    void equipStoredWeapon() { shopController.equipStoredWeapon(); }
    boolean runStageCombat(List<Enemy> enemies, boolean isBoss) { return combatController.runStageCombat(enemies, isBoss); }
    void showCombatStatus(GameCharacter character, List<Enemy> aliveEnemies) { combatController.showCombatStatus(character, aliveEnemies); }
    boolean takeCharacterTurn(GameCharacter character, List<Enemy> aliveEnemies) { return combatController.takeCharacterTurn(character, aliveEnemies); }
    boolean hasSpecialAbility(GameCharacter character) { return combatController.hasSpecialAbility(character); }
    void showSpecialAbilityInfo(GameCharacter character) { combatController.showSpecialAbilityInfo(character); }
    String specialAbilityName(GameCharacter character) { return combatController.specialAbilityName(character); }
    void attackSelectedEnemy(GameCharacter character, List<Enemy> aliveEnemies) { combatController.attackSelectedEnemy(character, aliveEnemies); }
    void attackSelectedEnemy(GameCharacter character, Enemy target) { combatController.attackSelectedEnemy(character, target); }
    Enemy selectEnemy(List<Enemy> aliveEnemies, String prompt) { return combatController.selectEnemy(aliveEnemies, prompt); }
    void handleChestRewards(List<Object> rewards) { combatController.handleChestRewards(rewards); }
    GameCharacter selectPartyMember(List<GameCharacter> candidates) { return shopController.selectPartyMember(candidates); }
    boolean hasLivingEnemies(List<Enemy> enemies) { return combatController.hasLivingEnemies(enemies); }
    List<Enemy> getAliveEnemies(List<Enemy> enemies) { return combatController.getAliveEnemies(enemies); }
    boolean hasLivingPartyMembers() { return combatController.hasLivingPartyMembers(); }
    List<GameCharacter> getLivingPartyMembers() { return combatController.getLivingPartyMembers(); }
    void showGameOver() { combatController.showGameOver(); }
}
