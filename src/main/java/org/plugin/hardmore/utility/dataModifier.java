package org.plugin.hardmore.utility;


import com.ibm.icu.impl.Pair;

import java.util.HashMap;
import java.util.Map;

public class dataModifier<T> {
    protected final Map<String, Pair<T, Boolean>> modifiers = new HashMap<>();
    protected final T DEFAULT_VALUE;

    public dataModifier(T defalt) {
        this.DEFAULT_VALUE = defalt;
    }

    protected void addStaticModifier(String key, T value) {
        modifiers.put(
                key,
                Pair.of(value, true)
        );
    }

    public void addModifier(String key, T value) {
        modifiers.put(
                key,
                Pair.of(value, false)
        );
    }

    public void removeModifier(String key) {
        Pair<T, Boolean> modifier = modifiers.get(key);
        if (modifier != null) {
            if (!modifier.second) {
                modifiers.remove(key);
            }
        }
    }

    public T getModifier(String key) {
        return getModifier(key, DEFAULT_VALUE);
    }

    public T getModifier(String key, T DEFALT) {
        Pair<T, Boolean> modifier = modifiers.get(key);
        if (modifier != null) {
            return modifier.first;
        }
        return DEFALT;
    }


}
