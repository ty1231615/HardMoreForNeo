package org.plugin.hardmore.utility;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.damagesource.DamageType;

/**
 * Utility to prevent infinite recursion in damage reflection and sharing.
 */
public class DamageRecursionTracker {
    private static final ThreadLocal<Boolean> IS_PROCESSING = ThreadLocal.withInitial(() -> false);
    
    /**
     * Damage types that should not trigger further reflection or sharing.
     */
    public static final TagKey<DamageType> IS_REFLECTION = TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("hardmore", "is_reflection"));

    /**
     * Checks if we are currently processing a damage event within this thread.
     */
    public static boolean isProcessing() {
        return IS_PROCESSING.get();
    }

    /**
     * Checks if the damage source should be ignored by reflection logic to avoid infinite loops.
     * Includes checking if we are already processing a damage event in this thread,
     * and checking for specific damage types/tags.
     */
    public static boolean shouldIgnore(DamageSource source) {
        return IS_PROCESSING.get() || source.is(DamageTypes.THORNS) || source.is(IS_REFLECTION);
    }

    /**
     * Executes an action while marking the thread as processing damage, 
     * preventing further nested reflection/sharing from this thread.
     */
    public static void handle(Runnable action) {
        if (IS_PROCESSING.get()) return;
        
        IS_PROCESSING.set(true);
        try {
            action.run();
        } finally {
            IS_PROCESSING.set(false);
        }
    }
}
