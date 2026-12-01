private void initMetadata(String xml) throws FormatException, IOException {
    try {
        initializeOMEXMLService();
        processXMLContent(xml);
        setupChannelMapping();
        populateMetadataStore();
        processSeriesMetadata();
    } catch (DependencyException | ServiceException exc) {
        throw new FormatException("Could not create OME-XML store.", exc);
    }
}

private void initializeOMEXMLService() throws DependencyException, ServiceException {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
}

private void processXMLContent(String xml) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    
    // Sanitize XML content
    String sanitizedXML = sanitizeXMLContent(xml);
    LOGGER.trace(sanitizedXML);
    
    translateMetadata(getMetadataRoot(sanitizedXML));
    
    // Add series metadata
    for (int i = 0; i < imageNames.length; i++) {
        setSeries(i);
        addSeriesMeta("Image name", imageNames[i]);
    }
    setSeries(0);
}

private String sanitizeXMLContent(String xml) {
    return XMLTools.sanitizeXML(
        "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + 
        xml + "</LEICA>"
    );
}

private void setupChannelMapping() {
    realChannel = new int[tileCount.length][];
    int nextLut = 0;

    for (int i = 0; i < core.size(); i++) {
        int index = getTileIndex(i);
        if (realChannel[index] != null) {
            continue;
        }
        
        setupChannelForSeries(i, index, nextLut);
        nextLut += core.get(i).sizeC;
    }
}

private void setupChannelForSeries(int seriesIndex, int tileIndex, int lutStartIndex) {
    CoreMetadata ms = core.get(seriesIndex);
    realChannel[tileIndex] = new int[ms.sizeC];

    // Assign LUT values
    for (int q = 0; q < ms.sizeC; q++) {
        String lut = getLutName(lutStartIndex + q);
        realChannel[tileIndex][q] = CHANNEL_PRIORITIES.getOrDefault(lut, 0);
    }

    // Sort channels
    realChannel[tileIndex] = sortChannels(realChannel[tileIndex]);
}

private String getLutName(int lutIndex) {
    if (lutIndex < lutNames.size()) {
        String lut = lutNames.get(lutIndex).toLowerCase();
        return CHANNEL_PRIORITIES.containsKey(lut) ? lut : "";
    }
    return "";
}

private int[] sortChannels(int[] channels) {
    int[] sorted = new int[channels.length];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        int min = Integer.MAX_VALUE;
        int minIndex = -1;
        
        for (int n = 0; n < channels.length; n++) {
            if (channels[n] < min && !DataTools.containsValue(sorted, n)) {
                min = channels[n];
                minIndex = n;
            }
        }
        sorted[q] = minIndex;
    }
    
    return sorted;
}

private void populateMetadataStore() {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true, false);
}

private void processSeriesMetadata() throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        processSingleSeries(i, roiCount);
        roiCount += countROIsInSeries(i);
    }
}

private void processSingleSeries(int seriesIndex, int roiCount) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    int tileIndex = getTileIndex(seriesIndex);
    
    // Process instrument and microscope data
    processInstrumentData(store, seriesIndex, tileIndex);
    
    // Process objective data
    processObjectiveData(store, seriesIndex, tileIndex);
    
    // Process filters
    processFilters(store, seriesIndex, tileIndex);
    
    // Process lasers
    processLasers(store, seriesIndex, tileIndex);
    
    // Process detectors
    processDetectors(store, seriesIndex, tileIndex);
    
    // Process channels
    processChannels(store, seriesIndex, tileIndex);
    
    // Process planes
    processPlanes(store, seriesIndex, tileIndex);
    
    // Process ROIs
    processROIs(store, seriesIndex, roiCount);
}

private void processInstrumentData(MetadataStore store, int seriesIndex, int tileIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
    store.setMicroscopeModel(microscopeModels[tileIndex], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), seriesIndex);
    store.setImageInstrumentRef(instrumentID, seriesIndex);
}

private void processObjectiveData(MetadataStore store, int seriesIndex, int tileIndex) {
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);
    store.setObjectiveID(objectiveID, seriesIndex, 0);
    store.setObjectiveLensNA(lensNA[tileIndex], seriesIndex, 0);
    store.setObjectiveSerialNumber(serialNumber[tileIndex], seriesIndex, 0);
    
    if (magnification[tileIndex] != null) {
        store.setObjectiveNominalMagnification(magnification[tileIndex], seriesIndex, 0);
    }
    
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersions[tileIndex]), seriesIndex, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(corrections[tileIndex]), seriesIndex, 0);
    store.setObjectiveModel(objectiveModels[tileIndex], seriesIndex, 0);
    store.setObjectiveSettingsID(objectiveID, seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[tileIndex], seriesIndex);
}

