private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    populateImageNames(store, handler);
    
    if (getEffectiveSizeC() > 0) {
        colors = new int[getEffectiveSizeC()];
        populateChannelColors(handler);
    }

    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        return;
    }

    populateInstrumentAndChannels(store, handler);
    populatePhysicalDimensions(store, handler);
    populatePlaneTimingAndPositions(store, handler);
    populateDetectorSettings(store, handler);
    populateObjectiveSettings(store, handler);
    
    setSeries(0);

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS && handler != null) {
        handler.populateROIs(store);
    }
}

private void populateImageNames(MetadataStore store, ND2Handler handler) {
    if (handler == null) return;
    
    String filename = new Location(getCurrentFile()).getName();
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

private void populateChannelColors(ND2Handler handler) {
    if (handler == null) return;
    
    ArrayList<String> channelNames = handler.getChannelNames();
    if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
        channelNames = backupHandler.getChannelNames();
    }
    if (channelNames.size() < getEffectiveSizeC()) {
        channelNames = textChannelNames;
    }
    
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        if (c < channelNames.size()) {
            String channelName = channelNames.get(c);
            Integer channelColor = channelColors.get(channelName);
            colors[c] = channelColor == null ? 0 : channelColor.intValue();
        }
    }
}

private void populateInstrumentAndChannels(MetadataStore store, ND2Handler handler) {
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

private void populatePhysicalDimensions(MetadataStore store, ND2Handler handler) {
    if (handler == null) return;
    
    for (int i = 0; i < getSeriesCount(); i++) {
        setPhysicalSizeX(store, handler, i);
        setPhysicalSizeY(store, handler, i);
        setPhysicalSizeZ(store, handler, i);
    }
}

private void setPhysicalSizeX(MetadataStore store, ND2Handler handler, int seriesIndex) {
    if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(trueSizeX), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeX(handler.getPixelSizeX());
        if (size != null) {
            store.setPixelsPhysicalSizeX(size, seriesIndex);
        }
    }
}

private void setPhysicalSizeY(MetadataStore store, ND2Handler handler, int seriesIndex) {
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

private void setPhysicalSizeZ(MetadataStore store, ND2Handler handler, int seriesIndex) {
    if (trueSizeZ != null && trueSizeZ > 0) {
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(trueSizeZ), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeZ(handler.getPixelSizeZ());
        if (size != null) {
            store.setPixelsPhysicalSizeZ(size, seriesIndex);
        }
    }
}

private void populatePlaneTimingAndPositions(MetadataStore store, ND2Handler handler) {
    processExposureTimes(handler);
    
    for (int i = 0; i < getSeriesCount(); i++) {
        populateTimestamps(store, i);
        populateStagePositions(store, handler, i);
    }
}

private void processExposureTimes(ND2Handler handler) {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    
    if (handler != null && handler.getExposureTimes().size() > 0) {
        handleExposureTimeLists(handler);
    }
}

private void handleExposureTimeLists(ND2Handler handler) {
    for (Double time : handler.getExposureTimes()) {
        addGlobalMetaList("Exposure time (primary XML)", time);
    }
    
    if (backupHandler != null) {
        for (Double time : backupHandler.getExposureTimes()) {
            addGlobalMetaList("Exposure time (secondary XML)", time);
        }
    }

    if (exposureTime.isEmpty() || handler.getExposureTimes().size() == 1 || exposureTime.size() % getSizeC() != 0) {
        exposureTime = handler.getExposureTimes();
        if (backupHandler != null && backupHandler.getExposureTimes().size() > exposureTime.size()) {
            exposureTime = backupHandler.getExposureTimes();
        }
    } else if (exposureTime.size() == 1 || backupHandler == null || backupHandler.getExposureTimes().isEmpty()) {
        exposureTime = handler.getExposureTimes();
    } else if (backupHandler != null && backupHandler.getExposureTimes().size() == exposureTime.size()) {
        exposureTime = backupHandler.getExposureTimes();
    }
}

private void populateTimestamps(MetadataStore store, int seriesIndex) {
    if (tsT.isEmpty()) return;
    
    setSeries(seriesIndex);
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int stampIndex = calculateStampIndex(coords, seriesIndex, zcPlanes, n);
        
        if (stampIndex < tsT.size()) {
            double stamp = tsT.get(stampIndex).doubleValue();
            store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, n);
        }
        
        setExposureTime(store, seriesIndex, n, coords[1]);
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

private void setExposureTime(MetadataStore store, int seriesIndex, int planeIndex, int channelCoord) {
    int index = seriesIndex * getSizeC() + channelCoord;
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = channelCoord;
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), seriesIndex, planeIndex);
    }
}

private void populateStagePositions(MetadataStore store, ND2Handler handler, int seriesIndex) {
    initializePositionArrays(handler);
    
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    String pos = "for position";
    
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = coords[0];
        index += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
        
        setPositionCoordinate(store, seriesIndex, n, index, posX, "X position ", pos);
        setPositionCoordinate(store, seriesIndex, n, index, posY, "Y position ", pos);
        setPositionCoordinate(store, seriesIndex, n, index, posZ, "Z position " + pos + ", plane", pos);
    }
}

private void initializePositionArrays(ND2Handler handler) {
    if (handler == null) return;
    if (posX == null) posX = handler.getXPositions();
    if (posY == null) posY = handler.getYPositions();
    if (posZ == null) posZ = handler.getZPositions();
}

