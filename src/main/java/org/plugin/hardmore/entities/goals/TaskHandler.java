package org.plugin.hardmore.entities.goals;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.plugin.hardmore.entities.task.TaskLine;
import org.plugin.hardmore.entities.task.TaskState;

import java.util.ArrayList;

public class TaskHandler<Option, Result extends TaskState> extends Goal {

    public boolean validity;
    public final ArrayList<TaskLine<Option, Result>> taskLines = new ArrayList<>();
    private final ArrayList<TaskLine<Option, Result>> pendingTasks = new ArrayList<>();
    public final Option option;

    public TaskHandler(boolean validity, Option option) {
        this.validity = validity;
        this.option = option;
    }

    public <N extends TaskLine<Option,Result>> N addTaskLine(N taskLine) {
        this.pendingTasks.add(taskLine);
        return taskLine;
    }

    @Override
    public void tick() {
        // 保留されていたタスクをメインリストに追加
        if (!this.pendingTasks.isEmpty()) {
            this.taskLines.addAll(this.pendingTasks);
            this.pendingTasks.clear();
        }

        for (TaskLine<Option, Result> taskLine : this.taskLines) {
            if (!taskLine.isComplete()) {
                taskLine.run(this.option);
            }
        }

        for (int i = this.taskLines.size() - 1; i >= 0; i--) {
            TaskLine<Option, Result> taskLine = this.taskLines.get(i);
            if (taskLine.isComplete()) {
                this.taskLines.remove(i);
            }
        }
    }

    protected boolean canContinue() {
        return this.validity && (!this.taskLines.isEmpty() || !this.pendingTasks.isEmpty());
    }

    @Override
    public boolean canContinueToUse() {
        return this.canContinue();
    }

    @Override
    public boolean canUse() {
        return this.canContinue();
    }
}
