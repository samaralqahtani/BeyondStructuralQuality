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
    
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) {
        return;
    }
    if (handler != null) {
        handler.populateROIs(store);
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

private void initializeColors(ND2Handler handler) throws FormatException {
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

private ArrayList<String> getChannelNames(ND2Handler handler) throws FormatException {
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
        setPhysicalSizeX(store, handler, i);
        setPhysicalSizeY(store, handler, i);
        setPhysicalSizeZ(store, handler, i);
    }
}

private void setPhysicalSizeX(MetadataStore store, ND2Handler handler, int seriesIndex) throws FormatException {
    if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(trueSizeX), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeX(handler.getPixelSizeX());
        if (size != null) {
            store.setPixelsPhysicalSizeX(size, seriesIndex);
        }
    }
}

private void setPhysicalSizeY(MetadataStore store, ND2Handler handler, int seriesIndex) throws FormatException {
    if (trueSizeY > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeY), seriesIndex);
    } else if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeX), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeY(handler.getPixelSizeY());
        if (size == null) {
            size = FormatTools.getPhysicalSizeY(handler.getPixelSizeX());
        }
        if (size != null) {
            store.setPixelsPhysicalSizeY(size, seriesIndex);
        }
    }
}

private void setPhysicalSizeZ(MetadataStore store, ND2Handler handler, int seriesIndex) throws FormatException {
    if (trueSizeZ != null && trueSizeZ > 0) {
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(trueSizeZ), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeZ(handler.getPixelSizeZ());
        if (size != null) {
            store.setPixelsPhysicalSizeZ(size, seriesIndex);
        }
    }
}

private void populatePlaneTimingAndPositions(MetadataStore store, ND2Handler handler) throws FormatException {
    populateExposureTimes(handler);
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    
    for (int i = 0; i < getSeriesCount(); i++) {
        populateDeltaT(store, i, zcPlanes);
        populateExposureTimesForPlanes(store, i);
        populatePositions(store, handler, i, zcPlanes);
    }
}

private void populateExposureTimes(ND2Handler handler) throws FormatException {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    
    if (handler != null && handler.getExposureTimes().size() > 0) {
        addExposureTimeMetadata(handler);
        selectBestExposureTimes(handler);
    }
}

private void addExposureTimeMetadata(ND2Handler handler) throws FormatException {
    for (Double time : handler.getExposureTimes()) {
        addGlobalMetaList("Exposure time (primary XML)", time);
    }
    if (backupHandler != null) {
        for (Double time : backupHandler.getExposureTimes()) {
            addGlobalMetaList("Exposure time (secondary XML)", time);
        }
    }
}

private void selectBestExposureTimes(ND2Handler handler) throws FormatException {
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

private void populateDeltaT(MetadataStore store, int seriesIndex, int zcPlanes) throws FormatException {
    if (tsT.size() > 0) {
        setSeries(seriesIndex);
        for (int n = 0; n < getImageCount(); n++) {
            int stampIndex = calculateStampIndex(n, seriesIndex, zcPlanes);
            if (stampIndex < tsT.size()) {
                double stamp = tsT.get(stampIndex).doubleValue();
                store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, n);
            }
        }
    }
}

private int calculateStampIndex(int n, int seriesIndex, int zcPlanes) throws FormatException {
    int[] coords = getZCTCoords(n);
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

private void populateExposureTimesForPlanes(MetadataStore store, int seriesIndex) throws FormatException {
    setSeries(seriesIndex);
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = calculateExposureTimeIndex(seriesIndex, coords);
        
        if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
            store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), seriesIndex, n);
        }
    }
}

private int calculateExposureTimeIndex(int seriesIndex, int[] coords) throws FormatException {
    int index = seriesIndex * getSizeC() + coords[1];
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = coords[1];
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    return index;
}

private void populatePositions(MetadataStore store, ND2Handler handler, int seriesIndex, int zcPlanes) throws FormatException {
    updatePositionLists(handler);
    
    String pos = "for position";
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = coords[0];
        index += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
        
        setPositionCoordinate(store, seriesIndex, n, index, pos);
    }
}

private void updatePositionLists(ND2Handler handler) throws FormatException {
    if (posX == null && handler != null) posX = handler.getXPositions();
    if (posY == null && handler != null) posY = handler.getYPositions();
    if (posZ == null && handler != null) posZ = handler.getZPositions();
}

private void setPositionCoordinate(MetadataStore store, int seriesIndex, int planeIndex, int positionIndex, String pos) throws FormatException {
    if (posX != null) {
        int index = positionIndex >= posX.size() ? seriesIndex : positionIndex;
        if (index < posX.size()) {
            String key = "X position ";
            store.setPlanePositionX(posX.get(index), seriesIndex, planeIndex);
            addSeriesMetaList(key, posX.get(index));
            addGlobalMetaList(key + pos, posX.get(index));
        }
    }
    
    if (posY != null && positionIndex < posY.size()) {
        String key = "Y position ";
        store.setPlanePositionY(posY.get(positionIndex), seriesIndex, planeIndex);
        addSeriesMetaList(key, posY.get(positionIndex));
        addGlobalMetaList(key + pos, posY.get(positionIndex));
    }
    
    if (posZ != null && positionIndex < posZ.size()) {
        store.setPlanePositionZ(posZ.get(positionIndex), seriesIndex, planeIndex);
        String key = "Z position " + pos + ", plane";
        addSeriesMetaList(key, posZ.get(positionIndex));
        addGlobalMetaList(key, posZ.get(positionIndex));
    }
}

