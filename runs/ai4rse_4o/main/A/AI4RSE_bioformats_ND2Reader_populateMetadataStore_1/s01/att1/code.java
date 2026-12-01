private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = initializeMetadataStore(handler);
    populateImageMetadata(store, handler);
    populateChannelMetadata(store, handler);
    populateInstrumentMetadata(store);
    populateDimensionsMetadata(store, handler);
    populatePlaneTimingAndStagePosition(store, handler);
    populateDetectorSettings(store, handler);
    populateObjectiveMetadata(store, handler);
    populateROIMetadata(store, handler);
    setSeries(0);
}

private MetadataStore initializeMetadataStore(ND2Handler handler) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    return store;
}

private void populateImageMetadata(MetadataStore store, ND2Handler handler) {
    String filename = new Location(getCurrentFile()).getName();
    if (handler != null) {
        ArrayList<String> posNames = handler.getPositionNames();
        int nameWidth = String.valueOf(getSeriesCount()).length();
        for (int i = 0; i < getSeriesCount(); i++) {
            String seriesSuffix = String.format("(series %0" + nameWidth + "d)", i + 1);
            String suffix = (i < posNames.size() && !posNames.get(i).isEmpty()) ? posNames.get(i) : seriesSuffix;
            String name = filename + " " + suffix;
            store.setImageName(name.trim(), i);
        }
    }
}

private void populateChannelMetadata(MetadataStore store, ND2Handler handler) {
    colors = new int[getEffectiveSizeC()];
    ArrayList<String> channelNames = getChannelNames(handler);
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        if (c < channelNames.size()) {
            String channelName = channelNames.get(c);
            Integer channelColor = channelColors.get(channelName);
            colors[c] = channelColor == null ? 0 : channelColor;
        }
    }
}

private ArrayList<String> getChannelNames(ND2Handler handler) {
    if (handler == null) return textChannelNames;
    ArrayList<String> channelNames = handler.getChannelNames();
    if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
        channelNames = backupHandler.getChannelNames();
    }
    return channelNames.size() < getEffectiveSizeC() ? textChannelNames : channelNames;
}

private void populateInstrumentMetadata(MetadataStore store) {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) return;

    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);

    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageInstrumentRef(instrumentID, i);
        setChannelColors(store, i);
    }
}

private void setChannelColors(MetadataStore store, int seriesIndex) {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        int red = colors[c] & 0xff;
        int green = (colors[c] & 0xff00) >> 8;
        int blue = (colors[c] & 0xff0000) >> 16;

        if (red != 0 || green != 0 || blue != 0) {
            store.setChannelColor(new Color(red, green, blue, 255), seriesIndex, c);
        }
    }
}

private void populateDimensionsMetadata(MetadataStore store, ND2Handler handler) {
    if (handler == null) return;

    for (int i = 0; i < getSeriesCount(); i++) {
        setPhysicalSize(store, handler, i);
    }
}

private void setPhysicalSize(MetadataStore store, ND2Handler handler, int seriesIndex) {
    double sizeX = handler.getPixelSizeX();
    double sizeY = handler.getPixelSizeY();
    double sizeZ = handler.getPixelSizeZ();

    store.setPixelsPhysicalSizeX(getPhysicalSize(sizeX, trueSizeX), seriesIndex);
    store.setPixelsPhysicalSizeY(getPhysicalSize(sizeY, trueSizeY > 0 ? trueSizeY : trueSizeX), seriesIndex);
    store.setPixelsPhysicalSizeZ(getPhysicalSize(sizeZ, trueSizeZ), seriesIndex);
}

private Length getPhysicalSize(double size, double trueSize) {
    if (trueSize > 0) return FormatTools.getPhysicalSizeX(trueSize);
    return FormatTools.getPhysicalSizeX(size);
}

private void populatePlaneTimingAndStagePosition(MetadataStore store, ND2Handler handler) {
    if (tsT.isEmpty()) return;

    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        for (int n = 0; n < getImageCount(); n++) {
            setPlaneTiming(store, i, n, zcPlanes);
            setPlanePosition(store, handler, i, n, zcPlanes);
        }
    }
}

private void setPlaneTiming(MetadataStore store, int seriesIndex, int imageIndex, int zcPlanes) {
    int[] coords = getZCTCoords(imageIndex);
    int stampIndex = calculateStampIndex(coords, seriesIndex, zcPlanes, imageIndex);
    if (stampIndex < tsT.size()) {
        double stamp = tsT.get(stampIndex);
        store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, imageIndex);
    }
}

