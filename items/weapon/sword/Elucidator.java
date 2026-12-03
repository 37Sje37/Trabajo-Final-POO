package items.weapon.sword;

import ornaments.Colors;

public class Elucidator extends Sword {

    private double skillProbability;

    // 1. Constructor vacío (Nivel 1, sharpness aleatorio 85-100)
    public Elucidator() {
        this(1);
    }

    // 2. Constructor solo con nivel (sharpness aleatorio 85-100) -> Para Chest
    public Elucidator(int level) {
        this((int) (Math.random() * 16) + 85, level);
    }

    // 3. Constructor principal: (sharpness, level)
    public Elucidator(int sharpness, int level) {
        super("Elucidator", 70, sharpness, level);
    }

    private void recalculateSkillProbability() {
        this.skillProbability = Math.min(1.0, 0.30 + 0.03 * this.level);
    }

    @Override
    public void levelUp() {
        super.levelUp();
        recalculateSkillProbability();
    }

    @Override
    public void setLevel(int level) {
        super.setLevel(level);
        recalculateSkillProbability();
    }

    @Override
    public int getDamage() {
        int damage = super.getDamage();
        double currentSkillProb = this.skillProbability * this.getSharpnessRatio();

        if (this.sharpness > 0 && Math.random() < currentSkillProb) {
            System.out.println(Colors.PURPLE + "Sword Skill activated: Vorpal Strike!" + Colors.RESET);
            return damage * 2;
        }
        return damage;
    }

    @Override
    public String toString() {
        return super.toString() + Colors.GRAY + "\tSkill Probability: " + Colors.CYAN +
                (int) Math.round(this.skillProbability * 100) + "%" + Colors.RESET;
    }
}
