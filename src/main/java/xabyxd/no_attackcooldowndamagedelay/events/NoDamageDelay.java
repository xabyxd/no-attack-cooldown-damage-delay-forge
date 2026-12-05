package xabyxd.no_attackcooldowndamagedelay.events;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import xabyxd.no_attackcooldowndamagedelay.Config;
import xabyxd.no_attackcooldowndamagedelay.NoAttackCooldown_DamageDelay;

@Mod.EventBusSubscriber(modid = NoAttackCooldown_DamageDelay.MODID)
public class NoDamageDelay {
    // Vanilla lets a full hit through again once invulnerableTime is 10 or lower (10 ticks after a hit).
    private static final int VANILLA_HIT_WINDOW = 10;

    // Last hit received by each entity. Weak keys, so dead or unloaded entities don't leak.
    private static final Map<LivingEntity, HitInfo> LAST_HIT = Collections.synchronizedMap(new WeakHashMap<>());

    private record HitInfo(long gameTime, boolean rapid) {
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!Config.NoDamageDelayValue || entity.level().isClientSide())
            return;

        DamageSource source = event.getSource();
        if (isExcluded(source))
            return;

        // Remember hits made by another entity, to know later (in the knockback event) if it was a rapid one.
        if (source.getEntity() != null) {
            long now = entity.level().getGameTime();
            HitInfo previous = LAST_HIT.get(entity);
            boolean rapid = previous != null && now - previous.gameTime() < VANILLA_HIT_WINDOW;
            LAST_HIT.put(entity, new HitInfo(now, rapid));
        }

        // 0 = no delay. Otherwise the entity can be fully hit again after DamageDelayTicks ticks.
        // Math.min keeps a partial hit (made during the delay) from extending the delay.
        int delay = Config.DamageDelayTicksValue;
        int target = delay <= 0 ? 0 : VANILLA_HIT_WINDOW + delay;
        entity.invulnerableTime = Math.min(entity.invulnerableTime, target);
    }

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        double multiplier = Config.RapidHitKnockbackMultiplierValue;
        if (!Config.NoDamageDelayValue || multiplier >= 1.0D)
            return;

        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide())
            return;

        // Only the knockback of the hit registered in this same tick (the base knockback and the extra
        // one from sprinting/Knockback enchantment both happen in the same tick as the damage event).
        HitInfo hit = LAST_HIT.get(entity);
        if (hit != null && hit.rapid() && hit.gameTime() == entity.level().getGameTime())
            event.setStrength((float) (event.getStrength() * multiplier));
    }

	@SuppressWarnings({"null"})
    private static boolean isExcluded(DamageSource source) {
        for (ResourceKey<DamageType> damageType : Config.excludedDamageTypes) {
            if (source.is(damageType))
                return true;
        }
        return false;
    }
}