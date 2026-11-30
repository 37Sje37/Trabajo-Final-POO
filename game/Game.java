package game;

import characters.GameCharacter;
import characters.enemies.Enemy;
import characters.enemies.factory.EnemyFactory;
import items.Chest;
import items.crystals.Crystal;
import items.weapon.Weapon;
import levels.Dungeon;
import levels.Stage;

import java.util.List;
import java.util.Scanner;

import static ornaments.Colors.*;
import static staticMethods.staticMethods.readOption;

public class Game {

    private final Scanner scanner;
    private GameCharacter player;

    public Game() {
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        // 1. Fase de creación de avatar
        CharacterCreator creator = new CharacterCreator(scanner);
        this.player = creator.create();

        System.out.println(TURQUOISE + "\n======================================================" + RESET);
        System.out.println(BRIGHT_GREEN + "[AVATAR INITIALIZED] " + BRIGHT_WHITE + player + RESET);
        System.out.println(TURQUOISE + "======================================================\n" + RESET);

        // 2. Bucle principal del juego (pisos/combates)
        runCampaign();

        scanner.close();
    }

    private void runCampaign() {
        Dungeon dungeon = new Dungeon(3, 3);

        while (player.isAlive() && !dungeon.isCleared()) {
            int world = dungeon.getCurrentFloor().getFloorNumber();
            Stage stage = dungeon.getCurrentStage();
            EnemyFactory factory = EnemyFactory.getFactoryForWorld(world);
            List<Enemy> enemies = factory.createStageEncounter(world, stage.getStageNumber());

            System.out.println(TURQUOISE + "\n======================================================");
            System.out.println(BRIGHT_CYAN + "[MISSION] " + stage);
            System.out.println(GOLD + "Enemies: " + enemyNames(enemies) + RESET);

            fightEncounter(enemies);

            if (!player.isAlive()) {
                System.out.println(CRIMSON + "\n[SYSTEM] The avatar has fallen. Campaign ended." + RESET);
                return;
            }

            List<Object> loot = dungeon.advance(player.getEquippedWeapon());
            processLoot(loot);
        }

        if (dungeon.isCleared()) {
            System.out.println(BRIGHT_YELLOW + "\n[CAMPAIGN COMPLETE] You conquered Aincrad." + RESET);
        }
    }

    private void fightEncounter(List<Enemy> enemies) {
        while (player.isAlive() && enemies.stream().anyMatch(Enemy::isAlive)) {
            player.processEffects();
            for (Enemy enemy : enemies) {
                if (enemy.isAlive()) {
                    enemy.processEffects();
                }
            }

            printEncounterStatus(enemies);

            int action = readOption(scanner, 1, 4,
                    TURQUOISE + "[COMMAND] " + BRIGHT_WHITE +
                            "1: Attack  2: Use crystal  3: Status  4: Special: " + RESET);

            if (action == 2) {
                int slot = readOption(scanner, 1, 2,
                        TURQUOISE + "[CRYSTAL] " + BRIGHT_WHITE + "Select slot (1 or 2): " + RESET);
                player.useCrystal(slot - 1);
            } else if (action == 3) {
                showStatus(enemies);
            } else if (action == 4) {
                Enemy target = chooseTarget(enemies);
                if (target != null) {
                    player.specialAbility(target);
                }
            } else {
                Enemy target = chooseTarget(enemies);
                if (target != null) {
                    player.attack(target);
                }
            }

            if (!enemies.stream().anyMatch(Enemy::isAlive)) {
                break;
            }

            for (Enemy enemy : enemies) {
                if (enemy.isAlive() && player.isAlive()) {
                    enemy.takeTurn(player);
                }
            }

        }

        int xpReward = enemies.stream()
                .filter(enemy -> !enemy.isAlive())
                .mapToInt(Enemy::getXpReward)
                .sum();
        if (xpReward > 0) {
            player.gainXp(xpReward);
        }
    }

    private Enemy chooseTarget(List<Enemy> enemies) {
        List<Enemy> living = enemies.stream().filter(Enemy::isAlive).toList();
        if (living.isEmpty()) {
            return null;
        }
        if (living.size() == 1) {
            return living.get(0);
        }

        for (int i = 0; i < living.size(); i++) {
            System.out.println(GOLD + "[" + (i + 1) + "] " + BRIGHT_WHITE + living.get(i) + RESET);
        }
        int choice = readOption(scanner, 1, living.size(),
                TURQUOISE + "[TARGET] " + BRIGHT_WHITE + "Select enemy: " + RESET);
        return living.get(choice - 1);
    }

    private void printEncounterStatus(List<Enemy> enemies) {
        System.out.println(BRIGHT_WHITE + "\n[YOUR TURN] " + player + RESET);
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                System.out.println(CRIMSON + "  " + enemy + RESET);
            }
        }
    }

    private void showStatus(List<Enemy> enemies) {
        printEncounterStatus(enemies);
        player.showCrystals();
    }

    private void processLoot(List<Object> loot) {
        for (Object item : loot) {
            if (item instanceof Crystal crystal) {
                player.addCrystal(crystal);
            } else if (item instanceof Weapon weapon) {
                Weapon equipped = player.getEquippedWeapon();
                if (equipped == null || weapon.getDamage() > equipped.getDamage()) {
                    player.equipWeapon(weapon);
                } else {
                    System.out.println(GOLD + "[LOOT] " + weapon.getName() +
                            " was not stronger than " + equipped.getName() + "." + RESET);
                }
            }
        }
    }

    private String enemyNames(List<Enemy> enemies) {
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < enemies.size(); i++) {
            if (i > 0) {
                names.append(", ");
            }
            names.append(enemies.get(i).getName());
        }
        return names.toString();
    }
}