private void setPositionCoordinate(MetadataStore store, int seriesIndex, int planeIndex, 
        int index, ArrayList<Length> positions, String key, String globalKeyPrefix) {
    if (positions == null) return;
    
    if (index >= positions.size()) index = seriesIndex;
    if (index < positions.size()) {
        setPlanePosition(store, seriesIndex, planeIndex, positions.get(index), key);
        addSeriesMetaList(key, positions.get(index));
        addGlobalMetaList(key + globalKeyPrefix, positions.get(index));
    }
}

private void setPlanePosition(MetadataStore store, int seriesIndex, int planeIndex, 
                             Length position, String key) {
    if (key.contains("X")) {
        store.setPlanePositionX(position, seriesIndex, planeIndex);
    } else if (key.contains("Y")) {
        store.setPlanePositionY(position, seriesIndex, planeIndex);
    } else {
        store.setPlanePositionZ(position, seriesIndex, planeIndex);
    }
}

private void populateDetectorSettings(MetadataStore store, ND2Handler handler) {
    if (handler == null) {
        setSeries(0);
        return;
    }

    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

    populateChannelSpecificSettings(store, handler, detectorID);
    populateImagingEnvironment(store, handler);
    
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateChannelSpecificSettings(MetadataStore store, ND2Handler handler, String detectorID) {
    ChannelSettingsData settingsData = new ChannelSettingsData(handler, backupHandler);
    
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            setChannelProperties(store, handler, i, c, c, settingsData);
            store.setDetectorSettingsID(detectorID, i, c);
        }
    }
}

private static class ChannelSettingsData {
    final ArrayList<String> channelNames;
    final ArrayList<String> modality;
    final ArrayList<String> binning;
    final ArrayList<Double> speed;
    final ArrayList<Double> gain;
    final ArrayList<Double> exWave;
    final ArrayList<Double> emWave;
    
    ChannelSettingsData(ND2Handler handler, ND2Handler backupHandler) {
        channelNames = handler.getChannelNames();
        modality = handler.getModalities();
        binning = handler.getBinnings();
        speed = handler.getSpeeds();
        gain = handler.getGains();
        exWave = getWaveData(handler.getExcitationWavelengths(), backupHandler, true);
        emWave = getWaveData(handler.getEmissionWavelengths(), backupHandler, false);
    }
    
    private ArrayList<Double> getWaveData(ArrayList<Double> primary, ND2Handler backup, boolean isExcitation) {
        if (!primary.isEmpty() || backup == null) return primary;
        return isExcitation ? backup.getExcitationWavelengths() : backup.getEmissionWavelengths();
    }
}

private void setChannelProperties(MetadataStore store, ND2Handler handler, int seriesIndex, int channelIndex,
        int index, ChannelSettingsData settings) {
    
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    if (index < settings.channelNames.size()) {
        store.setChannelName(settings.channelNames.get(index), seriesIndex, channelIndex);
    } else if (settings.channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(settings.channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
    
    if (index < settings.modality.size()) {
        store.setChannelAcquisitionMode(
            MetadataTools.getAcquisitionMode(settings.modality.get(index)), seriesIndex, channelIndex);
    }
    
    setEmissionWavelength(store, seriesIndex, channelIndex, index, settings.emWave);
    setExcitationWavelength(store, seriesIndex, channelIndex, index, settings.exWave);
    setDetectorSettings(store, seriesIndex, channelIndex, index, settings);
}

private void setEmissionWavelength(MetadataStore store, int seriesIndex, int channelIndex, 
        int index, ArrayList<Double> emWave) {
    if (index < emWave.size() || index < textEmissionWavelengths.size()) {
        Double value = index < emWave.size() ? emWave.get(index) : textEmissionWavelengths.get(index);
        Length emission = FormatTools.getEmissionWavelength(value);
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, seriesIndex, channelIndex);
        }
    } else if (!emWave.isEmpty() || !textEmissionWavelengths.isEmpty()) {
        store.setChannelColor(new Color(255, 255, 255, 255), seriesIndex, channelIndex);
    }
}

private void setExcitationWavelength(MetadataStore store, int seriesIndex, int channelIndex,
        int index, ArrayList<Double> exWave) {
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
        }
    }
}

private void setDetectorSettings(MetadataStore store, int seriesIndex, int channelIndex,
        int index, ChannelSettingsData settings) {
    if (index < settings.binning.size()) {
        store.setDetectorSettingsBinning(MetadataTools.getBinning(settings.binning.get(index)), seriesIndex, channelIndex);
    }
    if (index < settings.gain.size()) {
        store.setDetectorSettingsGain(settings.gain.get(index), seriesIndex, channelIndex);
    }
    if (index < settings.speed.size()) {
        store.setDetectorSettingsReadOutRate(new Frequency(settings.speed.get(index), UNITS.HERTZ), seriesIndex, channelIndex);
    }
}

private void populateImagingEnvironment(MetadataStore store, ND2Handler handler) {
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            store.setImagingEnvironmentTemperature(new Temperature(temp, UNITS.CELSIUS), i);
        }
    }
}

private void populateObjectiveSettings(MetadataStore store, ND2Handler handler) {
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
    if (correction == null || correction.isEmpty()) correction = "Other";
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