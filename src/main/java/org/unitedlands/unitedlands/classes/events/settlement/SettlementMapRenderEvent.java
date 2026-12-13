package org.unitedlands.unitedlands.classes.events.settlement;

import org.unitedlands.unitedlands.classes.Settlement;
import org.unitedlands.unitedlands.classes.events.base.SettlementEvent;

public class SettlementMapRenderEvent extends SettlementEvent {

    private String name;
    private String infoBox;
    private int fillColor;
    private int strokeColor;

    public SettlementMapRenderEvent(Settlement settlement, String name, String infoBox, int fillColor,
            int strokeColor) {
        super(settlement);
        this.name = name;
        this.infoBox = infoBox;
        this.fillColor = fillColor;
        this.strokeColor = strokeColor;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getInfoBox() {
        return infoBox;
    }

    public void setInfoBox(String infoBox) {
        this.infoBox = infoBox;
    }

    public int getFillColor() {
        return fillColor;
    }

    public void setFillColor(int fillColor) {
        this.fillColor = fillColor;
    }

    public int getStrokeColor() {
        return strokeColor;
    }

    public void setStrokeColor(int strokeColor) {
        this.strokeColor = strokeColor;
    }

}
