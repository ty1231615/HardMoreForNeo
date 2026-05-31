package org.plugin.hardmore.entities.task;

import org.apache.commons.lang3.ObjectUtils;

public class TaskUtility {

    public static final FrameTask<?, ObjectUtils.Null> EMPTY_TASK = new FrameTask<>(option -> null, TaskType.STANDING, 0);

}
