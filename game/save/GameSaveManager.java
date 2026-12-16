package game.save;

import characters.GameCharacter;
import characters.enemies.*;
import characters.enemies.factory.EnemyFactory;
import characters.enemies.world1.*;
import characters.enemies.world2.*;
import characters.enemies.world3.*;
import characters.playable.*;
import effect.*;
import items.crystals.*;
import items.shop.ShopItem;
import items.weapon.*;
import items.weapon.sniper.*;
import items.weapon.staff.*;
import items.weapon.sword.*;

import java.io.*;
import java.security.GeneralSecurityException;
import java.util.*;

public final class GameSaveManager {

    private static final int SAVE_VERSION = 3;                  //Indicar la versión del guardado
    private static final int MAX_SAVE_BYTES = 4 * 1024 * 1024;  //Establecer el tamaño máximo permitido: 4 MB
    private static final int MAX_SHOP_ITEMS = 7;
    public static final int MAX_GOLD = 1_000_000;
    private final SaveCipher cipher = new SaveCipher();         //Crear un objeto de cifrado para cifrar el save con la contraseña

    //Recibir todos los datos necesarios para guardar el estado actual de la partida
    public void save(File file, char[] password, List<GameCharacter> party, int world, int stage, boolean inCombat, List<Enemy> enemies, int actorIndex, boolean effectsProcessed) throws SaveException {
        save(file, password, party, world, stage, inCombat, enemies, actorIndex, effectsProcessed,
                0, false, List.of());
    }

    public void save(File file, char[] password, List<GameCharacter> party, int world, int stage,
                     boolean inCombat, List<Enemy> enemies, int actorIndex, boolean effectsProcessed,
                     int gold, boolean shopOpen, List<ShopItem> shopStock) throws SaveException {
        //Comprobar que se haya seleccionado un archivo donde guardar la partida
        //En principio esto no debería de aparecer, pero por si acaso
        if (file == null) {
            throw new SaveException("No file was selected for saving");
        }

        //Comprobar que los datos de la partida sean válidos antes de guardarlos
        checkGameState(party, enemies, world, stage, inCombat, actorIndex, effectsProcessed,
                gold, shopOpen, shopStock);

        try {
            //Crear un espacio temporal en memoria para almacenar los datos de la partida
            ByteArrayOutputStream memory = new ByteArrayOutputStream();

            //Permitir escribir diferentes tipos de datos directamente sobre el espacio de memoria de antes
            DataOutputStream data = new DataOutputStream(memory);

            //Guardar los datos generales de la partida en un orden concreto
            data.writeInt(SAVE_VERSION);
            data.writeInt(world);
            data.writeInt(stage);
            data.writeBoolean(inCombat);
            data.writeInt(actorIndex);
            data.writeBoolean(effectsProcessed);

            //Guardar la cantidad de personajes que forman la party
            data.writeInt(party.size());

            //Recorrer la party y guardar los datos de cada personaje
            for (GameCharacter character : party) {
                writeCharacter(data, character, false, party, enemies);
            }

            //Guardar la cantidad de enemigos de la partida
            data.writeInt(enemies.size());

            //Recorrer la lista de enemigos y guardar los datos de cada uno
            for (Enemy enemy : enemies) {
                writeCharacter(data, enemy, true, party, enemies);
            }

            writeEconomy(data, party, enemies, gold, shopOpen, shopStock);

            //Cerrar el flujo de escritura para terminar de almacenar los datos
            data.close();

            //Obtener todos los bytes almacenados en memoria y transformarlos mediante la contraseña
            byte[] encrypted = cipher.encrypt(memory.toByteArray(), password);

            //Escribir los bytes transformados en el archivo de guardado
            writeFile(file, encrypted);

        } catch (GeneralSecurityException e) {
            //Convertir el error producido al transformar los datos en una excepción del sistema de guardado
            throw new SaveException(e.getMessage(), e);

        } catch (IOException e) {
            //Informar de cualquier problema producido durante la escritura de los datos
            throw new SaveException("No se pudo escribir la partida.", e);
        }
    }

