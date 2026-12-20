package smartfood.presentation;

import javax.swing.SwingUtilities;

import smartfood.presentation.model.AppStore;
import smartfood.presentation.model.SampleData;
import smartfood.presentation.ui.Theme;
import smartfood.presentation.view.LoginFrame;
import smartfood.presentation.view.SimulationController;

/**
 * Entry point of the Swing desktop application.
 * Right-click this class in Eclipse and choose Run As &gt; Java Application.
 */
public final class SmartFoodApp {

    private SmartFoodApp() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            AppStore store = SampleData.create();
            SimulationController simulation = new SimulationController(store);
            new LoginFrame(store, simulation).setVisible(true);
        });
    }
}
