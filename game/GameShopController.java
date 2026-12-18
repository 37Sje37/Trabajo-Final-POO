package game;

import characters.GameCharacter;
import characters.enemies.Enemy;
import characters.enemies.factory.EnemyFactory;
import items.crystals.Crystal;
import items.crystals.BandageCrystal;
import items.crystals.CoffeeCrystal;
import items.crystals.FrostCrystal;
import items.crystals.HealingCrystal;
import items.crystals.PowerCrystal;
import items.crystals.WeaponCrystal;
import items.weapon.Weapon;
import items.weapon.sniper.AMRTiamat;
import items.weapon.sniper.HecateII;
import items.weapon.sniper.L115A3;
import items.weapon.sniper.RustedRifle;
import items.weapon.staff.AbyssalStaff;
import items.weapon.staff.OakStaff;
import items.weapon.staff.SalamanderStaff;
import items.weapon.staff.SilveryEternity;
import items.weapon.sword.AnnealBlade;
import items.weapon.sword.BronzeSword;
import items.weapon.sword.Elucidator;
import items.weapon.sword.LambentLight;
import items.shop.ShopItem;
import game.save.GameSaveService;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static ornaments.Colors.*;
import static staticMethods.staticMethods.readOption;

final class GameShopController {
    private final GameEngine engine;

    GameShopController(GameEngine engine) {
        this.engine = engine;
    }



    int calculateStageXpReward(boolean isBossStage) {
        int minimumReward = isBossStage ? 180 : 85;
        int enemyReward = 0;
        for (Enemy enemy : engine.currentEnemies) {
            enemyReward += enemy.getXpReward();
        }
        // Mantiene la recompensa original del mundo 1 y escala en mundos posteriores.
        return Math.max(minimumReward, enemyReward);
    }



    int addGold(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int previousGold = engine.gold;
        engine.gold = (int) Math.min(GameSaveService.MAX_GOLD, (long) engine.gold + amount);
        return engine.gold - previousGold;
    }



    void awardGoldForDefeatedEnemy(Enemy enemy) {
        if (!enemy.isAlive() && enemy.claimGoldReward()) {
            int reward = engine.addGold(enemy.getGoldReward());
            System.out.println(BRIGHT_YELLOW + "[GOLD LOOT] " + enemy.getName() + " dropped " +
                    reward + " gold. Party total: " + engine.gold + " gold." + RESET);
        }
    }



