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

private void populateDimensions(MetadataStore store, ND2Handler handler) {
    if (handler == null) return;
    
    for (int i = 0; i < getSeriesCount(); i++) {
        setPhysicalSizeX(store, handler, i);
        setPhysicalSizeY(store, handler, i);
        setPhysicalSizeZ(store, handler, i);
    }
}

private void setPhysicalSizeX(MetadataStore store, ND2Handler handler, int seriesIndex) {
    try {
        if (trueSizeX > 0) {
            store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(trueSizeX), seriesIndex);
        } else {
            Length size = FormatTools.getPhysicalSizeX(handler.getPixelSizeX());
            if (size != null) {
                store.setPixelsPhysicalSizeX(size, seriesIndex);
            }
        }
    } catch (FormatException e) {
        // Ignore formatting exceptions to maintain original behavior
    }
}

private void setPhysicalSizeY(MetadataStore store, ND2Handler handler, int seriesIndex) {
    try {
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
    } catch (FormatException e) {
        // Ignore formatting exceptions to maintain original behavior
    }
}

private void setPhysicalSizeZ(MetadataStore store, ND2Handler handler, int seriesIndex) {
    try {
        if (trueSizeZ != null && trueSizeZ > 0) {
            store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(trueSizeZ), seriesIndex);
        } else {
            Length size = FormatTools.getPhysicalSizeZ(handler.getPixelSizeZ());
            if (size != null) {
                store.setPixelsPhysicalSizeZ(size, seriesIndex);
            }
        }
    } catch (FormatException e) {
        // Ignore formatting exceptions to maintain original behavior
    }
}

private void populatePlaneTimingAndPositions(MetadataStore store, ND2Handler handler) {
    processExposureTimes(handler);
    
    for (int i = 0; i < getSeriesCount(); i++) {
        populatePlaneTiming(store, i);
        populateStagePositions(store, handler, i);
    }
}

private void processExposureTimes(ND2Handler handler) {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    
    if (handler != null && handler.getExposureTimes().size() > 0) {
        processExposureTimeLists(handler);
    }
}

private void processExposureTimeLists(ND2Handler handler) {
    for (Double time : handler.getExposureTimes()) {
        addGlobalMetaList("Exposure time (primary XML)", time);
    }
    
    if (backupHandler != null) {
        for (Double time : backupHandler.getExposureTimes()) {
            addGlobalMetaList("Exposure time (secondary XML)", time);
        }
    }

    if (exposureTime.size() == 0 || handler.getExposureTimes().size() == 1 || exposureTime.size() % getSizeC() != 0) {
        exposureTime = handler.getExposureTimes();
        if (backupHandler != null && backupHandler.getExposureTimes().size() > exposureTime.size()) {
            exposureTime = backupHandler.getExposureTimes();
        }
    } else if (exposureTime.size() == 1 || backupHandler == null || backupHandler.getExposureTimes().size() == 0) {
        exposureTime = handler.getExposureTimes();
    } else if (backupHandler != null && backupHandler.getExposureTimes().size() == exposureTime.size()) {
        exposureTime = backupHandler.getExposureTimes();
    }
}

private void populatePlaneTiming(MetadataStore store, int seriesIndex) {
    if (tsT.isEmpty()) return;
    
    setSeries(seriesIndex);
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        populateDeltaT(store, seriesIndex, n, coords, zcPlanes);
        populateExposureTime(store, seriesIndex, n, coords);
    }
}

