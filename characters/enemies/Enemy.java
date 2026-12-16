package characters.enemies;

import characters.GameCharacter;
import ornaments.Colors;

import java.util.concurrent.ThreadLocalRandom;

public abstract class Enemy extends GameCharacter {

    public static final int MAX_GOLD_REWARD = 5000;

    protected int level;
    protected int xpReward;
    private int goldReward;
    private boolean goldRewardClaimed;

    public Enemy(String name, int baseHealth, int baseDamage, int baseArmour, int baseXp, int level) {
        super(
                name,
                scaleStat(baseHealth, level),
                scaleStat(baseDamage, level),
                Math.min(70, baseArmour + (level - 1) * 2)
        );
        this.level = Math.max(1, level);
        this.xpReward = scaleStat(baseXp, this.level);
        this.goldReward = generateGoldReward();
        this.goldRewardClaimed = false;
    }

    private int generateGoldReward() {
        long baseReward = 10L + (long) this.xpReward * 2;
        if (this instanceof BossEnemy) {
            baseReward *= 2;
        }

        int variation = (int) Math.min(baseReward / 10, MAX_GOLD_REWARD / 10);
        int randomVariation = ThreadLocalRandom.current().nextInt(-variation, variation + 1);
        long reward = baseReward + randomVariation;
        return (int) Math.max(1, Math.min(MAX_GOLD_REWARD, reward));
    }

    protected static int scaleStat(int baseValue, int level) {
        int validLevel = Math.max(1, level);
        double multiplier = 1.0 + (validLevel - 1) * 0.15;
        return (int) Math.round(baseValue * multiplier);
    }

    public abstract void takeTurn(GameCharacter target);

    public int getLevel() {
        return this.level;
    }

    public int getXpReward() {
        return this.xpReward;
    }

    public int getGoldReward() {
        return this.goldReward;
    }

    public boolean claimGoldReward() {
        if (this.goldRewardClaimed) {
            return false;
        }
        this.goldRewardClaimed = true;
        return true;
    }

    public boolean isGoldRewardClaimed() {
        return this.goldRewardClaimed;
    }

    public void restoreGoldReward(int goldReward, boolean claimed) {
        this.goldReward = Math.max(1, Math.min(MAX_GOLD_REWARD, goldReward));
        this.goldRewardClaimed = claimed;
    }

    @Override
    public String toString() {
        return Colors.CRIMSON + "[Lv." + this.level + "] " + Colors.RESET + super.toString() +
                Colors.GRAY + "\tXP: " + Colors.GOLD + this.xpReward + Colors.RESET;
    }
}

