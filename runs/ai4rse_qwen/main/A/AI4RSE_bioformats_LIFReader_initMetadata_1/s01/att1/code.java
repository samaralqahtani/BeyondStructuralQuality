private void initMetadata(String xml) throws FormatException, IOException {
    initializeOMEXMLService();
    MetadataStore store = makeFilterMetadata();
    
    xml = prepareXMLContent(xml);
    LOGGER.trace(xml);
    
    translateMetadata(getMetadataRoot(xml));
    populateImageNames();
    setSeries(0);
    
    setupChannelMapping();
    MetadataTools.populatePixels(store, this, true, false);
    
    populateMetadataForAllSeries(store);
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

private String prepareXMLContent(String xml) {
    return XMLTools.sanitizeXML(
        "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + 
        xml + "</LEICA>"
    );
}

private void populateImageNames() {
    for (int i = 0; i < imageNames.length; i++) {
        setSeries(i);
        addSeriesMeta("Image name", imageNames[i]);
    }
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
        setupChannelLuts(index, ms.sizeC, nextLut);
        nextLut += ms.sizeC;
        
        int[] sorted = createSortedChannelIndices(index, ms.sizeC);
        applyChannelSorting(index, sorted);
    }
}

private void setupChannelLuts(int index, int sizeC, int startLutIndex) {
    for (int q = 0; q < sizeC; q++) {
        String lut = getLutName(startLutIndex + q);
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, 0);
    }
}

private String getLutName(int lutIndex) {
    if (lutIndex < lutNames.size()) {
        String lut = lutNames.get(lutIndex).toLowerCase();
        return CHANNEL_PRIORITIES.containsKey(lut) ? lut : "";
    }
    return "";
}

private int[] createSortedChannelIndices(int index, int sizeC) {
    int[] sorted = new int[sizeC];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        int min = Integer.MAX_VALUE;
        int minIndex = -1;
        for (int n = 0; n < sizeC; n++) {
            if (realChannel[index][n] < min && !DataTools.containsValue(sorted, n)) {
                min = realChannel[index][n];
                minIndex = n;
            }
        }
        sorted[q] = minIndex;
    }
    return sorted;
}

private void applyChannelSorting(int index, int[] sorted) {
    // Sorting logic can be applied here if needed
}

private void populateMetadataForAllSeries(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        populateSeriesMetadata(store, i, roiCount);
        roiCount += countValidRois(i);
    }
}

private void populateSeriesMetadata(MetadataStore store, int seriesIndex, int roiCount) 
        throws FormatException {
    setSeries(seriesIndex);
    int tileIndex = getTileIndex(seriesIndex);
    
    populateInstrumentMetadata(store, seriesIndex, tileIndex);
    populateObjectiveMetadata(store, seriesIndex, tileIndex);
    populateFilterMetadata(store, seriesIndex, tileIndex);
    populateLaserMetadata(store, seriesIndex, tileIndex);
    populateImageMetadata(store, seriesIndex, tileIndex);
    populatePhysicalSizeMetadata(store, seriesIndex, tileIndex);
    populateDetectorMetadata(store, seriesIndex, tileIndex);
    populateChannelMetadata(store, seriesIndex, tileIndex);
    populatePlaneMetadata(store, seriesIndex, tileIndex);
    populateRoiMetadata(store, seriesIndex, roiCount);
}

private void populateInstrumentMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
    store.setMicroscopeModel(microscopeModels[tileIndex], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), seriesIndex);
}

private void populateObjectiveMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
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
}

private void populateFilterMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
    if (cutIns[tileIndex] == null || filterModels[tileIndex] == null) {
        return;
    }
    
    adjustFilterLists(tileIndex);
    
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

private void adjustFilterLists(int tileIndex) {
    if (cutIns[tileIndex].size() >= filterModels[tileIndex].size() * 2) {
        int diff = cutIns[tileIndex].size() - filterModels[tileIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[tileIndex].remove(filterModels[tileIndex].size());
        }
    }
}

private void populateLaserMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
    final List<Double> lasers = laserWavelength[tileIndex];
    if (lasers == null) {
        return;
    }
    
    cleanupZeroWavelengthLasers(lasers);
    populateLaserDefinitions(store, seriesIndex, tileIndex, lasers);
    
    final List<Integer> validIntensities = getValidLaserIntensities(tileIndex, lasers);
    populateLaserChannelSettings(store, seriesIndex, tileIndex, lasers, validIntensities);
}