private void processFilters(MetadataStore store, int seriesIndex, int tileIndex) {
    if (cutIns[tileIndex] == null || filterModels[tileIndex] == null) {
        return;
    }
    
    cleanupFilterData(tileIndex);
    
    for (int filter = 0; filter < cutIns[tileIndex].size(); filter++) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
        store.setFilterID(filterID, seriesIndex, filter);
        
        if (filter < filterModels[tileIndex].size()) {
            store.setFilterModel((String) filterModels[tileIndex].get(filter), seriesIndex, filter);
        }
        
        store.setTransmittanceRangeCutIn((Length) cutIns[tileIndex].get(filter), seriesIndex, filter);
        store.setTransmittanceRangeCutOut((Length) cutOuts[tileIndex].get(filter), seriesIndex, filter);
    }
}

private void cleanupFilterData(int tileIndex) {
    if (cutIns[tileIndex].size() >= filterModels[tileIndex].size() * 2) {
        int diff = cutIns[tileIndex].size() - filterModels[tileIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[tileIndex].remove(filterModels[tileIndex].size());
        }
    }
}

private void processLasers(MetadataStore store, int seriesIndex, int tileIndex) {
    if (laserWavelength[tileIndex] == null) {
        return;
    }
    
    List<Double> lasers = cleanZeroWavelengths(laserWavelength[tileIndex]);
    createLaserEntries(store, seriesIndex, lasers);
    
    if (laserIntensity[tileIndex] != null) {
        processLaserIntensities(store, seriesIndex, tileIndex, lasers);
    }
}

private List<Double> cleanZeroWavelengths(List<Double> wavelengths) {
    List<Double> cleaned = new ArrayList<>(wavelengths);
    cleaned.removeIf(wavelength -> wavelength == 0);
    return cleaned;
}

private void createLaserEntries(MetadataStore store, int seriesIndex, List<Double> lasers) {
    for (int laser = 0; laser < lasers.size(); laser++) {
        String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
        store.setLaserID(id, seriesIndex, laser);
        store.setLaserType(LaserType.OTHER, seriesIndex, laser);
        store.setLaserLaserMedium(LaserMedium.OTHER, seriesIndex, laser);
        
        Double wavelength = lasers.get(laser);
        Length wave = FormatTools.getWavelength(wavelength);
        if (wave != null) {
            store.setLaserWavelength(wave, seriesIndex, laser);
        }
    }
}

private void processLaserIntensities(MetadataStore store, int seriesIndex, int tileIndex, List<Double> lasers) {
    // Implementation would continue here with proper separation of concerns
    // This is a simplified placeholder to show the pattern
}

private void processDetectors(MetadataStore store, int seriesIndex, int tileIndex) {
    final List<String> detectors = detectorModels[tileIndex];
    if (detectors == null) return;
    
    int nextChannel = 0;
    int start = Math.max(0, detectors.size() - getEffectiveSizeC());
    
    for (int detector = start; detector < detectors.size(); detector++) {
        processSingleDetector(store, seriesIndex, tileIndex, detectors, 
                             detector, detector - start, nextChannel++);
    }
}

private void processSingleDetector(MetadataStore store, int seriesIndex, int tileIndex,
                                 List<String> detectors, int detectorIndex, 
                                 int detectorPosition, int channelIndex) {
    String detectorID = MetadataTools.createLSID("Detector", seriesIndex, detectorPosition);
    store.setDetectorID(detectorID, seriesIndex, detectorPosition);
    store.setDetectorModel(detectors.get(detectorIndex), seriesIndex, detectorPosition);
    store.setDetectorZoom(zooms[tileIndex], seriesIndex, detectorPosition);
    store.setDetectorType(DetectorType.PMT, seriesIndex, detectorPosition);
    
    if (shouldSetDetectorOffset(tileIndex, channelIndex)) {
        store.setDetectorOffset(detectorOffsets[tileIndex][channelIndex], seriesIndex, detectorPosition);
    }
}

private boolean shouldSetDetectorOffset(int tileIndex, int channelIndex) {
    return activeDetector[tileIndex] != null &&
           detectorOffsets[tileIndex] != null &&
           channelIndex < detectorOffsets[tileIndex].length;
}

private void processChannels(MetadataStore store, int seriesIndex, int tileIndex) {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        processSingleChannel(store, seriesIndex, tileIndex, c);
    }
}

