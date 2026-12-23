package dev.zennbu.incursions;

public enum IncursionPhase {
    IDLE("Idle", 0),
    AWAKENING("Cosmic atmosphere", 100),
    PLANETS("Planet appearance", 180),
    DISTORTION("Space distortion", 140),
    COLLISION("Planet convergence", 160),
    SHOCKWAVE("Shockwave", 80),
    RESTORING("Restoring world", 20);

    private final String displayName;
    private final int durationTicks;

    IncursionPhase(String displayName, int durationTicks) {
        this.displayName = displayName;
        this.durationTicks = durationTicks;
    }

    public String displayName() {
        return displayName;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public IncursionPhase next() {
        return switch (this) {
            case AWAKENING -> PLANETS;
            case PLANETS -> DISTORTION;
            case DISTORTION -> COLLISION;
            case COLLISION -> SHOCKWAVE;
            case SHOCKWAVE -> RESTORING;
            default -> IDLE;
        };
    }
}
