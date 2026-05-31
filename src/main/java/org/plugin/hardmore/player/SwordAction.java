package org.plugin.hardmore.player;

public enum SwordAction {
    TATEGIRI(0),
    YOKOGIRI(3),
    KIRIAGE(2),
    PARRY(4),
    SHARPEN(5),
    RUSH(6);

    private final int id;

    SwordAction(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public static SwordAction fromId(int id) {
        for (SwordAction action : values()) {
            if (action.id == id) {
                return action;
            }
        }
        return null;
    }
}
