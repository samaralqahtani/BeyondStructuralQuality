private void initMetadata(String xml) throws FormatException, IOException {
    setupOMEXMLService();
    MetadataStore store = makeFilterMetadata();
    
    xml = prepareXMLString(xml);
    LOGGER.trace(xml);
    
    translateMetadata(getMetadataRoot(xml));
    populateImageNamesMetadata(store);
    setupChannelMapping();
    MetadataTools.populatePixels(store, this, true, false);
    
    populatePerSeriesMetadata(store);
}

private void setupOMEXMLService() throws FormatException {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        service.createOMEXMLMetadata();
    }
    catch (DependencyException | ServiceException exc) {
        throw new FormatException("Could not create OME-XML store.", exc);
    }
}

private String prepareXMLString(String xml) {
    return "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + xml + "</LEICA>";
}

private void populateImageNamesMetadata(MetadataStore store) {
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
        setupChannelPrioritiesForIndex(index, nextLut);
        nextLut += core.get(i).sizeC;
    }
}

private void setupChannelPrioritiesForIndex(int index, int startLut) {
    CoreMetadata ms = core.get(getCoreIndexForTile(index));
    realChannel[index] = new int[ms.sizeC];

    for (int q = 0; q < ms.sizeC; q++) {
        String lut = getLutName(startLut + q);
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, 0);
    }

    sortChannelsByPriority(index, ms);
}

private String getLutName(int lutIndex) {
    if (lutIndex < lutNames.size()) {
        return lutNames.get(lutIndex).toLowerCase();
    }
    return "";
}

private int getCoreIndexForTile(int index) {
    for (int i = 0; i < core.size(); i++) {
        if (getTileIndex(i) == index) {
            return i;
        }
    }
    return 0;
}

private void sortChannelsByPriority(int index, CoreMetadata ms) {
    int[] sorted = new int[ms.sizeC];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        sorted[q] = findMinimumUnsortedChannel(index, ms, sorted);
    }
}

private int findMinimumUnsortedChannel(int index, CoreMetadata ms, int[] sorted) {
    int min = Integer.MAX_VALUE;
    int minIndex = -1;
    
    for (int n = 0; n < ms.sizeC; n++) {
        if (realChannel[index][n] < min && !DataTools.containsValue(sorted, n)) {
            min = realChannel[index][n];
            minIndex = n;
        }
    }
    return minIndex;
}

private void populatePerSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        populateInstrumentMetadata(store, i, index);
        populateImageMetadata(store, i, index);
        populatePlaneMetadata(store, i, index);
        roiCount = populateROIMetadata(store, i, index, roiCount);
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
    
    populateFilterMetadata(store, seriesIndex, dataIndex);
    populateLaserMetadata(store, seriesIndex, dataIndex);
}