private void cleanupZeroWavelengthLasers(List<Double> lasers) {
    int laserIndex = 0;
    while (laserIndex < lasers.size()) {
        if (lasers.get(laserIndex) == 0) {
            lasers.remove(laserIndex);
        } else {
            laserIndex++;
        }
    }
}

private void populateLaserDefinitions(MetadataStore store, int seriesIndex, int tileIndex, 
                                      List<Double> lasers) {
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

private List<Integer> getValidLaserIntensities(int tileIndex, List<Double> lasers) {
    final List<Double> laserIntensities = laserIntensity[tileIndex];
    final List<Boolean> active = laserActive[tileIndex];
    final List<Boolean> frap = laserFrap[tileIndex];
    
    Set<Integer> ignoredChannels = new HashSet<>();
    final List<Integer> validIntensities = new ArrayList<>();
    int size = lasers.size();
    int channel = 0;
    Set<Integer> channels = new HashSet<>();

    for (int laser = 0; laser < laserIntensities.size(); laser++) {
        double intensity = laserIntensities.get(laser);
        channel = laser / size;
        if (intensity < 100) {
            validIntensities.add(laser);
            channels.add(channel);
        }
        ignoredChannels.add(channel);
    }
    
    ignoredChannels.removeAll(channels);
    return filterValidIntensities(validIntensities, tileIndex, ignoredChannels, active, frap);
}

private List<Integer> filterValidIntensities(List<Integer> validIntensities, int tileIndex,
                                            Set<Integer> ignoredChannels, List<Boolean> active,
                                            List<Boolean> frap) {
    Set<Integer> toRemove = new HashSet<>();
    int s = validIntensities.size();
    int as = active.size();
    
    for (int j = 0; j < s; j++) {
        if (j < as && !active.get(j)) {
            toRemove.add(validIntensities.get(j));
        }
        
        int jj = j + 1;
        if (jj < s) {
            int v = validIntensities.get(j) / laserWavelength[tileIndex].size();
            int vv = validIntensities.get(jj) / laserWavelength[tileIndex].size();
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
    
    return validIntensities;
}

private void populateLaserChannelSettings(MetadataStore store, int seriesIndex, int tileIndex,
                                         List<Double> lasers, List<Integer> validIntensities) {
    boolean noNames = areChannelNamesEmpty(tileIndex);
    if (!noNames && laserFrap[tileIndex] != null) {
        noNames = !areAllChannelsFrap(tileIndex);
    }
    
    int nextChannel = 0;
    int nextFilter = 0;
    
    for (int k = 0; k < validIntensities.size(); k++, nextChannel++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = laserIntensity[tileIndex].get(laserArrayIndex);
        int laser = laserArrayIndex % lasers.size();
        Double wavelength = lasers.get(laser);
        
        if (wavelength != 0) {
            nextChannel = getNextValidChannel(nextChannel, tileIndex, ignoredChannels, noNames);
            
            if (nextChannel < getEffectiveSizeC()) {
                populateSingleLaserChannelSetting(store, seriesIndex, tileIndex, nextChannel,
                                                laser, intensity, wavelength, nextFilter);
                nextFilter++;
            }
        }
    }
}

private boolean areChannelNamesEmpty(int tileIndex) {
    if (channelNames[tileIndex] == null) {
        return true;
    }
    
    for (String name : channelNames[tileIndex]) {
        if (name != null && !name.equals("")) {
            return false;
        }
    }
    return true;
}

private boolean areAllChannelsFrap(int tileIndex) {
    List<Boolean> frap = laserFrap[tileIndex];
    for (boolean isFrap : frap) {
        if (!isFrap) {
            return false;
        }
    }
    return true;
}

private int getNextValidChannel(int currentChannel, int tileIndex, Set<Integer> ignoredChannels,
                                boolean noNames) {
    int nextChannel = currentChannel;
    
    while (ignoredChannels.contains(nextChannel)) {
        nextChannel++;
    }
    
    while (channelNames != null && nextChannel < getEffectiveSizeC() &&
           channelNames[tileIndex] != null &&
           ((channelNames[tileIndex][nextChannel] == null ||
           channelNames[tileIndex][nextChannel].equals("")) && !noNames)) {
        nextChannel++;
    }
    
    return nextChannel;
}

private void populateSingleLaserChannelSetting(MetadataStore store, int seriesIndex, int tileIndex,
                                             int channelIndex, int laserIndex, double intensity,
                                             Double wavelength, int filterIndex) {
    String id = MetadataTools.createLSID("LightSource", seriesIndex, laserIndex);
    store.setChannelLightSourceSettingsID(id, seriesIndex, channelIndex);
    store.setChannelLightSourceSettingsAttenuation(
        new PercentFraction((float) intensity / 100f), seriesIndex, channelIndex);

    Length ex = FormatTools.getExcitationWavelength(wavelength);
    if (ex != null) {
        store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
    }

    if (wavelength > 0 && cutIns[tileIndex] != null && filterIndex < cutIns[tileIndex].size()) {
        adjustFilterIndex(tileIndex, filterIndex, wavelength);
        if (filterIndex < cutIns[tileIndex].size()) {
            String fid = MetadataTools.createLSID("Filter", seriesIndex, filterIndex);
            store.setLightPathEmissionFilterRef(fid, seriesIndex, channelIndex, 0);
        }
    }
}

private void adjustFilterIndex(int tileIndex, int filterIndex, Double wavelength) {
    Double cutIn = ((Length) cutIns[tileIndex].get(filterIndex))
                   .value(UNITS.NANOMETER).doubleValue();
    while (cutIn - wavelength > 20) {
        filterIndex++;
        if (filterIndex < cutIns[tileIndex].size()) {
            cutIn = ((Length) cutIns[tileIndex].get(filterIndex))
                    .value(UNITS.NANOMETER).doubleValue();
        } else {
            break;
        }
    }
}

private void populateImageMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setImageInstrumentRef(instrumentID, seriesIndex);
    
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);
    store.setObjectiveSettingsID(objectiveID, seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[tileIndex], seriesIndex);

    store.setImageDescription(descriptions[tileIndex], seriesIndex);
    
    if (acquiredDate[tileIndex] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
            (long) (acquiredDate[tileIndex] * 1000), DateTools.COBOL,
            DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    
    store.setImageName(imageNames[tileIndex].trim(), seriesIndex);
}

private void populatePhysicalSizeMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
    Length sizeX = FormatTools.getPhysicalSizeX(physicalSizeXs.get(tileIndex));
    Length sizeY = FormatTools.getPhysicalSizeY(physicalSizeYs.get(tileIndex));
    Length sizeZ = FormatTools.getPhysicalSizeZ(zSteps[tileIndex]);

    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, seriesIndex);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, seriesIndex);
    }
    if (sizeZ != null) {
        store.setPixelsPhysicalSizeZ(sizeZ, seriesIndex);
    }
    
    if (tSteps[tileIndex] != null) {
        store.setPixelsTimeIncrement(new Time(tSteps[tileIndex], UNITS.SECOND), seriesIndex);
    }
}

