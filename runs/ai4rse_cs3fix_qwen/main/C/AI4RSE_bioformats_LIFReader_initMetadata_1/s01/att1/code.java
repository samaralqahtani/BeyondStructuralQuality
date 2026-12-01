private void initMetadata(String xml) throws FormatException, IOException {
    initializeOMEXMLService();
    MetadataStore store = makeFilterMetadata();
    
    xml = wrapAndSanitizeXML(xml);
    LOGGER.trace(xml);
    
    translateMetadata(getMetadataRoot(xml));
    
    populateImageNamesMetadata();
    setSeries(0);
    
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

private String wrapAndSanitizeXML(String xml) {
    xml = "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + xml + "</LEICA>";
    return XMLTools.sanitizeXML(xml);
}

private void populateImageNamesMetadata() {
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
        populateChannelPriorities(index, ms.sizeC, nextLut);
        nextLut += ms.sizeC;
        
        int[] sorted = createSortedChannelIndices(index, ms.sizeC);
        // Use sorted array as needed
    }
}

private void populateChannelPriorities(int index, int sizeC, int startLutIndex) {
    for (int q = 0; q < sizeC; q++) {
        String lut = "";
        if (startLutIndex + q < lutNames.size()) {
            lut = lutNames.get(startLutIndex + q).toLowerCase();
        }
        if (!CHANNEL_PRIORITIES.containsKey(lut)) lut = "";
        realChannel[index][q] = CHANNEL_PRIORITIES.get(lut).intValue();
    }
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

private void populatePerSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        populateInstrumentMetadata(store, i, index);
        populateLasersMetadata(store, i, index);
        populateImageMetadata(store, i, index);
        populatePixelsMetadata(store, i, index);
        populateDetectorsMetadata(store, i, index);
        populateChannelsMetadata(store, i, index);
        populatePlanesMetadata(store, i, index);
        populateROIsMetadata(store, i, index, roiCount);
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

private void populateFiltersMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    if (cutIns[dataIndex] == null || filterModels[dataIndex] == null) {
        return;
    }
    
    if (cutIns[dataIndex].size() >= filterModels[dataIndex].size() * 2) {
        int diff = cutIns[dataIndex].size() - filterModels[dataIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[dataIndex].remove(filterModels[dataIndex].size());
        }
    }
    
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

private void populateLasersMetadata(MetadataStore store, int seriesIndex, int dataIndex) throws FormatException {
    final List<Double> lasers = laserWavelength[dataIndex];
    if (lasers == null) {
        return;
    }
    
    removeZeroWavelengthLasers(lasers);
    
    for (int laser = 0; laser < lasers.size(); laser++) {
        String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
        store.setLaserID(id, seriesIndex, laser);
        store.setLaserType(LaserType.OTHER, seriesIndex, laser);
        store.setLaserLaserMedium(LaserMedium.OTHER, seriesIndex, laser);
        
        Double wavelength = (Double) lasers.get(laser);
        Length wave = FormatTools.getWavelength(wavelength);
        if (wave != null) {
            store.setLaserWavelength(wave, seriesIndex, laser);
        }
    }
    
    processLaserIntensities(store, seriesIndex, dataIndex);
}

private void removeZeroWavelengthLasers(List<Double> lasers) {
    for (int laserIndex = 0; laserIndex < lasers.size(); ) {
        if ((Double) lasers.get(laserIndex) == 0) {
            lasers.remove(laserIndex);
        } else {
            laserIndex++;
        }
    }
}

private void processLaserIntensities(MetadataStore store, int seriesIndex, int dataIndex) throws FormatException {
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    final List<Boolean> active = laserActive[dataIndex];
    final List<Boolean> frap = laserFrap[dataIndex];
    final List<Double> lasers = laserWavelength[dataIndex];
    
    Set<Integer> ignoredChannels = new HashSet<>();
    final List<Integer> validIntensities = new ArrayList<>();
    int size = lasers.size();
    Set<Integer> channels = new HashSet<>();
    
    identifyValidIntensities(laserIntensities, active, size, validIntensities, channels, ignoredChannels);
    
    Set<Integer> toRemove = findInvalidIntensitiesToRemove(validIntensities, size, active);
    if (toRemove.size() > 0) {
        validIntensities.removeAll(toRemove);
    }
    
    boolean noNames = checkIfNoChannelNames(dataIndex, frap);
    
    applyLaserIntensitiesToChannels(store, seriesIndex, dataIndex, validIntensities, 
                                   laserIntensities, lasers, size, noNames, ignoredChannels);
}

private void identifyValidIntensities(List<Double> laserIntensities, List<Boolean> active, 
                                    int size, List<Integer> validIntensities, 
                                    Set<Integer> channels, Set<Integer> ignoredChannels) {
    for (int laser = 0; laser < laserIntensities.size(); laser++) {
        double intensity = (Double) laserIntensities.get(laser);
        int channel = laser / size;
        if (intensity < 100) {
            validIntensities.add(laser);
            channels.add(channel);
        }
        ignoredChannels.add(channel);
    }
    ignoredChannels.removeAll(channels);
}

private Set<Integer> findInvalidIntensitiesToRemove(List<Integer> validIntensities, int size, List<Boolean> active) {
    Set<Integer> toRemove = new HashSet<>();
    int s = validIntensities.size();
    int as = active.size();
    
    for (int j = 0; j < s; j++) {
        if (j < as && !(Boolean) active.get(j)) {
            toRemove.add(validIntensities.get(j));
        }
        int jj = j + 1;
        if (jj < s) {
            int v = validIntensities.get(j) / size;
            int vv = validIntensities.get(jj) / size;
            if (vv == v) {
                toRemove.add(validIntensities.get(j));
                toRemove.add(validIntensities.get(jj));
                // ignoredChannels.add(j); - would need to track this separately
            }
        }
    }
    return toRemove;
}

private boolean checkIfNoChannelNames(int dataIndex, List<Boolean> frap) {
    boolean noNames = true;
    if (channelNames[dataIndex] != null) {
        for (String name : channelNames[dataIndex]) {
            if (name != null && !name.equals("")) {
                noNames = false;
                break;
            }
        }
    }
    if (!noNames && frap != null) {
        for (int k = 0; k < frap.size(); k++) {
            if (!frap.get(k)) {
                noNames = true;
                break;
            }
        }
    }
    return noNames;
}

private void applyLaserIntensitiesToChannels(MetadataStore store, int seriesIndex, int dataIndex,
                                            List<Integer> validIntensities, List<Double> laserIntensities,
                                            List<Double> lasers, int size, boolean noNames,
                                            Set<Integer> ignoredChannels) throws FormatException {
    int nextChannel = 0;
    int nextFilter = 0;
    
    for (int k = 0; k < validIntensities.size(); k++, nextChannel++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = (Double) laserIntensities.get(laserArrayIndex);
        int laser = laserArrayIndex % lasers.size();
        Double wavelength = (Double) lasers.get(laser);
        
        if (wavelength != 0) {
            nextChannel = findNextValidChannel(nextChannel, ignoredChannels, dataIndex, noNames);
            
            if (nextChannel < getEffectiveSizeC()) {
                applyLaserSettingsToChannel(store, seriesIndex, dataIndex, laser, intensity, wavelength, nextChannel);
                
                if (wavelength > 0) {
                    applyFilterSettings(store, seriesIndex, dataIndex, nextFilter, wavelength);
                    nextFilter++;
                }
            }
        }
    }
}

private int findNextValidChannel(int nextChannel, Set<Integer> ignoredChannels, int dataIndex, boolean noNames) {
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

private void applyLaserSettingsToChannel(MetadataStore store, int seriesIndex, int dataIndex,
                                        int laser, double intensity, Double wavelength, int channel) {
    String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
    store.setChannelLightSourceSettingsID(id, seriesIndex, channel);
    store.setChannelLightSourceSettingsAttenuation(
        new PercentFraction((float) intensity / 100f), seriesIndex, channel);
    
    Length ex = FormatTools.getExcitationWavelength(wavelength);
    if (ex != null) {
        store.setChannelExcitationWavelength(ex, seriesIndex, channel);
    }
}

private void applyFilterSettings(MetadataStore store, int seriesIndex, int dataIndex, 
                               int nextFilter, Double wavelength) throws FormatException {
    if (cutIns[dataIndex] == null || nextFilter >= cutIns[dataIndex].size()) {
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
        //store.setLightPathEmissionFilterRef(fid, seriesIndex, nextChannel, 0);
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
}

private void populatePixelsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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

private void populateDetectorsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<String> detectors = detectorModels[dataIndex];
    if (detectors == null) {
        return;
    }
    
    int nextChannel = 0;
    int start = detectors.size() - getEffectiveSizeC();
    if (start < 0) {
        start = 0;
    }
    
    for (int detector = start; detector < detectors.size(); detector++) {
        int dIndex = detector - start;
        String detectorID = MetadataTools.createLSID("Detector", seriesIndex, dIndex);
        store.setDetectorID(detectorID, seriesIndex, dIndex);
        store.setDetectorModel((String) detectors.get(detector), seriesIndex, dIndex);
        store.setDetectorZoom(zooms[dataIndex], seriesIndex, dIndex);
        store.setDetectorType(DetectorType.PMT, seriesIndex, dIndex);
        
        if (activeDetector[dataIndex] != null) {
            int detectorIndex = activeDetector[dataIndex].size() - getEffectiveSizeC() + dIndex;
            if (detectorIndex >= 0 &&
                detectorIndex < activeDetector[dataIndex].size() &&
                (Boolean) activeDetector[dataIndex].get(detectorIndex) &&
                detectorOffsets[dataIndex] != null &&
                nextChannel < detectorOffsets[dataIndex].length) {
                store.setDetectorOffset(
                    detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
            }
        }
    }
}

private void populateChannelsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    int firstDetector = activeDetectors == null ? 0 :
        activeDetectors.size() - getEffectiveSizeC();
    int nextDetector = firstDetector;
    
    int nextFilter = calculateInitialFilterIndex(dataIndex, activeDetectors);
    int nextFilterDetector = calculateInitialFilterDetectorIndex(dataIndex, activeDetectors);
    
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        processChannelDetectorSettings(store, seriesIndex, dataIndex, c, 
                                      activeDetectors, firstDetector, nextDetector);
        nextDetector = updateNextDetector(activeDetectors, nextDetector);
        
        populateChannelProperties(store, seriesIndex, dataIndex, c);
        
        Color channelColor = getChannelColor(realChannel[dataIndex][c]);
        if (!isRGB()) {
            store.setChannelColor(channelColor, seriesIndex, c);
        }
        
        if (channelColor.getValue() != -1 && nextFilter >= 0) {
            nextFilter = processChannelFilterReferences(store, seriesIndex, dataIndex, c, 
                                                       activeDetectors, firstDetector, 
                                                       nextFilterDetector, nextFilter);
            nextFilterDetector++;
        }
    }
}

private int calculateInitialFilterIndex(int dataIndex, List<Boolean> activeDetectors) {
    int nextFilter = 0;
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        (Boolean) activeDetectors.get(activeDetectors.size() - 1) &&
        (Boolean) activeDetectors.get(activeDetectors.size() - 2)) {
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilter += filterModels[dataIndex].size();
        }
    }
    return nextFilter;
}

