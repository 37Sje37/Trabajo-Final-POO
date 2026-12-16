
package game;

import characters.GameCharacter;
import characters.playable.Asuna;
import characters.playable.Heathcliff;
import characters.playable.Kirito;
import characters.playable.Klein;
import items.weapon.sniper.RustedRifle;
import items.weapon.staff.OakStaff;
import items.weapon.sword.BronzeSword;

import java.util.Scanner;
import java.util.concurrent.ThreadLocalRandom;

import static ornaments.Colors.*;
import static staticMethods.staticMethods.pause;
import static staticMethods.staticMethods.readOption;

public class CharacterCreator {

    private static final int BASIC_HEALTH = 120;
    private static final int BASIC_DAMAGE = 25;
    private static final int BASIC_ARMOUR = 19;

    private final Scanner scanner;

    public CharacterCreator(Scanner scanner) {
        this.scanner = scanner;
    }

    public GameCharacter create() {
        String playerName = askName();
        GameCharacter player = chooseCharacter(playerName);
        chooseStats(player);
        chooseWeapon(player);
        return player;
    }

    private GameCharacter chooseCharacter(String playerName) {
        while (true) {
            System.out.println(TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_CYAN + "Choose your playable character:" + RESET);
            System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Aventurero");
            System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Kirito - The Black Swordsman");
            System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Asuna - The Flash");
            System.out.println(GOLD + "[4] " + BRIGHT_WHITE + "Klein - Samurai of Fuurinkazan");
            System.out.println(GOLD + "[5] " + BRIGHT_WHITE + "Heathcliff - The Holy Sword");

            int option = readOption(scanner, 1, 5,
                    TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select character: " + RESET);
            showCharacterDescription(option);

            int confirmation = readOption(scanner, 1, 2,
                    TURQUOISE + "[CARDINAL SYSTEM] Confirm this character? [1] Yes [2] Choose again: " + RESET);
            if (confirmation == 1) {
                return switch (option) {
                    case 2 -> new Kirito(playerName);
                    case 3 -> new Asuna(playerName);
                    case 4 -> new Klein(playerName);
                    case 5 -> new Heathcliff(playerName);
                    default -> new GameCharacter(playerName, BASIC_HEALTH, BASIC_DAMAGE, BASIC_ARMOUR);
                };
            }
        }
    }

    private void showCharacterDescription(int option) {
        System.out.println(TURQUOISE + "\n[CARDINAL SYSTEM] Character profile:" + RESET);
        switch (option) {
            case 1 -> {
                System.out.println(BRIGHT_WHITE + "Aventurero - Balanced attacker" + RESET);
                System.out.println("Specialty: Highest starting damage and armour; no special ability is implemented.");
                System.out.println("Base stats: 120 HP, 25 Damage, 19 Armour.");
                System.out.println("Combat style: Uses the weapon and stat allocation chosen by the player.");
            }
            case 2 -> {
                System.out.println(BRIGHT_WHITE + "Kirito - The Black Swordsman (DPS)" + RESET);
                System.out.println("Specialty: Four hits, each dealing half of his base damage.");
                System.out.println("Base stats: 120 HP, 18 Damage, 5 Armour.");
                System.out.println("Combat style: Starburst Stream strikes one enemy, then gives Kirito Fatigue for 2 turns.");
            }
            case 3 -> {
                System.out.println(BRIGHT_WHITE + "Asuna - The Flash (DPS)" + RESET);
                System.out.println("Specialty: Strong single-target damage and Bleed.");
                System.out.println("Base stats: 100 HP, 15 Damage, 4 Armour.");
                System.out.println("Combat style: Flash Penetrator deals twice her base damage and inflicts 8% Bleed for 3 turns.");
            }
            case 4 -> {
                System.out.println(BRIGHT_WHITE + "Klein - Samurai of Fuurinkazan (DPS / disruption)" + RESET);
                System.out.println("Specialty: Single-target damage with a chance to prevent the target acting.");
                System.out.println("Base stats: 110 HP, 16 Damage, 6 Armour.");
                System.out.println("Combat style: Iai Strike deals base damage + 5 and has a 50% chance to inflict Paralysis for 2 turns.");
            }
            case 5 -> {
                System.out.println(BRIGHT_WHITE + "Heathcliff - The Holy Sword (tank / survival)" + RESET);
                System.out.println("Specialty: Highest starting health and armour; self-recovery.");
                System.out.println("Base stats: 150 HP, 14 Damage, 12 Armour.");
                System.out.println("Combat style: Immortal Object heals 25 HP and clears Heathcliff's active effects.");
            }
        }
        System.out.println("Starter weapons: Bronze Sword, Oak Staff, or Rusted Rifle.");
    }

    private String askName() {
        System.out.print(TURQUOISE + "[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Introduce your name: " + RESET);
        String playerName = scanner.nextLine().trim();

        if (playerName.isEmpty()) {
            playerName = "Player:" + ThreadLocalRandom.current().nextInt(1_000_000);
            System.out.println(GOLD + "[SYSTEM NOTICE] Name not detected, default name assigned: " + BRIGHT_YELLOW + playerName + RESET);
        } else {
            System.out.println(BRIGHT_GREEN + "[SYSTEM NOTICE] Welcome to Aincrad, " + BRIGHT_WHITE + playerName + BRIGHT_GREEN + "." + RESET);
        }
        return playerName;
    }


    private void chooseStats(GameCharacter player) {
        System.out.println(TURQUOISE + "\n------------------------------------------------------" + RESET);
        System.out.println(BRIGHT_CYAN + "[CARDINAL SYSTEM] Avatar calibration initialized." + RESET);

        //Mostrar las estadísticas actuales del personaje
        showStats(player);

        System.out.println(CYAN + "\nYou have " + GOLD + "10" + CYAN + " synchronization points available." + RESET);
        System.out.println(BRIGHT_WHITE + "Each point increases Damage by 1, Armour by 1, or Max Health by 10." + RESET);

        int damagePoints;
        int armourPoints;
        int healthPoints;

        while (true) {
            System.out.println(TURQUOISE + "\n[CARDINAL SYSTEM] Allocate your synchronization points:" + RESET);

            damagePoints = readStatPoints("Damage");
            armourPoints = readStatPoints("Armour");
            healthPoints = readStatPoints("Health");

            if (damagePoints + armourPoints + healthPoints == 10) {
                break;
            }

            System.out.println(CRIMSON + "[CARDINAL SYSTEM] Invalid distribution. The three values must add up to exactly 10 points. Try again." + RESET);
            showStats(player);
        }

        int baseDamage = player.getBaseDamage();
        int baseArmour = player.getArmour();
        int baseHealth = player.getMaxHealth();

        int healthIncrease = healthPoints * 10;

        player.setBaseDamage(baseDamage + damagePoints);
        player.setArmour(baseArmour + armourPoints);
        player.setMaxHealth(baseHealth + healthIncrease);
        player.setCurrentHealth(baseHealth + healthIncrease);

        //Mostrar las estadísticas finales después de la distribución
        System.out.println(BRIGHT_GREEN + "\n[CARDINAL SYSTEM] Calibration complete. All parameters synchronized." + RESET);
        System.out.println(BRIGHT_WHITE + "\nFinal character statistics:" + RESET);
        showStats(player);

        pause(800);
    }

    private int readStatPoints(String statName) {
        while (true) {
            System.out.print(TURQUOISE + "[CARDINAL SYSTEM] How many points do you want to allocate to "
                    + statName + "? " + RESET);

            String input = scanner.nextLine().trim();
            int points;

            try {
                points = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println(CRIMSON + "[CARDINAL SYSTEM] Enter a whole number from 0 to 10." + RESET);
                continue;
            }

            if (points < 0 || points > 10) {
                System.out.println(CRIMSON + "[CARDINAL SYSTEM] Enter a whole number from 0 to 10." + RESET);
                continue;
            }

            return points;
        }
    }

    private void chooseWeapon(GameCharacter player) {
        BronzeSword bronzeSword = new BronzeSword();
        OakStaff oakStaff = new OakStaff();
        RustedRifle rustedRifle = new RustedRifle();

        System.out.println(TURQUOISE + "\n------------------------------------------------------" + RESET);
        System.out.println(BRIGHT_CYAN + "[CARDINAL SYSTEM] What would be your first weapon?" + RESET);
        System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Bronze Sword" + GRAY + "\n    " + bronzeSword + RESET);
        System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Oak Staff" + GRAY + "\n    " + oakStaff + RESET);
        System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Rusted Rifle" + GRAY + "\n    " + rustedRifle + RESET);

        int option = readOption(scanner, 1, 3, TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select weapon channel (0, 1, or 2): " + RESET);

        System.out.print(BRIGHT_GREEN);
        switch (option) {
            case 1 -> player.equipWeapon(bronzeSword);
            case 2 -> player.equipWeapon(oakStaff);
            case 3 -> player.equipWeapon(rustedRifle);
        }
        System.out.print(RESET);
    }

    private void showStats(GameCharacter player){
        System.out.println(BRIGHT_WHITE + "\nCurrent character statistics:" + RESET);
        System.out.println(RED + "Damage: " + BRIGHT_WHITE + player.getBaseDamage() + RESET);
        System.out.println(GOLD + "Armour: " + BRIGHT_WHITE + player.getArmour() + RESET);
        System.out.println(GREEN + "Max Health: " + BRIGHT_WHITE + player.getMaxHealth() + RESET);
    }

}