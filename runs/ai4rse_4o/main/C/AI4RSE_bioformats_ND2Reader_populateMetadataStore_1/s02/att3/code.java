private void populateMetadataStore(ND2Handler handler) throws FormatException {
    try {
        MetadataStore store = initializeMetadataStore(handler);
        populateImageMetadata(store, handler);
        populateChannelMetadata(store, handler);
        populatePlaneMetadata(store, handler);
        populateDetectorMetadata(store, handler);
        populateObjectiveMetadata(store, handler);
        populateROIMetadata(store, handler);
        setSeries(0);
    } catch (IOException e) {
        throw new FormatException("Error populating metadata store", e);
    }
}

private MetadataStore initializeMetadataStore(ND2Handler handler) throws IOException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    if (handler != null) {
        populateImageNames(store, handler);
    }
    return store;
}

private void populateImageNames(MetadataStore store, ND2Handler handler) throws IOException {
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
        populateChannelColor(store, channelNames, c);
    }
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

private void populateChannelColor(MetadataStore store, ArrayList<String> channelNames, int c) {
    if (c < channelNames.size()) {
        String channelName = channelNames.get(c);
        Integer channelColor = channelColors.get(channelName);
        colors[c] = channelColor == null ? 0 : channelColor;
    }
    int red = colors[c] & 0xff;
    int green = (colors[c] & 0xff00) >> 8;
    int blue = (colors[c] & 0xff0000) >> 16;
    if (red != 0 || green != 0 || blue != 0) {
        store.setChannelColor(new Color(red, green, blue, 255), 0, c);
    }
}

private void populatePlaneMetadata(MetadataStore store, ND2Handler handler) throws IOException {
    if (handler == null) return;
    for (int i = 0; i < getSeriesCount(); i++) {
        populatePlaneTiming(store, handler, i);
        populateStagePosition(store, handler, i);
    }
}

private void populatePlaneTiming(MetadataStore store, ND2Handler handler, int series) throws IOException {
    if (tsT.isEmpty()) return;
    setSeries(series);
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int stampIndex = calculateStampIndex(coords, series, zcPlanes, n);
        if (stampIndex < tsT.size()) {
            double stamp = tsT.get(stampIndex);
            store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), series, n);
        }
        setExposureTime(store, series, n, coords[1]);
    }
}

private int calculateStampIndex(int[] coords, int series, int zcPlanes, int n) {
    int stampIndex = coords[0];
    if (!split || getSeriesCount() == 1) {
        stampIndex = getIndex(coords[0], !split ? coords[1] : 0, 0);
    }
    stampIndex += (coords[2] * getSeriesCount() + series) * zcPlanes;
    if (tsT.size() == getImageCount()) {
        stampIndex = n;
    } else if (tsT.size() == getSizeZ()) {
        stampIndex = coords[0];
    } else if (tsT.size() == getSizeZ() * getSizeT()) {
        stampIndex = n / getEffectiveSizeC();
    }
    return stampIndex;
}

private void setExposureTime(MetadataStore store, int series, int plane, int channel) {
    int index = calculateExposureIndex(series, channel);
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), series, plane);
    }
}

private int calculateExposureIndex(int series, int channel) {
    int index = series * getSizeC() + channel;
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = channel;
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    return index;
}

private void populateStagePosition(MetadataStore store, ND2Handler handler, int series) throws IOException {
    if (posX == null) posX = handler.getXPositions();
    if (posY == null) posY = handler.getYPositions();
    if (posZ == null) posZ = handler.getZPositions();
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = calculateStagePositionIndex(coords, series);
        setStagePosition(store, series, n, index);
    }
}

private int calculateStagePositionIndex(int[] coords, int series) {
    int index = coords[0];
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    index += (coords[2] * getSeriesCount() + series) * zcPlanes;
    return index;
}

private void setStagePosition(MetadataStore store, int series, int plane, int index) {
    if (posX != null && index < posX.size()) {
        store.setPlanePositionX(posX.get(index), series, plane);
    }
    if (posY != null && index < posY.size()) {
        store.setPlanePositionY(posY.get(index), series, plane);
    }
    if (posZ != null && index < posZ.size()) {
        store.setPlanePositionZ(posZ.get(index), series, plane);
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
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> speed = handler.getSpeeds();
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            int index = c;
            if (index < binning.size()) {
                store.setDetectorSettingsBinning(MetadataTools.getBinning(binning.get(index)), i, c);
            }
            if (index < gain.size()) {
                store.setDetectorSettingsGain(gain.get(index), i, c);
            }
            if (index < speed.size()) {
                store.setDetectorSettingsReadOutRate(new Frequency(speed.get(index), UNITS.HERTZ), i, c);
            }
            store.setDetectorSettingsID(detectorID, i, c);
        }
    }
}

private void populateObjectiveMetadata(MetadataStore store, ND2Handler handler) {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);
    store.setObjectiveLensNA(getOrDefault(lensNA, handler.getNumericalAperture()), 0, 0);
    store.setObjectiveCalibratedMagnification(getOrDefault(objectiveMag, handler.getMagnification()), 0, 0);
    store.setObjectiveModel(getOrDefault(objectiveModel, handler.getObjectiveModel()), 0, 0);
    store.setObjectiveImmersion(MetadataTools.getImmersion(getOrDefault(handler.getImmersion(), "Other")), 0, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(getOrDefault(handler.getCorrection(), "Other")), 0, 0);
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}

private <T> T getOrDefault(T value, T defaultValue) {
    return value != null ? value : defaultValue;
}

private void populateROIMetadata(MetadataStore store, ND2Handler handler) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
        handler.populateROIs(store);
    }
}