    public LoadedGame load(File file, char[] password) throws SaveException {
        if (file == null) {
            throw new SaveException("No se seleccionó un archivo para cargar.");
        }

        File source = file;
        if (!source.isFile()) {
            File backup = backupFile(file);
            if (!backup.isFile()) {
                throw new SaveException("No se encontró la partida guardada.");
            }
            source = backup;
        }
        return loadFromFile(source, password);
    }

    public boolean hasBackup(File file) {
        return file != null && backupFile(file).isFile();
    }

    public LoadedGame loadBackup(File file, char[] password) throws SaveException {
        if (file == null) {
            throw new SaveException("No se seleccionó un archivo para cargar.");
        }
        File backup = backupFile(file);
        if (!backup.isFile()) {
            throw new SaveException("No se encontró una copia de seguridad.");
        }
        return loadFromFile(backup, password);
    }

    private LoadedGame loadFromFile(File file, char[] password) throws SaveException {
        try {
            byte[] encrypted = readFile(file);
            byte[] plaintext = cipher.decrypt(encrypted, password);
            return readGame(plaintext);
        } catch (GeneralSecurityException e) {
            throw new SaveException(e.getMessage(), e);
        } catch (IOException e) {
            throw new SaveException("El archivo está dañado o no tiene un formato válido.", e);
        }
    }

    private void writeCharacter(DataOutputStream data, GameCharacter character, boolean enemy,
                                List<GameCharacter> party, List<Enemy> enemies)
            throws IOException, SaveException {
        data.writeUTF(character.getClass().getSimpleName());
        data.writeUTF(character.getName());
        data.writeInt(character.getLevel());
        data.writeInt(character.getXp());
        data.writeInt(character.getCurrentHealth());
        data.writeInt(character.getMaxHealth());
        data.writeInt(character.getBaseDamage());
        data.writeInt(character.getArmour());
        data.writeBoolean(character.getCanAttack());

        writeWeapon(data, character.getEquippedWeapon());
        for (int i = 0; i < 2; i++) {
            writeCrystal(data, character.getCrystal(i));
        }

        List<Effect> effects = character.getActiveEffects();
        data.writeInt(effects.size());
        for (Effect effect : effects) {
            writeEffect(data, effect, party, enemies);
        }

        if (enemy && character instanceof BossEnemy) {
            BossEnemy boss = (BossEnemy) character;
            data.writeBoolean(boss.isEnraged());
            data.writeInt(boss.getTurnCounter());
        }
        if (enemy && character instanceof TankEnemy) {
            TankEnemy tank = (TankEnemy) character;
            data.writeInt(tank.getBaseArmourValue());
            data.writeBoolean(tank.isFortified());
        }
    }

    private void writeEconomy(DataOutputStream data, List<GameCharacter> party, List<Enemy> enemies,
                              int gold, boolean shopOpen, List<ShopItem> shopStock)
            throws IOException, SaveException {
        data.writeInt(gold);
        data.writeBoolean(shopOpen);
        data.writeInt(shopStock.size());
        for (ShopItem item : shopStock) {
            writeShopItem(data, item);
        }

        data.writeInt(party.size());
        for (GameCharacter character : party) {
            List<Weapon> inventory = character.getWeaponInventory();
            data.writeInt(inventory.size());
            for (Weapon weapon : inventory) {
                writeWeapon(data, weapon);
            }
        }

        data.writeInt(enemies.size());
        for (Enemy enemy : enemies) {
            data.writeInt(enemy.getGoldReward());
            data.writeBoolean(enemy.isGoldRewardClaimed());
        }
    }

    private void writeShopItem(DataOutputStream data, ShopItem item) throws IOException, SaveException {
        data.writeInt(item.getPrice());
        data.writeBoolean(item.isRare());
        if (item.getItem() instanceof Weapon weapon) {
            data.writeByte(1);
            writeWeapon(data, weapon);
        } else if (item.getItem() instanceof Crystal crystal) {
            data.writeByte(2);
            writeCrystal(data, crystal);
        } else {
            throw new SaveException("El objeto de la tienda no es compatible.");
        }
    }

