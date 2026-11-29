package game;

import characters.GameCharacter;
import java.util.Scanner;

import static ornaments.Colors.*;
import static staticMethods.staticMethods.pause;
import static staticMethods.staticMethods.readOption;

public class Game {

    private final Scanner scanner;
    private GameCharacter player;
    private int currentFloor = 1;
    private int activeSlot = 1;

    public Game() {
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        boolean exitRequested = false;

        while (!exitRequested && this.player == null) {
            System.out.println(TURQUOISE + "\n======================================================" + RESET);
            System.out.println(BRIGHT_CYAN + "           LINK START... NERVGEAR ONLINE              " + RESET);
            System.out.println(TURQUOISE + "======================================================" + RESET);
            System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "New Avatar (Start from Floor 1)" + RESET);
            System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Load Neural Backup (Continue)" + RESET);
            System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Disconnect NerveGear)" + RESET);

            int option = readOption(scanner, 0, 2, TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select boot mode (0, 1, or 2): " + RESET);

            switch (option) {
                case 0 -> {
                    exitRequested = true;
                    System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Terminating neural link... See you in the real world." + RESET);
                    pause(800);
                }
                case 1 -> createNewAvatar();
                case 2 -> loadExistingAvatar();
            }
        }

        // Si el jugador no salió y ya tiene su personaje listo, arranca la campaña
        if (!exitRequested && this.player != null) {
            System.out.println(TURQUOISE + "\n======================================================" + RESET);
            System.out.println(BRIGHT_GREEN + "[AVATAR READY] " + BRIGHT_WHITE + player + RESET);
            System.out.println(CYAN + "[CURRENT LOCATION] " + BRIGHT_YELLOW + "Aincrad - Floor " + currentFloor + RESET);
            System.out.println(TURQUOISE + "======================================================\n" + RESET);

            runCampaign();
        }

        scanner.close();
    }

    private void createNewAvatar() {
        SaveManager.showSaveSlots();
        System.out.println("  " + CRIMSON + "[0] " + GRAY + "Return to Main Menu" + RESET);

        int slot = readOption(scanner, 0, SaveManager.MAX_SLOTS, TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select memory slot (1-3) or 0 to go back: " + RESET);
        if (slot == 0) return;

        this.activeSlot = slot;
        CharacterCreator creator = new CharacterCreator(scanner);
        this.player = creator.create();
        this.currentFloor = 1;

        SaveManager.saveGame(this.activeSlot, this.player, this.currentFloor);
    }

    private void loadExistingAvatar() {
        SaveManager.showSaveSlots();
        System.out.println("  " + CRIMSON + "[0] " + GRAY + "Return to Main Menu" + RESET);

        int slot = readOption(scanner, 0, SaveManager.MAX_SLOTS, TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select slot to load (1-3) or 0 to go back: " + RESET);
        if (slot == 0) return;

        SaveManager.SavedState loaded = SaveManager.loadGame(slot);
        if (loaded != null) {
            this.player = loaded.player;
            this.currentFloor = loaded.floor;
            this.activeSlot = slot;
        } else {
            System.out.println(GOLD + "[SYSTEM NOTICE] Returning to boot menu..." + RESET);
            pause(800);
        }
    }

    private void runCampaign() {
        // Bucle de pisos y combates usando this.player, this.currentFloor y this.activeSlot
    }
}