private int calculateInitialFilterDetectorIndex(int dataIndex, List<Boolean> activeDetectors) {
    int nextFilterDetector = 0;
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        (Boolean) activeDetectors.get(activeDetectors.size() - 1) &&
        (Boolean) activeDetectors.get(activeDetectors.size() - 2)) {
        nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
        }
    }
    return nextFilterDetector;
}

private void processChannelDetectorSettings(MetadataStore store, int seriesIndex, int dataIndex,
                                          int channelIndex, List<Boolean> activeDetectors,
                                          int firstDetector, int nextDetector) {
    if (activeDetectors != null) {
        while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
               !(Boolean) activeDetectors.get(nextDetector)) {
            nextDetector++;
        }
        
        if (nextDetector < activeDetectors.size() && 
            detectorModels[dataIndex] != null &&
            nextDetector - firstDetector < detectorModels[dataIndex].size()) {
            String detectorID = MetadataTools.createLSID(
                "Detector", seriesIndex, nextDetector - firstDetector);
            store.setDetectorSettingsID(detectorID, seriesIndex, channelIndex);
            
            if (detectorOffsets[dataIndex] != null &&
                channelIndex < detectorOffsets[dataIndex].length) {
                store.setDetectorSettingsOffset(detectorOffsets[dataIndex][channelIndex], seriesIndex, channelIndex);
            }
            
            if (gains[dataIndex] != null) {
                store.setDetectorSettingsGain(gains[dataIndex][channelIndex], seriesIndex, channelIndex);
            }
        }
    }
}

