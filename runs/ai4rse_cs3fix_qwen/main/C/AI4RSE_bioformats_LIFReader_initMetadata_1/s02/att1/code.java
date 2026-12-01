private void initMetadata(String xml) throws FormatException, IOException {
    initializeOMEXMLService();
    MetadataStore store = makeFilterMetadata();

    processXMLContent(xml);
    populateImageNamesMetadata();
    setupChannelMapping();
    
    MetadataTools.populatePixels(store, this, true, false);
    
    populatePerSeriesMetadata(store);
}

private void initializeOMEXMLService() throws FormatException {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        service.createOMEXMLMetadata();
    }
    catch (DependencyException | ServiceException exc) {
        throw new FormatException("Could not create OME-XML store.", exc);
    }
}

private void processXMLContent(String xml) throws FormatException, IOException {
    xml = buildValidXML(xml);
    LOGGER.trace(xml);
    translateMetadata(getMetadataRoot(xml));
}

private String buildValidXML(String xml) {
    return "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + 
           xml + "</LEICA>";
}

private void populateImageNamesMetadata() {
    for (int i = 0; i < imageNames.length; i++) {
        setSeries(i);
        addSeriesMeta("Image name", imageNames[i]);
    }
    setSeries(0);
}

private void setupChannelMapping() {
    realChannel = new int[tileCount.length][];
    int nextLut = 0;

    for (int i = 0; i < core.size(); i++) {
        int index = getTileIndex(i);
        if (realChannel[index] != null) {
            continue;
        }
        
        CoreMetadata ms = core.get(i);
        realChannel[index] = new int[ms.sizeC];
        populateChannelPriorities(index, nextLut);
        sortChannelsByPriority(index, ms);
    }
}

private void populateChannelPriorities(int index, int nextLut) {
    for (int q = 0; q < core.get(0).sizeC; q++) {
        String lut = getNextLutName(nextLut++);
        realChannel[index][q] = getChannelPriority(lut);
    }
}

private String getNextLutName(int lutIndex) {
    return lutIndex < lutNames.size() ? lutNames.get(lutIndex).toLowerCase() : "";
}

private int getChannelPriority(String lut) {
    return CHANNEL_PRIORITIES.containsKey(lut) ? CHANNEL_PRIORITIES.get(lut) : 0;
}

private void sortChannelsByPriority(int index, CoreMetadata ms) {
    int[] sorted = new int[ms.sizeC];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        int min = Integer.MAX_VALUE;
        int minIndex = -1;
        for (int n = 0; n < ms.sizeC; n++) {
            if (realChannel[index][n] < min && !DataTools.containsValue(sorted, n)) {
                min = realChannel[index][n];
                minIndex = n;
            }
        }
        sorted[q] = minIndex;
    }
}

private void populatePerSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        populateInstrumentMetadata(store, i, index);
        populateLasersAndFilters(store, i, index);
        populateImageMetadata(store, i, index);
        populateDetectors(store, i, index);
        populateChannels(store, i, index);
        populatePlanes(store, i, index);
        populateROIs(store, i, index, roiCount);
    }
}

private void populateInstrumentMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
    
    store.setMicroscopeModel(microscopeModels[dataIndex], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), seriesIndex);
    
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);
    store.setObjectiveID(objectiveID, seriesIndex, 0);
    store.setObjectiveLensNA(lensNA[dataIndex], seriesIndex, 0);
    store.setObjectiveSerialNumber(serialNumber[dataIndex], seriesIndex, 0);
    
    if (magnification[dataIndex] != null) {
        store.setObjectiveNominalMagnification(magnification[dataIndex], seriesIndex, 0);
    }
    
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersions[dataIndex]), seriesIndex, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(corrections[dataIndex]), seriesIndex, 0);
    store.setObjectiveModel(objectiveModels[dataIndex], seriesIndex, 0);
}

private void populateLasersAndFilters(MetadataStore store, int seriesIndex, int dataIndex) {
    if (cutIns[dataIndex] == null || filterModels[dataIndex] == null) {
        return;
    }
    
    adjustCutInsForFilters(dataIndex);
    
    for (int filter = 0; filter < cutIns[dataIndex].size(); filter++) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
        store.setFilterID(filterID, seriesIndex, filter);
        
        if (filterModels[dataIndex] != null && filter < filterModels[dataIndex].size()) {
            store.setFilterModel((String) filterModels[dataIndex].get(filter), seriesIndex, filter);
        }
        
        store.setTransmittanceRangeCutIn((Length) cutIns[dataIndex].get(filter), seriesIndex, filter);
        store.setTransmittanceRangeCutOut((Length) cutOuts[dataIndex].get(filter), seriesIndex, filter);
    }
}

