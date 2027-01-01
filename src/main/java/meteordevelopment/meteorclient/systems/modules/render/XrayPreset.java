package meteordevelopment.meteorclient.systems.modules.render;

public enum XrayPreset {
    Custom("Custom", "Custom configuration"),
    Mining("Mining", "Optimized for ore mining"),
    Nether("Nether", "Optimized for Nether exploration"),
    End("End", "Optimized for End exploration"),
    BaseHunting("Base Hunting", "Optimized for finding bases"),
    Full("Full", "Show everything with low opacity");

    private final String name;
    private final String description;

    XrayPreset(String name, String description) {
        this.name = name;
        this.description = description;
    }

    @Override
    public String toString() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}