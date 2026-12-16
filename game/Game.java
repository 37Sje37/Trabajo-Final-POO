package game;

import characters.GameCharacter;
import characters.enemies.Enemy;
import characters.enemies.factory.EnemyFactory;
import items.chest.Chest;
import items.crystals.Crystal;
import items.crystals.HealingCrystal;
import items.weapon.Weapon;
import game.save.GameSaveManager;
import game.save.GameSaveManager.SaveException;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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

    //Mundo y sector dnd se encuentra la party
    private int currentWorld = 1;
    private int currentStage = 1;
    private boolean inCombat;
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
        while (true) {
            System.out.print(TURQUOISE + "[SAVE SYSTEM] Folder path (blank to cancel): " + RESET);
            String folderPath = scanner.nextLine().trim();
            if (folderPath.isEmpty()) {
                return null;
            }

            File directory;
            try {
                directory = new File(folderPath);
                if (directory.exists() && !directory.isDirectory()) {
                    System.out.println(CRIMSON + "[SAVE SYSTEM] The selected path is not a folder." + RESET);
                    continue;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] Invalid folder path." + RESET);
                continue;
            }

            if (!directory.exists()) {
                System.out.println(GOLD + "[SAVE SYSTEM] Folder does not exist." + RESET);
                int create = readOption(scanner, 0, 1,
                        TURQUOISE + "[SAVE SYSTEM] Create it? [1] Yes [0] Cancel: " + RESET);
                if (create == 0) {
                    return null;
                }
                try {
                    if (!directory.mkdirs() && !directory.isDirectory()) {
                        System.out.println(CRIMSON + "[SAVE SYSTEM] Could not create the folder." + RESET);
                        continue;
                    }
                } catch (SecurityException e) {
                    System.out.println(CRIMSON + "[SAVE SYSTEM] Permission denied while creating the folder." + RESET);
                    continue;
                }
            }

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
            System.out.print(TURQUOISE + "[SAVE SYSTEM] Absolute .sao file path (blank to cancel): " + RESET);
            String path = scanner.nextLine().trim();
            if (path.isEmpty()) {
                return null;
            }

            File saveFile;
            try {
                saveFile = new File(path);
            } catch (IllegalArgumentException | SecurityException e) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] Invalid file path." + RESET);
                continue;
            }
            if (!saveFile.isAbsolute() || !path.toLowerCase(java.util.Locale.ROOT).endsWith(".sao")) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] Enter an absolute path to a .sao file." + RESET);
                continue;
            }

            if (!saveFile.isFile()) {
                if (saveManager.hasBackup(saveFile)) {
                    System.out.println(GOLD + "[SAVE SYSTEM] Main save is missing; a backup is available." + RESET);
                    GameSaveManager.LoadedGame recovered = loadBackup(saveFile);
                    if (recovered != null) {
                        return recovered;
                    }
                } else {
                    System.out.println(CRIMSON + "[SAVE SYSTEM] Save file not found." + RESET);
                }
                continue;
            }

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
                    currentEnemies, combatActorIndex, combatEffectsProcessed);
            System.out.println(BRIGHT_GREEN + "[SAVE SYSTEM] Game saved to " + saveFile.getAbsolutePath() + RESET);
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
        inCombat = loaded.inCombat;
        combatActorIndex = loaded.actorIndex;
        combatEffectsProcessed = loaded.effectsProcessed;
        saveAndExit = false;
    }

    // =========================================================================
    // PROGRESIÓN POR LOS MUNDOS Y SUS FASES
    // =========================================================================
    private void playAdventure() {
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

                if (currentWorld == EnemyFactory.WORLD_COUNT) {
                    System.out.println(BRIGHT_YELLOW + "You have conquered every available world!" + RESET);
                    return;
                }

                int completedWorld = currentWorld;
                currentWorld++;
                currentStage = 1;
                System.out.println(BRIGHT_GREEN + "[WORLD PROGRESSION] World " + currentWorld +
                        " unlocked after completing World " + completedWorld + "." + RESET);
                System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Enter World " + currentWorld + RESET);
                System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Save and quit" + RESET);
                System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Exit Game)" + RESET);

                int nextWorldChoice = readOption(scanner, 0, 2,
                        TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select action (0-2): " + RESET);
                if (nextWorldChoice == 0) {
                    System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Disconnecting NerveGear..." + RESET);
                    return;
                } else if (nextWorldChoice == 2) {
                    saveAndQuit();
                    if (saveAndExit) {
                        return;
                    }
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
        System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Use Special Ability" + RESET);
        System.out.println(GOLD + "[4] " + BRIGHT_WHITE + "Save and quit" + RESET);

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
        } else {            //======== HABILIDAD ESPECIAL

            //Si elige su habilidad especial, seleccionamos el enemigo que recibirá el ataqu
            Enemy target = selectEnemy(aliveEnemies, "Select enemy for special ability");
            //Ejecutamos la ulti del personaje contra el objetivo seleccionado
            System.out.print(BRIGHT_GREEN);
            character.specialAbility(target);
            System.out.print(RESET);
        }
        return true;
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