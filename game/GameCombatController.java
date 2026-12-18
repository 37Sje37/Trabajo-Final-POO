package game;

import characters.GameCharacter;
import characters.enemies.Enemy;
import characters.playable.Asuna;
import characters.playable.Heathcliff;
import characters.playable.Kirito;
import characters.playable.Klein;
import items.crystals.Crystal;
import items.weapon.Weapon;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import static ornaments.Colors.*;
import static staticMethods.staticMethods.pause;
import static staticMethods.staticMethods.readOption;

final class GameCombatController {
    private final GameEngine engine;

    GameCombatController(GameEngine engine) {
        this.engine = engine;
    }



    // =========================================================================
    // COMBATE ENEMIGOS, EFECTOS Y CRISTALES
    // =========================================================================
    boolean runStageCombat(List<Enemy> enemies, boolean isBoss) {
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
        while (engine.hasLivingPartyMembers() && engine.hasLivingEnemies(enemies)) {
            while (engine.combatActorIndex < engine.party.size() && engine.hasLivingEnemies(enemies)) {
                GameCharacter character = engine.party.get(engine.combatActorIndex);
                if (!character.isAlive()) {
                    engine.combatActorIndex++;
                    engine.combatEffectsProcessed = false;
                    continue;
                }

                if (!engine.combatEffectsProcessed) {
                    //Procesar los efectos de estado que tenga activo el personaje
                    character.processEffects();

                    //Si los efectos han provocado su muerte, no podrá realizar ninguna acción
                    if (!character.isAlive()) {
                        engine.combatActorIndex++;
                        continue;
                    }

                    //Comprobamos si el personaje tiene permitido atacar durante este turno
                    if (!character.getCanAttack()) {
                        System.out.println(character.getName() + " is unable to act this turn!");
                        engine.combatActorIndex++;
                        continue;
                    }
                    engine.combatEffectsProcessed = true;
                }

                List<Enemy> aliveEnemies = engine.getAliveEnemies(enemies);
                engine.showCombatStatus(character, aliveEnemies);
                boolean actionTaken = engine.takeCharacterTurn(character, aliveEnemies);
                if (engine.saveAndExit) {
                    return false;
                }
                if (!actionTaken) {
                    continue;
                }
                engine.collectDefeatedEnemyGold(enemies);
                engine.combatActorIndex++;
                engine.combatEffectsProcessed = false;
                pause(700);
            }

            if (!engine.hasLivingEnemies(enemies)) {
                break;
            }

            //Cada enemigo elige un objetivo vivo para que la party comparta la presión del combate.
            for (Enemy enemy : engine.getAliveEnemies(enemies)) {

                //Obtenemos los personajes que siguen vivos para que los enemigos puedan atacarlos
                List<GameCharacter> livingParty = engine.getLivingPartyMembers();

                //Si no quedan personajes vivos, terminamos la fase enemiga
                if (livingParty.isEmpty()) {
                    break;
                }

                //efectos de estado enemigos
                enemy.processEffects();

                //si muere por efecto de estado, no permitir hacer acci´n
                if (!enemy.isAlive()) {
                    engine.awardGoldForDefeatedEnemy(enemy);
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

            engine.combatActorIndex = 0;
            engine.combatEffectsProcessed = false;
        }

        //Devolvemos true si al terminar el combate queda algún personaje vivo.
        return engine.hasLivingPartyMembers();
    }



    //Mostramos por pantalla la información del personaje que está jugando y los enemigos disponibles
    void showCombatStatus(GameCharacter character, List<Enemy> aliveEnemies) {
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
    boolean takeCharacterTurn(GameCharacter character, List<Enemy> aliveEnemies) {

        System.out.println(GOLD + "[1] " + BRIGHT_WHITE + "Attack Target" + RESET);
        System.out.println(GOLD + "[2] " + BRIGHT_WHITE + "Use Crystal from Belt" + RESET);
        if (engine.hasSpecialAbility(character) && character.getCanAttack()) {
            System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Use " + engine.specialAbilityName(character)
                    + " [AVAILABLE]" + RESET);
        } else {
            System.out.println(GOLD + "[3] " + BRIGHT_WHITE + "Use Special Ability [UNAVAILABLE]" + RESET);
        }
        System.out.println(GOLD + "[4] " + BRIGHT_WHITE + "Save and quit" + RESET);
        engine.showSpecialAbilityInfo(character);

        int action = readOption(engine.scanner, 1, 4,
                TURQUOISE + "\n[COMBAT LINK] " + BRIGHT_WHITE + character.getName() + ", choose action (1-4): " + RESET);
        if (action == 4) {
            return engine.saveAndQuit();
        }

        if (action == 1) {          //======== ATACAR
            engine.attackSelectedEnemy(character, aliveEnemies);

        } else if (action == 2) {   //======== UTILIZAR CRISTAL
            System.out.println(CYAN);
            character.showCrystals();
            System.out.println("  [0] Cancel (Attack instead)" + RESET);

            int slotChoice = readOption(engine.scanner, 0, 2,
                    TURQUOISE + "[CRYSTAL BELT] " + BRIGHT_WHITE + "Select crystal slot (1-2) or 0 to attack: " + RESET);

            // Utilizamos el cristal seleccionado del cinturón del personaje.
            if (slotChoice == 0) {
                engine.attackSelectedEnemy(character, aliveEnemies.get(0));
            } else {
                System.out.print(LIME);
                character.useCrystal(slotChoice - 1);
                System.out.print(RESET);
            }
        } else {
            if (!engine.hasSpecialAbility(character)) {
                System.out.println(CRIMSON + "[SPECIAL ABILITY] This character has no special ability." + RESET);
                return false;
            }
            if (!character.getCanAttack()) {
                System.out.println(CRIMSON + "[SPECIAL ABILITY] Unavailable: this character cannot act this turn." + RESET);
                return false;
            }

            GameCharacter target = character instanceof Heathcliff
                    ? character : engine.selectEnemy(aliveEnemies, "Select enemy for special ability");
            System.out.print(BRIGHT_GREEN);
            character.specialAbility(target);
            System.out.print(RESET);
        }
        return true;
    }



    boolean hasSpecialAbility(GameCharacter character) {
        return character instanceof Kirito || character instanceof Asuna
                || character instanceof Klein || character instanceof Heathcliff;
    }



    void showSpecialAbilityInfo(GameCharacter character) {
        if (!engine.hasSpecialAbility(character)) {
            System.out.println(GRAY + "[SPECIAL ABILITY] Unavailable: no special ability is implemented for this character." + RESET);
            return;
        }
        if (!character.getCanAttack()) {
            System.out.println(CRIMSON + "[SPECIAL ABILITY] Unavailable: a status effect prevents this character from acting." + RESET);
            return;
        }

        System.out.println(BRIGHT_GREEN + "[SPECIAL ABILITY AVAILABLE] " + engine.specialAbilityName(character) + RESET);
        if (character instanceof Kirito) {
            System.out.println("Effect: Four hits dealing half of base damage each; Kirito receives Fatigue for 2 turns.");
            System.out.println("Type: Damage + self-debuff | Target: One enemy | Cost: None; must be able to act.");
        } else if (character instanceof Asuna) {
            System.out.println("Effect: Deals twice base damage and inflicts Bleed (8% of current HP for 3 turns).");
            System.out.println("Type: Damage + debuff | Target: One enemy | Cost: None; must be able to act.");
        } else if (character instanceof Klein) {
            System.out.println("Effect: Deals base damage + 5; 50% chance to inflict Paralysis for 2 turns.");
            System.out.println("Type: Damage + possible debuff | Target: One enemy | Cost: None; must be able to act.");
        } else if (character instanceof Heathcliff) {
            System.out.println("Effect: Restores 25 HP and removes Heathcliff's active effects.");
            System.out.println("Type: Healing + status removal | Target: Self | Cost: None; must be able to act.");
        }
    }



    String specialAbilityName(GameCharacter character) {
        if (character instanceof Kirito) {
            return "Starburst Stream";
        }
        if (character instanceof Asuna) {
            return "Flash Penetrator";
        }
        if (character instanceof Klein) {
            return "Iai Strike";
        }
        return "Immortal Object";
    }



    //[Permite atacar seleccionando un enemigo de la lista de enemigos vivos]
    void attackSelectedEnemy(GameCharacter character, List<Enemy> aliveEnemies) {
        engine.attackSelectedEnemy(character, engine.selectEnemy(aliveEnemies, "Select enemy to attack"));
    }



    //[Ejecuta el ataque del personaje contra el enemigo seleccionado]
    void attackSelectedEnemy(GameCharacter character, Enemy target) {
        System.out.print(BRIGHT_GREEN);
        character.attack(target);
        System.out.print(RESET);
        if (!target.isAlive()) {
            System.out.println(BRIGHT_YELLOW + "[TARGET ELIMINATED] " + target.getName() + " shattered into polygons!" + RESET);
        }
    }



    //[Permite seleccionar un enemigo de la lista mediante su posición]
    Enemy selectEnemy(List<Enemy> aliveEnemies, String prompt) {
        if (aliveEnemies.size() == 1) {
            return aliveEnemies.get(0);
        }
        int targetIndex = readOption(engine.scanner, 1, aliveEnemies.size(),
                TURQUOISE + "[TARGET LOCK] " + BRIGHT_WHITE + prompt + " (1-" + aliveEnemies.size() + "): " + RESET);
        return aliveEnemies.get(targetIndex - 1);
    }



    // =========================================================================
    // GESTIÓN DE RECOMPENSAS DEVUELTAS POR CHEST.OPEN()
    // =========================================================================
    void handleChestRewards(List<Object> rewards) {
        for (Object item : rewards) {
            List<GameCharacter> livingParty = engine.getLivingPartyMembers();
            if (livingParty.isEmpty()) {
                return;
            }
            GameCharacter recipient = engine.selectPartyMember(livingParty);
            if (item instanceof Weapon newWeapon) {
                System.out.println(GRAY + recipient.getName() + "'s current weapon: " +
                        (recipient.getEquippedWeapon() != null ? recipient.getEquippedWeapon() : "None") + RESET);
                System.out.println(GOLD + "[1] " + BRIGHT_GREEN + "Equip " + newWeapon.getName() + RESET);
                System.out.println(GOLD + "[2] " + GRAY + "Discard weapon" + RESET);

                int choice = readOption(engine.scanner, 1, 2,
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



    //[Nos devuelve si sigue habiendo enemigos vivos]
    boolean hasLivingEnemies(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) return true;
        }
        return false;
    }



    //[Nos devuelve los enemigos vivos]
    List<Enemy> getAliveEnemies(List<Enemy> enemies) {
        List<Enemy> alive = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                alive.add(enemy);
            }
        }
        return alive;
    }



    //[Booleano que nos dice si hay algun personaje vivo de la party]
    boolean hasLivingPartyMembers() {
        for (GameCharacter character : engine.party) {
            if (character.isAlive()) {
                return true;
            }
        }
        return false;
    }



    //[Nos devuelve los personajes vivos de la party]
    List<GameCharacter> getLivingPartyMembers() {
        List<GameCharacter> living = new ArrayList<>();
        for (GameCharacter character : engine.party) {
            if (character.isAlive()) {
                living.add(character);
            }
        }
        return living;
    }



    //[Mensaje de party derrotada]
    void showGameOver() {
        System.out.println(CRIMSON + "\n======================================================" + RESET);
        System.out.println(BRIGHT_RED + "                   PARTY DEFEATED                    " + RESET);
        System.out.println(GRAY + "       Your party shattered into blue polygons...     " + RESET);
        System.out.println(CRIMSON + "======================================================" + RESET);
    }

}
