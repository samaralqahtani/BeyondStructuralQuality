private void initMetadata(String xml) throws FormatException, IOException {
    setupOMEXMLService();
    MetadataStore store = makeFilterMetadata();
    
    xml = prepareXMLContent(xml);
    LOGGER.trace(xml);
    
    translateMetadata(getMetadataRoot(xml));
    populateImageNamesMetadata(store);
    setupChannelMapping();
    MetadataTools.populatePixels(store, this, true, false);
    
    processSeriesMetadata(store);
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

private String prepareXMLContent(String xml) {
    return "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + 
           xml + "</LEICA>";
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
        
        setupChannelPriorityMapping(index, nextLut);
        nextLut += core.get(i).sizeC;
    }
}

private void setupChannelPriorityMapping(int index, int startLutIndex) {
    CoreMetadata ms = core.get(getCoreIndexForTile(index));
    realChannel[index] = new int[ms.sizeC];

    for (int q = 0; q < ms.sizeC; q++) {
        String lut = getLUTName(startLutIndex + q);
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, 0);
    }

    realChannel[index] = createSortedChannelIndices(realChannel[index], ms.sizeC);
}

private String getLUTName(int lutIndex) {
    if (lutIndex < lutNames.size()) {
        return lutNames.get(lutIndex).toLowerCase();
    }
    return "";
}

private int[] createSortedChannelIndices(int[] priorities, int size) {
    int[] sorted = new int[size];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        sorted[q] = findMinimumUnassignedIndex(priorities, sorted, q);
    }
    
    return sorted;
}

private int findMinimumUnassignedIndex(int[] priorities, int[] sorted, int currentIndex) {
    int min = Integer.MAX_VALUE;
    int minIndex = -1;
    
    for (int n = 0; n < priorities.length; n++) {
        if (priorities[n] < min && !DataTools.containsValue(sorted, n)) {
            min = priorities[n];
            minIndex = n;
        }
    }
    
    return minIndex;
}

private int getCoreIndexForTile(int tileIndex) {
    for (int i = 0; i < core.size(); i++) {
        if (getTileIndex(i) == tileIndex) {
            return i;
        }
    }
    return 0;
}

private void processSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        processInstrumentMetadata(store, i, index);
        processImageMetadata(store, i, index);
        processPlaneMetadata(store, i, index);
        processROIMetadata(store, i, index, roiCount);
        
        roiCount += countValidROIs(index);
    }
}

private void processInstrumentMetadata(MetadataStore store, int seriesIndex, int dataIndex) 
        throws FormatException {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
    
    store.setMicroscopeModel(microscopeModels[dataIndex], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), seriesIndex);
    
    processObjectiveMetadata(store, seriesIndex, dataIndex);
    processFilterMetadata(store, seriesIndex, dataIndex);
    processLaserMetadata(store, seriesIndex, dataIndex);
    processDetectorMetadata(store, seriesIndex, dataIndex);
    
    store.setImageInstrumentRef(instrumentID, seriesIndex);
}

private void processObjectiveMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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
    
    store.setObjectiveSettingsID(objectiveID, seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[dataIndex], seriesIndex);
}

private void processFilterMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    if (cutIns[dataIndex] == null || filterModels[dataIndex] == null) {
        return;
    }
    
    adjustFilterLists(dataIndex);
    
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

private void adjustFilterLists(int dataIndex) {
    if (cutIns[dataIndex].size() >= filterModels[dataIndex].size() * 2) {
        int diff = cutIns[dataIndex].size() - filterModels[dataIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[dataIndex].remove(filterModels[dataIndex].size());
        }
    }
}

private void processLaserMetadata(MetadataStore store, int seriesIndex, int dataIndex) 
        throws FormatException {
    final List<Double> lasers = laserWavelength[dataIndex];
    if (lasers == null) {
        return;
    }
    
    removeZeroWavelengthLasers(lasers);
    setupLaserDefinitions(store, seriesIndex, dataIndex, lasers);
    
    Set<Integer> ignoredChannels = new HashSet<>();
    final List<Integer> validIntensities = new ArrayList<>();
    
    identifyValidLaserIntensities(dataIndex, lasers, ignoredChannels, validIntensities);
    filterInvalidIntensities(dataIndex, validIntensities, ignoredChannels);
    
    boolean noNames = checkIfNoChannelNames(dataIndex);
    applyChannelNamesFilter(dataIndex, noNames);
    
    processValidLaserIntensities(store, seriesIndex, dataIndex, lasers, validIntensities, ignoredChannels, noNames);
}