private void populateFilterMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    if (cutIns[dataIndex] == null || filterModels[dataIndex] == null) {
        return;
    }
    
    adjustCutInsForFilters(dataIndex);
    
    for (int filter = 0; filter < cutIns[dataIndex].size(); filter++) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
        store.setFilterID(filterID, seriesIndex, filter);
        
        if (filter < filterModels[dataIndex].size()) {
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

private void populateLaserMetadata(MetadataStore store, int seriesIndex, int dataIndex) throws FormatException {
    final List<Double> lasers = laserWavelength[dataIndex];
    if (lasers == null) {
        return;
    }
    
    removeZeroWavelengthLasers(lasers);
    createLaserEntries(store, seriesIndex, dataIndex, lasers);
    
    Set<Integer> ignoredChannels = new HashSet<>();
    final List<Integer> validIntensities = new ArrayList<>();
    
    processLaserIntensities(dataIndex, lasers, ignoredChannels, validIntensities);
    removeInvalidEntries(dataIndex, lasers, validIntensities);
    
    boolean noNames = checkIfNoChannelNames(dataIndex);
    applyFRAPFiltering(dataIndex, noNames);
    
    populateValidLaserIntensities(store, seriesIndex, dataIndex, lasers, validIntensities, ignoredChannels, noNames);
}

private void removeZeroWavelengthLasers(List<Double> lasers) {
    Iterator<Double> iterator = lasers.iterator();
    while (iterator.hasNext()) {
        if (iterator.next() == 0) {
            iterator.remove();
        }
    }
}

private void createLaserEntries(MetadataStore store, int seriesIndex, int dataIndex, List<Double> lasers) {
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

private void processLaserIntensities(int dataIndex, List<Double> lasers, 
                                   Set<Integer> ignoredChannels, List<Integer> validIntensities) {
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    final List<Boolean> active = laserActive[dataIndex];
    int size = lasers.size();
    Set<Integer> channels = new HashSet<>();
    
    for (int laser = 0; laser < laserIntensities.size(); laser++) {
        double intensity = laserIntensities.get(laser);
        int channel = laser / size;
        
        if (intensity < 100) {
            validIntensities.add(laser);
            channels.add(channel);
        }
        ignoredChannels.add(channel);
    }
    ignoredChannels.removeAll(channels);
}

private void removeInvalidEntries(int dataIndex, List<Double> lasers, List<Integer> validIntensities) {
    Set<Integer> toRemove = identifyEntriesToRemove(dataIndex, lasers, validIntensities);
    if (!toRemove.isEmpty()) {
        validIntensities.removeAll(toRemove);
    }
}

private Set<Integer> identifyEntriesToRemove(int dataIndex, List<Double> lasers, List<Integer> validIntensities) {
    Set<Integer> toRemove = new HashSet<>();
    final List<Boolean> active = laserActive[dataIndex];
    final List<Boolean> frap = laserFrap[dataIndex];
    int size = validIntensities.size();
    int laserSize = lasers.size();

    for (int j = 0; j < size; j++) {
        if (j < active.size() && !active.get(j)) {
            toRemove.add(validIntensities.get(j));
        }
        int jj = j + 1;
        if (jj < size) {
            int v = validIntensities.get(j) / laserSize;
            int vv = validIntensities.get(jj) / laserSize;
            if (vv == v) {
                toRemove.add(validIntensities.get(j));
                toRemove.add(validIntensities.get(jj));
            }
        }
    }
    return toRemove;
}

private boolean checkIfNoChannelNames(int dataIndex) {
    if (channelNames[dataIndex] == null) {
        return true;
    }
    
    for (String name : channelNames[dataIndex]) {
        if (name != null && !name.equals("")) {
            return false;
        }
    }
    return true;
}

private void applyFRAPFiltering(int dataIndex, boolean noNames) {
    if (!noNames && laserFrap[dataIndex] != null) {
        for (boolean frapValue : laserFrap[dataIndex]) {
            if (!frapValue) {
                return;
            }
        }
    }
}

private void populateValidLaserIntensities(MetadataStore store, int seriesIndex, int dataIndex,
                                          List<Double> lasers, List<Integer> validIntensities,
                                          Set<Integer> ignoredChannels, boolean noNames) {
    int nextChannel = 0;
    int nextFilter = 0;
    
    for (int k = 0; k < validIntensities.size(); k++) {
        nextChannel = processSingleLaserIntensity(store, seriesIndex, dataIndex, lasers, 
                                                 validIntensities.get(k), nextFilter, 
                                                 ignoredChannels, noNames, nextChannel);
        nextChannel++;                                          
    }
}

private int processSingleLaserIntensity(MetadataStore store, int seriesIndex, int dataIndex,
                                       List<Double> lasers, int laserArrayIndex, int nextFilter,
                                       Set<Integer> ignoredChannels, boolean noNames, int nextChannel) {
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    double intensity = laserIntensities.get(laserArrayIndex);
    int laser = laserArrayIndex % lasers.size();
    Double wavelength = lasers.get(laser);
    
    if (wavelength != 0) {
        nextChannel = findNextValidChannel(dataIndex, nextChannel, ignoredChannels, noNames);
        
        if (nextChannel < getEffectiveSizeC()) {
            String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
            store.setChannelLightSourceSettingsID(id, seriesIndex, nextChannel);
            store.setChannelLightSourceSettingsAttenuation(
                new PercentFraction((float) intensity / 100f), seriesIndex, nextChannel);
            
            Length ex = FormatTools.getExcitationWavelength(wavelength);
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, seriesIndex, nextChannel);
            }
            
            processFilterForWavelength(store, seriesIndex, dataIndex, wavelength, nextFilter, nextChannel);
        }
    }
    return nextChannel;
}

private int findNextValidChannel(int dataIndex, int nextChannel, 
                                Set<Integer> ignoredChannels, boolean noNames) {
    while (ignoredChannels.contains(nextChannel)) {
        nextChannel++;
    }
    
    while (channelNames != null && nextChannel < getEffectiveSizeC() &&
           channelNames[dataIndex] != null &&
           ((channelNames[dataIndex][nextChannel] == null ||
           channelNames[dataIndex][nextChannel].equals("")) && !noNames)) {
        nextChannel++;
    }
    
    return nextChannel;
}

