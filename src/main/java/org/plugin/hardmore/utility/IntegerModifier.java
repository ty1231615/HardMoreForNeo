package org.plugin.hardmore.utility;

import com.ibm.icu.impl.Pair;

public class IntegerModifier extends dataModifier<Integer> {
    public IntegerModifier(int defalt) {
        super(defalt);
    }

    public int Calculate() {
        int total = DEFAULT_VALUE;
        for (String key : modifiers.keySet()) {
            Pair<Integer, Boolean> modifier = modifiers.get(key);
            if (modifier != null) {
                total += modifier.first;
            }
        }
        return total;
    }
}
