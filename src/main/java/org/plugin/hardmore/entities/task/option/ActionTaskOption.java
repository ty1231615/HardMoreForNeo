package org.plugin.hardmore.entities.task.option;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.plugin.hardmore.entities.goals.SkillHandler;

import java.util.function.Supplier;

public record ActionTaskOption<S extends SkillHandler,E extends Mob,T extends LivingEntity>(Supplier<S> SkillHandlerSupplier, @Nullable Supplier<E> EntitySupplier, @Nullable Supplier<T> TargetSupplier) {}
