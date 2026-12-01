private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = initializeMetadataStore(handler);
    populateChannelColors(handler, store);
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) return;

    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    linkInstrumentToImages(store, instrumentID);
    populateDimensions(handler, store);
    populatePlaneTimingAndStagePosition(handler, store);
    populateDetectorSettings(handler, store);
    populateObjectiveData(handler, store);
    populateROIs(handler, store);
    setSeries(0);
}

private MetadataStore initializeMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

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
    return store;
}

private void populateChannelColors(ND2Handler handler, MetadataStore store) {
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
    if (handler == null) return new ArrayList<>();
    ArrayList<String> channelNames = handler.getChannelNames();
    if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
        channelNames = backupHandler.getChannelNames();
    }
    if (channelNames.size() < getEffectiveSizeC()) {
        channelNames = textChannelNames;
    }
    return channelNames;
}

private void linkInstrumentToImages(MetadataStore store, String instrumentID) {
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

private void populateDimensions(ND2Handler handler, MetadataStore store) {
    if (handler == null) return;

    for (int i = 0; i < getSeriesCount(); i++) {
        setPhysicalSize(store, handler, i);
    }
}

private void setPhysicalSize(MetadataStore store, ND2Handler handler, int seriesIndex) {
    double sizeX = handler.getPixelSizeX();
    double sizeY = handler.getPixelSizeY();
    double sizeZ = handler.getPixelSizeZ();

    store.setPixelsPhysicalSizeX(getPhysicalSizeX(sizeX), seriesIndex);
    store.setPixelsPhysicalSizeY(getPhysicalSizeY(sizeX, sizeY), seriesIndex);
    store.setPixelsPhysicalSizeZ(getPhysicalSizeZ(sizeZ), seriesIndex);
}

private Length getPhysicalSizeX(double sizeX) {
    return trueSizeX > 0 ? FormatTools.getPhysicalSizeX(trueSizeX) : FormatTools.getPhysicalSizeX(sizeX);
}

private Length getPhysicalSizeY(double sizeX, double sizeY) {
    if (trueSizeY > 0) return FormatTools.getPhysicalSizeY(trueSizeY);
    if (trueSizeX > 0) return FormatTools.getPhysicalSizeY(trueSizeX);
    return FormatTools.getPhysicalSizeY(sizeY);
}

private Length getPhysicalSizeZ(double sizeZ) {
    return (trueSizeZ != null && trueSizeZ > 0) ? FormatTools.getPhysicalSizeZ(trueSizeZ) : FormatTools.getPhysicalSizeZ(sizeZ);
}

private void populatePlaneTimingAndStagePosition(ND2Handler handler, MetadataStore store) {
    handleExposureTimes(handler);
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());

    for (int i = 0; i < getSeriesCount(); i++) {
        if (!tsT.isEmpty()) {
            setSeries(i);
            populatePlaneTiming(store, i, zcPlanes);
        }
        populateStagePositions(handler, store, i, zcPlanes);
    }
}

private void handleExposureTimes(ND2Handler handler) {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    if (handler != null) {
        updateExposureTimes(handler);
    }
}

private void updateExposureTimes(ND2Handler handler) {
    if (!handler.getExposureTimes().isEmpty()) {
        exposureTime = handler.getExposureTimes();
        if (backupHandler != null && backupHandler.getExposureTimes().size() > exposureTime.size()) {
            exposureTime = backupHandler.getExposureTimes();
        }
    }
}

private void populatePlaneTiming(MetadataStore store, int seriesIndex, int zcPlanes) {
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
    int index = calculateExposureTimeIndex(seriesIndex, channelIndex);
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), seriesIndex, planeIndex);
    }
}

private int calculateExposureTimeIndex(int seriesIndex, int channelIndex) {
    int index = seriesIndex * getSizeC() + channelIndex;
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = channelIndex;
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    return index;
}

private void populateStagePositions(ND2Handler handler, MetadataStore store, int seriesIndex, int zcPlanes) {
    if (handler != null) {
        initializeStagePositions(handler);
    }
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = calculateStagePositionIndex(coords, seriesIndex, zcPlanes);
        setStagePosition(store, seriesIndex, n, index, posX, "X position ");
        setStagePosition(store, seriesIndex, n, index, posY, "Y position ");
        setStagePosition(store, seriesIndex, n, index, posZ, "Z position ");
    }
}

private void initializeStagePositions(ND2Handler handler) {
    if (posX == null) posX = handler.getXPositions();
    if (posY == null) posY = handler.getYPositions();
    if (posZ == null) posZ = handler.getZPositions();
}

private int calculateStagePositionIndex(int[] coords, int seriesIndex, int zcPlanes) {
    int index = coords[0];
    index += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
    return index;
}

