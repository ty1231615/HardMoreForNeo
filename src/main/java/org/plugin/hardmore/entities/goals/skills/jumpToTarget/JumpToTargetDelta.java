package org.plugin.hardmore.entities.goals.skills.jumpToTarget;

public class JumpToTargetDelta {

    public double JumpScale;
    public double JumpHeight;
    public double ActiveRange;

    public JumpToTargetDelta(double jumpScale, double activeRange) {
        this.JumpScale = jumpScale;
        this.ActiveRange = activeRange;
    }

}