private void processFilterForWavelength(MetadataStore store, int seriesIndex, int dataIndex,
                                       Double wavelength, int nextFilter, int channel) {
    if (wavelength <= 0 || cutIns[dataIndex] == null || nextFilter >= cutIns[dataIndex].size()) {
        return;
    }
    
    Double cutIn = ((Length) cutIns[dataIndex].get(nextFilter))
                   .value(UNITS.NANOMETER).doubleValue();
                   
    while (cutIn - wavelength > 20) {
        nextFilter++;
        if (nextFilter < cutIns[dataIndex].size()) {
            cutIn = ((Length) cutIns[dataIndex].get(nextFilter))
                    .value(UNITS.NANOMETER).doubleValue();
        } else {
            break;
        }
    }
    
    if (nextFilter < cutIns[dataIndex].size()) {
        String fid = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        //store.setLightPathEmissionFilterRef(fid, seriesIndex, channel, 0);
    }
}

private void populateImageMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setImageInstrumentRef(instrumentID, seriesIndex);
    
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);
    store.setObjectiveSettingsID(objectiveID, seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[dataIndex], seriesIndex);
    
    store.setImageDescription(descriptions[dataIndex], seriesIndex);
    
    if (acquiredDate[dataIndex] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
            (long) (acquiredDate[dataIndex] * 1000), DateTools.COBOL,
            DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    
    store.setImageName(imageNames[dataIndex].trim(), seriesIndex);
    
    populatePhysicalSizes(store, seriesIndex, dataIndex);
    populateDetectors(store, seriesIndex, dataIndex);
    populateChannels(store, seriesIndex, dataIndex);
}

private void populatePhysicalSizes(MetadataStore store, int seriesIndex, int dataIndex) {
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
        int dIndex = detector - start;
        String detectorID = MetadataTools.createLSID("Detector", seriesIndex, dIndex);
        store.setDetectorID(detectorID, seriesIndex, dIndex);
        store.setDetectorModel(detectors.get(detector), seriesIndex, dIndex);
        store.setDetectorZoom(zooms[dataIndex], seriesIndex, dIndex);
        store.setDetectorType(DetectorType.PMT, seriesIndex, dIndex);
        
        populateDetectorOffsets(store, seriesIndex, dataIndex, nextChannel, dIndex);
    }
}

private void populateDetectorOffsets(MetadataStore store, int seriesIndex, int dataIndex, 
                                    int nextChannel, int dIndex) {
    if (activeDetector[dataIndex] != null) {
        int detectorIndex = activeDetector[dataIndex].size() - getEffectiveSizeC() + dIndex;
        if (detectorIndex >= 0 && detectorIndex < activeDetector[dataIndex].size() &&
            Boolean.TRUE.equals(activeDetector[dataIndex].get(detectorIndex)) &&
            detectorOffsets[dataIndex] != null &&
            nextChannel < detectorOffsets[dataIndex].length) {
            store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
        }
    }
}

private void populateChannels(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    int firstDetector = activeDetectors == null ? 0 :
        activeDetectors.size() - getEffectiveSizeC();
    int nextDetector = firstDetector;
    
    int nextFilter = calculateInitialFilterIndices(dataIndex, activeDetectors);
    
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        nextDetector = findNextActiveDetector(activeDetectors, nextDetector);
        
        if (shouldSetDetectorSettings(activeDetectors, nextDetector, dataIndex)) {
            String detectorID = MetadataTools.createLSID("Detector", seriesIndex, nextDetector - firstDetector);
            store.setDetectorSettingsID(detectorID, seriesIndex, c);
            nextDetector++;
            
            populateDetectorChannelSettings(store, seriesIndex, dataIndex, c);
        }
        
        populateChannelProperties(store, seriesIndex, dataIndex, c);
        populateChannelColoring(store, seriesIndex, dataIndex, c);
        nextFilter = populateChannelFiltering(store, seriesIndex, dataIndex, c, nextFilter);
    }
}

private int calculateInitialFilterIndices(int dataIndex, List<Boolean> activeDetectors) {
    int nextFilter = 0;
    
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        activeDetectors.size() >= 2 &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 1)) &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 2))) {
        
        int nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();
        
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
            nextFilter += filterModels[dataIndex].size();
        }
    }
    return nextFilter;
}

private int findNextActiveDetector(List<Boolean> activeDetectors, int nextDetector) {
    if (activeDetectors != null) {
        while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
               !Boolean.TRUE.equals(activeDetectors.get(nextDetector))) {
            nextDetector++;
        }
    }
    return nextDetector;
}

private boolean shouldSetDetectorSettings(List<Boolean> activeDetectors, int nextDetector, int dataIndex) {
    return activeDetectors != null && 
           nextDetector < activeDetectors.size() && 
           detectorModels[dataIndex] != null &&
           nextDetector - (activeDetectors.size() - getEffectiveSizeC()) < detectorModels[dataIndex].size();
}