private void adjustCutInsForFilters(int dataIndex) {
    if (cutIns[dataIndex].size() >= filterModels[dataIndex].size() * 2) {
        int diff = cutIns[dataIndex].size() - filterModels[dataIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[dataIndex].remove(filterModels[dataIndex].size());
        }
    }
}

private void populateImageMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    store.setImageInstrumentRef(MetadataTools.createLSID("Instrument", seriesIndex), seriesIndex);
    store.setObjectiveSettingsID(MetadataTools.createLSID("Objective", seriesIndex, 0), seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[dataIndex], seriesIndex);
    
    store.setImageDescription(descriptions[dataIndex], seriesIndex);
    
    if (acquiredDate[dataIndex] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
            (long) (acquiredDate[dataIndex] * 1000), DateTools.COBOL,
            DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    
    store.setImageName(imageNames[dataIndex].trim(), seriesIndex);
    
    setPhysicalSizes(store, seriesIndex, dataIndex);
    setTimeIncrement(store, seriesIndex, dataIndex);
}

private void setPhysicalSizes(MetadataStore store, int seriesIndex, int dataIndex) {
    Length sizeX = FormatTools.getPhysicalSizeX(physicalSizeXs.get(dataIndex));
    Length sizeY = FormatTools.getPhysicalSizeY(physicalSizeYs.get(dataIndex));
    Length sizeZ = FormatTools.getPhysicalSizeZ(zSteps[dataIndex]);
    
    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, seriesIndex);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, seriesIndex);
    }
    if (sizeZ != null) {
        store.setPixelsPhysicalSizeZ(sizeZ, seriesIndex);
    }
}

private void setTimeIncrement(MetadataStore store, int seriesIndex, int dataIndex) {
    if (tSteps[dataIndex] != null) {
        store.setPixelsTimeIncrement(new Time(tSteps[dataIndex], UNITS.SECOND), seriesIndex);
    }
}

private void populateDetectors(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<String> detectors = detectorModels[dataIndex];
    if (detectors == null) {
        return;
    }
    
    int nextChannel = 0;
    int start = Math.max(0, detectors.size() - getEffectiveSizeC());
    
    for (int detector = start; detector < detectors.size(); detector++) {
        populateSingleDetector(store, seriesIndex, dataIndex, detectors, nextChannel, start, detector);
    }
}

private void populateSingleDetector(MetadataStore store, int seriesIndex, int dataIndex, 
                                   List<String> detectors, int nextChannel, int start, int detector) {
    int dIndex = detector - start;
    String detectorID = MetadataTools.createLSID("Detector", seriesIndex, dIndex);
    store.setDetectorID(detectorID, seriesIndex, dIndex);
    store.setDetectorModel((String) detectors.get(detector), seriesIndex, dIndex);
    store.setDetectorZoom(zooms[dataIndex], seriesIndex, dIndex);
    store.setDetectorType(DetectorType.PMT, seriesIndex, dIndex);
    
    if (shouldSetDetectorOffset(dataIndex, nextChannel, dIndex)) {
        store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
    }
}

private boolean shouldSetDetectorOffset(int dataIndex, int nextChannel, int dIndex) {
    return activeDetector[dataIndex] != null &&
           getDetectorIndex(dataIndex) >= 0 &&
           getDetectorIndex(dataIndex) < activeDetector[dataIndex].size() &&
           (Boolean) activeDetector[dataIndex].get(getDetectorIndex(dataIndex)) &&
           detectorOffsets[dataIndex] != null &&
           nextChannel < detectorOffsets[dataIndex].length;
}

private int getDetectorIndex(int dataIndex) {
    return activeDetector[dataIndex].size() - getEffectiveSizeC() + dIndex;
}

private void populateChannels(MetadataStore store, int seriesIndex, int dataIndex) {
    LaserConfiguration laserConfig = new LaserConfiguration(dataIndex);
    
    int nextFilter = calculateNextFilterIndex(dataIndex);
    int nextFilterDetector = calculateNextFilterDetectorIndex(dataIndex, nextFilter);
    
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        populateSingleChannel(store, seriesIndex, dataIndex, c, 
                             laserConfig, nextFilter, nextFilterDetector);
    }
}

private int calculateNextFilterIndex(int dataIndex) {
    return 0;
}

private int calculateNextFilterDetectorIndex(int dataIndex, int nextFilter) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        (Boolean) activeDetectors.get(activeDetectors.size() - 1) &&
        (Boolean) activeDetectors.get(activeDetectors.size() - 2)) {
        
        int nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();
        
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
            return nextFilterDetector + filterModels[dataIndex].size();
        }
        return nextFilterDetector;
    }
    return 0;
}