private void setStagePosition(MetadataStore store, int seriesIndex, int planeIndex, int index, ArrayList<Double> positions, String key) {
    if (positions != null && index < positions.size()) {
        store.setPlanePositionX(positions.get(index), seriesIndex, planeIndex);
        addSeriesMetaList(key, positions.get(index));
        addGlobalMetaList(key + "for position", positions.get(index));
    }
}

private void populateDetectorSettings(ND2Handler handler, MetadataStore store) {
    if (handler == null) return;

    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

    populateChannelSettings(handler, store, detectorID);
    setImagingEnvironmentTemperature(handler, store);
    setDetectorVoltage(handler, store);
}

private void populateChannelSettings(ND2Handler handler, MetadataStore store, String detectorID) {
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> temperature = handler.getTemperatures();
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    ArrayList<Double> emWave = handler.getEmissionWavelengths();

    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            int index = c;
            setChannelAttributes(store, handler, i, c, index, modality, binning, speed, gain, exWave, emWave, detectorID);
        }
    }
}

private void setChannelAttributes(MetadataStore store, ND2Handler handler, int seriesIndex, int channelIndex, int index,
                                   ArrayList<String> modality, ArrayList<String> binning, ArrayList<Double> speed,
                                   ArrayList<Double> gain, ArrayList<Double> exWave, ArrayList<Double> emWave, String detectorID) {
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    setChannelName(store, seriesIndex, channelIndex, index);
    setChannelAcquisitionMode(store, seriesIndex, channelIndex, index, modality);
    setChannelWavelengths(store, seriesIndex, channelIndex, index, exWave, emWave);
    setDetectorSettings(store, seriesIndex, channelIndex, index, binning, gain, speed, detectorID);
}

private void setChannelName(MetadataStore store, int seriesIndex, int channelIndex, int index) {
    if (index < channelNames.size()) {
        store.setChannelName(channelNames.get(index), seriesIndex, channelIndex);
    } else if (channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
}

private void setChannelAcquisitionMode(MetadataStore store, int seriesIndex, int channelIndex, int index, ArrayList<String> modality) {
    if (index < modality.size()) {
        store.setChannelAcquisitionMode(MetadataTools.getAcquisitionMode(modality.get(index)), seriesIndex, channelIndex);
    }
}

private void setChannelWavelengths(MetadataStore store, int seriesIndex, int channelIndex, int index,
                                   ArrayList<Double> exWave, ArrayList<Double> emWave) {
    if (index < emWave.size() || index < textEmissionWavelengths.size()) {
        Double value = index < emWave.size() ? emWave.get(index) : textEmissionWavelengths.get(index);
        Length emission = FormatTools.getEmissionWavelength(value);
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, seriesIndex, channelIndex);
        }
    } else if (!emWave.isEmpty() || !textEmissionWavelengths.isEmpty()) {
        store.setChannelColor(new Color(255, 255, 255, 255), seriesIndex, channelIndex);
    }
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
        }
    }
}

private void setDetectorSettings(MetadataStore store, int seriesIndex, int channelIndex, int index,
                                 ArrayList<String> binning, ArrayList<Double> gain, ArrayList<Double> speed, String detectorID) {
    if (index < binning.size()) {
        store.setDetectorSettingsBinning(MetadataTools.getBinning(binning.get(index)), seriesIndex, channelIndex);
    }
    if (index < gain.size()) {
        store.setDetectorSettingsGain(gain.get(index), seriesIndex, channelIndex);
    }
    if (index < speed.size()) {
        store.setDetectorSettingsReadOutRate(new Frequency(speed.get(index), UNITS.HERTZ), seriesIndex, channelIndex);
    }
    store.setDetectorSettingsID(detectorID, seriesIndex, channelIndex);
}

private void setImagingEnvironmentTemperature(ND2Handler handler, MetadataStore store) {
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            store.setImagingEnvironmentTemperature(new Temperature(temp, UNITS.CELSIUS), i);
        }
    }
}

private void setDetectorVoltage(ND2Handler handler, MetadataStore store) {
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateObjectiveData(ND2Handler handler, MetadataStore store) {
    if (lensNA == null) lensNA = handler.getNumericalAperture();
    if (lensNA != null) store.setObjectiveLensNA(lensNA, 0, 0);

    if (objectiveMag == null) objectiveMag = handler.getMagnification();
    if (objectiveMag != null) store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);

    if (objectiveModel == null) objectiveModel = handler.getObjectiveModel();
    store.setObjectiveModel(objectiveModel, 0, 0);

    String immersion = handler.getImmersion() == null ? "Other" : handler.getImmersion();
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersion), 0, 0);

    String correction = handler.getCorrection();
    if (correction == null || correction.isEmpty()) correction = "Other";
    store.setObjectiveCorrection(MetadataTools.getCorrection(correction), 0, 0);

    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);

    if (refractiveIndex == null) refractiveIndex = handler.getRefractiveIndex();
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}

private void populateROIs(ND2Handler handler, MetadataStore store) {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) return;
    if (handler != null) handler.populateROIs(store);
}