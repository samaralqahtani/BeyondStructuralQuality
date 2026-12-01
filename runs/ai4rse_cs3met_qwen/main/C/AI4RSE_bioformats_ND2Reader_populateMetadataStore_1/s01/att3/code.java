private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    populateImageNames(store, handler);
    
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        return;
    }

    populateInstrumentAndChannels(store, handler);
    populatePhysicalSizes(store, handler);
    populatePlaneData(store, handler);
    populateDetectorSettings(store, handler);
    populateObjectiveSettings(store, handler);
    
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

private void populateInstrumentAndChannels(MetadataStore store, ND2Handler handler) throws FormatException {
    colors = new int[getEffectiveSizeC()];
    ArrayList<String> channelNames = getChannelNames(handler);
    
    if (channelNames != null) {
        populateChannelColors(channelNames);
    }

    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);

    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageInstrumentRef(instrumentID, i);
        setChannelColors(store, i);
    }
}

private ArrayList<String> getChannelNames(ND2Handler handler) {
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

private void populateChannelColors(ArrayList<String> channelNames) {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        if (c < channelNames.size()) {
            String channelName = channelNames.get(c);
            Integer channelColor = channelColors.get(channelName);
            colors[c] = channelColor == null ? 0 : channelColor.intValue();
        }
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
        double sizeX = handler.getPixelSizeX();
        double sizeY = handler.getPixelSizeY();
        double sizeZ = handler.getPixelSizeZ();

        setPhysicalSizeX(store, i, sizeX);
        setPhysicalSizeY(store, i, sizeX, sizeY);
        setPhysicalSizeZ(store, i, sizeZ);
    }
}

private void setPhysicalSizeX(MetadataStore store, int seriesIndex, double sizeX) throws FormatException {
    if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(trueSizeX), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeX(sizeX);
        if (size != null) {
            store.setPixelsPhysicalSizeX(size, seriesIndex);
        }
    }
}

private void setPhysicalSizeY(MetadataStore store, int seriesIndex, double sizeX, double sizeY) throws FormatException {
    if (trueSizeY > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeY), seriesIndex);
    } else if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(trueSizeX), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeY(sizeY);
        if (size == null) {
            size = FormatTools.getPhysicalSizeY(sizeX);
        }
        if (size != null) {
            store.setPixelsPhysicalSizeY(size, seriesIndex);
        }
    }
}

private void setPhysicalSizeZ(MetadataStore store, int seriesIndex, double sizeZ) throws FormatException {
    if (trueSizeZ != null && trueSizeZ > 0) {
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(trueSizeZ), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeZ(sizeZ);
        if (size != null) {
            store.setPixelsPhysicalSizeZ(size, seriesIndex);
        }
    }
}

private void populatePlaneData(MetadataStore store, ND2Handler handler) throws FormatException {
    processExposureTimes(handler);
    populateTimestamps(store);
    populateStagePositions(store, handler);
}

private void processExposureTimes(ND2Handler handler) {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    
    if (handler != null && handler.getExposureTimes().size() > 0) {
        processXmlExposureTimes(handler);
    }
}

private void processXmlExposureTimes(ND2Handler handler) {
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

private void populateTimestamps(MetadataStore store) throws FormatException {
    if (tsT.size() == 0) return;
    
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        for (int n = 0; n < getImageCount(); n++) {
            int[] coords = getZCTCoords(n);
            int stampIndex = calculateTimestampIndex(coords, i, zcPlanes, n);
            
            if (stampIndex < tsT.size()) {
                double stamp = tsT.get(stampIndex).doubleValue();
                store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), i, n);
            }
            
            setExposureTime(store, i, n, coords);
        }
    }
}

private int calculateTimestampIndex(int[] coords, int seriesIndex, int zcPlanes, int planeIndex) {
    int stampIndex = coords[0];
    if (!split || getSeriesCount() == 1) {
        stampIndex = getIndex(coords[0], !split ? coords[1] : 0, 0);
    }
    stampIndex += (coords[2] * getSeriesCount() + seriesIndex) * zcPlanes;
    
    if (tsT.size() == getImageCount()) {
        stampIndex = planeIndex;
    } else if (tsT.size() == getSizeZ()) {
        stampIndex = coords[0];
    } else if (tsT.size() == getSizeZ() * getSizeT()) {
        stampIndex = planeIndex / getEffectiveSizeC();
    }
    
    return stampIndex;
}

