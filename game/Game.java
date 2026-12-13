package game;

import characters.GameCharacter;
import characters.enemies.Enemy;
import characters.enemies.factory.EnemyFactory;
import items.chest.Chest;
import items.crystals.Crystal;
import items.crystals.HealingCrystal;
import items.weapon.Weapon;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ThreadLocalRandom;

import static ornaments.Colors.*;
import static staticMethods.staticMethods.pause;
import static staticMethods.staticMethods.readOption;

public class Game {

    private final Scanner scanner;
    private final List<GameCharacter> party = new ArrayList<>(); //Lista de los peronsajes que formarán la party

    //Mundo y sector dnd se encuentra la party
    private int currentWorld = 1;
    private int currentStage = 1;

    public Game() {
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        System.out.println(TURQUOISE + "\n======================================================" + RESET);
        System.out.println(BRIGHT_CYAN + "           LINK START... NERVGEAR ONLINE              " + RESET);
        System.out.println(TURQUOISE + "======================================================" + RESET);
        System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Create Party (Start World 1 - Sector 1-1)" + RESET);
        System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Disconnect NerveGear)" + RESET);

        int option = readOption(scanner, 0, 1, TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select boot mode (0 or 1): " + RESET);

        if (option == 0) {
            System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Terminating neural link... See you in the real world." + RESET);
            pause(800);
            scanner.close();
            return;
        }

        //======== ELECCIÓN DE CUANTOS PERSONAJES FORMARÁN LA PARTY (1 al 4)
        int partySize = 0;

        //comproobación de que se pone minimo 1 y maximo 4
        while (partySize < 1 || partySize > 4) {
            System.out.print(TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "How many characters will join your party (1-4)? " + RESET);
            partySize = scanner.nextInt();

            if (partySize < 1 || partySize > 4) {
                System.out.println(RED + "Please enter a number between 1 and 4" + RESET);
            }
        }

        //******** CREADOR DE PERSONAJES
        CharacterCreator creator = new CharacterCreator(scanner);

        //crear tantos personajes como el usuario haya indicado
        for (int i = 0; i < partySize; i++) {
            System.out.println(BRIGHT_CYAN + "\n[PARTY CREATION] Character " + (i + 1) + " of " + partySize + RESET); //que personaje y cuantos quedan
            GameCharacter character = creator.create(); //crar el personaje usando el creador existente
            character.addCrystal(new HealingCrystal()); //añadirle un cristal curativo
            party.add(character);   //añadir el personaje a la lista de party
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

        playWorldOne();
        scanner.close();
    }

    // =========================================================================
    // MUNDO 1 COMPLETO (FASES 1-1, 1-2 Y 1-3 BOSS)
    // =========================================================================
    private void playWorldOne() {
        final int STAGES_PER_WORLD = 3; //secotres por mundo

        System.out.println(BRIGHT_CYAN + "\n======================================================" + RESET);
        System.out.println(BRIGHT_YELLOW + "         WORLD " + currentWorld + ": AINCRAD FRONTIER SECTORS          " + RESET);
        System.out.println(BRIGHT_CYAN + "======================================================" + RESET);
        pause(800);

        EnemyFactory worldFactory = EnemyFactory.getFactoryForWorld(currentWorld);

        //mientras haya stages y personajes vivos:
        while (currentStage <= STAGES_PER_WORLD && hasLivingPartyMembers()) {
            boolean isBossStage = (currentStage == STAGES_PER_WORLD);
            int effectiveFloor = (currentWorld - 1) * STAGES_PER_WORLD + currentStage;

            System.out.println(TURQUOISE + "\n>>> ENTERING SECTOR " + currentWorld + "-" + currentStage +
                    (isBossStage ? CRIMSON + " [BOSS CHAMBER]" : "") + TURQUOISE + " <<<" + RESET);
            pause(700);

            List<Enemy> stageEnemies = worldFactory.createStageEncounter(currentWorld, currentStage);
            boolean stageCleared = runStageCombat(stageEnemies, isBossStage);

            if (!stageCleared) {
                showGameOver();
                return;
            }

            //Limpiamos estados alterados al acabar el combate
            for (GameCharacter character : party) {
                character.clearEffects();
            }

            //Recompensa de XP por superar el sector
            //Los jefes proporcionan + experiencia que los enemigos normales
            int xpReward = isBossStage ? 180 : 85;
            System.out.println(BRIGHT_CYAN + "\n[SECTOR " + currentWorld + "-" + currentStage + " CLEARED]" + RESET);

            //Darle la exp a cada uno de los miembros vivos
            for (GameCharacter character : getLivingPartyMembers()) {
                character.gainXp(xpReward);
            }
            pause(700);

            //creación del cofre correspondiente al piso y damos las recompensas obtenidas
            Chest chest = new Chest(effectiveFloor, isBossStage);
            handleChestRewards(chest.open());

            //Si no estamos en el último sector, permitimos continuar hacia el siguiente
            if (currentStage < STAGES_PER_WORLD) {

                //Recuperación de parte de la vida de cada personaje que siga vivo
                for (GameCharacter character : getLivingPartyMembers()) {
                    character.heal(character.getMaxHealth() / 3);
                }

                //pasaar al siguiente sector
                currentStage++;

                System.out.println(TURQUOISE + "\n[CARDINAL SYSTEM] Next sector (" + currentWorld + "-" + currentStage + ") unlocked." + RESET);
                System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Advance to Sector " + currentWorld + "-" + currentStage + RESET);
                System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Exit Game)" + RESET);

                int nextChoice = readOption(scanner, 0, 1, TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select action (0 or 1): " + RESET);
                if (nextChoice == 0) {
                    System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Disconnecting NerveGear..." + RESET);
                    return;
                }
            } else {
                System.out.println(GOLD + "\n======================================================" + RESET);
                System.out.println(BRIGHT_YELLOW + "        WORLD " + currentWorld + " CONQUERED! BOSS DEFEATED!          " + RESET);
                System.out.println(GOLD + "======================================================" + RESET);
                break;
            }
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

            //Cada personaje vivo tiene su propio turno antes de la fase enemiga
            for (GameCharacter character : party) {
                //Si el personaje está muerto o ya no quedan enemigos, saltamos su turno
                if (!character.isAlive() || !hasLivingEnemies(enemies)) {
                    continue;
                }

                //Procesar los efectos de estado que tenga activo el personaje
                character.processEffects();

                //Si los efectos han provocado su muerte, no podrá realizar ninguna acción
                if (!character.isAlive()) {
                    continue;
                }

                //Comprobamos si el personaje tiene permitido atacar durante este turno
                if (!character.getCanAttack()) {
                    System.out.println(character.getName() + " is unable to act this turn!");
                    continue;
                }

                List<Enemy> aliveEnemies = getAliveEnemies(enemies);    //cogemos los enemigos vivos
                showCombatStatus(character, aliveEnemies);              //motrar el estado de los personajes y enemigos
                takeCharacterTurn(character, aliveEnemies);             // permitimos que el perosnaje seleccione y relice su aación
                pause(700);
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
    private void takeCharacterTurn(GameCharacter character, List<Enemy> aliveEnemies) {

        System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Attack Target" + RESET);
        System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Use Crystal from Belt" + RESET);
        System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Use Special Ability" + RESET);

        int action = 0; //variable auxiliar
        //pedir al usuario una opcion
        while (action < 1 || action > 3) {
            System.out.print(TURQUOISE + "\n[COMBAT LINK] " + BRIGHT_WHITE + character.getName() + ", choose combat action (1, 2 or 3): " + RESET);
            action = scanner.nextInt();

            //si no es valida...
            if (action < 1 || action > 3) {
                System.out.println(RED + "Please choose an action between 1 and 3." + RESET);
            }
        }

        if (action == 1) {          //======== ATACAR
            attackSelectedEnemy(character, aliveEnemies);

        } else if (action == 2) {   //======== UTILIZAR CRISTAL
            System.out.println(CYAN);
            character.showCrystals();
            System.out.println("  [0] Cancel (Attack instead)" + RESET);

            int slotChoice = -1; //auxiliar
            while (slotChoice < 0 || slotChoice > 2) {
                System.out.print(TURQUOISE + "[CRYSTAL BELT] " + BRIGHT_WHITE + "Select crystal slot (1-2) or 0 to attack: " + RESET);
                slotChoice = scanner.nextInt();

                //comprobar
                if (slotChoice < 0 || slotChoice > 2) {
                    System.out.println(RED + "Please choose 0, 1 or 2." + RESET);
                }
            }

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

                int choice = 0;

                while (choice < 1 || choice > 2) {
                    System.out.print(TURQUOISE + "[CARDINAL SYSTEM] " + BRIGHT_WHITE
                            + "Equip new weapon? (1 or 2): " + RESET);

                    choice = scanner.nextInt();

                    if (choice < 1 || choice > 2) {
                        System.out.println(RED + "Please choose 1 or 2." + RESET);
                    }
                }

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