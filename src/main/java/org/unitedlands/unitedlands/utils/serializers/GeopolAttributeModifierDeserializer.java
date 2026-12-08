package org.unitedlands.unitedlands.utils.serializers;

import java.lang.reflect.Type;

import org.unitedlands.unitedlands.classes.GeopolAttributeModifier;
import org.unitedlands.unitedlands.classes.GeopolAttributeModifier.Mode;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class GeopolAttributeModifierDeserializer implements JsonDeserializer<GeopolAttributeModifier> {
    @Override
    public GeopolAttributeModifier deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
        var jsonObj = json.getAsJsonObject();
        var attributeKey = jsonObj.get("attributeKey").getAsString();
        var modifierKey = jsonObj.get("modifierKey").getAsString();
        var mode = Mode.valueOf(jsonObj.get("mode").getAsString());
        var valueModifier = getNullableDouble(jsonObj, "valueModifier");
        var dailyChangeFloorModifier = getNullableDouble(jsonObj, "dailyChangeFloorModifier");
        var dailyChangeCeilingModifier = getNullableDouble(jsonObj, "dailyChangeCeilingModifier");
        var dailyChangeModifier = getNullableDouble(jsonObj, "dailyChangeModifier");
        return new GeopolAttributeModifier(attributeKey, modifierKey, mode, valueModifier, dailyChangeFloorModifier, dailyChangeCeilingModifier, dailyChangeModifier);
    }

    private static Double getNullableDouble(JsonObject jsonObj, String key) {
        var element = jsonObj.get(key);
        if (element == null || element.isJsonNull())
            return null;
        return element.getAsDouble();
    }
}
