package org.zeith.cmt.mixins;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.zeith.cmt.Config;
import org.zeith.hammerlib.util.java.Cast;

@Mixin(Mob.class)
public abstract class MobMixin
{
	@Shadow
	@Final
	public GoalSelector goalSelector;
	
	@Inject(
			method = "<init>",
			at = @At("TAIL")
	)
	protected void cmt_modifyAI(EntityType<? extends Mob> pEntityType, Level pLevel, CallbackInfo ci)
	{
		if(pLevel != null && !pLevel.isClientSide())
		{
			ResourceLocation mobKey = pLevel.registryAccess().registryOrThrow(Registries.ENTITY_TYPE).getKeyOrNull(pEntityType);
			if(mobKey == null) return;
			
			Config.AttackEntity ae = Config.get(mobKey);
			if(ae == null) return;
			
			for(Config.AttackTarget target : ae.targets)
			{
				var filter = target.checker;
				goalSelector.addGoal(target.priority, new NearestAttackableTargetGoal<>(
								Cast.cast(this),
								Mob.class,
								target.check_sight,
								e -> filter.test(e.level(), e.getType())
						)
				);
			}
		}
	}
}