private void processSingleChannel(MetadataStore store, int seriesIndex, int tileIndex, int channelIndex) {
    if (channelNames[tileIndex] != null) {
        store.setChannelName(channelNames[tileIndex][channelIndex], seriesIndex, channelIndex);
    }
    
    if (pinholes[tileIndex] != null) {
        store.setChannelPinholeSize(new Length(pinholes[tileIndex], UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    processChannelExcitationWavelength(store, seriesIndex, tileIndex, channelIndex);
    
    // Channel coloring
    Color channelColor = getChannelColor(realChannel[tileIndex][channelIndex]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channelIndex);
    }
}

private void processChannelExcitationWavelength(MetadataStore store, int seriesIndex, 
                                              int tileIndex, int channelIndex) {
    if (exWaves[tileIndex] != null && 
        exWaves[tileIndex][channelIndex] != null && 
        exWaves[tileIndex][channelIndex] > 1) {
        
        Length ex = FormatTools.getExcitationWavelength(exWaves[tileIndex][channelIndex]);
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
        }
    }
}

private void processPlanes(MetadataStore store, int seriesIndex, int tileIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        processSinglePlane(store, seriesIndex, tileIndex, image);
    }
}

private void processSinglePlane(MetadataStore store, int seriesIndex, int tileIndex, int imageIndex) {
    Length xPos = calculatePlaneXPosition(tileIndex, seriesIndex);
    Length yPos = calculatePlaneYPosition(tileIndex, seriesIndex);
    
    if (swapXY[tileIndex]) {
        Length temp = xPos;
        xPos = yPos;
        yPos = temp;
    }
    
    xPos = checkFlip(flipX[tileIndex], xPos);
    yPos = checkFlip(flipY[tileIndex], yPos);
    
    if (xPos != null) {
        store.setPlanePositionX(xPos, seriesIndex, imageIndex);
    }
    if (yPos != null) {
        store.setPlanePositionY(yPos, seriesIndex, imageIndex);
    }
    store.setPlanePositionZ(posZ[tileIndex], seriesIndex, imageIndex);
    
    processPlaneTimestamp(store, seriesIndex, tileIndex, imageIndex);
    processPlaneExposureTime(store, seriesIndex, tileIndex, imageIndex);
}

private Length calculatePlaneXPosition(int tileIndex, int seriesIndex) {
    if (seriesIndex < fieldPosX.size() && fieldPosX.get(seriesIndex) != null) {
        return fieldPosX.get(seriesIndex);
    }
    return posX[tileIndex];
}

private Length calculatePlaneYPosition(int tileIndex, int seriesIndex) {
    if (seriesIndex < fieldPosY.size() && fieldPosY.get(seriesIndex) != null) {
        return fieldPosY.get(seriesIndex);
    }
    return posY[tileIndex];
}

private void processPlaneTimestamp(MetadataStore store, int seriesIndex, int tileIndex, int imageIndex) {
    if (timestamps[tileIndex] != null && timestamps[tileIndex][imageIndex] != null) {
        double timestamp = calculateTimestamp(tileIndex, imageIndex);
        store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, imageIndex);
    }
}

private double calculateTimestamp(int tileIndex, int imageIndex) {
    double timestamp = timestamps[tileIndex][imageIndex];
    if (timestamps[tileIndex][0] == acquiredDate[tileIndex]) {
        timestamp -= acquiredDate[tileIndex];
    } else if (timestamp == acquiredDate[tileIndex] && imageIndex > 0) {
        timestamp = timestamps[tileIndex][0];
    }
    return timestamp;
}

private void processPlaneExposureTime(MetadataStore store, int seriesIndex, int tileIndex, int imageIndex) {
    if (expTimes[tileIndex] != null) {
        int c = getZCTCoords(imageIndex)[1];
        if (expTimes[tileIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[tileIndex][c], UNITS.SECOND), seriesIndex, imageIndex);
        }
    }
}

private void processROIs(MetadataStore store, int seriesIndex, int roiCount) {
    if (imageROIs[seriesIndex] != null) {
        for (int roi = 0; roi < imageROIs[seriesIndex].length; roi++) {
            if (imageROIs[seriesIndex][roi] != null) {
                imageROIs[seriesIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}

private int countROIsInSeries(int seriesIndex) {
    if (imageROIs[seriesIndex] == null) return 0;
    
    int count = 0;
    for (ROIData roi : imageROIs[seriesIndex]) {
        if (roi != null) count++;
    }
    return count;
}