package dev.hmclce.oceantheme;

public final class OceanMotion {
    public static final String DISABLE_PROPERTY = "hmclce.oceantheme.disableAnimations";

    private OceanMotion() {
    }

    public static boolean isEnabled() {
        return !Boolean.getBoolean(DISABLE_PROPERTY);
    }
}
