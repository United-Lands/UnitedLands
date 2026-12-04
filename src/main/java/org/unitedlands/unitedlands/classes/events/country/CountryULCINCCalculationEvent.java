package org.unitedlands.unitedlands.classes.events.country;

import org.unitedlands.unitedlands.classes.Country;
import org.unitedlands.unitedlands.classes.events.base.CountryEvent;

public class CountryULCINCCalculationEvent extends CountryEvent {

    private final double originalActivityIndex;
    private final double originalEconomyIndex;
    private final double originalMilitaryIndex;
    private final double originalGeographicIndex;

    private double finalActivityIndex;
    private double finalEconomyIndex;
    private double finalMilitaryIndex;
    private double finalGeographicIndex;
    
    public CountryULCINCCalculationEvent(Country country, double originalActivityIndex, double originalEconomyIndex,
            double originalMilitaryIndex, double originalGeographicIndex) {
        super(country);
        this.originalActivityIndex = originalActivityIndex;
        this.finalActivityIndex = originalActivityIndex;
        this.originalEconomyIndex = originalEconomyIndex;
        this.finalEconomyIndex = originalEconomyIndex;
        this.originalMilitaryIndex = originalMilitaryIndex;
        this.finalMilitaryIndex = originalMilitaryIndex;
        this.originalGeographicIndex = originalGeographicIndex;
        this.finalGeographicIndex = originalGeographicIndex;
    }

    public double getOriginalActivityIndex() {
        return originalActivityIndex;
    }

    public double getOriginalEconomyIndex() {
        return originalEconomyIndex;
    }

    public double getOriginalMilitaryIndex() {
        return originalMilitaryIndex;
    }

    public double getOriginalGeographicIndex() {
        return originalGeographicIndex;
    }

    public double getFinalActivityIndex() {
        return finalActivityIndex;
    }

    public void setFinalActivityIndex(double finalActivityIndex) {
        this.finalActivityIndex = finalActivityIndex;
    }

    public double getFinalEconomyIndex() {
        return finalEconomyIndex;
    }

    public void setFinalEconomyIndex(double finalEconomyIndex) {
        this.finalEconomyIndex = finalEconomyIndex;
    }

    public double getFinalMilitaryIndex() {
        return finalMilitaryIndex;
    }

    public void setFinalMilitaryIndex(double finalMilitaryIndex) {
        this.finalMilitaryIndex = finalMilitaryIndex;
    }

    public double getFinalGeographicIndex() {
        return finalGeographicIndex;
    }

    public void setFinalGeographicIndex(double finalGeographicIndex) {
        this.finalGeographicIndex = finalGeographicIndex;
    }


}
