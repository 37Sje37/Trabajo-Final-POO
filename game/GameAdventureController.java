package game;

import characters.GameCharacter;
import characters.enemies.factory.EnemyFactory;
import items.chest.Chest;
import static ornaments.Colors.*;
import static staticMethods.staticMethods.pause;
import static staticMethods.staticMethods.readOption;

final class GameAdventureController {
    private final GameEngine engine;

    GameAdventureController(GameEngine engine) {
        this.engine = engine;
    }



    // =========================================================================
    // PROGRESIÓN POR LOS MUNDOS Y SUS FASES
    // =========================================================================
    void playAdventure() {
        if (engine.shopOpen && engine.runShop()) {
            return;
        }

        while (engine.currentWorld <= EnemyFactory.WORLD_COUNT && engine.hasLivingPartyMembers()) {
            System.out.println(BRIGHT_CYAN + "\n======================================================" + RESET);
            System.out.println(BRIGHT_YELLOW + "         WORLD " + engine.currentWorld + ": AINCRAD FRONTIER SECTORS          " + RESET);
            System.out.println(BRIGHT_CYAN + "======================================================" + RESET);
            pause(800);

            EnemyFactory worldFactory = EnemyFactory.getFactoryForWorld(engine.currentWorld);

            while (engine.currentStage <= EnemyFactory.STAGES_PER_WORLD && engine.hasLivingPartyMembers()) {
                boolean isBossStage = (engine.currentStage == EnemyFactory.STAGES_PER_WORLD);
                int effectiveFloor = (engine.currentWorld - 1) * EnemyFactory.STAGES_PER_WORLD + engine.currentStage;

                System.out.println(TURQUOISE + "\n>>> ENTERING SECTOR " + engine.currentWorld + "-" + engine.currentStage +
                        (isBossStage ? CRIMSON + " [BOSS CHAMBER]" : "") + TURQUOISE + " <<<" + RESET);
                pause(700);

                if (!engine.inCombat) {
                    engine.currentEnemies = worldFactory.createStageEncounter(engine.currentWorld, engine.currentStage);
                    engine.inCombat = true;
                    engine.combatActorIndex = 0;
                    engine.combatEffectsProcessed = false;
                }
                boolean stageCleared = engine.runStageCombat(engine.currentEnemies, isBossStage);

                if (engine.saveAndExit) {
                    return;
                }
                if (!stageCleared) {
                    engine.showGameOver();
                    return;
                }

                engine.inCombat = false;
                engine.currentEnemies.clear();
                engine.combatActorIndex = 0;
                engine.combatEffectsProcessed = false;

                for (GameCharacter character : engine.party) {
                    character.clearEffects();
                }

                int xpReward = engine.calculateStageXpReward(isBossStage);
                System.out.println(BRIGHT_CYAN + "\n[SECTOR " + engine.currentWorld + "-" + engine.currentStage + " CLEARED]" + RESET);
                for (GameCharacter character : engine.getLivingPartyMembers()) {
                    character.gainXp(xpReward);
                }
                pause(700);

                Chest chest = new Chest(effectiveFloor, isBossStage);
                engine.handleChestRewards(chest.open());

                if (engine.currentStage < EnemyFactory.STAGES_PER_WORLD) {
                    for (GameCharacter character : engine.getLivingPartyMembers()) {
                        character.heal(character.getMaxHealth() / 3);
                    }

                    engine.currentStage++;
                    System.out.println(TURQUOISE + "\n[CARDINAL SYSTEM] Next sector (" + engine.currentWorld + "-" + engine.currentStage + ") unlocked." + RESET);
                    System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Advance to Sector " + engine.currentWorld + "-" + engine.currentStage + RESET);
                    System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Save and quit" + RESET);
                    System.out.println(CRIMSON + "[0] " + GRAY + "Log Out (Exit Game)" + RESET);

                    int nextChoice = readOption(engine.scanner, 0, 2,
                            TURQUOISE + "\n[CARDINAL SYSTEM] " + BRIGHT_WHITE + "Select action (0-2): " + RESET);
                    if (nextChoice == 0) {
                        System.out.println(BRIGHT_CYAN + "\n[CARDINAL SYSTEM] Disconnecting NerveGear..." + RESET);
                        return;
                    } else if (nextChoice == 2) {
                        engine.saveAndQuit();
                        if (engine.saveAndExit) {
                            return;
                        }
                    }
                    continue;
                }

                System.out.println(GOLD + "\n======================================================" + RESET);
                System.out.println(BRIGHT_YELLOW + "        WORLD " + engine.currentWorld + " CONQUERED! BOSS DEFEATED!          " + RESET);
                System.out.println(GOLD + "======================================================" + RESET);

                int completionReward = engine.currentWorld * 100;
                int rewardReceived = engine.addGold(completionReward);
                System.out.println(BRIGHT_YELLOW + "[WORLD REWARD] Party received " + rewardReceived +
                        " gold. Total: " + engine.gold + " gold." + RESET);

                if (engine.currentWorld == EnemyFactory.WORLD_COUNT) {
                    System.out.println(BRIGHT_YELLOW + "You have conquered every available world!" + RESET);
                    return;
                }

                int completedWorld = engine.currentWorld;
                engine.currentWorld++;
                engine.currentStage = 1;
                System.out.println(BRIGHT_GREEN + "[WORLD PROGRESSION] World " + engine.currentWorld +
                        " unlocked after completing World " + completedWorld + "." + RESET);
                engine.prepareShop(engine.currentWorld);
                if (engine.runShop()) {
                    return;
                }
                break;
            }
        }
    }

}
