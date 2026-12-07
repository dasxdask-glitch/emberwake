package com.emberwake;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/** Heavy blade that sets whatever it hits ablaze. */
public class EmberMaulItem extends SwordItem {
    public EmberMaulItem(Tier tier, Properties props) {
        super(tier, props);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.igniteForSeconds(6);
        return super.hurtEnemy(stack, target, attacker);
    }
}