    private SavedCharacter readCharacter(DataInputStream data, boolean enemy)
            throws IOException, SaveException {
        String type = data.readUTF();
        String name = data.readUTF();
        int level = data.readInt();
        int experience = data.readInt();
        int health = data.readInt();
        int maxHealth = data.readInt();
        int damage = data.readInt();
        int armour = data.readInt();
        boolean canAttack = data.readBoolean();

        GameCharacter character;
        if (enemy) {
            character = createEnemy(type, level);
        } else {
            character = createPlayer(type, name, level);
            if (level < 1 || experience < 0 || experience >= 100 * level) {
                throw new SaveException("El nivel o la experiencia del personaje no son válidos.");
            }
            character.setProgress(level, experience);
        }
        character.setName(name);
        if (enemy) {
            restoreExperience(character, experience);
        }
        character.setMaxHealth(maxHealth);
        character.setCurrentHealth(health);
        character.setBaseDamage(damage);
        character.setArmour(armour);
        character.setCanAttack(canAttack);

        Weapon weapon = readWeapon(data);
        if (weapon != null) {
            character.equipWeapon(weapon);
        }
        for (int i = 0; i < 2; i++) {
            character.setCrystal(i, readCrystal(data));
        }

        SavedCharacter saved = new SavedCharacter(character);
        int effectCount = readCount(data, "efecto");
        for (int i = 0; i < effectCount; i++) {
            saved.effects.add(readEffect(data));
        }

        if (enemy && character instanceof BossEnemy) {
            BossEnemy boss = (BossEnemy) character;
            boss.setEnraged(data.readBoolean());
            boss.setTurnCounter(data.readInt());
        }
        if (enemy && character instanceof TankEnemy) {
            TankEnemy tank = (TankEnemy) character;
            tank.setBaseArmourValue(data.readInt());
            tank.setFortified(data.readBoolean());
        }
        return saved;
    }

    private void writeWeapon(DataOutputStream data, Weapon weapon) throws IOException {
        if (weapon == null) {
            data.writeUTF("");
            return;
        }

        data.writeUTF(weapon.getClass().getSimpleName());
        data.writeInt(weapon.getLevel());
        if (weapon instanceof Sword) {
            data.writeInt(((Sword) weapon).getSharpness());
        } else if (weapon instanceof Staff) {
            data.writeInt(((Staff) weapon).getCurrentMana());
        } else if (weapon instanceof SniperRifle) {
            data.writeInt(((SniperRifle) weapon).getCurrentAmmo());
        }
    }

    private Weapon readWeapon(DataInputStream data) throws IOException, SaveException {
        String type = data.readUTF();
        if (type.isEmpty()) {
            return null;
        }

        int level = data.readInt();
        int condition = data.readInt();
        Weapon weapon;

        switch (type) {
            case "AnnealBlade": weapon = new AnnealBlade(condition, level); break;
            case "BronzeSword": weapon = new BronzeSword(condition, level); break;
            case "Elucidator": weapon = new Elucidator(condition, level); break;
            case "LambentLight": weapon = new LambentLight(condition, level); break;
            case "OakStaff": weapon = new OakStaff(); break;
            case "AbyssalStaff": weapon = new AbyssalStaff(level); break;
            case "SalamanderStaff": weapon = new SalamanderStaff(level); break;
            case "SilveryEternity": weapon = new SilveryEternity(level); break;
            case "AMRTiamat": weapon = new AMRTiamat(level); break;
            case "HecateII": weapon = new HecateII(level); break;
            case "L115A3": weapon = new L115A3(level); break;
            case "RustedRifle": weapon = new RustedRifle(); break;
            default:
                throw new SaveException("El arma guardada no es compatible: " + type);
        }
        weapon.setLevel(level);
        if (weapon instanceof Staff) {
            ((Staff) weapon).rechargeMana(condition - ((Staff) weapon).getManaMax());
        } else if (weapon instanceof SniperRifle) {
            ((SniperRifle) weapon).setCurrentAmmo(condition);
        }
        return weapon;
    }

    private void writeCrystal(DataOutputStream data, Crystal crystal) throws IOException {
        if (crystal == null) {
            data.writeUTF("");
            return;
        }
        data.writeUTF(crystal.getClass().getSimpleName());
        data.writeInt(crystal.getLevel());
    }

