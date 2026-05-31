package org.plugin.hardmore.entities.goals;

public class WeightedElement<T> {
    public final T element;
    public final double probability; // 0.0～100.0

    public WeightedElement(T element, double probability) {
        this.element = element;
        this.probability = probability;
    }
}