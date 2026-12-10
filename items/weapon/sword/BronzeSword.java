package items.weapon.sword;

import characters.GameCharacter;

public class BronzeSword extends Sword{

    // 1. Constructor vacío (Nivel 1, sharpness aleatorio 85-100) -> Para CharacterCreator
    public BronzeSword() {
        this(1);
    }

    // 2. Constructor solo con nivel (sharpness aleatorio 85-100) -> Para Chest
    public BronzeSword(int level) {
        this((int) (Math.random() * 16) + 85, level);
    }

    // 3. Constructor principal: (sharpness, level)
    public BronzeSword(int sharpness, int level) {
        super("Basic Sword", 12, sharpness, level);
    }

    @Override
    public String toString() {
        return "[Sword] " + super.toString() + " | Efecto: Ninguno (Arma inicial)";
    }

}