private void populateDetectorMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
    final List<String> detectors = detectorModels[tileIndex];
    if (detectors == null) {
        return;
    }
    
    int nextChannel = 0;
    int start = Math.max(0, detectors.size() - getEffectiveSizeC());
    
    for (int detector = start; detector < detectors.size(); detector++) {
        populateSingleDetector(store, seriesIndex, tileIndex, detector, start, nextChannel);
        nextChannel++;
    }
}

private void populateSingleDetector(MetadataStore store, int seriesIndex, int tileIndex,
                                   int detectorIndex, int startIndex, int channelIndex) {
    int dIndex = detectorIndex - startIndex;
    String detectorID = MetadataTools.createLSID("Detector", seriesIndex, dIndex);
    store.setDetectorID(detectorID, seriesIndex, dIndex);
    store.setDetectorModel(detectors.get(detectorIndex), seriesIndex, dIndex);
    store.setDetectorZoom(zooms[tileIndex], seriesIndex, dIndex);
    store.setDetectorType(DetectorType.PMT, seriesIndex, dIndex);

    if (activeDetector[tileIndex] != null) {
        int detectorArrayIndex = activeDetector[tileIndex].size() - getEffectiveSizeC() + dIndex;
        if (detectorArrayIndex >= 0 && detectorArrayIndex < activeDetector[tileIndex].size() &&
            activeDetector[tileIndex].get(detectorArrayIndex) &&
            detectorOffsets[tileIndex] != null && channelIndex < detectorOffsets[tileIndex].length) {
            store.setDetectorOffset(detectorOffsets[tileIndex][channelIndex], seriesIndex, dIndex);
        }
    }
}