private void populateDetectorChannelSettings(MetadataStore store, int seriesIndex, int dataIndex, int channel) {
    if (detectorOffsets[dataIndex] != null && channel < detectorOffsets[dataIndex].length) {
        store.setDetectorSettingsOffset(detectorOffsets[dataIndex][channel], seriesIndex, channel);
    }
    
    if (gains[dataIndex] != null) {
        store.setDetectorSettingsGain(gains[dataIndex][channel], seriesIndex, channel);
    }
}

private void populateChannelProperties(MetadataStore store, int seriesIndex, int dataIndex, int channel) {
    if (channelNames[dataIndex] != null) {
        store.setChannelName(channelNames[dataIndex][channel], seriesIndex, channel);
    }
    
    if (pinholes[dataIndex] != null) {
        store.setChannelPinholeSize(new Length(pinholes[dataIndex], UNITS.MICROMETER), seriesIndex, channel);
    }
    
    if (exWaves[dataIndex] != null && exWaves[dataIndex][channel] != null && exWaves[dataIndex][channel] > 1) {
        Length ex = FormatTools.getExcitationWavelength(exWaves[dataIndex][channel]);
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, seriesIndex, channel);
        }
    }
}

private void populateChannelColoring(MetadataStore store, int seriesIndex, int dataIndex, int channel) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channel]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channel);
    }
}

private int populateChannelFiltering(MetadataStore store, int seriesIndex, int dataIndex, 
                                    int channel, int nextFilter) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channel]);
    if (channelColor.getValue() != -1 && nextFilter >= 0) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        store.setLightPathEmissionFilterRef(filterID, seriesIndex, channel, 0);
        nextFilter++;
    }
    return nextFilter;
}

private void populatePlaneMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        populateSinglePlaneMetadata(store, seriesIndex, dataIndex, image);
    }
}

private void populateSinglePlaneMetadata(MetadataStore store, int seriesIndex, int dataIndex, int image) {
    Length xPos = calculatePlaneXPosition(dataIndex, seriesIndex);
    Length yPos = calculatePlaneYPosition(dataIndex, seriesIndex);
    
    xPos = checkFlip(flipX[dataIndex], xPos);
    yPos = checkFlip(flipY[dataIndex], yPos);
    
    if (xPos != null) {
        store.setPlanePositionX(xPos, seriesIndex, image);
    }
    if (yPos != null) {
        store.setPlanePositionY(yPos, seriesIndex, image);
    }
    store.setPlanePositionZ(posZ[dataIndex], seriesIndex, image);
    
    populatePlaneTimestamps(store, seriesIndex, dataIndex, image);
    populatePlaneExposureTimes(store, seriesIndex, dataIndex, image);
}

private Length calculatePlaneXPosition(int dataIndex, int seriesIndex) {
    Length xPos = posX[dataIndex];
    if (seriesIndex < fieldPosX.size() && fieldPosX.get(seriesIndex) != null) {
        xPos = fieldPosX.get(seriesIndex);
    }
    
    if (swapXY[dataIndex]) {
        Length yPos = posY[dataIndex];
        if (seriesIndex < fieldPosY.size() && fieldPosY.get(seriesIndex) != null) {
            yPos = fieldPosY.get(seriesIndex);
        }
        return yPos;
    }
    return xPos;
}

private Length calculatePlaneYPosition(int dataIndex, int seriesIndex) {
    Length yPos = posY[dataIndex];
    if (seriesIndex < fieldPosY.size() && fieldPosY.get(seriesIndex) != null) {
        yPos = fieldPosY.get(seriesIndex);
    }
    
    if (swapXY[dataIndex]) {
        Length xPos = posX[dataIndex];
        if (seriesIndex < fieldPosX.size() && fieldPosX.get(seriesIndex) != null) {
            xPos = fieldPosX.get(seriesIndex);
        }
        return xPos;
    }
    return yPos;
}

private void populatePlaneTimestamps(MetadataStore store, int seriesIndex, int dataIndex, int image) {
    if (timestamps[dataIndex] != null && timestamps[dataIndex][image] != null) {
        double timestamp = timestamps[dataIndex][image];
        
        if (timestamps[dataIndex][0] == acquiredDate[dataIndex]) {
            timestamp -= acquiredDate[dataIndex];
        } else if (timestamp == acquiredDate[dataIndex] && image > 0) {
            timestamp = timestamps[dataIndex][0];
        }
        
        store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, image);
    }
}

private void populatePlaneExposureTimes(MetadataStore store, int seriesIndex, int dataIndex, int image) {
    if (expTimes[dataIndex] != null) {
        int c = getZCTCoords(image)[1];
        if (c < expTimes[dataIndex].length && expTimes[dataIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[dataIndex][c], UNITS.SECOND), seriesIndex, image);
        }
    }
}

private int populateROIMetadata(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
    return roiCount;
}