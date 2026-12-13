package game.save;

import characters.GameCharacter;
import characters.enemies.Enemy;
import effect.Drain;
import effect.Effect;
import items.crystals.Crystal;
import items.weapon.Weapon;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GameSaveManager {

    private static final int SAVE_VERSION = 1;
    private static final long MAX_SAVE_BYTES = 4 * 1024 * 1024;
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();
    private final SaveCipher cipher = new SaveCipher();
    public void save(File file, char[] password, List<GameCharacter> party, int world, int stage,
                     boolean inCombat, List<Enemy> enemies, int actorIndex, boolean effectsProcessed)
            throws SaveException {
        GameData data;
        try {
            data = capture(party, world, stage, inCombat, enemies, actorIndex, effectsProcessed);
            validate(data);
        } catch (RuntimeException e) {
            throw new SaveException("Could not capture the game state.", e);
        } catch (SaveException e) {
            throw e;
        }

        String json;
        try {
            json = GSON.toJson(data);
        } catch (RuntimeException e) {
            throw new SaveException("Could not serialize the game state.", e);
        }

        byte[] encrypted;
        try {
            encrypted = cipher.encrypt(json.getBytes(StandardCharsets.UTF_8), password);
        } catch (GeneralSecurityException e) {
            throw new SaveException("Could not encrypt the save file.", e);
        }
        writeAtomically(file, encrypted);
    }

    public LoadedGame load(File file, char[] password) throws SaveException {
        if (file == null) {
            throw new SaveException("No save file was selected.");
        }
        File source = file;
        if (!source.exists()) {
            File backup = backupFile(file);
            if (!backup.exists()) {
                throw new SaveException("No saved game found.");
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
            throw new SaveException("No save file was selected.");
        }
        File backup = backupFile(file);
        if (!backup.isFile()) {
            throw new SaveException("No backup file found.");
        }
        return loadFromFile(backup, password);
    }

    private LoadedGame loadFromFile(File source, char[] password) throws SaveException {
        try {
            long fileSize = source.length();
            if (fileSize > MAX_SAVE_BYTES) {
                throw new SaveException("Save file is too large.");
            }
            if (fileSize == 0) {
                throw new SaveException("Save file is empty.");
            }
            byte[] encrypted = readFile(source);
            String json = new String(cipher.decrypt(encrypted, password), StandardCharsets.UTF_8);
            GameData data = GSON.fromJson(json, GameData.class);
            validate(data);
            return restore(data);
        } catch (SaveException e) {
            throw e;
        } catch (IOException | GeneralSecurityException | ReflectiveOperationException | RuntimeException e) {
            throw new SaveException("Save file corrupted, modified, or password is incorrect.", e);
        }
    }

    private byte[] readFile(File file) throws IOException {
        try (BufferedInputStream input = new BufferedInputStream(new FileInputStream(file));
             ByteArrayOutputStream output = new ByteArrayOutputStream((int) Math.min(file.length(), 8192))) {
            byte[] buffer = new byte[8192];
            int totalBytes = 0;
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                totalBytes += bytesRead;
                if (totalBytes > MAX_SAVE_BYTES) {
                    throw new IOException("Save file is too large.");
                }
                output.write(buffer, 0, bytesRead);
            }
            return output.toByteArray();
        }
    }

    private File backupFile(File file) {
        return new File(file.getPath() + ".bak");
    }

    private void copyFile(File source, File destination) throws IOException {
        try (BufferedInputStream input = new BufferedInputStream(new FileInputStream(source));
             FileOutputStream fileOutput = new FileOutputStream(destination);
             BufferedOutputStream output = new BufferedOutputStream(fileOutput)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
            output.flush();
            fileOutput.getFD().sync();
        }
    }

    private GameData capture(List<GameCharacter> party, int world, int stage, boolean inCombat,
                             List<Enemy> enemies, int actorIndex, boolean effectsProcessed) throws SaveException {
        GameData data = new GameData();
        data.version = SAVE_VERSION;
        data.world = world;
        data.stage = stage;
        data.inCombat = inCombat;
        data.actorIndex = actorIndex;
        data.effectsProcessed = effectsProcessed;
        data.party = new ArrayList<>();
        data.enemies = new ArrayList<>();

        for (GameCharacter character : party) {
            data.party.add(captureCharacter(character, party, enemies));
        }
        for (Enemy enemy : enemies) {
            EnemyData enemyData = new EnemyData();
            enemyData.character = captureCharacter(enemy, party, enemies);
            enemyData.level = enemy.getLevel();
            enemyData.xpReward = enemy.getXpReward();
            enemyData.fields = captureFields(enemy, GameCharacter.class, true);
            data.enemies.add(enemyData);
        }
        return data;
    }

    private CharacterData captureCharacter(GameCharacter character, List<GameCharacter> party,
                                            List<Enemy> enemies) throws SaveException {
        CharacterData data = new CharacterData();
        data.type = character.getClass().getName();
        data.name = character.getName();
        data.currentHealth = character.getCurrentHealth();
        data.maxHealth = character.getMaxHealth();
        data.baseDamage = character.getBaseDamage();
        data.armour = character.getArmour();
        data.level = readField(GameCharacter.class, "level", character, Integer.class);
        data.xp = character.getXp();
        data.xpToNextLevel = character.getXpToNextLevel();
        data.canAttack = character.getCanAttack();
        data.weapon = captureObject(character.getEquippedWeapon());
        data.crystals = new ObjectData[2];

        Crystal[] crystals = readField(GameCharacter.class, "crystals", character, Crystal[].class);
        if (crystals == null || crystals.length != data.crystals.length) {
            throw new SaveException("Invalid crystal inventory.");
        }
        for (int i = 0; i < crystals.length; i++) {
            data.crystals[i] = captureObject(crystals[i]);
        }

        data.effects = new ArrayList<>();
        for (Effect effect : character.getActiveEffects()) {
            data.effects.add(captureEffect(effect, party, enemies));
        }
        data.fields = character instanceof Enemy
                ? new LinkedHashMap<>()
                : captureFields(character, GameCharacter.class, false);
        return data;
    }

    private EffectData captureEffect(Effect effect, List<GameCharacter> party, List<Enemy> enemies)
            throws SaveException {
        EffectData data = new EffectData();
        data.type = effect.getClass().getName();
        data.name = effect.getName();
        data.remainingTurns = effect.getRemainingTurns();
        data.fields = captureFields(effect, Effect.class, true);

        if (effect instanceof Drain drain) {
            GameCharacter caster = readField(Drain.class, "caster", drain, GameCharacter.class);
            data.casterSide = findSide(caster);
            data.casterIndex = findIndex(caster, data.casterSide, party, enemies);
            if (data.casterIndex < 0) {
                throw new SaveException("Could not resolve a status effect owner.");
            }
        }
        return data;
    }

    private String findSide(GameCharacter character) throws SaveException {
        if (character == null) {
            throw new SaveException("Invalid status effect owner.");
        }
        return character instanceof Enemy ? "enemy" : "party";
    }

    private int findIndex(GameCharacter character, String side, List<GameCharacter> party, List<Enemy> enemies) {
        List<? extends GameCharacter> members = side.equals("enemy") ? enemies : party;
        for (int i = 0; i < members.size(); i++) {
            if (members.get(i) == character) {
                return i;
            }
        }
        return -1;
    }

    private ObjectData captureObject(Object object) throws SaveException {
        if (object == null) {
            return null;
        }
        ObjectData data = new ObjectData();
        data.type = object.getClass().getName();
        data.fields = captureFields(object, Object.class, false);
        return data;
    }

    private Map<String, JsonElement> captureFields(Object object, Class<?> stopBefore, boolean skipCaster)
            throws SaveException {
        Map<String, JsonElement> values = new LinkedHashMap<>();
        for (Class<?> type = object.getClass(); type != stopBefore && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()
                        || (skipCaster && type == Drain.class && field.getName().equals("caster"))) {
                    continue;
                }
                if (!isSimpleType(field.getType())) {
                    throw new SaveException("Unsupported saved field: " + type.getName() + "." + field.getName());
                }
                try {
                    field.setAccessible(true);
                    values.put(fieldKey(type, field), GSON.toJsonTree(field.get(object), field.getGenericType()));
                } catch (IllegalAccessException | RuntimeException e) {
                    throw new SaveException("Could not read saved object state.", e);
                }
            }
        }
        return values;
    }

    private LoadedGame restore(GameData data) throws ReflectiveOperationException, SaveException {
        List<GameCharacter> party = new ArrayList<>();
        List<Enemy> enemies = new ArrayList<>();

        for (CharacterData characterData : data.party) {
            party.add(restoreCharacterBase(characterData, false));
        }
        for (EnemyData enemyData : data.enemies) {
            GameCharacter character = restoreCharacterBase(enemyData.character, true);
            Enemy enemy = (Enemy) character;
            restoreFields(enemy, enemyData.fields, GameCharacter.class);
            enemies.add(enemy);
        }

        for (int i = 0; i < data.party.size(); i++) {
            restoreCharacterContents(party.get(i), data.party.get(i), party, enemies);
        }
        for (int i = 0; i < data.enemies.size(); i++) {
            restoreCharacterContents(enemies.get(i), data.enemies.get(i).character, party, enemies);
        }

        return new LoadedGame(party, enemies, data.world, data.stage, data.inCombat,
                data.actorIndex, data.effectsProcessed);
    }

    private GameCharacter restoreCharacterBase(CharacterData data, boolean enemy)
            throws ReflectiveOperationException, SaveException {
        Class<? extends GameCharacter> type = resolveClass(data.type, GameCharacter.class,
                enemy ? "characters.enemies." : "characters.");
        if (enemy != Enemy.class.isAssignableFrom(type)) {
            throw new SaveException("Character type does not match the saved party.");
        }

        GameCharacter character;
        if (type == GameCharacter.class) {
            character = new GameCharacter(data.name, data.maxHealth, data.baseDamage, data.armour);
        } else {
            character = (GameCharacter) instantiate(type, data.name, data.level, 0.0, null);
        }

        setField(GameCharacter.class, "name", character, data.name);
        setField(GameCharacter.class, "currentHealth", character, data.currentHealth);
        setField(GameCharacter.class, "maxHealth", character, data.maxHealth);
        setField(GameCharacter.class, "baseDamage", character, data.baseDamage);
        setField(GameCharacter.class, "armour", character, data.armour);
        setField(GameCharacter.class, "level", character, data.level);
        setField(GameCharacter.class, "xp", character, data.xp);
        setField(GameCharacter.class, "xpToNextLevel", character, data.xpToNextLevel);
        setField(GameCharacter.class, "canAttack", character, data.canAttack);
        setField(GameCharacter.class, "equippedWeapon", character,
                restoreWeapon(data.weapon));
        setField(GameCharacter.class, "activeEffects", character, new ArrayList<Effect>());
        setField(GameCharacter.class, "crystals", character, new Crystal[2]);
        restoreFields(character, data.fields, GameCharacter.class);
        return character;
    }

    private void restoreCharacterContents(GameCharacter character, CharacterData data,
                                          List<GameCharacter> party, List<Enemy> enemies)
            throws ReflectiveOperationException, SaveException {
        Crystal[] crystals = new Crystal[2];
        for (int i = 0; i < crystals.length; i++) {
            crystals[i] = (Crystal) restoreObject(data.crystals[i], Crystal.class, "items.crystals.");
        }
        setField(GameCharacter.class, "crystals", character, crystals);

        List<Effect> effects = new ArrayList<>();
        for (EffectData effectData : data.effects) {
            effects.add(restoreEffect(effectData, party, enemies));
        }
        setField(GameCharacter.class, "activeEffects", character, effects);
    }

    private Weapon restoreWeapon(ObjectData data) throws ReflectiveOperationException, SaveException {
        return (Weapon) restoreObject(data, Weapon.class, "items.weapon.");
    }

    private Object restoreObject(ObjectData data, Class<?> expectedType, String packagePrefix)
            throws ReflectiveOperationException, SaveException {
        if (data == null) {
            return null;
        }
        Class<?> type = resolveClass(data.type, expectedType, packagePrefix);
        int level = integerField(data.fields, "level", 1);
        Object object = instantiate(type, null, level, firstDouble(data.fields), null);
        restoreFields(object, data.fields, Object.class);
        return object;
    }

    private Effect restoreEffect(EffectData data, List<GameCharacter> party, List<Enemy> enemies)
            throws ReflectiveOperationException, SaveException {
        Class<? extends Effect> type = resolveClass(data.type, Effect.class, "effect.");
        GameCharacter caster = null;
        if (type == Drain.class) {
            List<? extends GameCharacter> owners = "enemy".equals(data.casterSide) ? enemies : party;
            if (data.casterIndex < 0 || data.casterIndex >= owners.size()) {
                throw new SaveException("Invalid owner reference in saved status effect.");
            }
            caster = owners.get(data.casterIndex);
        }
        Effect effect = (Effect) instantiate(type, data.name, data.remainingTurns,
                firstDouble(data.fields), caster);
        setField(Effect.class, "name", effect, data.name);
        setField(Effect.class, "remainingTurns", effect, data.remainingTurns);
        restoreFields(effect, data.fields, Effect.class);
        return effect;
    }

    private Object instantiate(Class<?> type, String name, int primaryInt, double primaryDouble,
                               GameCharacter characterArgument) throws ReflectiveOperationException, SaveException {
        Constructor<?>[] constructors = type.getDeclaredConstructors();
        Arrays.sort(constructors, (left, right) ->
                Integer.compare(left.getParameterCount(), right.getParameterCount()));
        Exception failure = null;
        for (Constructor<?> constructor : constructors) {
            Object[] arguments = constructorArguments(constructor.getParameterTypes(), name,
                    primaryInt, primaryDouble, characterArgument);
            if (arguments == null) {
                continue;
            }
            try {
                constructor.setAccessible(true);
                return constructor.newInstance(arguments);
            } catch (ReflectiveOperationException | IllegalArgumentException e) {
                if (failure == null) {
                    failure = e;
                } else {
                    failure.addSuppressed(e);
                }
            }
        }
        throw new SaveException("Could not reconstruct " + type.getName() + ".", failure);
    }

    private Object[] constructorArguments(Class<?>[] parameters, String name, int primaryInt,
                                          double primaryDouble, GameCharacter characterArgument) {
        Object[] arguments = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            Class<?> parameter = parameters[i];
            if (parameter == String.class) {
                arguments[i] = name == null ? "" : name;
            } else if (parameter == int.class || parameter == Integer.class) {
                arguments[i] = primaryInt;
            } else if (parameter == double.class || parameter == Double.class) {
                arguments[i] = primaryDouble;
            } else if (parameter == boolean.class || parameter == Boolean.class) {
                arguments[i] = false;
            } else if (GameCharacter.class.isAssignableFrom(parameter) && characterArgument != null) {
                arguments[i] = characterArgument;
            } else {
                return null;
            }
        }
        return arguments;
    }

    private void restoreFields(Object target, Map<String, JsonElement> values, Class<?> stopBefore)
            throws ReflectiveOperationException, SaveException {
        if (values == null) {
            throw new SaveException("Missing object fields in save file.");
        }
        for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
            int separator = entry.getKey().lastIndexOf('#');
            if (separator <= 0) {
                throw new SaveException("Invalid field in save file.");
            }
            String declaringClassName = entry.getKey().substring(0, separator);
            String fieldName = entry.getKey().substring(separator + 1);
            Class<?> declaringClass = Class.forName(declaringClassName);
            if (!declaringClass.isAssignableFrom(target.getClass())
                    || !isWithinFieldScope(target.getClass(), declaringClass, stopBefore)) {
                throw new SaveException("Unexpected field in save file.");
            }
            Field field = declaringClass.getDeclaredField(fieldName);
            if (Modifier.isStatic(field.getModifiers()) || !isSimpleType(field.getType())) {
                throw new SaveException("Unsupported field in save file.");
            }
            Object value = entry.getValue() == null || entry.getValue().isJsonNull()
                    ? null : GSON.fromJson(entry.getValue(), field.getGenericType());
            setField(declaringClass, fieldName, target, value);
        }
    }

    private boolean isWithinFieldScope(Class<?> runtimeType, Class<?> declaringType, Class<?> stopBefore) {
        for (Class<?> current = runtimeType; current != stopBefore && current != Object.class;
             current = current.getSuperclass()) {
            if (current == declaringType) {
                return true;
            }
        }
        return false;
    }

    private <T> Class<? extends T> resolveClass(String className, Class<T> expected, String prefix)
            throws SaveException {
        if (className == null || !className.startsWith(prefix)) {
            throw new SaveException("Unsupported object type in save file.");
        }
        try {
            Class<?> type = Class.forName(className);
            if (!expected.isAssignableFrom(type) || Modifier.isAbstract(type.getModifiers())
                    || type.isInterface()) {
                throw new SaveException("Unsupported object type in save file.");
            }
            return type.asSubclass(expected);
        } catch (ClassNotFoundException e) {
            throw new SaveException("Save file contains an unknown object type.", e);
        }
    }

    private boolean isSimpleType(Class<?> type) {
        return type.isPrimitive() || type == String.class || Number.class.isAssignableFrom(type)
                || type == Boolean.class || type.isEnum();
    }

    private int integerField(Map<String, JsonElement> fields, String name, int fallback) {
        if (fields == null) {
            return fallback;
        }
        for (Map.Entry<String, JsonElement> entry : fields.entrySet()) {
            if (entry.getKey().endsWith("#" + name) && entry.getValue().isJsonPrimitive()) {
                return entry.getValue().getAsInt();
            }
        }
        return fallback;
    }

    private double firstDouble(Map<String, JsonElement> fields) {
        if (fields == null) {
            return 0.0;
        }
        for (JsonElement value : fields.values()) {
            if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                double number = value.getAsDouble();
                if (number % 1 != 0) {
                    return number;
                }
            }
        }
        return 0.0;
    }

    private String fieldKey(Class<?> declaringType, Field field) {
        return declaringType.getName() + "#" + field.getName();
    }

    private <T> T readField(Class<?> type, String name, Object target, Class<T> valueType) throws SaveException {
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return valueType.cast(field.get(target));
        } catch (ReflectiveOperationException | ClassCastException e) {
            throw new SaveException("Could not read game state.", e);
        }
    }

    private void setField(Class<?> type, String name, Object target, Object value)
            throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private void validate(GameData data) throws SaveException {
        if (data == null || data.version != SAVE_VERSION || data.world < 1 || data.world > 3
                || data.stage < 1 || data.stage > 3 || data.party == null
                || data.party.isEmpty() || data.party.size() > 4 || data.enemies == null) {
            throw new SaveException("Save data is incomplete or incompatible.");
        }
        if (data.inCombat) {
            if (data.enemies.isEmpty() || data.actorIndex < 0 || data.actorIndex >= data.party.size()
                    || !data.effectsProcessed) {
                throw new SaveException("Invalid combat state in save file.");
            }
        } else if (!data.enemies.isEmpty() || data.actorIndex != 0 || data.effectsProcessed) {
            throw new SaveException("Invalid adventure state in save file.");
        }

        for (CharacterData character : data.party) {
            validateCharacter(character, false);
        }
        for (EnemyData enemy : data.enemies) {
            if (enemy == null || enemy.character == null || enemy.level < 1 || enemy.xpReward < 0) {
                throw new SaveException("Invalid enemy data in save file.");
            }
            validateCharacter(enemy.character, true);
            if (enemy.fields == null) {
                throw new SaveException("Missing enemy state in save file.");
            }
        }
    }

    private void validateCharacter(CharacterData data, boolean enemy) throws SaveException {
        if (data == null || data.type == null || data.name == null || data.maxHealth < 1 || data.currentHealth < 0
                || data.currentHealth > data.maxHealth || data.baseDamage < 0 || data.armour < 0
                || data.level < 1 || data.xp < 0 || data.xpToNextLevel < 1 || data.crystals == null
                || data.crystals.length != 2 || data.effects == null || data.fields == null
                || (enemy != (data.type != null && data.type.startsWith("characters.enemies.")))) {
            throw new SaveException("Invalid character data in save file.");
        }
        if (!enemy && !data.type.equals(GameCharacter.class.getName())
                && !data.type.startsWith("characters.playable.")) {
            throw new SaveException("Unsupported party character type in save file.");
        }
        validateObject(data.weapon, "items.weapon.");
        for (ObjectData crystal : data.crystals) {
            validateObject(crystal, "items.crystals.");
        }
        for (EffectData effect : data.effects) {
            if (effect == null || effect.name == null || effect.remainingTurns < 0
                    || effect.fields == null || effect.type == null || !effect.type.startsWith("effect.")) {
                throw new SaveException("Invalid status effect data in save file.");
            }
            if (effect.type.equals(Drain.class.getName())
                    && (!("party".equals(effect.casterSide) || "enemy".equals(effect.casterSide))
                    || effect.casterIndex < 0)) {
                throw new SaveException("Invalid status effect owner in save file.");
            }
        }
    }

    private void validateObject(ObjectData data, String expectedPrefix) throws SaveException {
        if (data != null && (data.type == null || !data.type.startsWith(expectedPrefix) || data.fields == null)) {
            throw new SaveException("Invalid inventory item in save file.");
        }
    }

    private void writeAtomically(File file, byte[] bytes) throws SaveException {
        File destination = file.getAbsoluteFile();
        File directory = destination.getParentFile();
        File temporary = null;
        IOException failure = null;
        try {
            if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory()) {
                throw new IOException("Could not create the save directory.");
            }

            temporary = File.createTempFile("sao-save-", ".tmp", directory);
            try (FileOutputStream fileOutput = new FileOutputStream(temporary);
                 BufferedOutputStream output = new BufferedOutputStream(fileOutput)) {
                output.write(bytes);
                output.flush();
                fileOutput.getFD().sync();
            }

            File backup = backupFile(destination);
            if (destination.exists()) {
                copyFile(destination, backup);
                if (!destination.delete()) {
                    throw new IOException("Could not replace the previous save file.");
                }
            }

            if (!temporary.renameTo(destination)) {
                IOException renameFailure = new IOException("Could not move the new save file into place.");
                if (backup.exists()) {
                    try {
                        copyFile(backup, destination);
                    } catch (IOException restoreFailure) {
                        renameFailure.addSuppressed(restoreFailure);
                    }
                }
                throw renameFailure;
            }
        } catch (IOException e) {
            failure = e;
        } finally {
            if (temporary != null && temporary.exists() && !temporary.delete()) {
                IOException cleanupFailure = new IOException("Could not remove the temporary save file.");
                if (failure == null) {
                    failure = cleanupFailure;
                } else {
                    failure.addSuppressed(cleanupFailure);
                }
            }
        }
        if (failure != null) {
            throw new SaveException("Could not write the save file.", failure);
        }
    }

    public static final class LoadedGame {
        public final List<GameCharacter> party;
        public final List<Enemy> enemies;
        public final int world;
        public final int stage;
        public final boolean inCombat;
        public final int actorIndex;
        public final boolean effectsProcessed;

        private LoadedGame(List<GameCharacter> party, List<Enemy> enemies, int world, int stage,
                           boolean inCombat, int actorIndex, boolean effectsProcessed) {
            this.party = party;
            this.enemies = enemies;
            this.world = world;
            this.stage = stage;
            this.inCombat = inCombat;
            this.actorIndex = actorIndex;
            this.effectsProcessed = effectsProcessed;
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

    private static final class GameData {
        int version;
        int world;
        int stage;
        boolean inCombat;
        int actorIndex;
        boolean effectsProcessed;
        List<CharacterData> party;
        List<EnemyData> enemies;
    }

    private static final class CharacterData {
        String type;
        String name;
        int currentHealth;
        int maxHealth;
        int baseDamage;
        int armour;
        int level;
        int xp;
        int xpToNextLevel;
        boolean canAttack;
        ObjectData weapon;
        ObjectData[] crystals;
        List<EffectData> effects;
        Map<String, JsonElement> fields;
    }

    private static final class EnemyData {
        CharacterData character;
        int level;
        int xpReward;
        Map<String, JsonElement> fields;
    }

    private static final class ObjectData {
        String type;
        Map<String, JsonElement> fields;
    }

    private static final class EffectData {
        String type;
        String name;
        int remainingTurns;
        Map<String, JsonElement> fields;
        String casterSide;
        int casterIndex = -1;
    }
}
