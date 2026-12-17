package game;

import characters.GameCharacter;
import characters.enemies.Enemy;
import characters.enemies.factory.EnemyFactory;
import characters.playable.Asuna;
import characters.playable.Heathcliff;
import characters.playable.Kirito;
import characters.playable.Klein;
import items.chest.Chest;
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
import game.save.GameSaveManager;
import game.save.GameSaveManager.SaveException;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.ThreadLocalRandom;

import static ornaments.Colors.*;
import static staticMethods.staticMethods.pause;
import static staticMethods.staticMethods.readOption;

public class Game {

    private final Scanner scanner;
    private final List<GameCharacter> party = new ArrayList<>(); //Lista de los peronsajes que formarán la party
    private final GameSaveManager saveManager = new GameSaveManager();
    private List<Enemy> currentEnemies = new ArrayList<>();
    private final List<ShopItem> shopStock = new ArrayList<>();

    //Mundo y sector dnd se encuentra la party
    private int currentWorld = 1;
    private int currentStage = 1;
    private int gold;
    private boolean inCombat;
    private boolean shopOpen;
    private int combatActorIndex;
    private boolean combatEffectsProcessed;
    private boolean saveAndExit;

    public Game() {
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        while (true) {
            System.out.println(TURQUOISE + "\n======================================================" + RESET);
            System.out.println(BRIGHT_CYAN + "           LINK START... NERVGEAR ONLINE              " + RESET);
            System.out.println(TURQUOISE + "======================================================" + RESET);
            System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Create new party" + RESET);
            System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Load saved game" + RESET);
            System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Disconnect NerveGear)" + RESET);

            int option = readOption(scanner, 0, 2,
                    TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select option (0-2): " + RESET);
            if (option == 0) {
                System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Terminating neural link... See you in the real world." + RESET);
                pause(800);
                scanner.close();
                return;
            }
            if (option == 2) {
                GameSaveManager.LoadedGame loaded = loadSavedGame();
                if (loaded != null) {
                    restoreGame(loaded);
                    System.out.println(BRIGHT_GREEN + "[SAVE SYSTEM] Game loaded. Resuming your adventure..." + RESET);
                    playAdventure();
                    scanner.close();
                    return;
                }
                continue;
            }

            //======== ELECCIÓN DE CUANTOS PERSONAJES FORMARÁN LA PARTY (1 al 4)
            int partySize = readOption(scanner, 1, 4,
                    TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "How many characters will join your party (1-4)? " + RESET);
            //******** CREADOR DE PERSONAJES
            CharacterCreator creator = new CharacterCreator(scanner);

            //crear tantos personajes como el usuario haya indicado
            for (int i = 0; i < partySize; i++) {
                System.out.println(BRIGHT_CYAN + "\n[PARTY CREATION] Character " + (i + 1) + " of " + partySize + RESET);//qué personaje y cuantos quedan
                GameCharacter character = creator.create(); //crar el personaje usando el creador existente
                character.addCrystal(new HealingCrystal()); //añadirle un cristal curativo
                party.add(character);      //añadir el personaje a la lista de party
            }

        //PARTY LISTA
        System.out.println(BRIGHT_CYAN + "\n[PARTY READY]" + RESET);

        //printeo de todos los personajes de la party
        for (GameCharacter character : party) {
            System.out.println(BRIGHT_WHITE + character + RESET);
        }

            //establecer el punto inicial (mundo 1 stage 1)
            this.currentWorld = 1;
            this.currentStage = 1;

            playAdventure();
            scanner.close();
            return;
        }
    }

