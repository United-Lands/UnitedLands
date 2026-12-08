package org.unitedlands.unitedlands.classes;

public class GeopolAttributeModifier {

    public static enum Mode {
        ADD, MULTIPLY
    }

    private String attributeKey;
    private String modifierKey;
    private Mode mode;
    private Double valueModifier;
    private Double dailyChangeFloorModifier;
    private Double dailyChangeCeilingModifier;
    private Double dailyChangeModifier;

    public GeopolAttributeModifier() {
    }

    public GeopolAttributeModifier(String attributeKey, String modifierKey, Mode mode, Double valueModifier, Double dailyChangeFloorModifier, Double dailyChangeCeilingModifier,
            Double dailyChangeModifier) {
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

    public Double getValueModifier() {
        return valueModifier;
    }

    public void setValueModifier(Double valueModifier) {
        this.valueModifier = valueModifier;
    }

    public Double getDailyChangeFloorModifier() {
        return dailyChangeFloorModifier;
    }

    public void setDailyChangeFloorModifier(Double dailyChangeFloorModifier) {
        this.dailyChangeFloorModifier = dailyChangeFloorModifier;
    }

    public Double getDailyChangeCeilingModifier() {
        return dailyChangeCeilingModifier;
    }

    public void setDailyChangeCeilingModifier(Double dailyChangeCeilingModifier) {
        this.dailyChangeCeilingModifier = dailyChangeCeilingModifier;
    }

    public Double getDailyChangeModifier() {
        return dailyChangeModifier;
    }

    public void setDailyChangeModifier(Double dailaChangeModifier) {
        this.dailyChangeModifier = dailaChangeModifier;
    }

}
