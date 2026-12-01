private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = initializeMetadataStore(handler);
    populateImageMetadata(store, handler);
    populateChannelMetadata(store, handler);
    populatePlaneMetadata(store, handler);
    populateDetectorMetadata(store, handler);
    populateObjectiveMetadata(store, handler);
    populateROIMetadata(store, handler);
    setSeries(0);
}

private MetadataStore initializeMetadataStore(ND2Handler handler) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    if (handler != null) {
        populateImageNames(store, handler);
    }
    return store;
}

private void populateImageNames(MetadataStore store, ND2Handler handler) {
    String filename = new Location(getCurrentFile()).getName();
    ArrayList<String> posNames = handler.getPositionNames();
    int nameWidth = String.valueOf(getSeriesCount()).length();
    for (int i = 0; i < getSeriesCount(); i++) {
        String seriesSuffix = String.format("(series %0" + nameWidth + "d)", i + 1);
        String suffix = (i < posNames.size() && !posNames.get(i).isEmpty()) ? posNames.get(i) : seriesSuffix;
        String name = filename + " " + suffix;
        store.setImageName(name.trim(), i);
    }
}

private void populateImageMetadata(MetadataStore store, ND2Handler handler) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageInstrumentRef(instrumentID, i);
    }
}

private void populateChannelMetadata(MetadataStore store, ND2Handler handler) {
    colors = new int[getEffectiveSizeC()];
    ArrayList<String> channelNames = getChannelNames(handler);
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        if (c < channelNames.size()) {
            String channelName = channelNames.get(c);
            Integer channelColor = channelColors.get(channelName);
            colors[c] = (channelColor == null) ? 0 : channelColor;
        }
    }
    setChannelColors(store);
}

private ArrayList<String> getChannelNames(ND2Handler handler) {
    if (handler == null) return textChannelNames;
    ArrayList<String> channelNames = handler.getChannelNames();
    if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
        channelNames = backupHandler.getChannelNames();
    }
    if (channelNames.size() < getEffectiveSizeC()) {
        channelNames = textChannelNames;
    }
    return channelNames;
}

private void setChannelColors(MetadataStore store) {
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            int red = colors[c] & 0xff;
            int green = (colors[c] & 0xff00) >> 8;
            int blue = (colors[c] & 0xff0000) >> 16;
            if (red != 0 || green != 0 || blue != 0) {
                store.setChannelColor(new Color(red, green, blue, 255), i, c);
            }
        }
    }
}

private void populatePlaneMetadata(MetadataStore store, ND2Handler handler) {
    if (handler == null) return;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        populatePlaneTiming(store, i);
        populateStagePositions(store, handler, i);
    }
}

private void populatePlaneTiming(MetadataStore store, int seriesIndex) {
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int stampIndex = calculateStampIndex(coords, seriesIndex, zcPlanes, n);
        if (stampIndex < tsT.size()) {
            double stamp = tsT.get(stampIndex);
            store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, n);
        }
        setPlaneExposureTime(store, seriesIndex, n, coords[1]);
    }
}

private int calculateStampIndex(int[] coords, int seriesIndex, int zcPlanes, int n) {
    int stampIndex = coords[0];
    if (!split || getSeriesCount() == 1) {
        stampIndex = getIndex(coords[0], !split ? coords[1] : 0, 0);
    }
    stampIndex += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
    if (tsT.size() == getImageCount()) {
        stampIndex = n;
    } else if (tsT.size() == getSizeZ()) {
        stampIndex = coords[0];
    } else if (tsT.size() == getSizeZ() * getSizeT()) {
        stampIndex = n / getEffectiveSizeC();
    }
    return stampIndex;
}

private void setPlaneExposureTime(MetadataStore store, int seriesIndex, int planeIndex, int channelIndex) {
    int index = seriesIndex * getSizeC() + channelIndex;
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = channelIndex;
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), seriesIndex, planeIndex);
    }
}

private void populateStagePositions(MetadataStore store, ND2Handler handler, int seriesIndex) {
    if (posX == null) posX = handler.getXPositions();
    if (posY == null) posY = handler.getYPositions();
    if (posZ == null) posZ = handler.getZPositions();
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = calculateStagePositionIndex(coords, seriesIndex);
        setStagePosition(store, posX, "X position", seriesIndex, n, index);
        setStagePosition(store, posY, "Y position", seriesIndex, n, index);
        setStagePosition(store, posZ, "Z position", seriesIndex, n, index);
    }
}

private int calculateStagePositionIndex(int[] coords, int seriesIndex) {
    int index = coords[0];
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    index += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
    return index;
}

private void setStagePosition(MetadataStore store, ArrayList<Length> positions, String key, int seriesIndex, int planeIndex, int index) {
    if (positions != null && index < positions.size()) {
        store.setPlanePositionX(positions.get(index), seriesIndex, planeIndex);
        addSeriesMetaList(key, positions.get(index));
        addGlobalMetaList(key + " for position", positions.get(index));
    }
}

private void populateDetectorMetadata(MetadataStore store, ND2Handler handler) {
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);
    populateDetectorSettings(store, handler, detectorID);
}

private void populateDetectorSettings(MetadataStore store, ND2Handler handler, String detectorID) {
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            int index = c;
            store.setDetectorSettingsID(detectorID, i, c);
            if (index < modality.size()) {
                store.setChannelAcquisitionMode(MetadataTools.getAcquisitionMode(modality.get(index)), i, c);
            }
            if (index < binning.size()) {
                store.setDetectorSettingsBinning(MetadataTools.getBinning(binning.get(index)), i, c);
            }
            if (index < gain.size()) {
                store.setDetectorSettingsGain(gain.get(index), i, c);
            }
            if (index < speed.size()) {
                store.setDetectorSettingsReadOutRate(new Frequency(speed.get(index), UNITS.HERTZ), i, c);
            }
        }
    }
}

private void populateObjectiveMetadata(MetadataStore store, ND2Handler handler) {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);
    store.setObjectiveLensNA(getOrDefault(lensNA, handler::getNumericalAperture), 0, 0);
    store.setObjectiveCalibratedMagnification(getOrDefault(objectiveMag, handler::getMagnification), 0, 0);
    store.setObjectiveModel(getOrDefault(objectiveModel, handler::getObjectiveModel), 0, 0);
    store.setObjectiveImmersion(MetadataTools.getImmersion(getOrDefault(handler.getImmersion(), "Other")), 0, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(getOrDefault(handler.getCorrection(), "Other")), 0, 0);
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}

private <T> T getOrDefault(T value, Supplier<T> supplier) {
    return value != null ? value : supplier.get();
}

private void populateROIMetadata(MetadataStore store, ND2Handler handler) {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
        handler.populateROIs(store);
    }
}