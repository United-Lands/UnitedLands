package org.unitedlands.unitedlands.integrations.language;

import java.util.Locale;
import java.util.UUID;

import org.unitedlands.services.UnitedLanguageService;
import org.unitedlands.unitedlands.classes.metadata.StringMetaDataField;
import org.unitedlands.unitedlands.managers.UnitedLandsDataManager;

public class UnitedLandsLanguageService implements UnitedLanguageService {

    public static final String METADATA_KEY = "language";

    @Override
    public Locale getLocale(UUID playerId) {
        var dataManager = UnitedLandsDataManager.instance();
        if (dataManager == null)
            return null;

        var citizen = dataManager.getCitizen(playerId);
        if (citizen == null)
            return null;

        var field = citizen.getMetadata(METADATA_KEY);
        if (field == null || field.getValue() == null)
            return null;

        var tag = String.valueOf(field.getValue());
        if (tag.isEmpty())
            return null;

        return Locale.forLanguageTag(tag);
    }

    @Override
    public void setLocale(UUID playerId, Locale locale) {
        var citizen = UnitedLandsDataManager.instance().getCitizen(playerId);
        if (citizen == null)
            return;

        if (locale == null)
            citizen.removeMetadata(METADATA_KEY);
        else
            citizen.addMetadata(new StringMetaDataField(METADATA_KEY, locale.toLanguageTag()));

        citizen.save();
    }

}
