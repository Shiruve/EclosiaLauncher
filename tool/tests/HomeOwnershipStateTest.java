import com.neogamelab.neostation.HomeOwnershipState;

public final class HomeOwnershipStateTest {
    public static void main(String[] args) {
        HomeOwnershipState state = new HomeOwnershipState();
        assert !state.update(false) && state.isSecondaryAllowed() : "manual launch must work";
        assert !state.update(true) : "gaining HOME must not close the panel";
        assert !state.update(true) && state.isSecondaryAllowed() : "game launch keeps HOME";
        assert !state.update(null) && state.ownsHome() : "lookup failure preserves ownership";
        assert state.update(false) && !state.isSecondaryAllowed() : "changing launcher closes panel";
        assert !state.update(false) && !state.isSecondaryAllowed() : "repeat events must not reopen it";
        assert !state.update(null) && !state.isSecondaryAllowed() : "unknown must not undo release";
        assert !state.update(true) && state.isSecondaryAllowed() : "choosing Eclosia again restores it";
        assert state.update(false) : "a second loss still closes it";
        state.explicitOpen();
        assert state.isSecondaryAllowed() && !state.ownsHome() : "explicit app open is permitted";
        assert !state.update(false) && state.isSecondaryAllowed() : "manual open is not a new loss";
        System.out.println("Home ownership lifecycle assertions passed");
    }
}
