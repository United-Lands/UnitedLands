package org.unitedlands.unitedlands.classes.interfaces;

import java.util.List;

import org.unitedlands.unitedlands.classes.GeopolAttributeModifier;
import org.unitedlands.unitedlands.classes.GeopolObject;

public interface GeopolModifierProvider {

    List<GeopolAttributeModifier> getModifiers(GeopolObject target);

}
