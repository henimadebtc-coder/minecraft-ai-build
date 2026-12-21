package com.henima.amancity.forge;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** What each kind of shop sells and buys (paid in emeralds). */
final class Trades {
    private Trades() {}
    private static MerchantOffer sell(Item item, int count, int price) { return new MerchantOffer(new ItemStack(Items.EMERALD, price), new ItemStack(item, count), 16, 1, 0.05f); }
    private static MerchantOffer buy(Item item, int count, int pay) { return new MerchantOffer(new ItemStack(item, count), new ItemStack(Items.EMERALD, pay), 16, 1, 0.05f); }
    static MerchantOffers make(Role role, RandomSource r) {
        MerchantOffers o = new MerchantOffers();
        switch (role) {
            case SHOPKEEPER: {
                MerchantOffer[] all = {sell(Items.BREAD, 6, 1), sell(Items.APPLE, 4, 1), sell(Items.COOKED_CHICKEN, 4, 2), sell(Items.CAKE, 1, 3), sell(Items.COOKIE, 8, 1),
                        sell(Items.TORCH, 16, 1), sell(Items.LANTERN, 2, 1), sell(Items.FLOWER_POT, 3, 1), sell(Items.PAPER, 16, 1), sell(Items.BOOK, 2, 2),
                        sell(Items.WHITE_WOOL, 8, 2), sell(Items.GLASS, 16, 2), sell(Items.CHEST, 2, 1), sell(Items.CLOCK, 1, 4), sell(Items.COMPASS, 1, 4),
                        buy(Items.WHEAT, 20, 1), buy(Items.STRING, 14, 1), buy(Items.COAL, 15, 1)};
                for (int i = 0; i < all.length; i++) if (r.nextFloat() < 0.45f) o.add(all[i]);
                if (o.isEmpty()) o.add(all[0]);
                break;
            }
            case CHEF:
                o.add(sell(Items.COOKED_BEEF, 4, 2)); o.add(sell(Items.COOKED_SALMON, 4, 2)); o.add(sell(Items.MUSHROOM_STEW, 1, 1));
                o.add(sell(Items.RABBIT_STEW, 1, 2)); o.add(sell(Items.PUMPKIN_PIE, 3, 2)); o.add(buy(Items.COD, 12, 1)); break;
            case FARMER:
                o.add(sell(Items.WHEAT_SEEDS, 16, 1)); o.add(sell(Items.CARROT, 8, 1)); o.add(sell(Items.POTATO, 8, 1)); o.add(sell(Items.BREAD, 6, 1));
                o.add(buy(Items.WHEAT, 20, 1)); o.add(buy(Items.PUMPKIN, 6, 1)); o.add(sell(Items.HAY_BLOCK, 2, 1)); break;
            case MONK:
                o.add(sell(Items.CANDLE, 4, 1)); o.add(sell(Items.EXPERIENCE_BOTTLE, 2, 3)); o.add(sell(Items.GOLDEN_CARROT, 3, 3)); o.add(sell(Items.BELL, 1, 6)); break;
            default:
        }
        return o;
    }
}