private void populateSingleChannel(MetadataStore store, int seriesIndex, int dataIndex, 
                                  int channelIndex, LaserConfiguration laserConfig,
                                  int nextFilter, int nextFilterDetector) {
    // Set detector settings
    if (laserConfig.activeDetectors != null) {
        // Implementation would go here
    }
    
    // Set channel properties
    if (channelNames[dataIndex] != null) {
        store.setChannelName(channelNames[dataIndex][channelIndex], seriesIndex, channelIndex);
    }
    
    if (pinholes[dataIndex] != null) {
        store.setChannelPinholeSize(new Length(pinholes[dataIndex], UNITS.MICROMETER), 
                                   seriesIndex, channelIndex);
    }
    
    setChannelExcitationWavelength(store, seriesIndex, dataIndex, channelIndex);
    
    // Set channel color
    Color channelColor = getChannelColor(realChannel[dataIndex][channelIndex]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channelIndex);
    }
    
    // Set emission filter reference
    if (channelColor.getValue() != -1 && nextFilter >= 0) {
        setEmissionFilterReference(store, seriesIndex, channelIndex, nextFilter);
    }
}

private void setChannelExcitationWavelength(MetadataStore store, int seriesIndex, 
                                          int dataIndex, int channelIndex) {
    if (exWaves[dataIndex] != null && 
        exWaves[dataIndex][channelIndex] != null && 
        exWaves[dataIndex][channelIndex] > 1) {
        
        Length ex = FormatTools.getExcitationWavelength(exWaves[dataIndex][channelIndex]);
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
        }
    }
}

private void setEmissionFilterReference(MetadataStore store, int seriesIndex, 
                                       int channelIndex, int nextFilter) {
    String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
    store.setFilterID(filterID, seriesIndex, nextFilter);
    store.setLightPathEmissionFilterRef(filterID, seriesIndex, channelIndex, 0);
}

private void populatePlanes(MetadataStore store, int seriesIndex, int dataIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        populateSinglePlane(store, seriesIndex, dataIndex, image);
    }
}

private void populateSinglePlane(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    Length xPos = calculateXPosition(dataIndex);
    Length yPos = calculateYPosition(dataIndex);
    
    if (swapXY[dataIndex]) {
        Length temp = xPos;
        xPos = yPos;
        yPos = temp;
    }
    
    xPos = checkFlip(flipX[dataIndex], xPos);
    yPos = checkFlip(flipY[dataIndex], yPos);
    
    store.setPlanePositionX(xPos, seriesIndex, imageIndex);
    store.setPlanePositionY(yPos, seriesIndex, imageIndex);
    store.setPlanePositionZ(posZ[dataIndex], seriesIndex, imageIndex);
    
    setPlaneTimestamp(store, seriesIndex, dataIndex, imageIndex);
    setPlaneExposureTime(store, seriesIndex, dataIndex, imageIndex);
}

private Length calculateXPosition(int dataIndex) {
    if (dataIndex < fieldPosX.size() && fieldPosX.get(dataIndex) != null) {
        return fieldPosX.get(dataIndex);
    }
    return posX[dataIndex];
}

private Length calculateYPosition(int dataIndex) {
    if (dataIndex < fieldPosY.size() && fieldPosY.get(dataIndex) != null) {
        return fieldPosY.get(dataIndex);
    }
    return posY[dataIndex];
}

private void setPlaneTimestamp(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    if (timestamps[dataIndex] != null && timestamps[dataIndex][imageIndex] != null) {
        double timestamp = timestamps[dataIndex][imageIndex];
        
        if (timestamps[dataIndex][0] == acquiredDate[dataIndex]) {
            timestamp -= acquiredDate[dataIndex];
        } else if (timestamp == acquiredDate[dataIndex] && imageIndex > 0) {
            timestamp = timestamps[dataIndex][0];
        }
        
        store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, imageIndex);
    }
}

private void setPlaneExposureTime(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    if (expTimes[dataIndex] != null) {
        int channel = getZCTCoords(imageIndex)[1];
        if (expTimes[dataIndex][channel] != null) {
            store.setPlaneExposureTime(new Time(expTimes[dataIndex][channel], UNITS.SECOND), 
                                      seriesIndex, imageIndex);
        }
    }
}

private void populateROIs(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}

// Helper class to encapsulate laser configuration logic
private static class LaserConfiguration {
    final List<Double> lasers;
    final List<Double> laserIntensities;
    final List<Boolean> active;
    final List<Boolean> frap;
    final List<Boolean> activeDetectors;
    
    LaserConfiguration(int dataIndex) {
        this.lasers = laserWavelength[dataIndex];
        this.laserIntensities = laserIntensity[dataIndex];
        this.active = laserActive[dataIndex];
        this.frap = laserFrap[dataIndex];
        this.activeDetectors = activeDetector[dataIndex];
    }
}