private void populateMetadataStore(ND2Handler handler) throws FormatException {
    try {
        MetadataStore store = initializeMetadataStore(handler);
        populateImageMetadata(store, handler);
        populateChannelMetadata(store, handler);
        populatePlaneTimingAndStagePosition(store, handler);
        populateDetectorSettings(store, handler);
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
        setImageNames(store, handler);
    }
    return store;
}

private void setImageNames(MetadataStore store, ND2Handler handler) throws IOException {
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

private void populateImageMetadata(MetadataStore store, ND2Handler handler) throws IOException {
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

private void populateChannelMetadata(MetadataStore store, ND2Handler handler) throws IOException {
    ArrayList<String> channelNames = getChannelNames(handler);
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            setChannelAttributes(store, handler, channelNames, i, c);
        }
    }
}

private ArrayList<String> getChannelNames(ND2Handler handler) throws IOException {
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

private void setChannelAttributes(MetadataStore store, ND2Handler handler, ArrayList<String> channelNames, int seriesIndex, int channelIndex) throws IOException {
    if (channelIndex < channelNames.size()) {
        store.setChannelName(channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
    if (handler != null) {
        setChannelWavelengths(store, handler, seriesIndex, channelIndex);
    }
}

private void setChannelWavelengths(MetadataStore store, ND2Handler handler, int seriesIndex, int channelIndex) throws IOException {
    ArrayList<Double> emWave = handler.getEmissionWavelengths();
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    if (channelIndex < emWave.size()) {
        Length emission = FormatTools.getEmissionWavelength(emWave.get(channelIndex));
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, seriesIndex, channelIndex);
        }
    }
    if (channelIndex < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(channelIndex));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
        }
    }
}

private void populatePlaneTimingAndStagePosition(MetadataStore store, ND2Handler handler) throws IOException {
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        for (int n = 0; n < getImageCount(); n++) {
            setPlaneTiming(store, handler, i, n);
            setStagePosition(store, handler, i, n);
        }
    }
}

private void setPlaneTiming(MetadataStore store, ND2Handler handler, int seriesIndex, int planeIndex) throws IOException {
    if (tsT.size() > 0) {
        double stamp = tsT.get(getTimestampIndex(seriesIndex, planeIndex)).doubleValue();
        store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, planeIndex);
    }
    if (exposureTime != null && !exposureTime.isEmpty()) {
        int index = getExposureTimeIndex(seriesIndex, planeIndex);
        if (index < exposureTime.size() && exposureTime.get(index) != null) {
            store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), seriesIndex, planeIndex);
        }
    }
}

private int getTimestampIndex(int seriesIndex, int planeIndex) {
    int[] coords = getZCTCoords(planeIndex);
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    int stampIndex = coords[0] + (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
    return Math.min(stampIndex, tsT.size() - 1);
}

private int getExposureTimeIndex(int seriesIndex, int planeIndex) {
    int[] coords = getZCTCoords(planeIndex);
    int index = seriesIndex * getSizeC() + coords[1];
    if (exposureTime.size() == 1) index = 0;
    return index;
}

private void setStagePosition(MetadataStore store, ND2Handler handler, int seriesIndex, int planeIndex) throws IOException {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }
    setPlanePosition(store, posX, "X position", seriesIndex, planeIndex);
    setPlanePosition(store, posY, "Y position", seriesIndex, planeIndex);
    setPlanePosition(store, posZ, "Z position", seriesIndex, planeIndex);
}

private void setPlanePosition(MetadataStore store, ArrayList<Length> positions, String key, int seriesIndex, int planeIndex) throws IOException {
    if (positions != null && planeIndex < positions.size()) {
        store.setPlanePositionX(positions.get(planeIndex), seriesIndex, planeIndex);
        addSeriesMetaList(key, positions.get(planeIndex));
        addGlobalMetaList(key + " for position", positions.get(planeIndex));
    }
}

private void populateDetectorSettings(MetadataStore store, ND2Handler handler) throws IOException {
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);
    setDetectorAttributes(store, handler, detectorID);
}

private void setDetectorAttributes(MetadataStore store, ND2Handler handler, String detectorID) throws IOException {
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> speed = handler.getSpeeds();
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            if (c < gain.size()) {
                store.setDetectorSettingsGain(gain.get(c), i, c);
            }
            if (c < speed.size()) {
                store.setDetectorSettingsReadOutRate(new Frequency(speed.get(c), UNITS.HERTZ), i, c);
            }
            store.setDetectorSettingsID(detectorID, i, c);
        }
    }
}

private void populateObjectiveMetadata(MetadataStore store, ND2Handler handler) throws IOException {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);
    store.setObjectiveLensNA(handler.getNumericalAperture(), 0, 0);
    store.setObjectiveCalibratedMagnification(handler.getMagnification(), 0, 0);
    store.setObjectiveModel(handler.getObjectiveModel(), 0, 0);
    store.setObjectiveImmersion(MetadataTools.getImmersion(handler.getImmersion()), 0, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(handler.getCorrection()), 0, 0);
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        store.setObjectiveSettingsRefractiveIndex(handler.getRefractiveIndex(), i);
    }
}

private void populateROIMetadata(MetadataStore store, ND2Handler handler) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
        handler.populateROIs(store);
    }
}