private void removeZeroWavelengthLasers(List<Double> lasers) {
    int laserIndex = 0;
    while (laserIndex < lasers.size()) {
        if (lasers.get(laserIndex) == 0) {
            lasers.remove(laserIndex);
        } else {
            laserIndex++;
        }
    }
}

private void setupLaserDefinitions(MetadataStore store, int seriesIndex, int dataIndex, List<Double> lasers) {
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

private void identifyValidLaserIntensities(int dataIndex, List<Double> lasers, 
        Set<Integer> ignoredChannels, List<Integer> validIntensities) {
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    final List<Boolean> active = laserActive[dataIndex];
    Set<Integer> channels = new HashSet<>();
    int size = lasers.size();
    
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

private void filterInvalidIntensities(int dataIndex, List<Integer> validIntensities, Set<Integer> ignoredChannels) {
    final List<Boolean> frap = laserFrap[dataIndex];
    int s = validIntensities.size();
    int as = laserActive[dataIndex].size();
    Set<Integer> toRemove = new HashSet<>();
    
    for (int j = 0; j < s; j++) {
        if (j < as && !laserActive[dataIndex].get(j)) {
            toRemove.add(validIntensities.get(j));
        }
        
        int jj = j + 1;
        if (jj < s) {
            int size = laserWavelength[dataIndex].size();
            int v = validIntensities.get(j) / size;
            int vv = validIntensities.get(jj) / size;
            
            if (vv == v) {
                toRemove.add(validIntensities.get(j));
                toRemove.add(validIntensities.get(jj));
                ignoredChannels.add(j);
            }
        }
    }
    
    if (toRemove.size() > 0) {
        validIntensities.removeAll(toRemove);
    }
}

private boolean checkIfNoChannelNames(int dataIndex) {
    boolean noNames = true;
    if (channelNames[dataIndex] != null) {
        for (String name : channelNames[dataIndex]) {
            if (name != null && !name.equals("")) {
                noNames = false;
                break;
            }
        }
    }
    return noNames;
}

private void applyChannelNamesFilter(int dataIndex, boolean noNames) {
    if (!noNames && laserFrap[dataIndex] != null) {
        for (boolean frapValue : laserFrap[dataIndex]) {
            if (!frapValue) {
                noNames = true;
                break;
            }
        }
    }
}

private void processValidLaserIntensities(MetadataStore store, int seriesIndex, int dataIndex, 
        List<Double> lasers, List<Integer> validIntensities, Set<Integer> ignoredChannels, boolean noNames) {
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    int nextChannel = 0;
    int nextFilter = 0;
    
    for (int k = 0; k < validIntensities.size(); k++, nextChannel++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = laserIntensities.get(laserArrayIndex);
        int laser = laserArrayIndex % lasers.size();
        Double wavelength = lasers.get(laser);
        
        if (wavelength != 0) {
            nextChannel = findNextValidChannel(nextChannel, dataIndex, ignoredChannels, noNames);
            
            if (nextChannel < getEffectiveSizeC()) {
                processLaserChannel(store, seriesIndex, dataIndex, laser, intensity, wavelength, nextChannel, nextFilter);
                nextFilter++;
            }
        }
    }
}

private int findNextValidChannel(int nextChannel, int dataIndex, Set<Integer> ignoredChannels, boolean noNames) {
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

private void processLaserChannel(MetadataStore store, int seriesIndex, int dataIndex, int laser, 
        double intensity, Double wavelength, int channel, int filterIndex) {
    String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
    store.setChannelLightSourceSettingsID(id, seriesIndex, channel);
    store.setChannelLightSourceSettingsAttenuation(
        new PercentFraction((float) intensity / 100f), seriesIndex, channel);

    Length ex = FormatTools.getExcitationWavelength(wavelength);
    if (ex != null) {
        store.setChannelExcitationWavelength(ex, seriesIndex, channel);
    }

    if (wavelength > 0 && cutIns[dataIndex] != null && filterIndex < cutIns[dataIndex].size()) {
        adjustFilterToWavelength(dataIndex, wavelength, filterIndex);
        if (filterIndex < cutIns[dataIndex].size()) {
            String fid = MetadataTools.createLSID("Filter", seriesIndex, filterIndex);
            //store.setLightPathEmissionFilterRef(fid, seriesIndex, channel, 0);
        }
    }
}

private void adjustFilterToWavelength(int dataIndex, Double wavelength, int filterIndex) {
    if (filterIndex < cutIns[dataIndex].size()) {
        Double cutIn = ((Length) cutIns[dataIndex].get(filterIndex)).value(UNITS.NANOMETER).doubleValue();
        while (cutIn - wavelength > 20) {
            filterIndex++;
            if (filterIndex < cutIns[dataIndex].size()) {
                cutIn = ((Length) cutIns[dataIndex].get(filterIndex)).value(UNITS.NANOMETER).doubleValue();
            } else {
                break;
            }
        }
    }
}

private void processDetectorMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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

        if (activeDetector[dataIndex] != null) {
            int detectorIndex = activeDetector[dataIndex].size() - getEffectiveSizeC() + dIndex;
            if (isValidDetectorOffset(dataIndex, detectorIndex, nextChannel)) {
                store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
            }
        }
    }
}

private boolean isValidDetectorOffset(int dataIndex, int detectorIndex, int channelIndex) {
    return detectorIndex >= 0 && 
           detectorIndex < activeDetector[dataIndex].size() &&
           Boolean.TRUE.equals(activeDetector[dataIndex].get(detectorIndex)) &&
           detectorOffsets[dataIndex] != null &&
           channelIndex < detectorOffsets[dataIndex].length;
}

private void processImageMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    store.setImageDescription(descriptions[dataIndex], seriesIndex);
    
    if (acquiredDate[dataIndex] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
            (long) (acquiredDate[dataIndex] * 1000), DateTools.COBOL,
            DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    
    store.setImageName(imageNames[dataIndex].trim(), seriesIndex);
    
    setPhysicalSizes(store, seriesIndex, dataIndex);
    setChannelProperties(store, seriesIndex, dataIndex);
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
    if (tSteps[dataIndex] != null) {
        store.setPixelsTimeIncrement(new Time(tSteps[dataIndex], UNITS.SECOND), seriesIndex);
    }
}

private void setChannelProperties(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    int firstDetector = activeDetectors == null ? 0 :
        activeDetectors.size() - getEffectiveSizeC();
    int nextDetector = firstDetector;
    
    int nextFilter = calculateInitialFilterIndex(dataIndex);
    int nextFilterDetector = calculateInitialFilterDetectorIndex(dataIndex, activeDetectors);

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        nextDetector = findNextActiveDetector(activeDetectors, nextDetector);
        
        if (isValidDetectorReference(activeDetectors, nextDetector, dataIndex)) {
            String detectorID = MetadataTools.createLSID("Detector", seriesIndex, nextDetector - firstDetector);
            store.setDetectorSettingsID(detectorID, seriesIndex, c);
            nextDetector++;

            if (detectorOffsets[dataIndex] != null && c < detectorOffsets[dataIndex].length) {
                store.setDetectorSettingsOffset(detectorOffsets[dataIndex][c], seriesIndex, c);
            }

            if (gains[dataIndex] != null) {
                store.setDetectorSettingsGain(gains[dataIndex][c], seriesIndex, c);
            }
        }

        setChannelSpecificProperties(store, seriesIndex, dataIndex, c);
        setChannelColoring(store, seriesIndex, dataIndex, c);
        processFilterReferences(store, seriesIndex, dataIndex, c, nextFilter, nextFilterDetector, firstDetector);
    }
}

