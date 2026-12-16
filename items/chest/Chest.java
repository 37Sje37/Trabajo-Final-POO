<<<<<<< Updated upstream:items/chest/Chest.java
package items.chest;

=======
package chest;
>>>>>>> Stashed changes:chest/Chest.java
import items.crystals.*;
import items.weapon.Weapon;
import items.weapon.sniper.*;
import items.weapon.staff.*;
import items.weapon.sword.*;
import ornaments.Colors;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Chest {
    private boolean isBossChest;
    private List<Object> rewards;

    public Chest(int stageLevel, boolean isBossStage) {
        this.isBossChest = isBossStage;
        this.rewards = new ArrayList<>();
        generateRewards(stageLevel);
    }

    private void generateRewards(int stageLevel) {
        Random rand = new Random();

        if (isBossChest) {
            // Cofre de Boss: 1 arma escalada a (stageLevel + 1) + 1 cristal escalado a (stageLevel + 1)
            int bossRewardLevel = stageLevel + 1;
            rewards.add(getRandomWeapon(rand, bossRewardLevel));
            rewards.add(getRandomCrystal(rand, bossRewardLevel));
        } else {
            // Cofre normal de Stage: 50% cristal, 50% arma del nivel del stage actual
            if (rand.nextBoolean()) {
                rewards.add(getRandomCrystal(rand, stageLevel));
            } else {
                rewards.add(getRandomWeapon(rand, stageLevel));
            }
        }
    }

    private Weapon getRandomWeapon(Random rand, int level) {
        Weapon[] pool = {
                new AMRTiamat(level), new HecateII(level), new L115A3(level),
                new AbyssalStaff(level), new SalamanderStaff(level), new SilveryEternity(level),
                new AnnealBlade(level), new Elucidator(level), new LambentLight(level)
        };
        return pool[rand.nextInt(pool.length)];
    }

    private Crystal getRandomCrystal(Random rand, int level) {
        Crystal[] pool = {
                new BandageCrystal(level), new CoffeeCrystal(level), new FrostCrystal(level),
                new HealingCrystal(level), new PowerCrystal(level), new WeaponCrystal(level)
        };
        return pool[rand.nextInt(pool.length)];
    }

    public List<Object> open() {
        String title = isBossChest
                ? Colors.GOLD + " [ BOSS TREASURE CHEST OPENED! ] " + Colors.RESET
                : Colors.YELLOW + " [ STAGE CHEST OPENED! ]" + Colors.RESET;

        System.out.println("\n  " + title);
        for (Object item : rewards) {
            System.out.println("    -> Obtienes: " + item.toString());
        }
        System.out.println();
        return rewards;
    }
}