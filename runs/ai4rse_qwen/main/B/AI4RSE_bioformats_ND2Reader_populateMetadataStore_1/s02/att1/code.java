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
        populatePlaneTiming(store, handler, i);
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
    } else if (exposureTime.size() == 1 || exposureTime.size() < getSizeC() * getSeriesCount()) {
        exposureTime = handler.getExposureTimes();
    } else if (backupHandler != null && backupHandler.getExposureTimes().size() == exposureTime.size()) {
        exposureTime = backupHandler.getExposureTimes();
    }
}

private void populatePlaneTiming(MetadataStore store, ND2Handler handler, int seriesIndex) {
    if (tsT.size() == 0) return;
    
    setSeries(seriesIndex);
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        populateDeltaT(store, seriesIndex, n, coords, zcPlanes);
        populateExposureTime(store, seriesIndex, n, coords);
    }
}

private void populateDeltaT(MetadataStore store, int seriesIndex, int planeIndex, int[] coords, int zcPlanes) {
    int stampIndex = calculateStampIndex(coords, seriesIndex, zcPlanes);
    
    if (stampIndex < tsT.size()) {
        double stamp = tsT.get(stampIndex).doubleValue();
        store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, planeIndex);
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

private void populateExposureTime(MetadataStore store, int seriesIndex, int planeIndex, int[] coords) {
    int index = seriesIndex * getSizeC() + coords[1];
    if (exposureTime.size() >= getSizeC() && exposureTime.size() < getSizeC() * getSeriesCount()) {
        index = coords[1];
    } else if (exposureTime.size() == 1) {
        index = 0;
    }
    
    if (exposureTime != null && index < exposureTime.size() && exposureTime.get(index) != null) {
        store.setPlaneExposureTime(new Time(exposureTime.get(index), UNITS.SECOND), seriesIndex, planeIndex);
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
        
        setPositionCoordinate(store, seriesIndex, n, index, pos);
    }
}

private void updatePositionLists(ND2Handler handler) {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }
}

private void setPositionCoordinate(MetadataStore store, int seriesIndex, int planeIndex, int index, String pos) {
    if (posX != null) {
        if (index >= posX.size()) index = seriesIndex;
        if (index < posX.size()) {
            String key = "X position ";
            store.setPlanePositionX(posX.get(index), seriesIndex, planeIndex);
            addSeriesMetaList(key, posX.get(index));
            addGlobalMetaList(key + pos, posX.get(index));
        }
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

private void populateDetectorAndObjective(MetadataStore store, ND2Handler handler) {
    if (handler == null) return;
    
    populateDetector(store, handler);
    populateObjective(store, handler);
    populateObjectiveSettings(store, handler);
}

private void populateDetector(MetadataStore store, ND2Handler handler) {
    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);
    
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
    
    populateChannelDetectorSettings(store, handler, detectorID);
    populateImagingEnvironment(store, handler);
}

private void populateChannelDetectorSettings(MetadataStore store, ND2Handler handler, String detectorID) {
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> speed = handler.getSpeeds();
    
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            if (c < binning.size()) {
                store.setDetectorSettingsBinning(MetadataTools.getBinning(binning.get(c)), i, c);
            }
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

private void populateImagingEnvironment(MetadataStore store, ND2Handler handler) {
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            store.setImagingEnvironmentTemperature(new Temperature(temp, UNITS.CELSIUS), i);
        }
    }
}

private void populateObjective(MetadataStore store, ND2Handler handler) {
    setLensNA(store, handler);
    setObjectiveMagnification(store, handler);
    setObjectiveModel(store, handler);
    setObjectiveImmersion(store, handler);
    setObjectiveCorrection(store, handler);
}

private void setLensNA(MetadataStore store, ND2Handler handler) {
    if (lensNA == null) {
        lensNA = handler.getNumericalAperture();
    }
    if (lensNA != null) {
        store.setObjectiveLensNA(lensNA, 0, 0);
    }
}

private void setObjectiveMagnification(MetadataStore store, ND2Handler handler) {
    if (objectiveMag == null) {
        objectiveMag = handler.getMagnification();
    }
    if (objectiveMag != null) {
        store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);
    }
}

private void setObjectiveModel(MetadataStore store, ND2Handler handler) {
    if (objectiveModel == null) {
        objectiveModel = handler.getObjectiveModel();
    }
    store.setObjectiveModel(objectiveModel, 0, 0);
}

private void setObjectiveImmersion(MetadataStore store, ND2Handler handler) {
    String immersion = handler.getImmersion();
    if (immersion == null) immersion = "Other";
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersion), 0, 0);
}

private void setObjectiveCorrection(MetadataStore store, ND2Handler handler) {
    String correction = handler.getCorrection();
    if (correction == null || correction.length() == 0) correction = "Other";
    store.setObjectiveCorrection(MetadataTools.getCorrection(correction), 0, 0);
}

private void populateObjectiveSettings(MetadataStore store, ND2Handler handler) {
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