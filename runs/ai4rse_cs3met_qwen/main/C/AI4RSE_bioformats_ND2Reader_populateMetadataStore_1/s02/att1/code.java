private void populateMetadataStore(ND2Handler handler) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    populateImageNames(handler, store);
    
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        return;
    }

    populateInstrumentAndChannels(handler, store);
    populateDimensions(handler, store);
    populatePlaneTimingAndPositions(handler, store);
    populateDetectorSettings(handler, store);
    populateObjectiveSettings(handler, store);
    
    setSeries(0);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
        handler.populateROIs(store);
    }
}

private void populateImageNames(ND2Handler handler, MetadataStore store) throws FormatException {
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

private void populateInstrumentAndChannels(ND2Handler handler, MetadataStore store) throws FormatException {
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

private void populateDimensions(ND2Handler handler, MetadataStore store) {
    if (handler == null) return;
    
    for (int i = 0; i < getSeriesCount(); i++) {
        setPhysicalSizeX(store, handler, i);
        setPhysicalSizeY(store, handler, i);
        setPhysicalSizeZ(store, handler, i);
    }
}

private void setPhysicalSizeX(MetadataStore store, ND2Handler handler, int seriesIndex) {
    double sizeX = handler.getPixelSizeX();
    if (trueSizeX > 0) {
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(trueSizeX), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeX(sizeX);
        if (size != null) {
            store.setPixelsPhysicalSizeX(size, seriesIndex);
        }
    }
}

private void setPhysicalSizeY(MetadataStore store, ND2Handler handler, int seriesIndex) {
    double sizeX = handler.getPixelSizeX();
    double sizeY = handler.getPixelSizeY();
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

private void setPhysicalSizeZ(MetadataStore store, ND2Handler handler, int seriesIndex) {
    double sizeZ = handler.getPixelSizeZ();
    if (trueSizeZ != null && trueSizeZ > 0) {
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(trueSizeZ), seriesIndex);
    } else {
        Length size = FormatTools.getPhysicalSizeZ(sizeZ);
        if (size != null) {
            store.setPixelsPhysicalSizeZ(size, seriesIndex);
        }
    }
}

private void populatePlaneTimingAndPositions(ND2Handler handler, MetadataStore store) {
    processExposureTimes(handler);
    
    int zcPlanes = getImageCount() / ((split ? getSizeC() : 1) * getSizeT());
    for (int i = 0; i < getSeriesCount(); i++) {
        populatePlaneTiming(store, i, zcPlanes);
        populateStagePositions(handler, store, i, zcPlanes);
    }
}

private void processExposureTimes(ND2Handler handler) {
    for (Double time : exposureTime) {
        addGlobalMetaList("Exposure time (text)", time);
    }
    
    if (handler != null && handler.getExposureTimes().size() > 0) {
        addExposureTimeMetadata(handler);
        selectBestExposureTimes(handler);
    }
}

private void addExposureTimeMetadata(ND2Handler handler) {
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

private void populatePlaneTiming(MetadataStore store, int seriesIndex, int zcPlanes) {
    if (tsT.size() <= 0) return;
    
    setSeries(seriesIndex);
    for (int n = 0; n < getImageCount(); n++) {
        int[] coords = getZCTCoords(n);
        int stampIndex = calculateStampIndex(coords, seriesIndex, zcPlanes, n);
        
        if (stampIndex < tsT.size()) {
            double stamp = tsT.get(stampIndex).doubleValue();
            store.setPlaneDeltaT(new Time(stamp, UNITS.SECOND), seriesIndex, n);
        }

        setPlaneExposureTime(store, seriesIndex, n, coords);
    }
}

private int calculateStampIndex(int[] coords, int seriesIndex, int zcPlanes, int planeIndex) {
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

private void setPlaneExposureTime(MetadataStore store, int seriesIndex, int planeIndex, int[] coords) {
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

private void populateStagePositions(ND2Handler handler, MetadataStore store, int seriesIndex, int zcPlanes) {
    updatePositionLists(handler);
    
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

private void updatePositionLists(ND2Handler handler) {
    if (handler != null) {
        if (posX == null) posX = handler.getXPositions();
        if (posY == null) posY = handler.getYPositions();
        if (posZ == null) posZ = handler.getZPositions();
    }
}

private void setPositionCoordinate(MetadataStore store, int seriesIndex, int planeIndex, int coordIndex,
                                   ArrayList<Length> positions, String key, String pos) {
    if (positions != null && coordIndex < positions.size()) {
        store.setPlanePositionX(positions.get(coordIndex), seriesIndex, planeIndex);
        addSeriesMetaList(key, positions.get(coordIndex));
        addGlobalMetaList(key + pos, positions.get(coordIndex));
    }
}

private void populateDetectorSettings(ND2Handler handler, MetadataStore store) throws FormatException {
    if (handler == null) {
        setSeries(0);
        return;
    }

    String detectorID = MetadataTools.createLSID("Detector", 0, 0);
    store.setDetectorID(detectorID, 0, 0);
    store.setDetectorModel(handler.getCameraModel(), 0, 0);
    store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

    populateChannelMetadata(handler, store, detectorID);
    populateImagingEnvironment(handler, store);
    populateDetectorVoltage(handler, store);
}

private void populateChannelMetadata(ND2Handler handler, MetadataStore store, String detectorID) 
        throws FormatException {
    ArrayList<String> modality = handler.getModalities();
    ArrayList<String> binning = handler.getBinnings();
    ArrayList<Double> speed = handler.getSpeeds();
    ArrayList<Double> gain = handler.getGains();
    ArrayList<Double> temperature = handler.getTemperatures();
    ArrayList<Double> exWave = handler.getExcitationWavelengths();
    ArrayList<Double> emWave = handler.getEmissionWavelengths();
    ArrayList<Integer> power = handler.getPowers();
    ArrayList<Hashtable<String, String>> rois = handler.getROIs();
    ArrayList<String> channelNames = getChannelNames(handler);

    if (backupHandler != null) {
        if (emWave.size() == 0) {
            emWave = backupHandler.getEmissionWavelengths();
        }
        if (exWave.size() == 0) {
            exWave = backupHandler.getExcitationWavelengths();
        }
    }

    for (int i = 0; i < getSeriesCount(); i++) {
        for (int c = 0; c < getEffectiveSizeC(); c++) {
            int index = c;
            setChannelProperties(store, handler, i, c, index, channelNames, modality, 
                                emWave, exWave, binning, gain, speed);
            store.setDetectorSettingsID(detectorID, i, c);
        }
    }
}

private void setChannelProperties(MetadataStore store, ND2Handler handler, int seriesIndex, int channelIndex,
                                 int index, ArrayList<String> channelNames, ArrayList<String> modality,
                                 ArrayList<Double> emWave, ArrayList<Double> exWave, ArrayList<String> binning,
                                 ArrayList<Double> gain, ArrayList<Double> speed) throws FormatException {
    Double pinholeSize = handler.getPinholeSize();
    if (pinholeSize != null) {
        store.setChannelPinholeSize(new Length(pinholeSize, UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    if (index < channelNames.size()) {
        String channelName = channelNames.get(index);
        store.setChannelName(channelName, seriesIndex, channelIndex);
    } else if (channelNames.size() >= getEffectiveSizeC()) {
        store.setChannelName(channelNames.get(channelIndex), seriesIndex, channelIndex);
    }
    
    if (index < modality.size()) {
        store.setChannelAcquisitionMode(
            MetadataTools.getAcquisitionMode(modality.get(index)), seriesIndex, channelIndex);
    }
    
    setChannelWavelengths(store, seriesIndex, channelIndex, index, emWave, exWave);
    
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
}

private void setChannelWavelengths(MetadataStore store, int seriesIndex, int channelIndex, int index,
                                  ArrayList<Double> emWave, ArrayList<Double> exWave) throws FormatException {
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

private void populateImagingEnvironment(ND2Handler handler, MetadataStore store) {
    ArrayList<Double> temperature = handler.getTemperatures();
    for (int i = 0; i < getSeriesCount(); i++) {
        if (i * getSizeC() < temperature.size()) {
            Double temp = temperature.get(i * getSizeC());
            store.setImagingEnvironmentTemperature(
                    new Temperature(temp, UNITS.CELSIUS), i);
        }
    }
}

private void populateDetectorVoltage(ND2Handler handler, MetadataStore store) {
    Double voltage = handler.getVoltage();
    if (voltage != null) {
        store.setDetectorSettingsVoltage(
                new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
    }
}

private void populateObjectiveSettings(ND2Handler handler, MetadataStore store) throws FormatException {
    if (handler == null) return;
    
    updateObjectiveProperties(handler);
    
    if (lensNA == null) {
        lensNA = handler.getNumericalAperture();
    }
    if (objectiveMag == null) {
        objectiveMag = handler.getMagnification();
    }
    if (objectiveModel == null) {
        objectiveModel = handler.getObjectiveModel();
    }
    
    String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
    store.setObjectiveID(objectiveID, 0, 0);
    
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

private void updateObjectiveProperties(ND2Handler handler) {
    // Properties are updated lazily - this method ensures initialization
}