    private Crystal readCrystal(DataInputStream data) throws IOException, SaveException {
        String type = data.readUTF();
        if (type.isEmpty()) {
            return null;
        }

        int level = data.readInt();
        switch (type) {
            case "BandageCrystal": return new BandageCrystal(level);
            case "CoffeeCrystal": return new CoffeeCrystal(level);
            case "FrostCrystal": return new FrostCrystal(level);
            case "HealingCrystal": return new HealingCrystal(level);
            case "PowerCrystal": return new PowerCrystal(level);
            case "WeaponCrystal": return new WeaponCrystal(level);
            default:
                throw new SaveException("El cristal guardado no es compatible: " + type);
        }
    }

    private void writeEffect(DataOutputStream data, Effect effect, List<GameCharacter> party,
                             List<Enemy> enemies) throws IOException, SaveException {
        data.writeUTF(effect.getClass().getSimpleName());
        data.writeInt(effect.getRemainingTurns());

        if (effect instanceof AttackBoost) {
            AttackBoost boost = (AttackBoost) effect;
            data.writeDouble(boost.getBoostPercentage());
            data.writeInt(boost.getAddedDamage());
            data.writeBoolean(boost.isApplied());
        } else if (effect instanceof Bleed) {
            double percentage = ((Bleed) effect).getHealthPorcentage();
            data.writeInt((int) Math.round(percentage * 100));
        } else if (effect instanceof Burn) {
            data.writeInt(((Burn) effect).getDamageBurning());
        } else if (effect instanceof Drain) {
            Drain drain = (Drain) effect;
            int[] owner = findCharacter(drain.getCaster(), party, enemies);
            if (owner == null) {
                throw new SaveException("No se encontró el personaje que aplica Drain.");
            }
            data.writeBoolean(owner[0] == 1);
            data.writeInt(owner[1]);
            data.writeInt(drain.getDamageDealt());
            data.writeDouble(drain.getDrainPercentage());
        } else if (effect instanceof Heal) {
            data.writeInt(((Heal) effect).getHeal());
        } else if (!(effect instanceof Fatigue)
                && !(effect instanceof Paralysis)
                && !(effect instanceof Tetaunus)) {
            throw new SaveException("El efecto no es compatible: " + effect.getClass().getSimpleName());
        }
    }

    private SavedEffect readEffect(DataInputStream data) throws IOException {
        SavedEffect effect = new SavedEffect();
        effect.type = data.readUTF();
        effect.turns = data.readInt();

        if (effect.type.equals("AttackBoost")) {
            effect.percentage = data.readDouble();
            effect.amount = data.readInt();
            effect.applied = data.readBoolean();
        } else if (effect.type.equals("Bleed")) {
            effect.amount = data.readInt();
        } else if (effect.type.equals("Burn")) {
            effect.amount = data.readInt();
        } else if (effect.type.equals("Drain")) {
            effect.enemyCaster = data.readBoolean();
            effect.casterIndex = data.readInt();
            effect.amount = data.readInt();
            effect.percentage = data.readDouble();
        } else if (effect.type.equals("Heal")) {
            effect.amount = data.readInt();
        }
        return effect;
    }

    private Effect createEffect(SavedEffect saved, List<GameCharacter> party, List<Enemy> enemies)
            throws SaveException {
        if (saved.turns < 0) {
            throw new SaveException("El efecto guardado tiene una duración incorrecta.");
        }

        switch (saved.type) {
            case "AttackBoost": return new AttackBoost(saved.turns, saved.percentage, saved.amount, saved.applied);
            case "Bleed": return new Bleed(saved.turns, saved.amount);
            case "Burn": return new Burn(saved.turns, saved.amount);
            case "Drain":
                GameCharacter caster;
                if (saved.enemyCaster) {
                    if (saved.casterIndex < 0 || saved.casterIndex >= enemies.size()) {
                        throw new SaveException("No se encontró el enemigo que aplica Drain.");
                    }
                    caster = enemies.get(saved.casterIndex);
                } else {
                    if (saved.casterIndex < 0 || saved.casterIndex >= party.size()) {
                        throw new SaveException("No se encontró el personaje que aplica Drain.");
                    }
                    caster = party.get(saved.casterIndex);
                }
                Drain drain = new Drain(caster, saved.amount, saved.percentage);
                if (saved.turns == 0) {
                    drain.decreaseTurn();
                } else if (saved.turns != 1) {
                    throw new SaveException("La duración del efecto Drain no es válida.");
                }
                return drain;
            case "Fatigue": return new Fatigue(saved.turns);
            case "Paralysis": return new Paralysis(saved.turns);
            case "Heal": return new Heal(saved.turns, saved.amount);
            case "Tetaunus": return new Tetaunus(saved.turns);
            default:
                throw new SaveException("El efecto guardado no es compatible: " + saved.type);
        }
    }

