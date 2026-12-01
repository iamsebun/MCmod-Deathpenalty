package com.example.deathpenalty.entity;

import com.example.deathpenalty.Config;
import com.example.deathpenalty.logic.DeathPenaltyHandler;
import com.example.deathpenalty.registry.ModEntities;
import com.example.deathpenalty.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 圣灵祝福的投掷实体：落地瞬间一次性结算范围内玩家（M4=A），然后原地显示 3 秒粒子阵。
 */
public class SpiritBlessingEntity extends ThrowableItemProjectile {
    private static final int AURA_TICKS = 60;

    private boolean settled = false;
    private int auraTicks = AURA_TICKS;

    public SpiritBlessingEntity(EntityType<? extends SpiritBlessingEntity> type, Level level) {
        super(type, level);
    }

    public SpiritBlessingEntity(Level level, LivingEntity shooter) {
        super(ModEntities.SPIRIT_BLESSING.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SPIRIT_BLESSING.get();
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (level().isClientSide || settled) {
            return;
        }
        settled = true;
        if (hitResult instanceof EntityHitResult entityHit) {
            setPos(entityHit.getEntity().getX(), entityHit.getEntity().getY() + 0.2D, entityHit.getEntity().getZ());
        } else if (hitResult instanceof BlockHitResult blockHit) {
            Vec3 loc = blockHit.getLocation();
            setPos(loc.x, loc.y + 0.15D, loc.z);
        }
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        settle((ServerLevel) level());
    }

    private void settle(ServerLevel serverLevel) {
        double radius = Config.BLESSING_RADIUS.get();
        Vec3 center = position();
        double minY = serverLevel.getMinBuildHeight() - 32;
        double maxY = serverLevel.getMaxBuildHeight() + 32;
        AABB area = new AABB(center.x - radius, minY, center.z - radius,
                center.x + radius, maxY, center.z + radius);

        serverLevel.sendParticles(ParticleTypes.FLASH, center.x, center.y + 0.4D, center.z, 2, 0.0D, 0.0D, 0.0D, 0.0D);
        serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.4F, 0.9F);
        serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 0.5F, 1.6F);

        // 圆形阵：只按水平距离过滤，垂直方向不限制
        List<ServerPlayer> players = serverLevel.getEntitiesOfClass(ServerPlayer.class, area, p -> p.isAlive()
                && Math.hypot(p.getX() - center.x, p.getZ() - center.z) <= radius);

        for (ServerPlayer player : players) {
            boolean cleared = DeathPenaltyHandler.bless(player);
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.8F);
            if (cleared) {
                player.sendSystemMessage(Component.translatable("deathpenalty.msg.blessed")
                        .withStyle(ChatFormatting.AQUA));
            } else {
                // 身上没有惩罚：改为获得 1 小时的「圣灵祝福」效果，可赦免一次死亡惩罚
                DeathPenaltyHandler.grantSpiritBlessing(player);
                player.sendSystemMessage(Component.translatable("deathpenalty.msg.blessed")
                        .withStyle(ChatFormatting.AQUA));
                player.sendSystemMessage(Component.translatable("deathpenalty.msg.blessing_effect")
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        if (players.isEmpty()) {
            serverLevel.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.5D, center.z, 6, 0.2D, 0.2D, 0.2D, 0.02D);
        }
    }

    @Override
    public void tick() {
        if (!settled) {
            super.tick();
            return;
        }
        // 落地后停住，只画粒子阵
        if (!level().isClientSide) {
            auraTicks--;
            if (auraTicks <= 0) {
                discard();
                return;
            }
            if (auraTicks % 4 == 0) {
                spawnRing();
            }
        }
    }

    private void spawnRing() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double radius = Config.BLESSING_RADIUS.get();
        int points = 32;
        float fade = (float) auraTicks / AURA_TICKS;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points + (AURA_TICKS - auraTicks) * 0.01D;
            double px = getX() + Math.cos(angle) * radius;
            double pz = getZ() + Math.sin(angle) * radius;
            serverLevel.sendParticles(ParticleTypes.END_ROD, px, getY() + 0.1D + fade * 0.5D, pz,
                    1, 0.0D, 0.02D, 0.0D, 0.0D);
            if (i % 4 == 0) {
                serverLevel.sendParticles(ParticleTypes.ENCHANT, px, getY() + 0.2D, pz,
                        1, 0.0D, 0.4D, 0.0D, 0.05D);
            }
        }
    }

    @Override
    public boolean isPickable() {
        return !settled;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }
}
