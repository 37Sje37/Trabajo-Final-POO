package items.shop;

import items.crystals.Crystal;
import items.weapon.Weapon;

public final class ShopItem {

    private final Object item;
    private final int price;
    private final boolean rare;

    public ShopItem(Object item, int price, boolean rare) {
        if (!(item instanceof Weapon) && !(item instanceof Crystal)) {
            throw new IllegalArgumentException("La tienda solo vende armas y cristales.");
        }
        if (price < 1) {
            throw new IllegalArgumentException("El precio debe ser positivo.");
        }
        this.item = item;
        this.price = price;
        this.rare = rare;
    }

    public Object getItem() {
        return item;
    }

    public int getPrice() {
        return price;
    }

    public boolean isRare() {
        return rare;
    }
}