private int calculateInitialFilterIndex(int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 1)) &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 2))) {
        
        int nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();
        
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
            return filterModels[dataIndex].size();
        }
    }
    
    return 0;
}

private int calculateInitialFilterDetectorIndex(int dataIndex, List<Boolean> activeDetectors) {
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 1)) &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 2))) {
        
        int nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();
        
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            return nextFilterDetector + filterModels[dataIndex].size();
        }
        return nextFilterDetector;
    }
    
    return 0;
}

private int findNextActiveDetector(List<Boolean> activeDetectors, int currentDetector) {
    if (activeDetectors != null) {
        while (currentDetector >= 0 && currentDetector < activeDetectors.size() &&
               !Boolean.TRUE.equals(activeDetectors.get(currentDetector))) {
            currentDetector++;
        }
    }
    return currentDetector;
}

private boolean isValidDetectorReference(List<Boolean> activeDetectors, int nextDetector, int dataIndex) {
    return activeDetectors != null && 
           nextDetector < activeDetectors.size() && 
           detectorModels[dataIndex] != null &&
           nextDetector - (activeDetectors.size() - getEffectiveSizeC()) < detectorModels[dataIndex].size();
}

private void setChannelSpecificProperties(MetadataStore store, int seriesIndex, int dataIndex, int channel) {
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

private void setChannelColoring(MetadataStore store, int seriesIndex, int dataIndex, int channel) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channel]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channel);
    }
}

