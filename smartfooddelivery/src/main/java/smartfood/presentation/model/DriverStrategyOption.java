package smartfood.presentation.model;

import smartfood.service.DriverSelectionStrategy;
import smartfood.service.FastestDriverStrategy;
import smartfood.service.FirstAvailableDriverStrategy;
import smartfood.service.NearestDriverStrategy;

/** The driver selection strategies that the screens offer. */
public enum DriverStrategyOption {
    NEAREST("Nearest driver", "Shortest distance to the restaurant"),
    FASTEST("Fastest driver", "Highest average speed"),
    FIRST_AVAILABLE("First available", "First eligible driver in the list");

    private final String label;
    private final String description;

    DriverStrategyOption(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public DriverSelectionStrategy create() {
        switch (this) {
            case FASTEST:
                return new FastestDriverStrategy();
            case FIRST_AVAILABLE:
                return new FirstAvailableDriverStrategy();
            default:
                return new NearestDriverStrategy();
        }
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return label;
    }
}
