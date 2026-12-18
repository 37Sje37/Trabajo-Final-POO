package game;

import game.save.LoadedGame;
import game.save.SaveException;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import static ornaments.Colors.*;
import static staticMethods.staticMethods.readOption;

final class GameSaveController {
    private final GameEngine engine;

    GameSaveController(GameEngine engine) {
        this.engine = engine;
    }



    char[] askSavePassword(boolean confirm) {
        while (true) {
            System.out.print(TURQUOISE + "[SAVE SYSTEM] Enter a 5-character ASCII password (blank to cancel): " + RESET);
            String password = engine.scanner.nextLine();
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
                String confirmation = engine.scanner.nextLine();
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



    File chooseSaveFile() {
        File directory = engine.getSaveDirectory();
        if (directory == null) {
            return null;
        }

        while (true) {
            System.out.print(TURQUOISE + "[SAVE SYSTEM] Save name (blank to cancel): " + RESET);
            String name = engine.scanner.nextLine().trim();
            if (name.isEmpty()) {
                return null;
            }
            if (!engine.isValidSaveName(name)) {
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
                int overwrite = readOption(engine.scanner, 0, 1,
                        TURQUOISE + "[SAVE SYSTEM] File exists. Overwrite it? [1] Yes [0] Cancel: " + RESET);
                if (overwrite == 0) {
                    return null;
                }
            }
            return saveFile;
        }
    }



    File getSaveDirectory() {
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



    boolean isValidSaveName(String name) {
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



    LoadedGame loadSavedGame() {
        while (true) {
            File directory = engine.getSaveDirectory();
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
            int selection = readOption(engine.scanner, 0, saves.length,
                    TURQUOISE + "\n[CARDINAL SYSTEM] Select a save file: " + RESET);
            if (selection == 0) {
                return null;
            }

            File saveFile = saves[selection - 1];
            char[] password = engine.askSavePassword(false);
            if (password == null) {
                return null;
            }
            LoadedGame loaded = null;
            try {
                loaded = engine.saveManager.load(saveFile, password);
            } catch (SaveException e) {
                System.out.println(CRIMSON + "[SAVE SYSTEM] ERROR: " + e.getMessage() + RESET);
            } finally {
                Arrays.fill(password, '\0');
            }
            if (loaded != null) {
                return loaded;
            }
            if (engine.saveManager.hasBackup(saveFile)) {
                System.out.println(GOLD + "[SAVE SYSTEM] A backup is available for this save." + RESET);
                LoadedGame recovered = engine.loadBackup(saveFile);
                if (recovered != null) {
                    return recovered;
                }
            }
        }
    }



    LoadedGame loadBackup(File saveFile) {
        int recover = readOption(engine.scanner, 0, 1,
                TURQUOISE + "[SAVE SYSTEM] Try the .bak backup? [1] Yes [0] No: " + RESET);
        if (recover == 0) {
            return null;
        }

        char[] password = engine.askSavePassword(false);
        if (password == null) {
            return null;
        }
        try {
            LoadedGame loaded = engine.saveManager.loadBackup(saveFile, password);
            System.out.println(BRIGHT_GREEN + "[SAVE SYSTEM] Backup loaded successfully." + RESET);
            return loaded;
        } catch (SaveException e) {
            System.out.println(CRIMSON + "[SAVE SYSTEM] BACKUP ERROR: " + e.getMessage() + RESET);
            return null;
        } finally {
            Arrays.fill(password, '\0');
        }
    }



    boolean saveAndQuit() {
        File saveFile = engine.chooseSaveFile();
        if (saveFile == null) {
            System.out.println(GOLD + "[SAVE SYSTEM] Save cancelled; your adventure continues." + RESET);
            return false;
        }
        char[] password = engine.askSavePassword(true);
        if (password == null) {
            System.out.println(GOLD + "[SAVE SYSTEM] Save cancelled; your adventure continues." + RESET);
            return false;
        }
        try {
            engine.saveManager.save(saveFile, password, engine.party, engine.currentWorld, engine.currentStage, engine.inCombat,
                    engine.currentEnemies, engine.combatActorIndex, engine.combatEffectsProcessed, engine.gold, engine.shopOpen, engine.shopStock);
            System.out.println(BRIGHT_GREEN + "[SAVE SYSTEM] Game saved as " + saveFile.getName() + RESET);
            engine.saveAndExit = true;
            return true;
        } catch (SaveException e) {
            System.out.println(CRIMSON + "[SAVE SYSTEM] ERROR: " + e.getMessage() + RESET);
            return false;
        } finally {
            Arrays.fill(password, '\0');
        }
    }



    void restoreGame(LoadedGame loaded) {
        engine.party.clear();
        engine.party.addAll(loaded.party);
        engine.currentEnemies = new ArrayList<>(loaded.enemies);
        engine.currentWorld = loaded.world;
        engine.currentStage = loaded.stage;
        engine.gold = loaded.gold;
        engine.shopOpen = loaded.shopOpen;
        engine.shopStock.clear();
        engine.shopStock.addAll(loaded.shopStock);
        engine.inCombat = loaded.inCombat;
        engine.combatActorIndex = loaded.actorIndex;
        engine.combatEffectsProcessed = loaded.effectsProcessed;
        engine.saveAndExit = false;
    }

}