    private int[] findCharacter(GameCharacter character, List<GameCharacter> party, List<Enemy> enemies) {
        for (int i = 0; i < party.size(); i++) {
            if (party.get(i) == character) {
                return new int[]{0, i};
            }
        }
        for (int i = 0; i < enemies.size(); i++) {
            if (enemies.get(i) == character) {
                return new int[]{1, i};
            }
        }
        return null;
    }

    private GameCharacter createPlayer(String type, String name, int level) throws SaveException {
        GameCharacter character;
        switch (type) {
            case "Asuna": character = new Asuna(name); break;
            case "Heathcliff": character = new Heathcliff(name); break;
            case "Kirito": character = new Kirito(name); break;
            case "Klein": character = new Klein(name); break;
            case "GameCharacter": character = new GameCharacter(name, 1, 0, 0, level); break;
            default:
                throw new SaveException("El personaje guardado no es compatible: " + type);
        }

        return character;
    }

    private Enemy createEnemy(String type, int level) throws SaveException {
        switch (type) {
            case "DireWolf": return new DireWolf(level);
            case "ForestSpider": return new ForestSpider(level);
            case "IllfangBoss": return new IllfangBoss(level);
            case "IllfangKoboldLord": return new IllfangKoboldLord(level);
            case "Kobold": return new Kobold(level);
            case "KoboldArcher": return new KoboldArcher(level);
            case "RuinKoboldSentinel": return new RuinKoboldSentinel(level, 1);
            case "CrystalGolem": return new CrystalGolem(level, 1);
            case "GleamEyes": return new GleamEyes(level);
            case "GleamEyesBoss": return new GleamEyesBoss(level);
            case "SalamanderMage": return new SalamanderMage(level);
            case "HeathcliffBoss": return new HeathcliffBoss(level);
            case "HeathcliffPaladin": return new HeathcliffPaladin(level);
            case "RoyalPaladinGuard": return new RoyalPaladinGuard(level, 1);
            case "SkullReaper": return new SkullReaper(level);
            default:
                throw new SaveException("El enemigo guardado no es compatible: " + type);
        }
    }

    private void restoreExperience(GameCharacter character, int experience) throws SaveException {
        if (experience < 0 || experience >= character.getXpToNextLevel()) {
            throw new SaveException("La experiencia guardada no es válida.");
        }
        character.gainXp(experience);
    }

