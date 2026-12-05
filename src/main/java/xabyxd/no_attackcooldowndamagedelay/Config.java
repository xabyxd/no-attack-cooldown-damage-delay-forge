package xabyxd.no_attackcooldowndamagedelay;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Forge's config APIs
@Mod.EventBusSubscriber(modid = NoAttackCooldown_DamageDelay.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config {
	private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

	// Damage types that keep the vanilla delay between hits (they are applied every tick or every few ticks,
	// so removing the delay would multiply the damage).
	private static final List<String> DEFAULT_EXCLUDED_DAMAGE_TYPES = Stream.of(
			DamageTypes.IN_FIRE,
			DamageTypes.CACTUS,
			DamageTypes.HOT_FLOOR,
			DamageTypes.FREEZE,
			DamageTypes.LAVA,
			DamageTypes.FELL_OUT_OF_WORLD,
			DamageTypes.SWEET_BERRY_BUSH,
			DamageTypes.IN_WALL,
			DamageTypes.OUTSIDE_BORDER,
			DamageTypes.CRAMMING)
			.map(key -> key.location().toString()).toList();

	private static final ForgeConfigSpec.BooleanValue NoAttackCooldown = BUILDER
			.comment("Removes the players attack cooldown.").define("NoAttackCooldown", true);
	private static final ForgeConfigSpec.BooleanValue NoDamageDelay = BUILDER
			.comment("Removes the delay between hits.").define("NoDamageDelay", true);
	private static final ForgeConfigSpec.BooleanValue RemoveCooldownIndicator = BUILDER
			.comment("Removes the cooldown indicator when you punch").define("RemoveCooldownIndicator", true);
	private static final ForgeConfigSpec.IntValue DamageDelayTicks = BUILDER
			.comment("Ticks between full hits when NoDamageDelay is enabled.",
					"0 = no delay at all, 10 = vanilla delay (20 ticks = 1 second).",
					"Raise it if the combat feels too strong, for example when using other combat mods.")
			.defineInRange("DamageDelayTicks", 0, 0, 10);
	private static final ForgeConfigSpec.DoubleValue RapidHitKnockbackMultiplier = BUILDER
			.comment("Knockback multiplier for hits that land while vanilla would still be on its hit delay",
					"(only used when NoDamageDelay is enabled, applies to every living entity).",
					"1.0 = unchanged, 0.5 = half the knockback on rapid hits, 0.0 = rapid hits deal damage but don't push.",
					"Lower it if mobs fly away when you hit them quickly.")
			.defineInRange("RapidHitKnockbackMultiplier", 1.0D, 0.0D, 1.0D);
	private static final ForgeConfigSpec.ConfigValue<List<? extends String>> DelayExcludedDamageTypes = BUILDER
			.comment("Damage types that keep the vanilla delay between hits even with NoDamageDelay enabled.",
					"Use damage type ids, for example \"minecraft:cactus\".")
			.defineListAllowEmpty("DelayExcludedDamageTypes", DEFAULT_EXCLUDED_DAMAGE_TYPES,
					Config::isValidDamageTypeId);
	static final ForgeConfigSpec SPEC = BUILDER.build();

	// Read from the client thread and from the server thread, so they are volatile.
	public static volatile boolean NoAttackCooldownValue = true;
	public static volatile boolean NoDamageDelayValue = true;
	public static volatile boolean RemoveCooldownIndicatorValue = true;
	public static volatile int DamageDelayTicksValue = 0;
	public static volatile double RapidHitKnockbackMultiplierValue = 1.0D;
	// Immutable set that is replaced as a whole on every (re)load, never modified in place.
	public static volatile Set<ResourceKey<DamageType>> excludedDamageTypes = toDamageTypeKeys(
			DEFAULT_EXCLUDED_DAMAGE_TYPES);

	private static boolean isValidDamageTypeId(Object value) {
		return value instanceof String id && ResourceLocation.tryParse(id) != null;
	}

	@SuppressWarnings({"null"})
	private static Set<ResourceKey<DamageType>> toDamageTypeKeys(List<? extends String> ids) {
		Set<ResourceKey<DamageType>> keys = new HashSet<>();
		for (String id : ids) {
			ResourceLocation location = ResourceLocation.tryParse(id);
			if (location != null)
				keys.add(ResourceKey.create(Registries.DAMAGE_TYPE, location));
		}
		return Set.copyOf(keys);
	}

	@SubscribeEvent
	static void onLoad(final ModConfigEvent event) {
		if (event.getConfig().getSpec() != SPEC)
			return;
		NoAttackCooldownValue = NoAttackCooldown.get();
		NoDamageDelayValue = NoDamageDelay.get();
		RemoveCooldownIndicatorValue = RemoveCooldownIndicator.get();
		DamageDelayTicksValue = DamageDelayTicks.get();
		RapidHitKnockbackMultiplierValue = RapidHitKnockbackMultiplier.get();
		excludedDamageTypes = toDamageTypeKeys(DelayExcludedDamageTypes.get());
	}
}