package smartfood.presentation.view;

import smartfood.domain.user;
import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.Roles;

/** What every screen needs: the data, the signed-in user and the main window. */
public final class Session {

    private final AppStore store;
    private final user currentUser;
    private final MainFrame frame;
    private final SimulationController simulation;

    Session(AppStore store, user currentUser, MainFrame frame, SimulationController simulation) {
        this.store = store;
        this.currentUser = currentUser;
        this.frame = frame;
        this.simulation = simulation;
    }

    public AppStore store() {
        return store;
    }

    public user user() {
        return currentUser;
    }

    public MainFrame frame() {
        return frame;
    }

    public SimulationController simulation() {
        return simulation;
    }

    public boolean isAdmin() {
        return Roles.isAdmin(currentUser);
    }
}
