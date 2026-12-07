package com.emberwake;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Right-click a block to summon the Ember Tyrant. */
public class SmolderingSigilItem extends Item {
    public SmolderingSigilItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;

        Player player = ctx.getPlayer();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            if (player != null) player.displayClientMessage(
                    Component.translatable("message.emberwake.peaceful"), true);
            return InteractionResult.FAIL;
        }

        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        EmberTyrant boss = ModEntities.EMBER_TYRANT.get().create(level);
        if (boss == null) return InteractionResult.FAIL;

        boss.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360f, 0f);
        boss.finalizeSpawn((ServerLevelAccessor) level, level.getCurrentDifficultyAt(pos),
                MobSpawnType.MOB_SUMMONED, null);
        level.addFreshEntity(boss);
        level.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5f, 0.6f);

        if (player == null || !player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }
}
