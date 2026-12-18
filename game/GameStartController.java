package game;

import characters.GameCharacter;
import items.crystals.HealingCrystal;
import game.save.LoadedGame;
import static ornaments.Colors.*;
import static staticMethods.staticMethods.pause;
import static staticMethods.staticMethods.readOption;

final class GameStartController {
    private final GameEngine engine;

    GameStartController(GameEngine engine) {
        this.engine = engine;
    }



    void start() {
        while (true) {
            System.out.println(TURQUOISE + "\n======================================================" + RESET);
            System.out.println(BRIGHT_CYAN + "           LINK START... NERVGEAR ONLINE              " + RESET);
            System.out.println(TURQUOISE + "======================================================" + RESET);
            System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Create new party" + RESET);
            System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Load saved game" + RESET);
            System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Disconnect NerveGear)" + RESET);

            int option = readOption(engine.scanner, 0, 2,
                    TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select option (0-2): " + RESET);
            if (option == 0) {
                System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Terminating neural link... See you in the real world." + RESET);
                pause(800);
                engine.scanner.close();
                return;
            }
            if (option == 2) {
                LoadedGame loaded = engine.loadSavedGame();
                if (loaded != null) {
                    engine.restoreGame(loaded);
                    System.out.println(BRIGHT_GREEN + "[SAVE SYSTEM] Game loaded. Resuming your adventure..." + RESET);
                    engine.playAdventure();
                    engine.scanner.close();
                    return;
                }
                continue;
            }

            //======== ELECCIÓN DE CUANTOS PERSONAJES FORMARÁN LA PARTY (1 al 4)
            int partySize = readOption(engine.scanner, 1, 4,
                    TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "How many characters will join your party (1-4)? " + RESET);
            //******** CREADOR DE PERSONAJES
            CharacterCreator creator = new CharacterCreator(engine.scanner);

            //crear tantos personajes como el usuario haya indicado
            for (int i = 0; i < partySize; i++) {
                System.out.println(BRIGHT_CYAN + "\n[PARTY CREATION] Character " + (i + 1) + " of " + partySize + RESET);//qué personaje y cuantos quedan
                GameCharacter character = creator.create(); //crar el personaje usando el creador existente
                character.addCrystal(new HealingCrystal()); //añadirle un cristal curativo
                engine.party.add(character);      //añadir el personaje a la lista de party
            }

        //PARTY LISTA
        System.out.println(BRIGHT_CYAN + "\n[PARTY READY]" + RESET);

        //printeo de todos los personajes de la party
        for (GameCharacter character : engine.party) {
            System.out.println(BRIGHT_WHITE + character + RESET);
        }

            //establecer el punto inicial (mundo 1 stage 1)
            engine.currentWorld = 1;
            engine.currentStage = 1;

            engine.playAdventure();
            engine.scanner.close();
            return;
        }
    }

}
