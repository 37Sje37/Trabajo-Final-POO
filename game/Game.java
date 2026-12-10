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

import static ornaments.Colors.*;
import static staticMethods.staticMethods.pause;
import static staticMethods.staticMethods.readOption;

public class Game {

    private final Scanner scanner;
    private GameCharacter player;
    private int currentWorld = 1;
    private int currentStage = 1;

    public Game() {
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        System.out.println(TURQUOISE + "\n======================================================" + RESET);
        System.out.println(BRIGHT_CYAN + "           LINK START... NERVGEAR ONLINE              " + RESET);
        System.out.println(TURQUOISE + "======================================================" + RESET);
        System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "New Avatar (Start World 1 - Sector 1-1)" + RESET);
        System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Disconnect NerveGear)" + RESET);

        int option = readOption(scanner, 0, 1, TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select boot mode (0 or 1): " + RESET);

        if (option == 0) {
            System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Terminating neural link... See you in the real world." + RESET);
            pause(800);
            scanner.close();
            return;
        }

        CharacterCreator creator = new CharacterCreator(scanner);
        this.player = creator.create();
        this.currentWorld = 1;
        this.currentStage = 1;

        // Cristal inicial de cortesía en el cinturón del jugador
        this.player.addCrystal(new HealingCrystal());

        playWorldOne();
        scanner.close();
    }

    // =========================================================================
    // MUNDO 1 COMPLETO (FASES 1-1, 1-2 Y 1-3 BOSS)
    // =========================================================================
    private void playWorldOne() {
        final int STAGES_PER_WORLD = 3;

        System.out.println(BRIGHT_CYAN + "\n======================================================" + RESET);
        System.out.println(BRIGHT_YELLOW + "         WORLD " + currentWorld + ": AINCRAD FRONTIER SECTORS          " + RESET);
        System.out.println(BRIGHT_CYAN + "======================================================" + RESET);
        pause(800);

        EnemyFactory worldFactory = EnemyFactory.getFactoryForWorld(currentWorld);

        while (currentStage <= STAGES_PER_WORLD && player.isAlive()) {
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

            // Limpiamos estados alterados al acabar el combate
            player.clearEffects();

            // Recompensa de XP por superar el sector
            int xpReward = isBossStage ? 180 : 85;
            System.out.println(BRIGHT_CYAN + "\n[SECTOR " + currentWorld + "-" + currentStage + " CLEARED]" + RESET);
            player.gainXp(xpReward);
            pause(700);

            // Abrimos tu clase Chest real y procesamos las recompensas
            Chest chest = new Chest(effectiveFloor, isBossStage);
            handleChestRewards(chest.open());

            if (currentStage < STAGES_PER_WORLD) {
                int safeZoneHeal = player.getMaxHealth() / 3;
                player.heal(safeZoneHeal);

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
    // COMBATE CON TUS ENEMY REALES, EFECTOS Y CRISTALES
    // =========================================================================
    private boolean runStageCombat(List<Enemy> enemies, boolean isBoss) {
        if (isBoss) {
            System.out.println(CRIMSON + "\n======================================================" + RESET);
            System.out.println(BRIGHT_RED + "   [WORLD BOSS] " + BRIGHT_WHITE + enemies.get(0).getName() + BRIGHT_RED + " APPEARS!" + RESET);
            System.out.println(CRIMSON + "======================================================" + RESET);
        } else {
            System.out.println(BRIGHT_RED + "\n[AMBUSH] " + enemies.size() + " hostiles detected in formation!" + RESET);
        }
        pause(700);

        while (player.isAlive() && hasLivingEnemies(enemies)) {
            // 1. Procesar efectos activos al inicio del turno del jugador
            player.processEffects();
            if (!player.isAlive()) break;

            List<Enemy> aliveEnemies = getAliveEnemies(enemies);

            // Mostrar estado actual
            System.out.println(TURQUOISE + "\n------------------------------------------------------" + RESET);
            System.out.println(BRIGHT_WHITE + player + RESET);
            if (player.getCurrentEffect() != null) {
                System.out.println(VIOLET + "  [ACTIVE STATUS] " + player.getCurrentEffect().getName() + RESET);
            }
            System.out.println(TURQUOISE + "------------------------------------------------------" + RESET);
            System.out.println(BRIGHT_RED + "ACTIVE HOSTILES:" + RESET);
            for (int i = 0; i < aliveEnemies.size(); i++) {
                Enemy enemy = aliveEnemies.get(i);
                String effectTag = (enemy.getCurrentEffect() != null)
                        ? VIOLET + " [" + enemy.getCurrentEffect().getName() + "]" + RESET
                        : "";
                System.out.println("  " + GOLD + "[" + (i + 1) + "] " + ORANGE + enemy.getName() +
                        GRAY + " (Lv." + enemy.getLevel() + ")" +
                        RESET + " -> HP: " + CRIMSON + enemy.getCurrentHealth() + "/" + enemy.getMaxHealth() + RESET + effectTag);
            }
            System.out.println(TURQUOISE + "------------------------------------------------------" + RESET);

            // Turno del jugador
            System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Attack Target" + RESET);
            System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Use Crystal from Belt" + RESET);
            System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Use Special Ability" + RESET);

            int action = readOption(scanner, 1, 3, TURQUOISE + "\n[COMBAT LINK] " + BRIGHT_WHITE + "Choose combat action (1, 2 or 3): " + RESET);

            if (action == 1) {
                Enemy target;
                if (aliveEnemies.size() == 1) {
                    target = aliveEnemies.get(0);
                } else {
                    int targetIndex = readOption(scanner, 1, aliveEnemies.size(),
                            TURQUOISE + "[TARGET LOCK] " + BRIGHT_WHITE + "Select enemy to attack (1-" + aliveEnemies.size() + "): " + RESET);
                    target = aliveEnemies.get(targetIndex - 1);
                }

                System.out.print(BRIGHT_GREEN);
                player.attack(target);
                System.out.print(RESET);

                if (!target.isAlive()) {
                    System.out.println(BRIGHT_YELLOW + "[TARGET ELIMINATED] " + target.getName() + " shattered into polygons!" + RESET);
                }
            } else if (action == 2) {
                System.out.println(CYAN);
                player.showCrystals();
                System.out.println("  [0] Cancel (Attack instead)" + RESET);

                int slotChoice = readOption(scanner, 0, 2, TURQUOISE + "[CRYSTAL BELT] " + BRIGHT_WHITE + "Select crystal slot (1-2) or 0 to attack: " + RESET);
                if (slotChoice == 0) {
                    Enemy target = aliveEnemies.get(0);
                    System.out.print(BRIGHT_GREEN);
                    player.attack(target);
                    System.out.print(RESET);
                } else {
                    System.out.print(LIME);
                    player.useCrystal(slotChoice - 1);
                    System.out.print(RESET);
                }
            } else {
                Enemy target;
                if (aliveEnemies.size() == 1) {
                    target = aliveEnemies.get(0);
                } else {
                    int targetIndex = readOption(scanner, 1, aliveEnemies.size(),
                            TURQUOISE + "[TARGET LOCK] " + BRIGHT_WHITE + "Select enemy for special ability (1-" + aliveEnemies.size() + "): " + RESET);
                    target = aliveEnemies.get(targetIndex - 1);
                }

                System.out.print(BRIGHT_GREEN);
                player.specialAbility(target);
                System.out.print(RESET);
            }

            player.setCanAttack(true);
            pause(700);

            // 2. Turno de todos los enemigos vivos
            for (Enemy enemy : getAliveEnemies(enemies)) {
                if (!player.isAlive()) break;

                enemy.processEffects();
                if (!enemy.isAlive()) {
                    System.out.println(BRIGHT_YELLOW + "[EFFECT FINISH] " + enemy.getName() + " succumbed to status effects!" + RESET);
                    continue;
                }

                System.out.print(CRIMSON);
                enemy.takeTurn(player);
                System.out.print(RESET);
                enemy.setCanAttack(true);
                pause(600);
            }
        }

        return player.isAlive();
    }

    // =========================================================================
    // GESTIÓN DE RECOMPENSAS DEVUELTAS POR CHEST.OPEN()
    // =========================================================================
    private void handleChestRewards(List<Object> rewards) {
        for (Object item : rewards) {
            if (item instanceof Weapon newWeapon) {
                System.out.println(GRAY + "Current weapon: " + (player.getEquippedWeapon() != null ? player.getEquippedWeapon() : "None") + RESET);
                System.out.println(GOLD + "[1] " + BRIGHT_GREEN + "Equip " + newWeapon.getName() + RESET);
                System.out.println(GOLD + "[2] " + GRAY + "Discard weapon" + RESET);

                int choice = readOption(scanner, 1, 2, TURQUOISE + "[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Equip new weapon? (1 or 2): " + RESET);
                if (choice == 1) {
                    System.out.print(BRIGHT_GREEN);
                    player.equipWeapon(newWeapon);
                    System.out.print(RESET);
                }
            } else if (item instanceof Crystal crystal) {
                System.out.print(LIME);
                boolean stored = player.addCrystal(crystal);
                System.out.print(RESET);

                if (!stored) {
                    System.out.println(GOLD + "[SYSTEM NOTICE] Belt full! Use a crystal in combat to free up space." + RESET);
                }
            }
        }
    }

    private boolean hasLivingEnemies(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) return true;
        }
        return false;
    }

    private List<Enemy> getAliveEnemies(List<Enemy> enemies) {
        List<Enemy> alive = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                alive.add(enemy);
            }
        }
        return alive;
    }

    private void showGameOver() {
        System.out.println(CRIMSON + "\n======================================================" + RESET);
        System.out.println(BRIGHT_RED + "                    YOU ARE DEAD                      " + RESET);
        System.out.println(GRAY + "       Your avatar shattered into blue polygons...    " + RESET);
        System.out.println(CRIMSON + "======================================================" + RESET);
    }
}