private void processFilterReferences(MetadataStore store, int seriesIndex, int dataIndex, int channel, 
        int nextFilter, int nextFilterDetector, int firstDetector) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channel]);
    
    if (channelColor.getValue() != -1 && nextFilter >= 0) {
        nextFilter = processFilterChain(store, seriesIndex, dataIndex, nextFilter, nextFilterDetector, firstDetector);
        
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        store.setLightPathEmissionFilterRef(filterID, seriesIndex, channel, 0);
    }
}

private int processFilterChain(MetadataStore store, int seriesIndex, int dataIndex, int nextFilter, 
        int nextFilterDetector, int firstDetector) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    
    if (nextFilterDetector < firstDetector) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        nextFilterDetector++;
        nextFilter++;
    }
    
    while (activeDetectors != null &&
           nextFilterDetector < activeDetectors.size() &&
           !Boolean.TRUE.equals(activeDetectors.get(nextFilterDetector))) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        nextFilterDetector++;
        nextFilter++;
    }
    
    return nextFilter;
}

private void processPlaneMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        Length xPos = posX[dataIndex];
        Length yPos = posY[dataIndex];
        
        if (seriesIndex < fieldPosX.size() && fieldPosX.get(seriesIndex) != null) {
            xPos = fieldPosX.get(seriesIndex);
        }
        if (seriesIndex < fieldPosY.size() && fieldPosY.get(seriesIndex) != null) {
            yPos = fieldPosY.get(seriesIndex);
        }

        if (swapXY[dataIndex]) {
            Length temp = xPos;
            xPos = yPos;
            yPos = temp;
        }

        xPos = checkFlip(flipX[dataIndex], xPos);
        yPos = checkFlip(flipY[dataIndex], yPos);

        if (xPos != null) {
            store.setPlanePositionX(xPos, seriesIndex, image);
        }
        if (yPos != null) {
            store.setPlanePositionY(yPos, seriesIndex, image);
        }
        store.setPlanePositionZ(posZ[dataIndex], seriesIndex, image);
        
        processTimestamps(store, seriesIndex, dataIndex, image);
        processExposureTimes(store, seriesIndex, dataIndex, image);
    }
}

private void processTimestamps(MetadataStore store, int seriesIndex, int dataIndex, int image) {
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

private void processExposureTimes(MetadataStore store, int seriesIndex, int dataIndex, int image) {
    if (expTimes[dataIndex] != null) {
        int c = getZCTCoords(image)[1];
        if (c < expTimes[dataIndex].length && expTimes[dataIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[dataIndex][c], UNITS.SECOND), seriesIndex, image);
        }
    }
}

private void processROIMetadata(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}

private int countValidROIs(int dataIndex) {
    if (imageROIs[dataIndex] == null) {
        return 0;
    }
    
    int count = 0;
    for (ROI roi : imageROIs[dataIndex]) {
        if (roi != null) {
            count++;
        }
    }
    return count;
}