private void populateDeltaT(MetadataStore store, int seriesIndex, int planeIndex, int[] coords, int zcPlanes) {
    int stampIndex = calculateStampIndex(coords, zcPlanes, seriesIndex);
    
    if (stampIndex < tsT.size()) {
        double stamp = tsT.get(stampIndex).doubleValue();
        try {
            store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, planeIndex);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
}

private int calculateStampIndex(int[] coords, int zcPlanes, int seriesIndex) {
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

private void populateExposureTime(MetadataStore store, int seriesIndex, int planeIndex, int[] coords) {
    int index = seriesIndex * getSizeC() + coords[1];
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = coords[1];
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        try {
            store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), seriesIndex, planeIndex);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
}

private void populateStagePositions(MetadataStore store, ND2Handler handler, int seriesIndex) {
    updatePositionLists(handler);
    
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    String pos = "for position";
    
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int index = coords[0];
        index += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
        
        setPositionX(store, seriesIndex, n, index, pos);
        setPositionY(store, seriesIndex, n, index, pos);
        setPositionZ(store, seriesIndex, n, index);
    }
}

private void updatePositionLists(ND2Handler handler) {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }
}

private void setPositionX(MetadataStore store, int seriesIndex, int planeIndex, int index, String pos) {
    if (posX != null) {
        if (index >= posX.size()) index = seriesIndex;
        if (index < posX.size()) {
            String key = "X position ";
            try {
                store.setPlanePositionX(posX.get(index), seriesIndex, planeIndex);
            } catch (FormatException e) {
                // Ignore formatting exceptions to maintain original behavior
            }
            addSeriesMetaList(key, posX.get(index));
            addGlobalMetaList(key + pos, posX.get(index));
        }
    }
}

