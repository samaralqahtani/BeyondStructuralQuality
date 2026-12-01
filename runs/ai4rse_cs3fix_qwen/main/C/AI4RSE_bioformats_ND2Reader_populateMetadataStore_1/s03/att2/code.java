private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    populateImageNames(store, handler);
    
    if (getEffectiveSizeC() > 0) {
        initializeColors();
        populateChannelColors(handler);
    }

    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        return;
    }

    populateInstrumentAndChannels(store, handler);
    populatePhysicalSizes(store, handler);
    populatePlaneTimingAndPositions(store, handler);
    populateDetectorSettings(store, handler);
    populateObjectiveSettings(store, handler);
    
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

private void initializeColors() {
    colors = new int[getEffectiveSizeC()];
}

private void populateChannelColors(ND2Handler handler) throws FormatException {
    ArrayList<String> channelNames = getChannelNames(handler);
    if (channelNames == null) return;

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        if (c < channelNames.size()) {
            String channelName = channelNames.get(c);
            Integer channelColor = channelColors.get(channelName);
            colors[c] = channelColor == null ? 0 : channelColor.intValue();
        }
    }
}

private ArrayList<String> getChannelNames(ND2Handler handler) throws FormatException {
    if (handler == null) return null;
    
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

private void populatePhysicalSizes(MetadataStore store, ND2Handler handler) throws FormatException {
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
    processExposureTimes(handler);
    populatePlaneTiming(store, handler);
    populateStagePositions(store, handler);
}

private void processExposureTimes(ND2Handler handler) throws FormatException {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    
    if (handler != null && handler.getExposureTimes().size() > 0) {
        processXmlExposureTimes(handler);
    }
}

private void processXmlExposureTimes(ND2Handler handler) throws FormatException {
    for (Double time : handler.getExposureTimes()) {
        addGlobalMetaList("Exposure time (primary XML)", time);
    }
    
    if (backupHandler != null) {
        for (Double time : backupHandler.getExposureTimes()) {
            addGlobalMetaList("Exposure time (secondary XML)", time);
        }
    }

    selectBestExposureTimes(handler);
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

private void populatePlaneTiming(MetadataStore store, ND2Handler handler) throws FormatException {
    if (tsT.size() == 0) return;

    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        for (int n = 0; n < getImageCount(); n++) {
            populateSinglePlaneTiming(store, handler, i, n, zcPlanes);
        }
    }
}

private void populateSinglePlaneTiming(MetadataStore store, ND2Handler handler, int seriesIndex, int planeIndex, int zcPlanes) throws FormatException {
    int[] coords = getZCTCoords(planeIndex);
    int stampIndex = calculateStampIndex(coords, seriesIndex, zcPlanes);
    
    if (stampIndex < tsT.size()) {
        double stamp = tsT.get(stampIndex).doubleValue();
        store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, planeIndex);
    }

    int exposureIndex = calculateExposureIndex(seriesIndex, coords[1]);
    if (exposureTime != null && exposureIndex < exposureTime.size() && exposureTime.get(exposureIndex) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(exposureIndex), UNITS.SECOND), seriesIndex, planeIndex);
    }
}

private int calculateStampIndex(int[] coords, int seriesIndex, int zcPlanes) {
    int stampIndex = coords[0];
    if (!split || getSeriesCount() == 1) {
        stampIndex = getIndex(coords[0], !split ? coords[1] : 0, 0);
    }
    stampIndex += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
    
    if (tsT.size() == getImageCount()) {
        stampIndex = getIndex(coords[0], coords[1], coords[2]);
    } else if (tsT.size() == getSizeZ()) {
        stampIndex = coords[0];
    } else if (tsT.size() == getSizeZ() * getSizeT()) {
        stampIndex = getIndex(coords[0], coords[1], coords[2]) / getEffectiveSizeC();
    }
    return stampIndex;
}

private int calculateExposureIndex(int seriesIndex, int channelCoord) {
    int index = seriesIndex * getSizeC() + channelCoord;
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = channelCoord;
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    return index;
}

private void populateStagePositions(MetadataStore store, ND2Handler handler) throws FormatException {
    initializePositionData(handler);
    
    for (int i = 0; i < getSeriesCount(); i++) {
        populateSeriesPositions(store, i);
    }
}

private void initializePositionData(ND2Handler handler) throws FormatException {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }
}

private void populateSeriesPositions(MetadataStore store, int seriesIndex) throws FormatException {
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    String pos = "for position";
    
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = coords[0];
        index += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
        
        setPositionCoordinate(store, seriesIndex, n, index, pos);
    }
}

