private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    populateImageNames(store, handler);
    initializeColors(handler);
    
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        return;
    }

    populateInstrumentAndChannels(store, handler);
    populateDimensions(store, handler);
    populatePlaneTimingAndPositions(store, handler);
    populateDetectorAndObjective(store, handler);
    
    setSeries(0);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS && handler != null) {
        try {
            handler.populateROIs(store);
        } catch (FormatException e) {
            throw e;
        }
    }
}

private void populateImageNames(MetadataStore store, ND2Handler handler) throws FormatException {
    String filename = new Location(getCurrentFile()).getName();
    if (handler != null) {
        ArrayList<String> posNames = handler.getPositionNames();
        int nameWidth = String.valueOf(getSeriesCount()).length();
        for (int i = 0; i < getSeriesCount(); i++) {
            String seriesSuffix = String.format("(series %0" + nameWidth + "d)", i + 1);
            String suffix = (i < posNames.size() && !posNames.get(i).equals("")) ?
                posNames.get(i) : seriesSuffix;
            String name = filename + " " + suffix;
            store.setImageName(name.trim(), i);
        }
    }
}

private void initializeColors(ND2Handler handler) {
    colors = new int[getEffectiveSizeC()];
    
    if (handler != null) {
        ArrayList<String> channelNames = getChannelNames(handler);
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            if (c < channelNames.size()) {
                String channelName = channelNames.get(c);
                Integer channelColor = channelColors.get(channelName);
                colors[c] = channelColor == null ? 0 : channelColor.intValue();
            }
        }
    }
}

private ArrayList<String> getChannelNames(ND2Handler handler) {
    ArrayList<String> channelNames = handler.getChannelNames();
    if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
        channelNames = backupHandler.getChannelNames();
    }
    if (channelNames.size() < getEffectiveSizeC()) {
        channelNames = textChannelNames;
    }
    return channelNames;
}

private void populateInstrumentAndChannels(MetadataStore store, ND2Handler handler) throws FormatException {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);

    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageInstrumentRef(instrumentID, i);
        setChannelColors(store, i);
    }
}

private void setChannelColors(MetadataStore store, int seriesIndex) throws FormatException {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        int red = colors[c] & 0xff;
        int green = (colors[c] & 0xff00) >> 8;
        int blue = (colors[c] & 0xff0000) >> 16;

        if (red != 0 || green != 0 || blue != 0) {
            store.setChannelColor(new Color(red, green, blue, 255), seriesIndex, c);
        }
    }
}

private void populateDimensions(MetadataStore store, ND2Handler handler) throws FormatException {
    if (handler == null) return;
    
    for (int i = 0; i < getSeriesCount(); i++) {
        double sizeX = handler.getPixelSizeX();
        double sizeY = handler.getPixelSizeY();
        double sizeZ = handler.getPixelSizeZ();

        setPhysicalSizeX(store, i, sizeX);
        setPhysicalSizeY(store, i, sizeX, sizeY);
        setPhysicalSizeZ(store, i, sizeZ);
    }
}

private void setPhysicalSizeX(MetadataStore store, int series, double sizeX) throws FormatException {
    if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(trueSizeX), series);
    } else {
        Length size = FormatTools.getPhysicalSizeX(sizeX);
        if (size != null) {
            store.setPixelsPhysicalSizeX(size, series);
        }
    }
}

private void setPhysicalSizeY(MetadataStore store, int series, double sizeX, double sizeY) throws FormatException {
    if (trueSizeY > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeY), series);
    } else if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeX), series);
    } else {
        Length size = FormatTools.getPhysicalSizeY(sizeY);
        if (size == null) {
            size = FormatTools.getPhysicalSizeY(sizeX);
        }
        if (size != null) {
            store.setPixelsPhysicalSizeY(size, series);
        }
    }
}

private void setPhysicalSizeZ(MetadataStore store, int series, double sizeZ) throws FormatException {
    if (trueSizeZ != null && trueSizeZ > 0) {
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(trueSizeZ), series);
    } else {
        Length size = FormatTools.getPhysicalSizeZ(sizeZ);
        if (size != null) {
            store.setPixelsPhysicalSizeZ(size, series);
        }
    }
}

private void populatePlaneTimingAndPositions(MetadataStore store, ND2Handler handler) throws FormatException {
    processExposureTimes(handler);
    populatePlaneTiming(store);
    populateStagePositions(store, handler);
}

private void processExposureTimes(ND2Handler handler) {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    
    if (handler != null && handler.getExposureTimes().size() > 0) {
        addExposureTimeLists(handler);
        selectBestExposureTimes(handler);
    }
}

private void addExposureTimeLists(ND2Handler handler) {
    for (Double time : handler.getExposureTimes()) {
        addGlobalMetaList("Exposure time (primary XML)", time);
    }
    if (backupHandler != null) {
        for (Double time : backupHandler.getExposureTimes()) {
            addGlobalMetaList("Exposure time (secondary XML)", time);
        }
    }
}

