package com.neogamelab.neostation;

/** Tracks loss of HOME without treating an ordinary game launch as a loss. */
public final class HomeOwnershipState {
    private boolean ownsHome;
    private boolean released;

    /** A failed lookup is unknown, not evidence that the launcher was changed. */
    public boolean update(Boolean resolvedOwnership) {
        if (resolvedOwnership == null) return false;
        boolean lost = ownsHome && !resolvedOwnership;
        ownsHome = resolvedOwnership;
        released = (released || lost) && !ownsHome;
        return lost;
    }

    public boolean isSecondaryAllowed() { return !released; }
    public boolean ownsHome() { return ownsHome; }

    /** Explicitly opening the app may use two displays without being HOME. */
    public void explicitOpen() { released = false; }
}