private void setPositionCoordinate(MetadataStore store, int seriesIndex, int planeIndex, int index, String pos) throws FormatException {
    if (posX != null && index < posX.size()) {
        String key = "X position ";
        store.setPlanePositionX(posX.get(index), seriesIndex, planeIndex);
        addSeriesMetaList(key, posX.get(index));
        addGlobalMetaList(key + pos, posX.get(index));
    }
    
    if (posY != null && index < posY.size()) {
        String key = "Y position ";
        store.setPlanePositionY(posY.get(index), seriesIndex, planeIndex);
        addSeriesMetaList(key, posY.get(index));
        addGlobalMetaList(key + pos, posY.get(index));
    }
    
    if (posZ != null && index < posZ.size()) {
        store.setPlanePositionZ(posZ.get(index), seriesIndex, planeIndex);
        String key = "Z position " + pos + ", plane";
        addSeriesMetaList(key, posZ.get(index));
        addGlobalMetaList(key, posZ.get(index));
    }
}

private void populateDetectorSettings(MetadataStore store, ND2Handler handler) throws FormatException {
    if (handler == null) return;
    
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);
    
    populateChannelDetectorSettings(store, handler, detectorID);
    populateImagingEnvironment(store, handler);
    populateDetectorVoltage(store, handler);
}

private void populateChannelDetectorSettings(MetadataStore store, ND2Handler handler, String detectorID) throws FormatException {
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> temperature = handler.getTemperatures();
    ArrayList<Double> exWave = getExcitationWavelengths(handler);
    ArrayList<Double> emWave = getEmissionWavelengths(handler);
    ArrayList<Integer> power = handler.getPowers();
    
    ArrayList<String> channelNames = getChannelNames(handler);
    
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            populateSingleChannelSettings(store, handler, detectorID, modality, 
                binning, speed, gain, exWave, emWave, power, channelNames, i, c);
        }
    }
}

private ArrayList<Double> getExcitationWavelengths(ND2Handler handler) throws FormatException {
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    if (backupHandler != null && exWave.size() == 0) {
        exWave = backupHandler.getExcitationWavelengths();
    }
    return exWave;
}

private ArrayList<Double> getEmissionWavelengths(ND2Handler handler) throws FormatException {
    ArrayList<Double> emWave = handler.getEmissionWavelengths();
    if (backupHandler != null && emWave.size() == 0) {
        emWave = backupHandler.getEmissionWavelengths();
    }
    return emWave;
}

private void populateSingleChannelSettings(MetadataStore store, ND2Handler handler,
        String detectorID, ArrayList<String> modality, ArrayList<String> binning,
        ArrayList<Double> speed, ArrayList<Double> gain, ArrayList<Double> exWave,
        ArrayList<Double> emWave, ArrayList<Integer> power, ArrayList<String> channelNames,
        int seriesIndex, int channelIndex) throws FormatException {
    
    int index = channelIndex;
    
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    if (index < channelNames.size()) {
        store.setChannelName(channelNames.get(index), seriesIndex, channelIndex);
    } else if (channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
    
    if (index < modality.size()) {
        store.setChannelAcquisitionMode(
            MetadataTools.getAcquisitionMode(modality.get(index)), seriesIndex, channelIndex);
    }
    
    populateWavelengths(store, emWave, exWave, index, seriesIndex, channelIndex);
    populateDetectorSpecificSettings(store, binning, gain, speed, detectorID, index, seriesIndex, channelIndex);
}

private void populateWavelengths(MetadataStore store, ArrayList<Double> emWave,
        ArrayList<Double> exWave, int index, int seriesIndex, int channelIndex) throws FormatException {
    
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
    
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
        }
    }
}

private void populateDetectorSpecificSettings(MetadataStore store, ArrayList<String> binning,
        ArrayList<Double> gain, ArrayList<Double> speed, String detectorID, int index,
        int seriesIndex, int channelIndex) throws FormatException {
    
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

private void populateDetectorVoltage(MetadataStore store, ND2Handler handler) throws FormatException {
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(
            new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateObjectiveSettings(MetadataStore store, ND2Handler handler) throws FormatException {
    if (handler == null) return;
    
    populateObjectiveValues(handler);
    
    if (lensNA != null) {
        store.setObjectiveLensNA(lensNA, 0, 0);
    }
    if (objectiveMag != null) {
        store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);
    }
    store.setObjectiveModel(objectiveModel, 0, 0);

    String immersion = handler.getImmersion();
    if (immersion == null) immersion = "Other";
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersion), 0, 0);

    String correction = handler.getCorrection();
    if (correction == null || correction.length() == 0) correction = "Other";
    store.setObjectiveCorrection(MetadataTools.getCorrection(correction), 0, 0);

    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);

    if (refractiveIndex == null) {
        refractiveIndex = handler.getRefractiveIndex();
    }

    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}

private void populateObjectiveValues(ND2Handler handler) throws FormatException {
    if (lensNA == null) {
        lensNA = handler.getNumericalAperture();
    }
    if (objectiveMag == null) {
        objectiveMag = handler.getMagnification();
    }
    if (objectiveModel == null) {
        objectiveModel = handler.getObjectiveModel();
    }
}