    private char[] askSavePassword(boolean confirm) {
        while (true) {
            System.out.print(TURQUOISE + "[SAVE SYSTEM] Enter a 5-character ASCII password (blank to cancel): " + RESET);
            String password = scanner.nextLine();
            if (password.isEmpty()) {
                return null;
            }
            boolean validPassword = password.length() == 5;
            for (int i = 0; i < password.length(); i++) {
                if (password.charAt(i) < 32 || password.charAt(i) > 126) {
                    validPassword = false;
                }
            }
            if (!validPassword) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] The password must contain exactly 5 printable ASCII characters." + RESET);
                continue;
            }
            if (confirm) {
                System.out.print(TURQUOISE + "[SAVE SYSTEM] Confirm save password: " + RESET);
                String confirmation = scanner.nextLine();
                if (confirmation.isEmpty()) {
                    return null;
                }
                if (!password.equals(confirmation)) {
                    System.out.println(CRIMSON + "[SAVE SYSTEM] Passwords do not match." + RESET);
                    continue;
                }
            }
            return password.toCharArray();
        }
    }

    private File chooseSaveFile() {
        File directory = getSaveDirectory();
        if (directory == null) {
            return null;
        }

        while (true) {
            System.out.print(TURQUOISE + "[SAVE SYSTEM] Save name (blank to cancel): " + RESET);
            String name = scanner.nextLine().trim();
            if (name.isEmpty()) {
                return null;
            }
            if (!isValidSaveName(name)) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] Use a file name only, without folders or reserved characters." + RESET);
                continue;
            }
            if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(".sao")) {
                name += ".sao";
            }

            File saveFile;
            try {
                saveFile = new File(directory, name);
            } catch (IllegalArgumentException | SecurityException e) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] Invalid save file name." + RESET);
                continue;
            }
            if (saveFile.isDirectory()) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] A folder already uses that name." + RESET);
                continue;
            }
            if (saveFile.exists()) {
                int overwrite = readOption(scanner, 0, 1,
                        TURQUOISE + "[SAVE SYSTEM] File exists. Overwrite it? [1] Yes [0] Cancel: " + RESET);
                if (overwrite == 0) {
                    return null;
                }
            }
            return saveFile;
        }
    }

    private File getSaveDirectory() {
        File directory = new File("GameSavesFiles");
        try {
            if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory()) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] Could not create GameSavesFiles." + RESET);
                return null;
            }
            if (!directory.isDirectory()) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] GameSavesFiles is not a folder." + RESET);
                return null;
            }
        } catch (SecurityException e) {
            System.out.println(CRIMSON + "[SAVE SYSTEM] Cannot access GameSavesFiles: " + e.getMessage() + RESET);
            return null;
        }
        return directory;
    }

    private boolean isValidSaveName(String name) {
        if (name.equals(".") || name.equals("..") || name.toLowerCase(java.util.Locale.ROOT).endsWith(".bak")) {
            return false;
        }
        String forbidden = "\\/:*?\"<>|";
        for (int i = 0; i < name.length(); i++) {
            if (forbidden.indexOf(name.charAt(i)) >= 0 || Character.isISOControl(name.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private GameSaveManager.LoadedGame loadSavedGame() {
        while (true) {
            File directory = getSaveDirectory();
            if (directory == null) {
                return null;
            }

            File[] saves;
            try {
                saves = directory.listFiles(file -> file.isFile()
                        && file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".sao"));
            } catch (SecurityException e) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] Cannot list saved games: " + e.getMessage() + RESET);
                return null;
            }
            if (saves == null) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] Could not read the saved games folder." + RESET);
                return null;
            }
            if (saves.length == 0) {
                System.out.println(TURQUOISE + "[CARDINAL SYSTEM] No saved games found." + RESET);
                return null;
            }

            Arrays.sort(saves, (first, second) -> first.getName().compareToIgnoreCase(second.getName()));
            System.out.println(TURQUOISE + "\n------------------------------------------------------" + RESET);
            System.out.println(BRIGHT_CYAN + "              [CARDINAL SYSTEM]" + RESET);
            System.out.println(BRIGHT_CYAN + "                 AVAILABLE SAVES" + RESET);
            System.out.println(TURQUOISE + "------------------------------------------------------" + RESET);
            System.out.println();
            for (int i = 0; i < saves.length; i++) {
                String saveName = saves[i].getName();
                saveName = saveName.substring(0, saveName.length() - ".sao".length());
                System.out.println(GOLD + "[" + (i + 1) + "] " + BRIGHT_WHITE + saveName + RESET);
            }
            System.out.println();
            System.out.println(GOLD + "[0] " + BRIGHT_WHITE + "Return to main menu" + RESET);
            int selection = readOption(scanner, 0, saves.length,
                    TURQUOISE + "\n[CARDINAL SYSTEM] Select a save file: " + RESET);
            if (selection == 0) {
                return null;
            }

            File saveFile = saves[selection - 1];
            char[] password = askSavePassword(false);
            if (password == null) {
                return null;
            }
            GameSaveManager.LoadedGame loaded = null;
            try {
                loaded = saveManager.load(saveFile, password);
            } catch (SaveException e) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] ERROR: " + e.getMessage() + RESET);
            } finally {
                Arrays.fill(password, '\0');
            }
            if (loaded != null) {
                return loaded;
            }
            if (saveManager.hasBackup(saveFile)) {
                System.out.println(GOLD + "[SAVE SYSTEM] A backup is available for this save." + RESET);
                GameSaveManager.LoadedGame recovered = loadBackup(saveFile);
                if (recovered != null) {
                    return recovered;
                }
            }
        }
    }

    private GameSaveManager.LoadedGame loadBackup(File saveFile) {
        int recover = readOption(scanner, 0, 1,
                TURQUOISE + "[SAVE SYSTEM] Try the .bak backup? [1] Yes [0] No: " + RESET);
        if (recover == 0) {
            return null;
        }

        char[] password = askSavePassword(false);
        if (password == null) {
            return null;
        }
        try {
            GameSaveManager.LoadedGame loaded = saveManager.loadBackup(saveFile, password);
            System.out.println(BRIGHT_GREEN + "[SAVE SYSTEM] Backup loaded successfully." + RESET);
            return loaded;
        } catch (SaveException e) {
            System.out.println(CRIMSON + "[SAVE SYSTEM] BACKUP ERROR: " + e.getMessage() + RESET);
            return null;
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private boolean saveAndQuit() {
        File saveFile = chooseSaveFile();
        if (saveFile == null) {
            System.out.println(GOLD + "[SAVE SYSTEM] Save cancelled; your adventure continues." + RESET);
            return false;
        }
        char[] password = askSavePassword(true);
        if (password == null) {
            System.out.println(GOLD + "[SAVE SYSTEM] Save cancelled; your adventure continues." + RESET);
            return false;
        }
        try {
            saveManager.save(saveFile, password, party, currentWorld, currentStage, inCombat,
                    currentEnemies, combatActorIndex, combatEffectsProcessed, gold, shopOpen, shopStock);
            System.out.println(BRIGHT_GREEN + "[SAVE SYSTEM] Game saved as " + saveFile.getName() + RESET);
            saveAndExit = true;
            return true;
        } catch (SaveException e) {
            System.out.println(CRIMSON + "[SAVE SYSTEM] ERROR: " + e.getMessage() + RESET);
            return false;
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void restoreGame(GameSaveManager.LoadedGame loaded) {
        party.clear();
        party.addAll(loaded.party);
        currentEnemies = new ArrayList<>(loaded.enemies);
        currentWorld = loaded.world;
        currentStage = loaded.stage;
        gold = loaded.gold;
        shopOpen = loaded.shopOpen;
        shopStock.clear();
        shopStock.addAll(loaded.shopStock);
        inCombat = loaded.inCombat;
        combatActorIndex = loaded.actorIndex;
        combatEffectsProcessed = loaded.effectsProcessed;
        saveAndExit = false;
    }

    // =========================================================================
    // PROGRESIÓN POR LOS MUNDOS Y SUS FASES
    // =========================================================================
    private void playAdventure() {
        if (shopOpen && runShop()) {
            return;
        }

        while (currentWorld <= EnemyFactory.WORLD_COUNT && hasLivingPartyMembers()) {
            System.out.println(BRIGHT_CYAN + "\n======================================================" + RESET);
            System.out.println(BRIGHT_YELLOW + "         WORLD " + currentWorld + ": AINCRAD FRONTIER SECTORS          " + RESET);
            System.out.println(BRIGHT_CYAN + "======================================================" + RESET);
            pause(800);

            EnemyFactory worldFactory = EnemyFactory.getFactoryForWorld(currentWorld);

            while (currentStage <= EnemyFactory.STAGES_PER_WORLD && hasLivingPartyMembers()) {
                boolean isBossStage = (currentStage == EnemyFactory.STAGES_PER_WORLD);
                int effectiveFloor = (currentWorld - 1) * EnemyFactory.STAGES_PER_WORLD + currentStage;

                System.out.println(TURQUOISE + "\n>>> ENTERING SECTOR " + currentWorld + "-" + currentStage +
                        (isBossStage ? CRIMSON + " [BOSS CHAMBER]" : "") + TURQUOISE + " <<<" + RESET);
                pause(700);

                if (!inCombat) {
                    currentEnemies = worldFactory.createStageEncounter(currentWorld, currentStage);
                    inCombat = true;
                    combatActorIndex = 0;
                    combatEffectsProcessed = false;
                }
                boolean stageCleared = runStageCombat(currentEnemies, isBossStage);

                if (saveAndExit) {
                    return;
                }
                if (!stageCleared) {
                    showGameOver();
                    return;
                }

                inCombat = false;
                currentEnemies.clear();
                combatActorIndex = 0;
                combatEffectsProcessed = false;

                for (GameCharacter character : party) {
                    character.clearEffects();
                }

                int xpReward = calculateStageXpReward(isBossStage);
                System.out.println(BRIGHT_CYAN + "\n[SECTOR " + currentWorld + "-" + currentStage + " CLEARED]" + RESET);
                for (GameCharacter character : getLivingPartyMembers()) {
                    character.gainXp(xpReward);
                }
                pause(700);

                Chest chest = new Chest(effectiveFloor, isBossStage);
                handleChestRewards(chest.open());

                if (currentStage < EnemyFactory.STAGES_PER_WORLD) {
                    for (GameCharacter character : getLivingPartyMembers()) {
                        character.heal(character.getMaxHealth() / 3);
                    }

                    currentStage++;
                    System.out.println(TURQUOISE + "\n[CARDINAL SYSTEM] Next sector (" + currentWorld + "-" + currentStage + ") unlocked." + RESET);
                    System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Advance to Sector " + currentWorld + "-" + currentStage + RESET);
                    System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Save and quit" + RESET);
                    System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Exit Game)" + RESET);

                    int nextChoice = readOption(scanner, 0, 2,
                            TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select action (0-2): " + RESET);
                    if (nextChoice == 0) {
                        System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Disconnecting NerveGear..." + RESET);
                        return;
                    } else if (nextChoice == 2) {
                        saveAndQuit();
                        if (saveAndExit) {
                            return;
                        }
                    }
                    continue;
                }

                System.out.println(GOLD + "\n======================================================" + RESET);
                System.out.println(BRIGHT_YELLOW + "        WORLD " + currentWorld + " CONQUERED! BOSS DEFEATED!          " + RESET);
                System.out.println(GOLD + "======================================================" + RESET);

                int completionReward = currentWorld * 100;
                int rewardReceived = addGold(completionReward);
                System.out.println(BRIGHT_YELLOW + "[WORLD REWARD] Party received " + rewardReceived +
                        " gold. Total: " + gold + " gold." + RESET);

                if (currentWorld == EnemyFactory.WORLD_COUNT) {
                    System.out.println(BRIGHT_YELLOW + "You have conquered every available world!" + RESET);
                    return;
                }

                int completedWorld = currentWorld;
                currentWorld++;
                currentStage = 1;
                System.out.println(BRIGHT_GREEN + "[WORLD PROGRESSION] World " + currentWorld +
                        " unlocked after completing World " + completedWorld + "." + RESET);
                prepareShop(currentWorld);
                if (runShop()) {
                    return;
                }
                break;
            }
        }
    }

    private int calculateStageXpReward(boolean isBossStage) {
        int minimumReward = isBossStage ? 180 : 85;
        int enemyReward = 0;
        for (Enemy enemy : currentEnemies) {
            enemyReward += enemy.getXpReward();
        }
        // Mantiene la recompensa original del mundo 1 y escala en mundos posteriores.
        return Math.max(minimumReward, enemyReward);
    }

    private int addGold(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int previousGold = gold;
        gold = (int) Math.min(GameSaveManager.MAX_GOLD, (long) gold + amount);
        return gold - previousGold;
    }

    private void awardGoldForDefeatedEnemy(Enemy enemy) {
        if (!enemy.isAlive() && enemy.claimGoldReward()) {
            int reward = addGold(enemy.getGoldReward());
            System.out.println(BRIGHT_YELLOW + "[GOLD LOOT] " + enemy.getName() + " dropped " +
                    reward + " gold. Party total: " + gold + " gold." + RESET);
        }
    }

    private void collectDefeatedEnemyGold(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            awardGoldForDefeatedEnemy(enemy);
        }
    }

    private void prepareShop(int world) {
        shopStock.clear();
        int itemLevel = getShopItemLevel(world);
        List<ShopItem> commonOffers = new ArrayList<>();
        List<ShopItem> rareOffers = new ArrayList<>();
        addShopOffers(world, itemLevel, commonOffers, rareOffers);

        Random random = new Random();
        int stockSize = Math.min(4 + world, commonOffers.size() + rareOffers.size());
        int rareChance = 5 + world * 5;
        for (int i = 0; i < stockSize; i++) {
            List<ShopItem> offers = random.nextInt(100) < rareChance && !rareOffers.isEmpty()
                    ? rareOffers : commonOffers;
            if (offers.isEmpty()) {
                offers = rareOffers;
            }
            shopStock.add(offers.remove(random.nextInt(offers.size())));
        }
        shopOpen = true;
    }

    private int getShopItemLevel(int world) {
        int totalLevel = 0;
        for (GameCharacter character : party) {
            totalLevel += character.getLevel();
        }
        int averageLevel = party.isEmpty() ? 1 : totalLevel / party.size();
        int highestSuitableLevel = (world - 1) * EnemyFactory.STAGES_PER_WORLD + 1;
        return Math.max(1, Math.min(highestSuitableLevel, averageLevel + world - 1));
    }

    private void addShopOffers(int world, int level, List<ShopItem> common, List<ShopItem> rare) {
        if (world == 1) {
            addOffer(common, new BronzeSword(level), world, false);
            OakStaff oakStaff = new OakStaff();
            oakStaff.setLevel(level);
            addOffer(common, oakStaff, world, false);
            RustedRifle rustedRifle = new RustedRifle();
            rustedRifle.setLevel(level);
            addOffer(common, rustedRifle, world, false);
            addOffer(rare, new AnnealBlade(level), world, true);
            addOffer(rare, new HecateII(level), world, true);
        } else if (world == 2) {
            addOffer(common, new HecateII(level), world, false);
            addOffer(common, new L115A3(level), world, false);
            addOffer(common, new AnnealBlade(level), world, false);
            addOffer(common, new AbyssalStaff(level), world, false);
            addOffer(common, new SalamanderStaff(level), world, false);
            addOffer(rare, new AMRTiamat(level), world, true);
            addOffer(rare, new SilveryEternity(level), world, true);
        } else {
            addOffer(common, new AMRTiamat(level), world, false);
            addOffer(common, new HecateII(level), world, false);
            addOffer(common, new L115A3(level), world, false);
            addOffer(common, new AnnealBlade(level), world, false);
            addOffer(common, new AbyssalStaff(level), world, false);
            addOffer(common, new SalamanderStaff(level), world, false);
            addOffer(common, new SilveryEternity(level), world, false);
            addOffer(rare, new Elucidator(level), world, true);
            addOffer(rare, new LambentLight(level), world, true);
        }

        addOffer(common, new BandageCrystal(level), world, false);
        addOffer(common, new CoffeeCrystal(level), world, false);
        addOffer(common, new HealingCrystal(level), world, false);
        addOffer(common, new FrostCrystal(level), world, false);
        if (world >= 2) {
            addOffer(rare, new PowerCrystal(level), world, true);
            addOffer(rare, new WeaponCrystal(level), world, true);
        }
    }

    private void addOffer(List<ShopItem> offers, Object item, int world, boolean rare) {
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

    private boolean runShop() {
        while (shopOpen) {
            System.out.println(GOLD + "\n========================================" + RESET);
            System.out.println(BRIGHT_YELLOW + "             SHOP - WORLD " + currentWorld + RESET);
            System.out.println(GOLD + "========================================" + RESET);
            System.out.println(BRIGHT_YELLOW + "Gold available: " + gold + RESET);
            for (int i = 0; i < shopStock.size(); i++) {
                ShopItem offer = shopStock.get(i);
                String rarity = offer.isRare() ? BRIGHT_PURPLE + " [RARE]" + RESET : "";
                System.out.println(GOLD + "[" + (i + 1) + "] " + RESET + offer.getItem() +
                        rarity + " - " + offer.getPrice() + " gold");
            }
            System.out.println(GOLD + "[8] " + BRIGHT_WHITE + "Equip a stored weapon" + RESET);
            System.out.println(GOLD + "[9] " + BRIGHT_WHITE + "Save and quit" + RESET);
            System.out.println(GOLD + "[0] " + BRIGHT_WHITE + "Continue to World " + currentWorld + RESET);

            int choice = readOption(scanner, 0, 9,
                    TURQUOISE + "[SHOP] Select an item or action (0-9): " + RESET);
            if (choice == 0) {
                shopOpen = false;
                shopStock.clear();
                System.out.println(BRIGHT_GREEN + "[SHOP] Leaving the shop and entering World " + currentWorld + "." + RESET);
                return false;
            }
            if (choice == 9) {
                saveAndQuit();
                if (saveAndExit) {
                    return true;
                }
                continue;
            }
            if (choice == 8) {
                equipStoredWeapon();
            } else if (choice <= shopStock.size()) {
                buyShopItem(choice - 1);
            } else {
                System.out.println(CRIMSON + "[SHOP] That option is not available." + RESET);
            }
        }
        return false;
    }

    private void buyShopItem(int itemIndex) {
        ShopItem offer = shopStock.get(itemIndex);
        if (gold < offer.getPrice()) {
            System.out.println(CRIMSON + "[SHOP] You don't have enough gold for that item." + RESET);
            return;
        }

        Object item = offer.getItem();
        List<GameCharacter> recipients = item instanceof Crystal
                ? getCharactersWithCrystalSpace() : new ArrayList<>(party);
        if (recipients.isEmpty()) {
            System.out.println(CRIMSON + "[SHOP] No character has room for another crystal." + RESET);
            return;
        }

        System.out.println(BRIGHT_WHITE + item + RESET);
        System.out.println(GOLD + "Price: " + offer.getPrice() + " gold." + RESET);
        int confirmation = readOption(scanner, 0, 1,
                TURQUOISE + "[SHOP] Confirm purchase? [1] Yes [0] No: " + RESET);
        if (confirmation == 0) {
            return;
        }

        GameCharacter recipient = selectPartyMember(recipients);
        if (item instanceof Weapon weapon) {
            recipient.addWeaponToInventory(weapon);
            int equipNow = readOption(scanner, 0, 1,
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

        gold -= offer.getPrice();
        shopStock.remove(itemIndex);
        System.out.println(BRIGHT_GREEN + "[SHOP] " + itemName(item) + " added to " +
                recipient.getName() + "'s inventory. " + offer.getPrice() +
                " gold spent; party total: " + gold + " gold." + RESET);
    }

    private List<GameCharacter> getCharactersWithCrystalSpace() {
        List<GameCharacter> available = new ArrayList<>();
        for (GameCharacter character : party) {
            if (character.getCrystal(0) == null || character.getCrystal(1) == null) {
                available.add(character);
            }
        }
        return available;
    }

    private String itemName(Object item) {
        if (item instanceof Weapon weapon) {
            return weapon.getName();
        }
        return ((Crystal) item).getName();
    }

    private void equipStoredWeapon() {
        List<GameCharacter> candidates = new ArrayList<>();
        for (GameCharacter character : party) {
            if (!character.getWeaponInventory().isEmpty()) {
                candidates.add(character);
            }
        }
        if (candidates.isEmpty()) {
            System.out.println(GOLD + "[SHOP] No stored weapons are available." + RESET);
            return;
        }

        GameCharacter recipient = selectPartyMember(candidates);
        List<Weapon> inventory = recipient.getWeaponInventory();
        for (int i = 0; i < inventory.size(); i++) {
            System.out.println(GOLD + "[" + (i + 1) + "] " + BRIGHT_WHITE +
                    inventory.get(i).getName() + " (Lv." + inventory.get(i).getLevel() + ")" + RESET);
        }
        int weaponIndex = readOption(scanner, 1, inventory.size(),
                TURQUOISE + "[SHOP] Select a stored weapon: " + RESET) - 1;
        Weapon selectedWeapon = inventory.get(weaponIndex);
        System.out.println(GRAY + "Current weapon: " +
                (recipient.getEquippedWeapon() == null ? "None" : recipient.getEquippedWeapon().getName()) +
                ". New weapon: " + selectedWeapon.getName() + RESET);
        int confirm = readOption(scanner, 0, 1,
                TURQUOISE + "[SHOP] Equip this weapon? [1] Yes [0] No: " + RESET);
        if (confirm == 1) {
            recipient.equipWeaponFromInventory(weaponIndex);
        }
    }

    // =========================================================================
    // COMBATE ENEMIGOS, EFECTOS Y CRISTALES
    // =========================================================================
    private boolean runStageCombat(List<Enemy> enemies, boolean isBoss) {
        //si es un boss, printear un mensaje diferente
        if (isBoss) {
            System.out.println(CRIMSON + "\n======================================================" + RESET);
            System.out.println(BRIGHT_RED + "   [WORLD BOSS] " + BRIGHT_WHITE + enemies.get(0).getName() + BRIGHT_RED + " APPEARS!" + RESET);
            System.out.println(CRIMSON + "======================================================" + RESET);
        } else {
            System.out.println(BRIGHT_RED + "\n[AMBUSH] " + enemies.size() + " hostiles detected in formation!" + RESET);
        }
        pause(700);

        //El combate continúa mientras haya personajes vivos y enemigos vivos
        while (hasLivingPartyMembers() && hasLivingEnemies(enemies)) {
            while (combatActorIndex < party.size() && hasLivingEnemies(enemies)) {
                GameCharacter character = party.get(combatActorIndex);
                if (!character.isAlive()) {
                    combatActorIndex++;
                    combatEffectsProcessed = false;
                    continue;
                }

                if (!combatEffectsProcessed) {
                    //Procesar los efectos de estado que tenga activo el personaje
                    character.processEffects();

                    //Si los efectos han provocado su muerte, no podrá realizar ninguna acción
                    if (!character.isAlive()) {
                        combatActorIndex++;
                        continue;
                    }

                    //Comprobamos si el personaje tiene permitido atacar durante este turno
                    if (!character.getCanAttack()) {
                        System.out.println(character.getName() + " is unable to act this turn!");
                        combatActorIndex++;
                        continue;
                    }
                    combatEffectsProcessed = true;
                }

                List<Enemy> aliveEnemies = getAliveEnemies(enemies);
                showCombatStatus(character, aliveEnemies);
                boolean actionTaken = takeCharacterTurn(character, aliveEnemies);
                if (saveAndExit) {
                    return false;
                }
                if (!actionTaken) {
                    continue;
                }
                collectDefeatedEnemyGold(enemies);
                combatActorIndex++;
                combatEffectsProcessed = false;
                pause(700);
            }

            if (!hasLivingEnemies(enemies)) {
                break;
            }

            //Cada enemigo elige un objetivo vivo para que la party comparta la presión del combate.
            for (Enemy enemy : getAliveEnemies(enemies)) {

                //Obtenemos los personajes que siguen vivos para que los enemigos puedan atacarlos
                List<GameCharacter> livingParty = getLivingPartyMembers();

                //Si no quedan personajes vivos, terminamos la fase enemiga
                if (livingParty.isEmpty()) {
                    break;
                }

                //efectos de estado enemigos
                enemy.processEffects();

                //si muere por efecto de estado, no permitir hacer acci´n
                if (!enemy.isAlive()) {
                    awardGoldForDefeatedEnemy(enemy);
                    System.out.println(BRIGHT_YELLOW + "[EFFECT FINISH] " + enemy.getName() + " succumbed to status effects!" + RESET);
                    continue;
                }


                //Seleccionamos aleatoriamente a uno de los personajes vivos como objetivo
                GameCharacter target = livingParty.get(ThreadLocalRandom.current().nextInt(livingParty.size()));

                //Ejecutamos el turno del enemigo contra el personaje seleccionado
                System.out.print(CRIMSON);
                enemy.takeTurn(target);
                System.out.print(RESET);

                // Restauramos la posibilidad de atacar del enemigo para su siguiente turno.
                enemy.setCanAttack(true);
                pause(600);     //pausita
            }

            combatActorIndex = 0;
            combatEffectsProcessed = false;
        }

        //Devolvemos true si al terminar el combate queda algún personaje vivo.
        return hasLivingPartyMembers();
    }

    //Mostramos por pantalla la información del personaje que está jugando y los enemigos disponibles
    private void showCombatStatus(GameCharacter character, List<Enemy> aliveEnemies) {
        System.out.println(TURQUOISE + "\n------------------------------------------------------" + RESET);

        //Mostramos las estadísticas del personaje que tiene actualmente el turno
        System.out.println(BRIGHT_WHITE + character + RESET);

        // Si el personaje tiene algún efecto activo, mostramos su nombre
        if (character.getCurrentEffect() != null) {
            System.out.println(VIOLET + "  [ACTIVE STATUS] " + character.getCurrentEffect().getName() + RESET);
        }

        System.out.println(TURQUOISE + "------------------------------------------------------" + RESET);
        System.out.println(BRIGHT_RED + "ACTIVE HOSTILES:" + RESET);

        // Recorremos los enemigos vivos para mostrar su información.
        for (int i = 0; i < aliveEnemies.size(); i++) {

            Enemy enemy = aliveEnemies.get(i);
            //comprobar si tiene un efecto de estado activo
            String effectTag = (enemy.getCurrentEffect() != null)
                    ? VIOLET + " [" + enemy.getCurrentEffect().getName() + "]" + RESET
                    : "";
            //mostrar nombre, nivel, vida, y efectos
            System.out.println("  " + GOLD + "[" + (i + 1) + "] " + ORANGE + enemy.getName() +
                    GRAY + " (Lv." + enemy.getLevel() + ")" +
                    RESET + " -> HP: " + CRIMSON + enemy.getCurrentHealth() + "/" + enemy.getMaxHealth() + RESET + effectTag);
        }
        System.out.println(TURQUOISE + "------------------------------------------------------" + RESET);
    }

    //Mostramos las acciones disponibles para el personaje que tiene el turno
    private boolean takeCharacterTurn(GameCharacter character, List<Enemy> aliveEnemies) {

        System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Attack Target" + RESET);
        System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Use Crystal from Belt" + RESET);
        if (hasSpecialAbility(character) && character.getCanAttack()) {
            System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Use " + specialAbilityName(character)
                    + " [AVAILABLE]" + RESET);
        } else {
            System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Use Special Ability [UNAVAILABLE]" + RESET);
        }
        System.out.println(GOLD + "[4] " + BRIGHT_WHITE + "Save and quit" + RESET);
        showSpecialAbilityInfo(character);

        int action = readOption(scanner, 1, 4,
                TURQUOISE + "\n[COMBAT LINK] " + BRIGHT_WHITE + character.getName() + ", choose action (1-4): " + RESET);
        if (action == 4) {
            return saveAndQuit();
        }

        if (action == 1) {          //======== ATACAR
            attackSelectedEnemy(character, aliveEnemies);

        } else if (action == 2) {   //======== UTILIZAR CRISTAL
            System.out.println(CYAN);
            character.showCrystals();
            System.out.println("  [0] Cancel (Attack instead)" + RESET);

            int slotChoice = readOption(scanner, 0, 2,
                    TURQUOISE + "[CRYSTAL BELT] " + BRIGHT_WHITE + "Select crystal slot (1-2) or 0 to attack: " + RESET);

            // Utilizamos el cristal seleccionado del cinturón del personaje.
            if (slotChoice == 0) {
                attackSelectedEnemy(character, aliveEnemies.get(0));
            } else {
                System.out.print(LIME);
                character.useCrystal(slotChoice - 1);
                System.out.print(RESET);
            }
        } else {
            if (!hasSpecialAbility(character)) {
                System.out.println(CRIMSON + "[SPECIAL ABILITY] This character has no special ability." + RESET);
                return false;
            }
            if (!character.getCanAttack()) {
                System.out.println(CRIMSON + "[SPECIAL ABILITY] Unavailable: this character cannot act this turn." + RESET);
                return false;
            }

            GameCharacter target = character instanceof Heathcliff
                    ? character : selectEnemy(aliveEnemies, "Select enemy for special ability");
            System.out.print(BRIGHT_GREEN);
            character.specialAbility(target);
            System.out.print(RESET);
        }
        return true;
    }

    private boolean hasSpecialAbility(GameCharacter character) {
        return character instanceof Kirito || character instanceof Asuna
                || character instanceof Klein || character instanceof Heathcliff;
    }

    private void showSpecialAbilityInfo(GameCharacter character) {
        if (!hasSpecialAbility(character)) {
            System.out.println(GRAY + "[SPECIAL ABILITY] Unavailable: no special ability is implemented for this character." + RESET);
            return;
        }
        if (!character.getCanAttack()) {
            System.out.println(CRIMSON + "[SPECIAL ABILITY] Unavailable: a status effect prevents this character from acting." + RESET);
            return;
        }

        System.out.println(BRIGHT_GREEN + "[SPECIAL ABILITY AVAILABLE] " + specialAbilityName(character) + RESET);
        if (character instanceof Kirito) {
            System.out.println("Effect: Four hits dealing half of base damage each; Kirito receives Fatigue for 2 turns.");
            System.out.println("Type: Damage + self-debuff | Target: One enemy | Cost: None; must be able to act.");
        } else if (character instanceof Asuna) {
            System.out.println("Effect: Deals twice base damage and inflicts Bleed (8% of current HP for 3 turns).");
            System.out.println("Type: Damage + debuff | Target: One enemy | Cost: None; must be able to act.");
        } else if (character instanceof Klein) {
            System.out.println("Effect: Deals base damage + 5; 50% chance to inflict Paralysis for 2 turns.");
            System.out.println("Type: Damage + possible debuff | Target: One enemy | Cost: None; must be able to act.");
        } else if (character instanceof Heathcliff) {
            System.out.println("Effect: Restores 25 HP and removes Heathcliff's active effects.");
            System.out.println("Type: Healing + status removal | Target: Self | Cost: None; must be able to act.");
        }
    }

    private String specialAbilityName(GameCharacter character) {
        if (character instanceof Kirito) {
            return "Starburst Stream";
        }
        if (character instanceof Asuna) {
            return "Flash Penetrator";
        }
        if (character instanceof Klein) {
            return "Iai Strike";
        }
        return "Immortal Object";
    }

    //[Permite atacar seleccionando un enemigo de la lista de enemigos vivos]
    private void attackSelectedEnemy(GameCharacter character, List<Enemy> aliveEnemies) {
        attackSelectedEnemy(character, selectEnemy(aliveEnemies, "Select enemy to attack"));
    }

    //[Ejecuta el ataque del personaje contra el enemigo seleccionado]
    private void attackSelectedEnemy(GameCharacter character, Enemy target) {
        System.out.print(BRIGHT_GREEN);
        character.attack(target);
        System.out.print(RESET);
        if (!target.isAlive()) {
            System.out.println(BRIGHT_YELLOW + "[TARGET ELIMINATED] " + target.getName() + " shattered into polygons!" + RESET);
        }
    }

    //[Permite seleccionar un enemigo de la lista mediante su posición]
    private Enemy selectEnemy(List<Enemy> aliveEnemies, String prompt) {
        if (aliveEnemies.size() == 1) {
            return aliveEnemies.get(0);
        }
        int targetIndex = readOption(scanner, 1, aliveEnemies.size(),
                TURQUOISE + "[TARGET LOCK] " + BRIGHT_WHITE + prompt + " (1-" + aliveEnemies.size() + "): " + RESET);
        return aliveEnemies.get(targetIndex - 1);
    }

    // =========================================================================
    // GESTIÓN DE RECOMPENSAS DEVUELTAS POR CHEST.OPEN()
    // =========================================================================
    private void handleChestRewards(List<Object> rewards) {
        for (Object item : rewards) {
            List<GameCharacter> livingParty = getLivingPartyMembers();
            if (livingParty.isEmpty()) {
                return;
            }
            GameCharacter recipient = selectPartyMember(livingParty);
            if (item instanceof Weapon newWeapon) {
                System.out.println(GRAY + recipient.getName() + "'s current weapon: " +
                        (recipient.getEquippedWeapon() != null ? recipient.getEquippedWeapon() : "None") + RESET);
                System.out.println(GOLD + "[1] " + BRIGHT_GREEN + "Equip " + newWeapon.getName() + RESET);
                System.out.println(GOLD + "[2] " + GRAY + "Discard weapon" + RESET);

                int choice = readOption(scanner, 1, 2,
                        TURQUOISE + "[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Equip new weapon? (1 or 2): " + RESET);

                if (choice == 1) {
                    System.out.print(BRIGHT_GREEN);
                    recipient.equipWeapon(newWeapon);
                    System.out.print(RESET);
                }

            } else if (item instanceof Crystal crystal) {
                System.out.print(LIME);
                boolean stored = recipient.addCrystal(crystal);
                System.out.print(RESET);

                if (!stored) {
                    System.out.println(GOLD + "[SYSTEM NOTICE] " + recipient.getName() +
                            "'s belt is full! Use a crystal in combat to free up space." + RESET);
                }
            }
        }
    }

    //[Mostramos los miembros disponibles de la party para elegir quién recibe un objeto]
    private GameCharacter selectPartyMember(List<GameCharacter> candidates) {
        System.out.println(TURQUOISE + "[PARTY] Choose who receives the reward:" + RESET);
        for (int i = 0; i < candidates.size(); i++) {
            System.out.println(GOLD + "[" + (i + 1) + "] " + BRIGHT_WHITE + candidates.get(i).getName() + RESET);
        }
        int choice = readOption(scanner, 1, candidates.size(),
                TURQUOISE + "[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select party member (1-" + candidates.size() + "): " + RESET);
        return candidates.get(choice - 1);
    }

    //[Nos devuelve si sigue habiendo enemigos vivos]
    private boolean hasLivingEnemies(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) return true;
        }
        return false;
    }

    //[Nos devuelve los enemigos vivos]
    private List<Enemy> getAliveEnemies(List<Enemy> enemies) {
        List<Enemy> alive = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                alive.add(enemy);
            }
        }
        return alive;
    }

    //[Booleano que nos dice si hay algun personaje vivo de la party]
    private boolean hasLivingPartyMembers() {
        for (GameCharacter character : party) {
            if (character.isAlive()) {
                return true;
            }
        }
        return false;
    }

    //[Nos devuelve los personajes vivos de la party]
    private List<GameCharacter> getLivingPartyMembers() {
        List<GameCharacter> living = new ArrayList<>();
        for (GameCharacter character : party) {
            if (character.isAlive()) {
                living.add(character);
            }
        }
        return living;
    }

    //[Mensaje de party derrotada]
    private void showGameOver() {
        System.out.println(CRIMSON + "\n======================================================" + RESET);
        System.out.println(BRIGHT_RED + "                   PARTY DEFEATED                    " + RESET);
        System.out.println(GRAY + "       Your party shattered into blue polygons...     " + RESET);
        System.out.println(CRIMSON + "======================================================" + RESET);
    }
}