private void populateChannelMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
    int firstDetector = getFirstDetectorIndex(tileIndex);
    int nextDetector = firstDetector;
    int nextFilter = 0;
    int nextFilterDetector = getNextFilterDetectorIndex(tileIndex);

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        populateSingleChannelMetadata(store, seriesIndex, tileIndex, c, 
                                     nextDetector, firstDetector, nextFilter, nextFilterDetector);
        nextDetector++;
    }
}

private int getFirstDetectorIndex(int tileIndex) {
    List<Boolean> activeDetectors = activeDetector[tileIndex];
    return activeDetectors == null ? 0 : activeDetectors.size() - getEffectiveSizeC();
}

private int getNextFilterDetectorIndex(int tileIndex) {
    List<Boolean> activeDetectors = activeDetector[tileIndex];
    
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[tileIndex].size() &&
        activeDetectors.get(activeDetectors.size() - 1) &&
        activeDetectors.get(activeDetectors.size() - 2)) {
        
        int nextFilterDetector = activeDetectors.size() - cutIns[tileIndex].size();
        if (cutIns[tileIndex].size() > filterModels[tileIndex].size()) {
            nextFilterDetector += filterModels[tileIndex].size();
            return nextFilterDetector;
        }
        return nextFilterDetector;
    }
    return 0;
}

private void populateSingleChannelMetadata(MetadataStore store, int seriesIndex, int tileIndex,
                                          int channelIndex, int nextDetector, int firstDetector,
                                          int nextFilter, int nextFilterDetector) {
    populateDetectorSettings(store, seriesIndex, tileIndex, channelIndex, 
                            nextDetector, firstDetector);
    populateChannelProperties(store, seriesIndex, tileIndex, channelIndex);
    populateChannelColoring(store, seriesIndex, tileIndex, channelIndex);
    populateFilterReferences(store, seriesIndex, tileIndex, channelIndex, 
                           nextFilter, nextFilterDetector, firstDetector);
}

private void populateDetectorSettings(MetadataStore store, int seriesIndex, int tileIndex,
                                     int channelIndex, int nextDetector, int firstDetector) {
    List<Boolean> activeDetectors = activeDetector[tileIndex];
    
    if (activeDetectors != null) {
        while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
               !activeDetectors.get(nextDetector)) {
            nextDetector++;
        }
        
        if (nextDetector < activeDetectors.size() && detectorModels[tileIndex] != null &&
            nextDetector - firstDetector < detectorModels[tileIndex].size()) {
            
            String detectorID = MetadataTools.createLSID("Detector", seriesIndex, 
                                                       nextDetector - firstDetector);
            store.setDetectorSettingsID(detectorID, seriesIndex, channelIndex);
            
            if (detectorOffsets[tileIndex] != null && channelIndex < detectorOffsets[tileIndex].length) {
                store.setDetectorSettingsOffset(detectorOffsets[tileIndex][channelIndex], 
                                               seriesIndex, channelIndex);
            }
            
            if (gains[tileIndex] != null) {
                store.setDetectorSettingsGain(gains[tileIndex][channelIndex], seriesIndex, channelIndex);
            }
        }
    }
}

private void populateChannelProperties(MetadataStore store, int seriesIndex, int tileIndex,
                                      int channelIndex) {
    if (channelNames[tileIndex] != null) {
        store.setChannelName(channelNames[tileIndex][channelIndex], seriesIndex, channelIndex);
    }
    
    if (pinholes[tileIndex] != null) {
        store.setChannelPinholeSize(new Length(pinholes[tileIndex], UNITS.MICROMETER), 
                                   seriesIndex, channelIndex);
    }
    
    if (exWaves[tileIndex] != null && exWaves[tileIndex][channelIndex] != null && 
        exWaves[tileIndex][channelIndex] > 1) {
        Length ex = FormatTools.getExcitationWavelength(exWaves[tileIndex][channelIndex]);
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
        }
    }
}

