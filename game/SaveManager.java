package game;

import characters.GameCharacter;
import items.weapon.Weapon;

import java.io.*;

import static ornaments.Colors.*;

public class SaveManager {

    private static final String SAVE_DIR = "saves";
    public static final int MAX_SLOTS = 3;

    private static File getSlotFile(int slot) {
        File dir = new File(SAVE_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, "slot_" + slot + ".txt");
    }

    public static void showSaveSlots() {
        System.out.println(TURQUOISE + "\n--- [CARDINAL SYSTEM: NEURAL MEMORY SLOTS] ---" + RESET);
        for (int slot = 1; slot <= MAX_SLOTS; slot++) {
            File file = getSlotFile(slot);
            if (!file.exists()) {
                System.out.println("  " + GOLD + "[" + slot + "] " + GRAY + "[EMPTY SLOT]" + RESET);
            } else {
                try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                    String line = reader.readLine();
                    if (line != null && !line.isEmpty()) {
                        String[] parts = line.split(";");
                        String name = parts[0];
                        String hp = parts[1] + "/" + parts[2] + " HP";
                        String floor = "Floor " + parts[5];
                        // Extraemos solo el nombre corto de la clase para mostrarlo limpio en consola
                        String weaponFull = parts[6];
                        String weaponShort = weaponFull.contains(".")
                                ? weaponFull.substring(weaponFull.lastIndexOf('.') + 1)
                                : weaponFull;

                        System.out.println("  " + GOLD + "[" + slot + "] " + BRIGHT_WHITE + name +
                                CYAN + " | " + floor +
                                BRIGHT_GREEN + " | " + hp +
                                GRAY + " | Weapon: " + weaponShort + RESET);
                    }
                } catch (IOException | ArrayIndexOutOfBoundsException e) {
                    System.out.println("  " + GOLD + "[" + slot + "] " + CRIMSON + "[CORRUPTED DATA]" + RESET);
                }
            }
        }
        System.out.println(TURQUOISE + "------------------------------------------------" + RESET);
    }

    public static void saveGame(int slot, GameCharacter player, int currentFloor) {
        if (slot < 1 || slot > MAX_SLOTS) return;

        File file = getSlotFile(slot);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            // Guardamos el nombre completo con paquete (ej: items.weapon.sword.Elucidator)
            String weaponClassName = (player.getEquippedWeapon() != null)
                    ? player.getEquippedWeapon().getClass().getName()
                    : "NONE";

            String data = player.getName() + ";" +
                    player.getCurrentHealth() + ";" +
                    player.getMaxHealth() + ";" +
                    player.getBaseDamage() + ";" +
                    player.getArmour() + ";" +
                    currentFloor + ";" +
                    weaponClassName;

            writer.write(data);
            System.out.println(BRIGHT_GREEN + "[CARDINAL SYSTEM] Avatar neural data saved in Slot " + slot + " (" + file.getPath() + ")." + RESET);

        } catch (IOException e) {
            System.out.println(CRIMSON + "[NERVGEAR ERROR] Failed to write save data: " + e.getMessage() + RESET);
        }
    }

    public static SavedState loadGame(int slot) {
        if (slot < 1 || slot > MAX_SLOTS) return null;

        File file = getSlotFile(slot);
        if (!file.exists()) {
            System.out.println(BRIGHT_RED + "[SYSTEM ALERT] Slot " + slot + " is empty. No neural backup found." + RESET);
            return null;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            if (line == null || line.isEmpty()) return null;

            String[] parts = line.split(";");
            String name = parts[0];
            int currentHealth = Integer.parseInt(parts[1]);
            int maxHealth = Integer.parseInt(parts[2]);
            int baseDamage = Integer.parseInt(parts[3]);
            int armour = Integer.parseInt(parts[4]);
            int floor = Integer.parseInt(parts[5]);
            String weaponClassName = parts[6];

            GameCharacter player = new GameCharacter(name, maxHealth, baseDamage, armour);
            player.setCurrentHealth(currentHealth);

            Weapon weapon = reconstructWeapon(weaponClassName);
            if (weapon != null) {
                player.equipWeapon(weapon);
            }

            System.out.println(BRIGHT_CYAN + "[CARDINAL SYSTEM] Slot " + slot + " synchronized. Welcome back, " + name + "." + RESET);
            return new SavedState(player, floor);

        } catch (IOException | NumberFormatException | ArrayIndexOutOfBoundsException e) {
            System.out.println(CRIMSON + "[NERVGEAR ERROR] Slot " + slot + " data corrupted: " + e.getMessage() + RESET);
            return null;
        }
    }

    private static Weapon reconstructWeapon(String weaponClassName) {
        if (weaponClassName == null || weaponClassName.equals("NONE")) {
            return null;
        }
        try {
            Class<?> clazz = Class.forName(weaponClassName);
            return (Weapon) clazz.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            System.out.println(GOLD + "[SYSTEM WARNING] Could not restore weapon (" + weaponClassName + ")." + RESET);
            return null;
        }
    }

    public static class SavedState {
        public final GameCharacter player;
        public final int floor;

        public SavedState(GameCharacter player, int floor) {
            this.player = player;
            this.floor = floor;
        }
    }
}