    private LoadedGame readGame(byte[] plaintext) throws IOException, SaveException {
        DataInputStream data = new DataInputStream(new ByteArrayInputStream(plaintext));
        int version = data.readInt();
        int world = data.readInt();
        int stage = data.readInt();
        boolean inCombat = data.readBoolean();
        int actorIndex = data.readInt();
        boolean effectsProcessed = data.readBoolean();

        if (version != 2 && version != SAVE_VERSION) {
            throw new SaveException("La versión del archivo guardado no es compatible.");
        }

        int partyCount = readCount(data, "personaje");
        if (partyCount < 1 || partyCount > 4) {
            throw new SaveException("El número de personajes guardado no es válido.");
        }
        List<SavedCharacter> savedParty = new ArrayList<>();
        for (int i = 0; i < partyCount; i++) {
            savedParty.add(readCharacter(data, false));
        }

        int enemyCount = readCount(data, "enemigo");
        if (enemyCount > 3) {
            throw new SaveException("El número de enemigos guardado no es válido.");
        }
        List<SavedCharacter> savedEnemies = new ArrayList<>();
        for (int i = 0; i < enemyCount; i++) {
            savedEnemies.add(readCharacter(data, true));
        }

        List<GameCharacter> party = new ArrayList<>();
        for (SavedCharacter saved : savedParty) {
            party.add(saved.character);
        }
        List<Enemy> enemies = new ArrayList<>();
        for (SavedCharacter saved : savedEnemies) {
            enemies.add((Enemy) saved.character);
        }

        int gold = 0;
        boolean shopOpen = false;
        List<ShopItem> shopStock = new ArrayList<>();
        if (version >= 3) {
            gold = data.readInt();
            shopOpen = data.readBoolean();

            int shopItemCount = readCount(data, "objeto de tienda");
            if (shopItemCount > MAX_SHOP_ITEMS) {
                throw new SaveException("La cantidad de objetos de la tienda no es válida.");
            }
            for (int i = 0; i < shopItemCount; i++) {
                shopStock.add(readShopItem(data));
            }

            int inventoryCount = readCount(data, "inventario");
            if (inventoryCount != party.size()) {
                throw new SaveException("Los inventarios guardados no coinciden con la party.");
            }
            for (GameCharacter character : party) {
                int weaponCount = readCount(data, "arma del inventario");
                for (int i = 0; i < weaponCount; i++) {
                    Weapon weapon = readWeapon(data);
                    if (weapon == null) {
                        throw new SaveException("El inventario contiene un arma vacía.");
                    }
                    character.addWeaponToInventory(weapon);
                }
            }

            int enemyRewardCount = readCount(data, "recompensa de enemigo");
            if (enemyRewardCount != enemies.size()) {
                throw new SaveException("Las recompensas guardadas no coinciden con los enemigos.");
            }
            for (Enemy enemy : enemies) {
                int reward = data.readInt();
                boolean claimed = data.readBoolean();
                if (reward < 1 || reward > Enemy.MAX_GOLD_REWARD) {
                    throw new SaveException("La recompensa de oro guardada no es válida.");
                }
                enemy.restoreGoldReward(reward, claimed);
            }
        }

        restoreEffects(savedParty, party, enemies);
        restoreEffects(savedEnemies, party, enemies);
        checkGameState(party, enemies, world, stage, inCombat, actorIndex, effectsProcessed,
                gold, shopOpen, shopStock);

        if (data.available() != 0) {
            throw new SaveException("El archivo guardado contiene datos inesperados.");
        }
        return new LoadedGame(party, enemies, world, stage, inCombat, actorIndex, effectsProcessed,
                gold, shopOpen, shopStock);
    }

    private ShopItem readShopItem(DataInputStream data) throws IOException, SaveException {
        int price = data.readInt();
        boolean rare = data.readBoolean();
        int itemType = data.readUnsignedByte();
        Object item;
        if (itemType == 1) {
            item = readWeapon(data);
        } else if (itemType == 2) {
            item = readCrystal(data);
        } else {
            throw new SaveException("El tipo de objeto de tienda no es compatible.");
        }
        if (price < 1 || item == null) {
            throw new SaveException("El objeto guardado de la tienda no es válido.");
        }
        return new ShopItem(item, price, rare);
    }

    private void restoreEffects(List<SavedCharacter> savedCharacters, List<GameCharacter> party,
                               List<Enemy> enemies) throws SaveException {
        for (SavedCharacter saved : savedCharacters) {
            for (SavedEffect savedEffect : saved.effects) {
                saved.character.getActiveEffects().add(createEffect(savedEffect, party, enemies));
            }
        }
    }

    private int readCount(DataInputStream data, String kind) throws IOException, SaveException {
        int count = data.readInt();
        if (count < 0 || count > 100) {
            throw new SaveException("La cantidad de " + kind + " guardados no es válida.");
        }
        return count;
    }

