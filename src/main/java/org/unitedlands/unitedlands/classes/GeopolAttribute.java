package org.unitedlands.unitedlands.classes;

import net.kyori.adventure.audience.Audience;

public class GeopolAttribute {

    private final GeopolAttributeDefinition definition;
    private double currentValue;
    private double dailyChangeFloor;
    private double dailyChangeCeiling;
    private double dailyChange;

    public GeopolAttribute(GeopolAttributeDefinition definition, double currentValue) {
        this.definition = definition;
        this.currentValue = currentValue;
        this.dailyChangeFloor = definition.dailyChangeFloor();
        this.dailyChangeCeiling = definition.dailyChangeCeiling();
        this.dailyChange = definition.dailyChange();
    }

    private GeopolAttribute(GeopolAttribute source) {
        this.definition = source.definition;
        this.currentValue = source.currentValue;
        this.dailyChangeFloor = source.dailyChangeFloor;
        this.dailyChangeCeiling = source.dailyChangeCeiling;
        this.dailyChange = source.dailyChange;
    }

    public GeopolAttributeDefinition getDefinition() {
        return definition;
    }

    public String getKey() {
        return definition.key();
    }

    public String getDisplayName(Audience target) {
        return definition.getDisplayName(target);
    }

    public double getCurrentValue() {
        return currentValue;
    }

    void setCurrentValue(double currentValue) {
        this.currentValue = currentValue;
    }

    public double getDailyChangeFloor() {
        return dailyChangeFloor;
    }

    void setDailyChangeFloor(double dailyChangeFloor) {
        this.dailyChangeFloor = dailyChangeFloor;
    }

    public double getDailyChangeCeiling() {
        return dailyChangeCeiling;
    }

    void setDailyChangeCeiling(double dailyChangeCeiling) {
        this.dailyChangeCeiling = dailyChangeCeiling;
    }

    public double getDailyChange() {
        return dailyChange;
    }

    void setDailyChange(double dailyChange) {
        this.dailyChange = dailyChange;
    }

    public GeopolAttribute clone() {
        return new GeopolAttribute(this);
    }

}