private void setPositionY(MetadataStore store, int seriesIndex, int planeIndex, int index, String pos) {
    if (posY != null && index < posY.size()) {
        String key = "Y position ";
        try {
            store.setPlanePositionY(posY.get(index), seriesIndex, planeIndex);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
        addSeriesMetaList(key, posY.get(index));
        addGlobalMetaList(key + pos, posY.get(index));
    }
}

private void setPositionZ(MetadataStore store, int seriesIndex, int planeIndex, int index) {
    if (posZ != null && index < posZ.size()) {
        try {
            store.setPlanePositionZ(posZ.get(index), seriesIndex, planeIndex);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
        String key = "Z position " + "for position" + ", plane";
        addSeriesMetaList(key, posZ.get(index));
        addGlobalMetaList(key, posZ.get(index));
    }
}

private void populateDetectorAndObjective(MetadataStore store, ND2Handler handler) {
    if (handler == null) {
        setSeries(0);
        return;
    }
    
    populateDetector(store, handler);
    populateObjective(store, handler);
}

private void populateDetector(MetadataStore store, ND2Handler handler) {
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);
    
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> temperature = handler.getTemperatures();
    ArrayList<Double> exWave = getExcitationWavelengths(handler);
    ArrayList<Double> emWave = getEmissionWavelengths(handler);
    ArrayList<Integer> power = handler.getPowers();
    
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            populateChannelDetectorSettings(store, handler, detectorID, i, c, modality, 
                                           binning, speed, gain, exWave, emWave);
        }
    }
    
    populateImagingEnvironment(store, temperature);
    
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        try {
            store.setDetectorSettingsVoltage(new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
}

private ArrayList<Double> getExcitationWavelengths(ND2Handler handler) {
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    if (backupHandler != null && exWave.isEmpty()) {
        exWave = backupHandler.getExcitationWavelengths();
    }
    return exWave;
}

private ArrayList<Double> getEmissionWavelengths(ND2Handler handler) {
    ArrayList<Double> emWave = handler.getEmissionWavelengths();
    if (backupHandler != null && emWave.isEmpty()) {
        emWave = backupHandler.getEmissionWavelengths();
    }
    return emWave;
}

private void populateChannelDetectorSettings(MetadataStore store, ND2Handler handler, 
                                           String detectorID, int seriesIndex, int channelIndex,
                                           ArrayList<String> modality, ArrayList<String> binning,
                                           ArrayList<Double> speed, ArrayList<Double> gain,
                                           ArrayList<Double> exWave, ArrayList<Double> emWave) {
    int index = channelIndex;
    ArrayList<String> channelNames = getChannelNames(handler);
    
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        try {
            store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), seriesIndex, channelIndex);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
    
    if (index < channelNames.size()) {
        store.setChannelName(channelNames.get(index), seriesIndex, channelIndex);
    } else if (channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
    
    if (index < modality.size()) {
        try {
            store.setChannelAcquisitionMode(MetadataTools.getAcquisitionMode(modality.get(index)), seriesIndex, channelIndex);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
    
    setEmissionWavelength(store, seriesIndex, channelIndex, index, emWave);
    setExcitationWavelength(store, seriesIndex, channelIndex, index, exWave);
    
    if (index < binning.size()) {
        try {
            store.setDetectorSettingsBinning(MetadataTools.getBinning(binning.get(index)), seriesIndex, channelIndex);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
    if (index < gain.size()) {
        store.setDetectorSettingsGain(gain.get(index), seriesIndex, channelIndex);
    }
    if (index < speed.size()) {
        try {
            store.setDetectorSettingsReadOutRate(new Frequency(speed.get(index), UNITS.HERTZ), seriesIndex, channelIndex);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
    
    store.setDetectorSettingsID(detectorID, seriesIndex, channelIndex);
}

private void setEmissionWavelength(MetadataStore store, int seriesIndex, int channelIndex, 
                                 int index, ArrayList<Double> emWave) {
    if (index < emWave.size() || index < textEmissionWavelengths.size()) {
        Double value = index < emWave.size() ? emWave.get(index) : textEmissionWavelengths.get(index);
        try {
            Length emission = FormatTools.getEmissionWavelength(value);
            if (emission != null) {
                store.setChannelEmissionWavelength(emission, seriesIndex, channelIndex);
            }
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    } else if (emWave.size() > 0 || textEmissionWavelengths.size() > 0) {
        store.setChannelColor(new Color(255, 255, 255, 255), seriesIndex, channelIndex);
    }
}

private void setExcitationWavelength(MetadataStore store, int seriesIndex, int channelIndex,
                                    int index, ArrayList<Double> exWave) {
    if (index < exWave.size()) {
        try {
            Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
            if (excitation != null) {
                store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
            }
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
}

private void populateImagingEnvironment(MetadataStore store, ArrayList<Double> temperature) {
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            try {
                store.setImagingEnvironmentTemperature(new Temperature(temp, UNITS.CELSIUS), i);
            } catch (FormatException e) {
                // Ignore formatting exceptions to maintain original behavior
            }
        }
    }
}

private void populateObjective(MetadataStore store, ND2Handler handler) {
    setLensProperties(handler);
    setObjectiveProperties(store, handler);
    linkObjectiveToImages(store);
}

private void setLensProperties(ND2Handler handler) {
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

private void setObjectiveProperties(MetadataStore store, ND2Handler handler) {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);
    
    if (lensNA != null) {
        try {
            store.setObjectiveLensNA(lensNA, 0, 0);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
    if (objectiveMag != null) {
        try {
            store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);
        } catch (FormatException e) {
            // Ignore formatting exceptions to maintain original behavior
        }
    }
    try {
        store.setObjectiveModel(objectiveModel, 0, 0);
    } catch (FormatException e) {
        // Ignore formatting exceptions to maintain original behavior
    }
    
    String immersion = handler.getImmersion();
    if (immersion == null) immersion = "Other";
    try {
        store.setObjectiveImmersion(MetadataTools.getImmersion(immersion), 0, 0);
    } catch (FormatException e) {
        // Ignore formatting exceptions to maintain original behavior
    }
    
    String correction = handler.getCorrection();
    if (correction == null || correction.length() == 0) correction = "Other";
    try {
        store.setObjectiveCorrection(MetadataTools.getCorrection(correction), 0, 0);
    } catch (FormatException e) {
        // Ignore formatting exceptions to maintain original behavior
    }
    
    if (refractiveIndex == null) {
        refractiveIndex = handler.getRefractiveIndex();
    }
}

private void linkObjectiveToImages(MetadataStore store) {
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            try {
                store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
            } catch (FormatException e) {
                // Ignore formatting exceptions to maintain original behavior
            }
        }
    }
}