private void selectBestExposureTimes(ND2Handler handler) {
    if (exposureTime.size() == 0 || handler.getExposureTimes().size() == 1 || exposureTime.size() % getSizeC() != 0) {
        exposureTime = handler.getExposureTimes();
        if (backupHandler != null && backupHandler.getExposureTimes().size() > exposureTime.size()) {
            exposureTime = backupHandler.getExposureTimes();
        }
    } else if (backupHandler == null || backupHandler.getExposureTimes().size() == 0) {
        exposureTime = handler.getExposureTimes();
    } else if (backupHandler != null && backupHandler.getExposureTimes().size() == exposureTime.size()) {
        exposureTime = backupHandler.getExposureTimes();
    }
}

private void populatePlaneTiming(MetadataStore store) throws FormatException {
    if (tsT.size() == 0) return;
    
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        for (int n = 0; n < getImageCount(); n++) {
            populateDeltaT(store, i, n, zcPlanes);
            populateExposureTime(store, i, n);
        }
    }
}

private void populateDeltaT(MetadataStore store, int series, int plane, int zcPlanes) throws FormatException {
    int[] coords = getZCTCoords(plane);
    int stampIndex = calculateStampIndex(coords, series, zcPlanes);
    
    if (stampIndex < tsT.size()) {
        double stamp = tsT.get(stampIndex).doubleValue();
        store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), series, plane);
    }
}

private int calculateStampIndex(int[] coords, int series, int zcPlanes) {
    int stampIndex = coords[0];
    if (!split || getSeriesCount() == 1) {
        stampIndex = getIndex(coords[0], !split ? coords[1] : 0, 0);
    }
    stampIndex += (coords[2] * getSeriesCount() + series) * zcPlanes;
    
    if (tsT.size() == getImageCount()) {
        stampIndex = getIndex(coords[0], coords[1], coords[2]);
    } else if (tsT.size() == getSizeZ()) {
        stampIndex = coords[0];
    } else if (tsT.size() == getSizeZ() * getSizeT()) {
        stampIndex = getIndex(coords[0], coords[1], coords[2]) / getEffectiveSizeC();
    }
    
    return stampIndex;
}

private void populateExposureTime(MetadataStore store, int series, int plane) throws FormatException {
    int[] coords = getZCTCoords(plane);
    int index = calculateExposureTimeIndex(series, coords);
    
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), series, plane);
    }
}

private int calculateExposureTimeIndex(int series, int[] coords) {
    int index = series * getSizeC() + coords[1];
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = coords[1];
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    return index;
}

private void populateStagePositions(MetadataStore store, ND2Handler handler) throws FormatException {
    initializePositionData(handler);
    
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int n = 0; n < getImageCount(); n++) {
            populatePositionForPlane(store, i, n, zcPlanes);
        }
    }
}

private void initializePositionData(ND2Handler handler) {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }
}

private void populatePositionForPlane(MetadataStore store, int series, int plane, int zcPlanes) throws FormatException {
    int[] coords = getZCTCoords(plane);
    int index = coords[0];
    index += (coords[2] * getSeriesCount() + series) * zcPlanes;
    
    setPositionCoordinate(store, series, plane, index, posX, "X position ");
    setPositionCoordinate(store, series, plane, index, posY, "Y position ");
    setPositionCoordinate(store, series, plane, index, posZ, "Z position for position, plane");
}

private void setPositionCoordinate(MetadataStore store, int series, int plane, int index, 
                                  ArrayList<Length> positions, String key) throws FormatException {
    if (positions != null && index < positions.size()) {
        Length position = positions.get(index);
        switch (key.charAt(0)) {
            case 'X':
                store.setPlanePositionX(position, series, plane);
                break;
            case 'Y':
                store.setPlanePositionY(position, series, plane);
                break;
            case 'Z':
                store.setPlanePositionZ(position, series, plane);
                break;
        }
        addSeriesMetaList(key, position);
        addGlobalMetaList(key, position);
    }
}

private void populateDetectorAndObjective(MetadataStore store, ND2Handler handler) throws FormatException {
    if (handler == null) return;
    
    populateDetector(store, handler);
    populateChannelData(store, handler);
    populateImagingTemperatures(store, handler);
    populateObjective(store, handler);
}

private void populateDetector(MetadataStore store, ND2Handler handler) throws FormatException {
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);
    
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateChannelData(MetadataStore store, ND2Handler handler) throws FormatException {
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> temperature = handler.getTemperatures();
    ArrayList<Double> exWave = getExcitationWavelengths(handler);
    ArrayList<Double> emWave = getEmissionWavelengths(handler);
    ArrayList<Integer> power = handler.getPowers();
    
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            populateChannelMetadata(store, handler, i, c, modality, binning, speed, gain, 
                                   exWave, emWave, detectorID);
        }
    }
}

