package org.plugin.hardmore.entities.task;

import org.plugin.hardmore.utility.Progress;

import java.util.ArrayList;

public class TaskLine<Opt, Result extends TaskState> {

    public final ArrayList<FrameTask<Opt,Result>> Tasks = new ArrayList<>();

    protected int currentTick = 0;

    protected void nextTick() {
        this.currentTick++;
    }

    public <T extends FrameTask<Opt,Result>> T addTask(T task) {
        this.Tasks.add(task);
        return task;
    }

    public boolean isComplete() {
        for (FrameTask<Opt,Result> task : this.Tasks) {
            if (!task.complete) {
                return false;
            }
        }
        return true;
    }

    public void run(Opt option) {
        for (int i = 0; i < this.Tasks.size(); i++) {
            FrameTask<Opt,Result> task = this.Tasks.get(i);
            if (!task.complete) {
                if (task.type == TaskType.STANDING) {
                    if (i != 0) {
                        break;
                    }
                }
                if (task.delayTick <= this.currentTick) {
                    TaskState result = task.Execution(option);
                    if (result.equals(TaskState.SUCCESS)) {
                        task.complete = true;
                    }
                    // repeat task compute
                    if (result.equals(TaskState.REPEAT)) {
                        Progress progress = task.getRepeatProgress();
                        task.complete = false;
                        if (progress.isComplete()) {
                            task.complete = true;
                            progress.reset();
                        }
                        progress.next();
                    }

                    if (task.type != TaskType.CONTINUE) {
                        this.currentTick = 0;
                    }
                }
                if (task.type == TaskType.AFTER_STANDING) {
                    break;
                }
            }
        }
        nextTick();
    }

}
