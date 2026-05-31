package org.plugin.hardmore.entities.goals;

import net.minecraft.world.entity.Mob;
import java.util.ArrayList;
import java.util.List;

public class SkillHistory {
    private static final List<SkillRecord> history = new ArrayList<>();
    private static final int MAX_HISTORY_SIZE = 50;

    public static void log(Mob mob, AbstractSkill skill) {
        history.add(0, new SkillRecord(
            mob.getType().getDescription().getString(),
            mob.getX(), mob.getY(), mob.getZ(),
            skill.getClass().getSimpleName(),
            System.currentTimeMillis()
        ));

        if (history.size() > MAX_HISTORY_SIZE) {
            history.remove(history.size() - 1);
        }
    }

    public static List<SkillRecord> getHistory() {
        return new ArrayList<>(history);
    }

    public static record SkillRecord(
        String mobName,
        double x, double y, double z,
        String skillName,
        long timestamp
    ) {}
}