    private void checkGameState(List<GameCharacter> party, List<Enemy> enemies, int world, int stage,
                                boolean inCombat, int actorIndex, boolean effectsProcessed, int gold,
                                boolean shopOpen, List<ShopItem> shopStock) throws SaveException {

        if (party == null || party.isEmpty() || party.size() > 4 || enemies == null
                || world < 1 || world > EnemyFactory.WORLD_COUNT
                || stage < 1 || stage > EnemyFactory.STAGES_PER_WORLD
                || gold < 0 || gold > MAX_GOLD
                || shopStock == null || shopStock.size() > MAX_SHOP_ITEMS) {
            throw new SaveException("El estado de la partida no es válido.");
        }
        for (ShopItem item : shopStock) {
            if (item == null || item.getPrice() < 1 || item.getPrice() > MAX_GOLD) {
                throw new SaveException("El inventario de la tienda no es válido.");
            }
        }
        if (shopOpen) {
            if (inCombat || !enemies.isEmpty() || world < 2 || stage != 1) {
                throw new SaveException("El estado de la tienda no es válido.");
            }
        } else if (!shopStock.isEmpty()) {
            throw new SaveException("Hay objetos guardados para una tienda cerrada.");
        }

        for (GameCharacter character : party) {
            if (character == null || character.getWeaponInventory().size() > 100) {
                throw new SaveException("El inventario de un personaje no es válido.");
            }
            for (Weapon weapon : character.getWeaponInventory()) {
                if (weapon == null) {
                    throw new SaveException("El inventario contiene un arma vacía.");
                }
            }
        }

        if (inCombat) {
            if (enemies.isEmpty() || enemies.size() > 3 || actorIndex < 0 || actorIndex >= party.size()) {
                throw new SaveException("El estado del combate no es válido.");
            }
        } else if (!enemies.isEmpty() || actorIndex != 0 || effectsProcessed) {
            throw new SaveException("El estado de exploración no es válido.");
        }
    }

    private void writeFile(File file, byte[] bytes) throws IOException {
        File destination = file.getAbsoluteFile();
        File directory = destination.getParentFile();
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta de guardado.");
        }

        if (destination.exists()) {
            copyFile(destination, backupFile(destination));
        }

        BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(destination));
        try {
            output.write(bytes);
        } finally {
            output.close();
        }
    }

    private byte[] readFile(File file) throws IOException {
        if (file.length() > MAX_SAVE_BYTES) {
            throw new IOException("El archivo guardado es demasiado grande.");
        }

        BufferedInputStream input = new BufferedInputStream(new FileInputStream(file));
        ByteArrayOutputStream memory = new ByteArrayOutputStream();
        try {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                memory.write(buffer, 0, bytesRead);
            }
        } finally {
            input.close();
        }
        return memory.toByteArray();
    }

    private File backupFile(File file) {
        return new File(file.getPath() + ".bak");
    }

    private void copyFile(File source, File destination) throws IOException {
        BufferedInputStream input = new BufferedInputStream(new FileInputStream(source));
        BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(destination));
        try {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
        } finally {
            input.close();
            output.close();
        }
    }

    private static final class SavedCharacter {
        private final GameCharacter character;
        private final List<SavedEffect> effects = new ArrayList<>();

        private SavedCharacter(GameCharacter character) {
            this.character = character;
        }
    }

    private static final class SavedEffect {
        private String type;
        private int turns;
        private int amount;
        private double percentage;
        private boolean applied;
        private boolean enemyCaster;
        private int casterIndex;
    }

    public static final class LoadedGame {
        public final List<GameCharacter> party;
        public final List<Enemy> enemies;
        public final int world;
        public final int stage;
        public final boolean inCombat;
        public final int actorIndex;
        public final boolean effectsProcessed;
        public final int gold;
        public final boolean shopOpen;
        public final List<ShopItem> shopStock;

        private LoadedGame(List<GameCharacter> party, List<Enemy> enemies, int world, int stage,
                           boolean inCombat, int actorIndex, boolean effectsProcessed, int gold,
                           boolean shopOpen, List<ShopItem> shopStock) {
            this.party = party;
            this.enemies = enemies;
            this.world = world;
            this.stage = stage;
            this.inCombat = inCombat;
            this.actorIndex = actorIndex;
            this.effectsProcessed = effectsProcessed;
            this.gold = gold;
            this.shopOpen = shopOpen;
            this.shopStock = shopStock;
        }
    }

    public static final class SaveException extends Exception {
        public SaveException(String message) {
            super(message);
        }

        public SaveException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
