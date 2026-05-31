package org.plugin.hardmore.entities.task;

import org.plugin.hardmore.utility.Progress;

import java.util.function.Function;

public class FrameTask<Opt,Result> {

    public int delayTick;
    public boolean complete = false;
    protected final Function<Opt,Result> run;
    public final TaskType type;
    private Progress repeat = new Progress(0,0,1);

    public FrameTask(Function<Opt,Result> run, TaskType type, int delayTick) {
        this.delayTick = delayTick;
        this.type = type;
        this.run = run;
    }

    public Result Execution(Opt option) {
        this.complete = true;
        return this.run.apply(option);
    }

    public static <O> FrameTask<O,TaskState> extension(TaskType type ,int delay) {
        return new FrameTask<>(opt -> { return TaskState.REPEAT; }, type,delay);
    }

    public Progress getRepeatProgress() { return repeat; }

    public FrameTask<Opt,Result> setRepeat(Progress n) {
        this.repeat = n;
        return this;
    }

}
