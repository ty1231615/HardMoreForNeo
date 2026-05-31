package org.plugin.hardmore.utility;

public class Progress {
    protected int current;
    protected int max;
    protected int min;
    protected int increase;

    public final IntegerModifier MAX_MODIFIER = new IntegerModifier(0);
    public final IntegerModifier MIN_MODIFIER = new IntegerModifier(0);
    public final IntegerModifier INCREASE_MODIFIER = new IntegerModifier(0);

    public Progress(int min,int max, int increaseValue) {
        this.min = min;
        this.max = max;
        this.current = min;
        this.increase = increaseValue;
    }

    public void reset() {
        this.current = getModifiedMin();
    }

    public void next() {
        int inc = getModifiedIncrease();
        int currentMax = getModifiedMax();
        int currentMin = getModifiedMin();

        if (inc > 0) {
            // 加算モード: max に達するまで増やす
            if (current < currentMax) {
                current = Math.min(current + inc, currentMax);
            }
        } else if (inc < 0) {
            // 減算モード: min に達するまで減らす (クールダウン等)
            // current が max を超えていても、min より大きければ減らし続ける
            if (current > currentMin) {
                current = Math.max(current + inc, currentMin);
            }
        }
    }

    /**
     * 現在の値を相対的に変更し、範囲内にクランプします。
     */
    public void increase(int value) {
        current += value;
        int currentMax = getModifiedMax();
        int currentMin = getModifiedMin();
        
        if (current > currentMax) {
            current = currentMax;
        } else if (current < currentMin) {
            current = currentMin;
        }
    }

    public boolean isStartLine() {
        return current <= getModifiedMin();
    }

    public boolean isComplete() {
        return current >= getModifiedMax();
    }

    public int getCurrent() {
        return current;
    }

    public int getMax() {
        return max;
    }

    public int getMin() {
        return min;
    }

    public int getIncrease() {
        return increase;
    }

    public int getModifiedMax() {
        return MAX_MODIFIER.Calculate() + getMax();
    }

    public int getModifiedMin() {
        return MIN_MODIFIER.Calculate() + getMin();
    }

    public int getModifiedIncrease() {
        return INCREASE_MODIFIER.Calculate() + getIncrease();
    }

    public void setCurrent(int current) {
        this.current = current;
    }

    public void setMin(int min) {
        this.min = min;
    }

    public void setMax(int max) {
        this.max = max;
    }
}