private void populateChannelColoring(MetadataStore store, int seriesIndex, int tileIndex,
                                    int channelIndex) {
    Color channelColor = getChannelColor(realChannel[tileIndex][channelIndex]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channelIndex);
    }
}

private void populateFilterReferences(MetadataStore store, int seriesIndex, int tileIndex,
                                     int channelIndex, int nextFilter, int nextFilterDetector,
                                     int firstDetector) {
    Color channelColor = getChannelColor(realChannel[tileIndex][channelIndex]);
    
    if (channelColor.getValue() != -1 && nextFilter >= 0) {
        if (nextDetector - firstDetector != getSizeC() &&
            cutIns[tileIndex] != null && nextDetector >= cutIns[tileIndex].size()) {
            
            while (nextFilterDetector < firstDetector) {
                String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
                store.setFilterID(filterID, seriesIndex, nextFilter);
                nextFilterDetector++;
                nextFilter++;
            }
        }
        
        List<Boolean> activeDetectors = activeDetector[tileIndex];
        while (activeDetectors != null && nextFilterDetector < activeDetectors.size() &&
               !activeDetectors.get(nextFilterDetector)) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
            store.setFilterID(filterID, seriesIndex, nextFilter);
            nextFilterDetector++;
            nextFilter++;
        }
        
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        store.setLightPathEmissionFilterRef(filterID, seriesIndex, channelIndex, 0);
    }
}

private void populatePlaneMetadata(MetadataStore store, int seriesIndex, int tileIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        populateSinglePlaneMetadata(store, seriesIndex, tileIndex, image);
    }
}

private void populateSinglePlaneMetadata(MetadataStore store, int seriesIndex, int tileIndex,
                                        int imageIndex) {
    Length xPos = posX[tileIndex];
    Length yPos = posY[tileIndex];
    
    if (tileIndex < fieldPosX.size() && fieldPosX.get(tileIndex) != null) {
        xPos = fieldPosX.get(tileIndex);
    }
    if (tileIndex < fieldPosY.size() && fieldPosY.get(tileIndex) != null) {
        yPos = fieldPosY.get(tileIndex);
    }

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
    
    populatePlaneTimestamps(store, seriesIndex, tileIndex, imageIndex);
    populatePlaneExposureTimes(store, seriesIndex, tileIndex, imageIndex);
}

private void populatePlaneTimestamps(MetadataStore store, int seriesIndex, int tileIndex,
                                    int imageIndex) {
    if (timestamps[tileIndex] != null && timestamps[tileIndex][imageIndex] != null) {
        double timestamp = timestamps[tileIndex][imageIndex];
        if (timestamps[tileIndex][0] == acquiredDate[tileIndex]) {
            timestamp -= acquiredDate[tileIndex];
        } else if (timestamp == acquiredDate[tileIndex] && imageIndex > 0) {
            timestamp = timestamps[tileIndex][0];
        }
        store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, imageIndex);
    }
}

private void populatePlaneExposureTimes(MetadataStore store, int seriesIndex, int tileIndex,
                                       int imageIndex) {
    if (expTimes[tileIndex] != null) {
        int c = getZCTCoords(imageIndex)[1];
        if (expTimes[tileIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[tileIndex][c], UNITS.SECOND), 
                                     seriesIndex, imageIndex);
        }
    }
}

private void populateRoiMetadata(MetadataStore store, int seriesIndex, int roiCount) {
    int tileIndex = getTileIndex(seriesIndex);
    
    if (imageROIs[tileIndex] != null) {
        for (int roi = 0; roi < imageROIs[tileIndex].length; roi++) {
            if (imageROIs[tileIndex][roi] != null) {
                imageROIs[tileIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}

private int countValidRois(int seriesIndex) {
    int tileIndex = getTileIndex(seriesIndex);
    int count = 0;
    
    if (imageROIs[tileIndex] != null) {
        for (LeicaROIStructure roi : imageROIs[tileIndex]) {
            if (roi != null) {
                count++;
            }
        }
    }
    return count;
}