private ArrayList<Double> getExcitationWavelengths(ND2Handler handler) {
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    if (backupHandler != null && exWave.size() == 0) {
        exWave = backupHandler.getExcitationWavelengths();
    }
    return exWave;
}

private ArrayList<Double> getEmissionWavelengths(ND2Handler handler) {
    ArrayList<Double> emWave = handler.getEmissionWavelengths();
    if (backupHandler != null && emWave.size() == 0) {
        emWave = backupHandler.getEmissionWavelengths();
    }
    return emWave;
}

private void populateChannelMetadata(MetadataStore store, ND2Handler handler, int series, int channel,
                                   ArrayList<String> modality, ArrayList<String> binning,
                                   ArrayList<Double> speed, ArrayList<Double> gain,
                                   ArrayList<Double> exWave, ArrayList<Double> emWave,
                                   String detectorID) throws FormatException {
    int index = channel;
    ArrayList<String> channelNames = getChannelNames(handler);
    
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), series, channel);
    }
    
    setChannelName(store, series, channel, index, channelNames);
    setChannelAcquisitionMode(store, series, channel, index, modality);
    setChannelWavelengths(store, series, channel, index, emWave, exWave);
    setDetectorSettings(store, series, channel, index, binning, gain, speed, detectorID);
}

private void setChannelName(MetadataStore store, int series, int channel, int index, 
                          ArrayList<String> channelNames) throws FormatException {
    if (index < channelNames.size()) {
        store.setChannelName(channelNames.get(index), series, channel);
    } else if (channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(channelNames.get(channel), series, channel);
    }
}

private void setChannelAcquisitionMode(MetadataStore store, int series, int channel, int index,
                                      ArrayList<String> modality) throws FormatException {
    if (index < modality.size()) {
        store.setChannelAcquisitionMode(
            MetadataTools.getAcquisitionMode(modality.get(index)), series, channel);
    }
}

private void setChannelWavelengths(MetadataStore store, int series, int channel, int index,
                                 ArrayList<Double> emWave, ArrayList<Double> exWave) throws FormatException {
    if (index < emWave.size() || index < textEmissionWavelengths.size()) {
        Double value = index < emWave.size() ? emWave.get(index) :
            textEmissionWavelengths.get(index);
        Length emission = FormatTools.getEmissionWavelength(value);
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, series, channel);
        }
    } else if (emWave.size() > 0 || textEmissionWavelengths.size() > 0) {
        store.setChannelColor(new Color(255, 255, 255, 255), series, channel);
    }
    
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, series, channel);
        }
    }
}

private void setDetectorSettings(MetadataStore store, int series, int channel, int index,
                                ArrayList<String> binning, ArrayList<Double> gain,
                                ArrayList<Double> speed, String detectorID) throws FormatException {
    if (index < binning.size()) {
        store.setDetectorSettingsBinning(
            MetadataTools.getBinning(binning.get(index)), series, channel);
    }
    if (index < gain.size()) {
        store.setDetectorSettingsGain(gain.get(index), series, channel);
    }
    if (index < speed.size()) {
        store.setDetectorSettingsReadOutRate(
            new Frequency(speed.get(index), UNITS.HERTZ), series, channel);
    }
    store.setDetectorSettingsID(detectorID, series, channel);
}

private void populateImagingTemperatures(MetadataStore store, ND2Handler handler) throws FormatException {
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            store.setImagingEnvironmentTemperature(
                new Temperature(temp, UNITS.CELSIUS), i);
        }
    }
}

private void populateObjective(MetadataStore store, ND2Handler handler) throws FormatException {
    setObjectiveProperties(store, handler);
    linkObjectiveToImages(store);
}

private void setObjectiveProperties(MetadataStore store, ND2Handler handler) throws FormatException {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);
    
    if (lensNA == null) {
        lensNA = handler.getNumericalAperture();
    }
    if (lensNA != null) {
        store.setObjectiveLensNA(lensNA, 0, 0);
    }
    
    if (objectiveMag == null) {
        objectiveMag = handler.getMagnification();
    }
    if (objectiveMag != null) {
        store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);
    }
    
    if (objectiveModel == null) {
        objectiveModel = handler.getObjectiveModel();
    }
    store.setObjectiveModel(objectiveModel, 0, 0);
    
    String immersion = handler.getImmersion();
    if (immersion == null) immersion = "Other";
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersion), 0, 0);
    
    String correction = handler.getCorrection();
    if (correction == null || correction.length() == 0) correction = "Other";
    store.setObjectiveCorrection(MetadataTools.getCorrection(correction), 0, 0);
    
    if (refractiveIndex == null) {
        refractiveIndex = handler.getRefractiveIndex();
    }
}

private void linkObjectiveToImages(MetadataStore store) throws FormatException {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}