private int calculateStampIndex(int[] coords, int seriesIndex, int zcPlanes, int imageIndex) {
    int stampIndex = coords[0];
    if (!split || getSeriesCount() == 1) {
        stampIndex = getIndex(coords[0], !split ? coords[1] : 0, 0);
    }
    stampIndex += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
    if (tsT.size() == getImageCount()) {
        stampIndex = imageIndex;
    } else if (tsT.size() == getSizeZ()) {
        stampIndex = coords[0];
    } else if (tsT.size() == getSizeZ() * getSizeT()) {
        stampIndex = imageIndex / getEffectiveSizeC();
    }
    return stampIndex;
}

private void setPlanePosition(MetadataStore store, ND2Handler handler, int seriesIndex, int imageIndex, int zcPlanes) {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }

    int[] coords = getZCTCoords(imageIndex);
    int index = coords[0] + (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;

    setPosition(store, posX, "X position", index, seriesIndex, imageIndex);
    setPosition(store, posY, "Y position", index, seriesIndex, imageIndex);
    setPosition(store, posZ, "Z position", index, seriesIndex, imageIndex);
}

private void setPosition(MetadataStore store, ArrayList<Double> positions, String key, int index, int seriesIndex, int imageIndex) {
    if (positions != null && index < positions.size()) {
        store.setPlanePositionX(positions.get(index), seriesIndex, imageIndex);
        addSeriesMetaList(key, positions.get(index));
        addGlobalMetaList(key + " for position", positions.get(index));
    }
}

private void populateDetectorSettings(MetadataStore store, ND2Handler handler) {
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

    populateChannelSettings(store, handler, detectorID);
    setImagingEnvironmentTemperature(store, handler);
    setDetectorVoltage(store, handler);
}

private void populateChannelSettings(MetadataStore store, ND2Handler handler, String detectorID) {
    ArrayList<String> channelNames = getChannelNames(handler);
    ArrayList<String> modality = handler.getModalities();
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    ArrayList<Double> emWave = handler.getEmissionWavelengths();

    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            int index = c;
            store.setChannelName(channelNames.get(index), i, c);
            store.setChannelAcquisitionMode(MetadataTools.getAcquisitionMode(modality.get(index)), i, c);
            setWavelength(store, exWave, emWave, i, c, index);
            store.setDetectorSettingsID(detectorID, i, c);
        }
    }
}

private void setWavelength(MetadataStore store, ArrayList<Double> exWave, ArrayList<Double> emWave, int seriesIndex, int channelIndex, int index) {
    if (index < emWave.size()) {
        Length emission = FormatTools.getEmissionWavelength(emWave.get(index));
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, seriesIndex, channelIndex);
        }
    }
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
        }
    }
}

private void setImagingEnvironmentTemperature(MetadataStore store, ND2Handler handler) {
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            store.setImagingEnvironmentTemperature(new Temperature(temp, UNITS.CELSIUS), i);
        }
    }
}

private void setDetectorVoltage(MetadataStore store, ND2Handler handler) {
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateObjectiveMetadata(MetadataStore store, ND2Handler handler) {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);

    setObjectiveDetails(store, handler, objectiveID);
    setObjectiveSettings(store, handler, objectiveID);
}

private void setObjectiveDetails(MetadataStore store, ND2Handler handler, String objectiveID) {
    if (lensNA == null) lensNA = handler.getNumericalAperture();
    if (lensNA != null) store.setObjectiveLensNA(lensNA, 0, 0);

    if (objectiveMag == null) objectiveMag = handler.getMagnification();
    if (objectiveMag != null) store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);

    if (objectiveModel == null) objectiveModel = handler.getObjectiveModel();
    store.setObjectiveModel(objectiveModel, 0, 0);

    String immersion = handler.getImmersion();
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersion == null ? "Other" : immersion), 0, 0);

    String correction = handler.getCorrection();
    store.setObjectiveCorrection(MetadataTools.getCorrection(correction == null || correction.isEmpty() ? "Other" : correction), 0, 0);
}

private void setObjectiveSettings(MetadataStore store, ND2Handler handler, String objectiveID) {
    if (refractiveIndex == null) refractiveIndex = handler.getRefractiveIndex();
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}

private void populateROIMetadata(MetadataStore store, ND2Handler handler) {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) return;
    handler.populateROIs(store);
}