private void populateDetectorAndObjective(MetadataStore store, ND2Handler handler) throws FormatException {
    if (handler == null) {
        setSeries(0);
        return;
    }

    populateDetector(store, handler);
    populateChannelProperties(store, handler);
    populateImagingEnvironment(store, handler);
    populateObjective(store, handler);
}

private void populateDetector(MetadataStore store, ND2Handler handler) throws FormatException {
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);
    
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(
                new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateChannelProperties(MetadataStore store, ND2Handler handler) throws FormatException {
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> exWave = getExcitationWavelengths(handler);
    ArrayList<Double> emWave = getEmissionWavelengths(handler);
    ArrayList<Integer> power = handler.getPowers();
    
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    
    for (int i = 0; i < getSeriesCount(); i++) {
        populateChannelPropertiesForSeries(store, handler, i, modality, 
                                          binning, speed, gain, exWave, emWave, detectorID);
    }
}

private ArrayList<Double> getExcitationWavelengths(ND2Handler handler) throws FormatException {
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    if (exWave.size() == 0 && backupHandler != null) {
        exWave = backupHandler.getExcitationWavelengths();
    }
    return exWave;
}

private ArrayList<Double> getEmissionWavelengths(ND2Handler handler) throws FormatException {
    ArrayList<Double> emWave = handler.getEmissionWavelengths();
    if (emWave.size() == 0 && backupHandler != null) {
        emWave = backupHandler.getEmissionWavelengths();
    }
    return emWave;
}

private void populateChannelPropertiesForSeries(MetadataStore store, ND2Handler handler,
                                               int seriesIndex, ArrayList<String> modality,
                                               ArrayList<String> binning, ArrayList<Double> speed,
                                               ArrayList<Double> gain, ArrayList<Double> exWave,
                                               ArrayList<Double> emWave, String detectorID) throws FormatException {
    ArrayList<String> channelNames = getChannelNames(handler);
    
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        setChannelProperties(store, handler, seriesIndex, c, channelNames, modality,
                           exWave, emWave);
        setDetectorSettings(store, seriesIndex, c, binning, gain, speed, detectorID);
    }
}

private void setChannelProperties(MetadataStore store, ND2Handler handler, int seriesIndex,
                                 int channelIndex, ArrayList<String> channelNames,
                                 ArrayList<String> modality, ArrayList<Double> exWave,
                                 ArrayList<Double> emWave) throws FormatException {
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    if (channelIndex < channelNames.size()) {
        String channelName = channelNames.get(channelIndex);
        store.setChannelName(channelName, seriesIndex, channelIndex);
    } else if (channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
    
    if (channelIndex < modality.size()) {
        store.setChannelAcquisitionMode(
            MetadataTools.getAcquisitionMode(modality.get(channelIndex)), seriesIndex, channelIndex);
    }
    
    setEmissionWavelength(store, seriesIndex, channelIndex, emWave);
    setExcitationWavelength(store, seriesIndex, channelIndex, exWave);
}

private void setEmissionWavelength(MetadataStore store, int seriesIndex, int channelIndex,
                                  ArrayList<Double> emWave) throws FormatException {
    int index = channelIndex;
    if (index < emWave.size() || index < textEmissionWavelengths.size()) {
        Double value = index < emWave.size() ? emWave.get(index) :
            textEmissionWavelengths.get(index);
        Length emission = FormatTools.getEmissionWavelength(value);
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, seriesIndex, channelIndex);
        }
    } else if (emWave.size() > 0 || textEmissionWavelengths.size() > 0) {
        store.setChannelColor(new Color(255, 255, 255, 255), seriesIndex, channelIndex);
    }
}

private void setExcitationWavelength(MetadataStore store, int seriesIndex, int channelIndex,
                                     ArrayList<Double> exWave) throws FormatException {
    int index = channelIndex;
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
        }
    }
}

private void setDetectorSettings(MetadataStore store, int seriesIndex, int channelIndex,
                                ArrayList<String> binning, ArrayList<Double> gain,
                                ArrayList<Double> speed, String detectorID) throws FormatException {
    int index = channelIndex;
    if (index < binning.size()) {
        store.setDetectorSettingsBinning(
            MetadataTools.getBinning(binning.get(index)), seriesIndex, channelIndex);
    }
    if (index < gain.size()) {
        store.setDetectorSettingsGain(gain.get(index), seriesIndex, channelIndex);
    }
    if (index < speed.size()) {
        store.setDetectorSettingsReadOutRate(
                new Frequency(speed.get(index), UNITS.HERTZ), seriesIndex, channelIndex);
    }
    store.setDetectorSettingsID(detectorID, seriesIndex, channelIndex);
}

private void populateImagingEnvironment(MetadataStore store, ND2Handler handler) throws FormatException {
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
    
    String immersion = handler.getImmersion();
    if (immersion == null) immersion = "Other";
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersion), 0, 0);

    String correction = handler.getCorrection();
    if (correction == null || correction.length() == 0) correction = "Other";
    store.setObjectiveCorrection(MetadataTools.getCorrection(correction), 0, 0);

    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);

    linkObjectiveToImages(store, objectiveID);
}

private void setObjectiveProperties(MetadataStore store, ND2Handler handler) throws FormatException {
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
    
    if (refractiveIndex == null) {
        refractiveIndex = handler.getRefractiveIndex();
    }
}

private void linkObjectiveToImages(MetadataStore store, String objectiveID) throws FormatException {
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}