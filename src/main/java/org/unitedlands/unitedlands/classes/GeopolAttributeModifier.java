package org.unitedlands.unitedlands.classes;

public class GeopolAttributeModifier {

    public static enum Mode {
        ADD, MULTIPLY
    }

    private String attributeKey;
    private String modifierKey;
    private Mode mode;
    private double valueModifier;
    private double dailyChangeFloorModifier;
    private double dailyChangeCeilingModifier;
    private double dailyChangeModifier;

    public GeopolAttributeModifier() {
    }

    public GeopolAttributeModifier(String attributeKey, String modifierKey, Mode mode, double valueModifier, double dailyChangeFloorModifier, double dailyChangeCeilingModifier,
            double dailyChangeModifier) {
        this.attributeKey = attributeKey;
        this.modifierKey = modifierKey;
        this.mode = mode;
        this.valueModifier = valueModifier;
        this.dailyChangeFloorModifier = dailyChangeFloorModifier;
        this.dailyChangeCeilingModifier = dailyChangeCeilingModifier;
        this.dailyChangeModifier = dailyChangeModifier;
    }

    public String getAttributeKey() {
        return attributeKey;
    }

    public void setAttributeKey(String key) {
        this.attributeKey = key;
    }

    public String getModifierKey() {
        return modifierKey;
    }

    public void setModifierKey(String modifierKey) {
        this.modifierKey = modifierKey;
    }

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public double getValueModifier() {
        return valueModifier;
    }

    public void setValueModifier(double valueModifier) {
        this.valueModifier = valueModifier;
    }

    public double getDailyChangeFloorModifier() {
        return dailyChangeFloorModifier;
    }

    public void setDailyChangeFloorModifier(double dailyChangeFloorModifier) {
        this.dailyChangeFloorModifier = dailyChangeFloorModifier;
    }

    public double getDailyChangeCeilingModifier() {
        return dailyChangeCeilingModifier;
    }

    public void setDailyChangeCeilingModifier(double dailyChangeCeilingModifier) {
        this.dailyChangeCeilingModifier = dailyChangeCeilingModifier;
    }

    public double getDailyChangeModifier() {
        return dailyChangeModifier;
    }

    public void setDailyChangeModifier(double dailaChangeModifier) {
        this.dailyChangeModifier = dailaChangeModifier;
    }

}
