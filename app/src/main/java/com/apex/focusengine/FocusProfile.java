package com.apex.focusengine;

public enum FocusProfile {
    FOCUS("FOCUS"),
    LECTURE("LECTURE"),
    RECOVERY("RECOVERY");

    private final String storedName;

    FocusProfile(String storedName) {
        this.storedName = storedName;
    }

    public String storedName() {
        return storedName;
    }
}