private int updateNextDetector(List<Boolean> activeDetectors, int nextDetector) {
    if (activeDetectors != null) {
        nextDetector++;
    }
    return nextDetector;
}

private void populateChannelProperties(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex) {
    if (channelNames[dataIndex] != null) {
        store.setChannelName(channelNames[dataIndex][channelIndex], seriesIndex, channelIndex);
    }
    if (pinholes[dataIndex] != null) {
        store.setChannelPinholeSize(new Length(pinholes[dataIndex], UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    if (exWaves[dataIndex] != null) {
        if (exWaves[dataIndex][channelIndex] != null && exWaves[dataIndex][channelIndex] > 1) {
            Length ex = FormatTools.getExcitationWavelength(exWaves[dataIndex][channelIndex]);
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
            }
        }
    }
}

private int processChannelFilterReferences(MetadataStore store, int seriesIndex, int dataIndex,
                                         int channelIndex, List<Boolean> activeDetectors,
                                         int firstDetector, int nextFilterDetector, int nextFilter) {
    if (nextDetector - firstDetector != getSizeC() &&
        cutIns[dataIndex] != null && nextDetector >= cutIns[dataIndex].size()) {
        while (nextFilterDetector < firstDetector) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
            store.setFilterID(filterID, seriesIndex, nextFilter);
            nextFilterDetector++;
            nextFilter++;
        }
    }
    
    while (activeDetectors != null &&
           nextFilterDetector < activeDetectors.size() &&
           !(Boolean) activeDetectors.get(nextFilterDetector)) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        nextFilterDetector++;
        nextFilter++;
    }
    
    String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
    store.setFilterID(filterID, seriesIndex, nextFilter);
    store.setLightPathEmissionFilterRef(filterID, seriesIndex, channelIndex, 0);
    
    return nextFilter;
}

private void populatePlanesMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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
        
        populatePlaneTimestamps(store, seriesIndex, dataIndex, image);
        populatePlaneExposureTimes(store, seriesIndex, dataIndex, image);
    }
}

private void populatePlaneTimestamps(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    if (timestamps[dataIndex] != null) {
        if (timestamps[dataIndex][imageIndex] != null) {
            double timestamp = timestamps[dataIndex][imageIndex];
            if (timestamps[dataIndex][0] == acquiredDate[dataIndex]) {
                timestamp -= acquiredDate[dataIndex];
            } else if (timestamp == acquiredDate[dataIndex] && imageIndex > 0) {
                timestamp = timestamps[dataIndex][0];
            }
            store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, imageIndex);
        }
    }
}

private void populatePlaneExposureTimes(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    if (expTimes[dataIndex] != null) {
        int c = getZCTCoords(imageIndex)[1];
        if (expTimes[dataIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[dataIndex][c], UNITS.SECOND), seriesIndex, imageIndex);
        }
    }
}

private void populateROIsMetadata(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}