private void setExposureTime(MetadataStore store, int seriesIndex, int planeIndex, int[] coords) throws FormatException {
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

private void populateStagePositions(MetadataStore store, ND2Handler handler) throws FormatException {
    initializePositionLists(handler);
    
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    String pos = "for position";
    
    for (int i = 0; i < getSeriesCount(); i++) {
        for (int n = 0; n < getImageCount(); n++) {
            int[] coords = getZCTCoords(n);
            int index = coords[0];
            index += (coords[2] * getSeriesCount() + i) * zcPlanes;
            
            setPositionCoordinates(store, i, n, index, pos);
        }
    }
}

private void initializePositionLists(ND2Handler handler) {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }
}

private void setPositionCoordinates(MetadataStore store, int seriesIndex, int planeIndex, int index, String posLabel) throws FormatException {
    if (posX != null) {
        if (index >= posX.size()) index = seriesIndex;
        if (index < posX.size()) {
            String key = "X position ";
            store.setPlanePositionX(posX.get(index), seriesIndex, planeIndex);
            addSeriesMetaList(key, posX.get(index));
            addGlobalMetaList(key + posLabel, posX.get(index));
        }
    }
    
    if (posY != null && index < posY.size()) {
        String key = "Y position ";
        store.setPlanePositionY(posY.get(index), seriesIndex, planeIndex);
        addSeriesMetaList(key, posY.get(index));
        addGlobalMetaList(key + posLabel, posY.get(index));
    }
    
    if (posZ != null && index < posZ.size()) {
        store.setPlanePositionZ(posZ.get(index), seriesIndex, planeIndex);
        String key = "Z position " + posLabel + ", plane";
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
    
    populateChannelMetadata(store, handler, detectorID);
    populateImagingEnvironment(store, handler);
    
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateChannelMetadata(MetadataStore store, ND2Handler handler, String detectorID) throws FormatException {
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
            int index = c;
            setChannelProperties(store, handler, i, c, index, modality, emWave, exWave);
            setDetectorSettings(store, i, c, index, binning, gain, speed, detectorID);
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

private void setChannelProperties(MetadataStore store, ND2Handler handler, int seriesIndex, int channelIndex, 
                                 int index, ArrayList<String> modality, ArrayList<Double> emWave, ArrayList<Double> exWave) 
                                 throws FormatException {
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    ArrayList<String> channelNames = handler.getChannelNames();
    if (index < channelNames.size()) {
        String channelName = channelNames.get(index);
        store.setChannelName(channelName, seriesIndex, channelIndex);
    } else if (channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
    
    if (index < modality.size()) {
        store.setChannelAcquisitionMode(MetadataTools.getAcquisitionMode(modality.get(index)), seriesIndex, channelIndex);
    }
    
    setEmissionWavelength(store, seriesIndex, channelIndex, index, emWave);
    setExcitationWavelength(store, seriesIndex, channelIndex, index, exWave);
}

private void setEmissionWavelength(MetadataStore store, int seriesIndex, int channelIndex, int index, ArrayList<Double> emWave) 
                                  throws FormatException {
    if (index < emWave.size() || index < textEmissionWavelengths.size()) {
        Double value = index < emWave.size() ? emWave.get(index) : textEmissionWavelengths.get(index);
        Length emission = FormatTools.getEmissionWavelength(value);
        if (emission != null) {
            store.setChannelEmissionWavelength(emission, seriesIndex, channelIndex);
        }
    } else if (emWave.size() > 0 || textEmissionWavelengths.size() > 0) {
        store.setChannelColor(new Color(255, 255, 255, 255), seriesIndex, channelIndex);
    }
}

private void setExcitationWavelength(MetadataStore store, int seriesIndex, int channelIndex, int index, ArrayList<Double> exWave) 
                                     throws FormatException {
    if (index < exWave.size()) {
        Length excitation = FormatTools.getExcitationWavelength(exWave.get(index));
        if (excitation != null) {
            store.setChannelExcitationWavelength(excitation, seriesIndex, channelIndex);
        }
    }
}

private void setDetectorSettings(MetadataStore store, int seriesIndex, int channelIndex, int index,
                                ArrayList<String> binning, ArrayList<Double> gain, ArrayList<Double> speed, String detectorID) 
                                throws FormatException {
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

private void populateImagingEnvironment(MetadataStore store, ND2Handler handler) throws FormatException {
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            store.setImagingEnvironmentTemperature(new Temperature(temp, UNITS.CELSIUS), i);
        }
    }
}

private void populateObjectiveSettings(MetadataStore store, ND2Handler handler) throws FormatException {
    if (handler == null) return;
    
    setObjectiveProperties(handler);
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);
    
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setObjectiveSettingsID(objectiveID, i);
        if (refractiveIndex != null) {
            store.setObjectiveSettingsRefractiveIndex(refractiveIndex, i);
        }
    }
}

private void setObjectiveProperties(ND2Handler handler) {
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