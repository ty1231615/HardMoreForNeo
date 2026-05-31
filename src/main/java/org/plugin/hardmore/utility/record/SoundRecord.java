package org.plugin.hardmore.utility.record;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public record SoundRecord(SoundEvent event, SoundSource source, float volume, float pitch) {
}