    void collectDefeatedEnemyGold(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            engine.awardGoldForDefeatedEnemy(enemy);
        }
    }



    void prepareShop(int world) {
        engine.shopStock.clear();
        int itemLevel = engine.getShopItemLevel(world);
        List<ShopItem> commonOffers = new ArrayList<>();
        List<ShopItem> rareOffers = new ArrayList<>();
        engine.addShopOffers(world, itemLevel, commonOffers, rareOffers);

        Random random = new Random();
        int stockSize = Math.min(4 + world, commonOffers.size() + rareOffers.size());
        int rareChance = 5 + world * 5;
        for (int i = 0; i < stockSize; i++) {
            List<ShopItem> offers = random.nextInt(100) < rareChance && !rareOffers.isEmpty()
                    ? rareOffers : commonOffers;
            if (offers.isEmpty()) {
                offers = rareOffers;
            }
            engine.shopStock.add(offers.remove(random.nextInt(offers.size())));
        }
        engine.shopOpen = true;
    }



    int getShopItemLevel(int world) {
        int totalLevel = 0;
        for (GameCharacter character : engine.party) {
            totalLevel += character.getLevel();
        }
        int averageLevel = engine.party.isEmpty() ? 1 : totalLevel / engine.party.size();
        int highestSuitableLevel = (world - 1) * EnemyFactory.STAGES_PER_WORLD + 1;
        return Math.max(1, Math.min(highestSuitableLevel, averageLevel + world - 1));
    }



    void addShopOffers(int world, int level, List<ShopItem> common, List<ShopItem> rare) {
        if (world == 1) {
            engine.addOffer(common, new BronzeSword(level), world, false);
            OakStaff oakStaff = new OakStaff();
            oakStaff.setLevel(level);
            engine.addOffer(common, oakStaff, world, false);
            RustedRifle rustedRifle = new RustedRifle();
            rustedRifle.setLevel(level);
            engine.addOffer(common, rustedRifle, world, false);
            engine.addOffer(rare, new AnnealBlade(level), world, true);
            engine.addOffer(rare, new HecateII(level), world, true);
        } else if (world == 2) {
            engine.addOffer(common, new HecateII(level), world, false);
            engine.addOffer(common, new L115A3(level), world, false);
            engine.addOffer(common, new AnnealBlade(level), world, false);
            engine.addOffer(common, new AbyssalStaff(level), world, false);
            engine.addOffer(common, new SalamanderStaff(level), world, false);
            engine.addOffer(rare, new AMRTiamat(level), world, true);
            engine.addOffer(rare, new SilveryEternity(level), world, true);
        } else {
            engine.addOffer(common, new AMRTiamat(level), world, false);
            engine.addOffer(common, new HecateII(level), world, false);
            engine.addOffer(common, new L115A3(level), world, false);
            engine.addOffer(common, new AnnealBlade(level), world, false);
            engine.addOffer(common, new AbyssalStaff(level), world, false);
            engine.addOffer(common, new SalamanderStaff(level), world, false);
            engine.addOffer(common, new SilveryEternity(level), world, false);
            engine.addOffer(rare, new Elucidator(level), world, true);
            engine.addOffer(rare, new LambentLight(level), world, true);
        }

        engine.addOffer(common, new BandageCrystal(level), world, false);
        engine.addOffer(common, new CoffeeCrystal(level), world, false);
        engine.addOffer(common, new HealingCrystal(level), world, false);
        engine.addOffer(common, new FrostCrystal(level), world, false);
        if (world >= 2) {
            engine.addOffer(rare, new PowerCrystal(level), world, true);
            engine.addOffer(rare, new WeaponCrystal(level), world, true);
        }
    }



    void addOffer(List<ShopItem> offers, Object item, int world, boolean rare) {
        int price;
        if (item instanceof Weapon weapon) {
            price = 60 + weapon.getScaledBaseDamage() * 3 + weapon.getLevel() * 20;
        } else {
            Crystal crystal = (Crystal) item;
            price = 30 + crystal.getLevel() * 15;
        }
        price += world * 20;
        if (rare) {
            price += price / 2;
        }
        offers.add(new ShopItem(item, price, rare));
    }



    boolean runShop() {
        while (engine.shopOpen) {
            System.out.println(GOLD + "\n========================================" + RESET);
            System.out.println(BRIGHT_YELLOW + "             SHOP - WORLD " + engine.currentWorld + RESET);
            System.out.println(GOLD + "========================================" + RESET);
            System.out.println(BRIGHT_YELLOW + "Gold available: " + engine.gold + RESET);
            for (int i = 0; i < engine.shopStock.size(); i++) {
                ShopItem offer = engine.shopStock.get(i);
                String rarity = offer.isRare() ? BRIGHT_PURPLE + " [RARE]" + RESET : "";
                System.out.println(GOLD + "[" + (i + 1) + "] " + RESET + offer.getItem() +
                        rarity + " - " + offer.getPrice() + " gold");
            }
            System.out.println(GOLD + "[8] " + BRIGHT_WHITE + "Equip a stored weapon" + RESET);
            System.out.println(GOLD + "[9] " + BRIGHT_WHITE + "Save and quit" + RESET);
            System.out.println(GOLD + "[0] " + BRIGHT_WHITE + "Continue to World " + engine.currentWorld + RESET);

            int choice = readOption(engine.scanner, 0, 9,
                    TURQUOISE + "[SHOP] Select an item or action (0-9): " + RESET);
            if (choice == 0) {
                engine.shopOpen = false;
                engine.shopStock.clear();
                System.out.println(BRIGHT_GREEN + "[SHOP] Leaving the shop and entering World " + engine.currentWorld + "." + RESET);
                return false;
            }
            if (choice == 9) {
                engine.saveAndQuit();
                if (engine.saveAndExit) {
                    return true;
                }
                continue;
            }
            if (choice == 8) {
                engine.equipStoredWeapon();
            } else if (choice <= engine.shopStock.size()) {
                engine.buyShopItem(choice - 1);
            } else {
                System.out.println(CRIMSON + "[SHOP] That option is not available." + RESET);
            }
        }
        return false;
    }



    void buyShopItem(int itemIndex) {
        ShopItem offer = engine.shopStock.get(itemIndex);
        if (engine.gold < offer.getPrice()) {
            System.out.println(CRIMSON + "[SHOP] You don't have enough gold for that item." + RESET);
            return;
        }

        Object item = offer.getItem();
        List<GameCharacter> recipients = item instanceof Crystal
                ? engine.getCharactersWithCrystalSpace() : new ArrayList<>(engine.party);
        if (recipients.isEmpty()) {
            System.out.println(CRIMSON + "[SHOP] No character has room for another crystal." + RESET);
            return;
        }

        System.out.println(BRIGHT_WHITE + item + RESET);
        System.out.println(GOLD + "Price: " + offer.getPrice() + " gold." + RESET);
        int confirmation = readOption(engine.scanner, 0, 1,
                TURQUOISE + "[SHOP] Confirm purchase? [1] Yes [0] No: " + RESET);
        if (confirmation == 0) {
            return;
        }

        GameCharacter recipient = engine.selectPartyMember(recipients);
        if (item instanceof Weapon weapon) {
            recipient.addWeaponToInventory(weapon);
            int equipNow = readOption(engine.scanner, 0, 1,
                    TURQUOISE + "[SHOP] Equip it now? [1] Yes [0] Keep in inventory: " + RESET);
            if (equipNow == 1) {
                recipient.equipWeaponFromInventory(recipient.getWeaponInventory().size() - 1);
            }
        } else {
            if (!recipient.addCrystal((Crystal) item)) {
                System.out.println(CRIMSON + "[SHOP] The crystal could not be stored; no gold was spent." + RESET);
                return;
            }
        }

        engine.gold -= offer.getPrice();
        engine.shopStock.remove(itemIndex);
        System.out.println(BRIGHT_GREEN + "[SHOP] " + engine.itemName(item) + " added to " +
                recipient.getName() + "'s inventory. " + offer.getPrice() +
                " gold spent; party total: " + engine.gold + " gold." + RESET);
    }



    List<GameCharacter> getCharactersWithCrystalSpace() {
        List<GameCharacter> available = new ArrayList<>();
        for (GameCharacter character : engine.party) {
            if (character.getCrystal(0) == null || character.getCrystal(1) == null) {
                available.add(character);
            }
        }
        return available;
    }



    String itemName(Object item) {
        if (item instanceof Weapon weapon) {
            return weapon.getName();
        }
        return ((Crystal) item).getName();
    }



    void equipStoredWeapon() {
        List<GameCharacter> candidates = new ArrayList<>();
        for (GameCharacter character : engine.party) {
            if (!character.getWeaponInventory().isEmpty()) {
                candidates.add(character);
            }
        }
        if (candidates.isEmpty()) {
            System.out.println(GOLD + "[SHOP] No stored weapons are available." + RESET);
            return;
        }

        GameCharacter recipient = engine.selectPartyMember(candidates);
        List<Weapon> inventory = recipient.getWeaponInventory();
        for (int i = 0; i < inventory.size(); i++) {
            System.out.println(GOLD + "[" + (i + 1) + "] " + BRIGHT_WHITE +
                    inventory.get(i).getName() + " (Lv." + inventory.get(i).getLevel() + ")" + RESET);
        }
        int weaponIndex = readOption(engine.scanner, 1, inventory.size(),
                TURQUOISE + "[SHOP] Select a stored weapon: " + RESET) - 1;
        Weapon selectedWeapon = inventory.get(weaponIndex);
        System.out.println(GRAY + "Current weapon: " +
                (recipient.getEquippedWeapon() == null ? "None" : recipient.getEquippedWeapon().getName()) +
                ". New weapon: " + selectedWeapon.getName() + RESET);
        int confirm = readOption(engine.scanner, 0, 1,
                TURQUOISE + "[SHOP] Equip this weapon? [1] Yes [0] No: " + RESET);
        if (confirm == 1) {
            recipient.equipWeaponFromInventory(weaponIndex);
        }
    }



    //[Mostramos los miembros disponibles de la party para elegir quién recibe un objeto]
    GameCharacter selectPartyMember(List<GameCharacter> candidates) {
        System.out.println(TURQUOISE + "[PARTY] Choose who receives the reward:" + RESET);
        for (int i = 0; i < candidates.size(); i++) {
            System.out.println(GOLD + "[" + (i + 1) + "] " + BRIGHT_WHITE + candidates.get(i).getName() + RESET);
        }
        int choice = readOption(engine.scanner, 1, candidates.size(),
                TURQUOISE + "[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select party member (1-" + candidates.size() + "): " + RESET);
        return candidates.get(choice - 1);
    }

}
