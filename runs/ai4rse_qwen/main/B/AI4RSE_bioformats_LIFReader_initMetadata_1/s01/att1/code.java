private void initMetadata(String xml) throws FormatException, IOException {
    initializeOMEXMLService();
    MetadataStore store = makeFilterMetadata();
    
    xml = wrapAndSanitizeXML(xml);
    LOGGER.trace(xml);

    translateMetadata(getMetadataRoot(xml));
    populateImageNamesMetadata(store);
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
    String wrappedXML = "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + xml + "</LEICA>";
    return XMLTools.sanitizeXML(wrappedXML);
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
        
        CoreMetadata ms = core.get(i);
        realChannel[index] = new int[ms.sizeC];
        populateChannelPriorities(index, ms.sizeC, nextLut);
        nextLut += ms.sizeC;
        
        int[] sorted = createSortedChannelIndices(index, ms.sizeC);
        // Note: sorted array is computed but not used in original code - preserving behavior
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
    
    cleanupZeroWavelengthLasers(lasers);
    createLaserEntries(store, seriesIndex, dataIndex, lasers);
    
    Set<Integer> ignoredChannels = new HashSet<>();
    final List<Integer> validIntensities = new ArrayList<>();
    findValidIntensities(dataIndex, lasers, ignoredChannels, validIntensities);
    
    Set<Integer> channels = getActiveChannels(dataIndex, validIntensities, lasers.size());
    ignoredChannels.removeAll(channels); // remove channels w/o valid intensities
    
    removeDuplicateWavelengthChannels(validIntensities, lasers.size(), ignoredChannels);
    
    boolean noNames = checkIfNoChannelNames(dataIndex);
    applyChannelNamingRules(dataIndex, noNames);
    
    populateLaserSettings(store, seriesIndex, dataIndex, validIntensities, lasers, ignoredChannels, noNames);
}

private void cleanupZeroWavelengthLasers(List<Double> lasers) {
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

private void findValidIntensities(int dataIndex, List<Double> lasers, Set<Integer> ignoredChannels, 
                                  List<Integer> validIntensities) {
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    final List<Boolean> active = laserActive[dataIndex];
    int size = lasers.size();
    
    for (int laser = 0; laser < laserIntensities.size(); laser++) {
        double intensity = laserIntensities.get(laser);
        int channel = laser / size;
        if (intensity < 100) {
            validIntensities.add(laser);
            ignoredChannels.add(channel);
        }
    }
}

private Set<Integer> getActiveChannels(int dataIndex, List<Integer> validIntensities, int laserSize) {
    Set<Integer> channels = new HashSet<>();
    final List<Boolean> active = laserActive[dataIndex];
    int s = validIntensities.size();
    
    for (int j = 0; j < s; j++) {
        if (j < active.size() && !active.get(j)) {
            continue;
        }
        
        int jj = j + 1;
        if (jj < s) {
            int v = validIntensities.get(j) / laserSize;
            int vv = validIntensities.get(jj) / laserSize;
            if (vv == v) {
                channels.add(v);
            }
        }
    }
    return channels;
}

private void removeDuplicateWavelengthChannels(List<Integer> validIntensities, int laserSize, Set<Integer> ignoredChannels) {
    Set<Integer> toRemove = new HashSet<>();
    int s = validIntensities.size();
    
    for (int j = 0; j < s; j++) {
        int jj = j + 1;
        if (jj < s) {
            int v = validIntensities.get(j) / laserSize;
            int vv = validIntensities.get(jj) / laserSize;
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

private void applyChannelNamingRules(int dataIndex, boolean noNames) {
    if (!noNames && laserFrap[dataIndex] != null) {
        for (boolean frapValue : laserFrap[dataIndex]) {
            if (!frapValue) {
                return; // keep noNames as true
            }
        }
    }
}

private void populateLaserSettings(MetadataStore store, int seriesIndex, int dataIndex, 
                                  List<Integer> validIntensities, List<Double> lasers, 
                                  Set<Integer> ignoredChannels, boolean noNames) {
    int nextChannel = 0;
    int nextFilter = 0;
    int size = lasers.size();
    
    for (int k = 0; k < validIntensities.size(); k++, nextChannel++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = laserIntensity[dataIndex].get(laserArrayIndex);
        int laser = laserArrayIndex % lasers.size();
        Double wavelength = lasers.get(laser);
        
        if (wavelength != 0) {
            nextChannel = findNextValidChannel(nextChannel, dataIndex, ignoredChannels, noNames);
            
            if (nextChannel < getEffectiveSizeC()) {
                String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
                store.setChannelLightSourceSettingsID(id, seriesIndex, nextChannel);
                store.setChannelLightSourceSettingsAttenuation(
                    new PercentFraction((float) intensity / 100f), seriesIndex, nextChannel);

                Length ex = FormatTools.getExcitationWavelength(wavelength);
                if (ex != null) {
                    store.setChannelExcitationWavelength(ex, seriesIndex, nextChannel);
                }

                if (wavelength > 0 && cutIns[dataIndex] != null && nextFilter < cutIns[dataIndex].size()) {
                    nextFilter = findMatchingFilter(nextFilter, dataIndex, wavelength);
                    if (nextFilter < cutIns[dataIndex].size()) {
                        String fid = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
                        nextFilter++;
                    }
                }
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

private int findMatchingFilter(int nextFilter, int dataIndex, Double wavelength) {
    if (nextFilter >= cutIns[dataIndex].size()) {
        return nextFilter;
    }
    
    Double cutIn = ((Length) cutIns[dataIndex].get(nextFilter)).value(UNITS.NANOMETER).doubleValue();
    while (cutIn - wavelength > 20) {
        nextFilter++;
        if (nextFilter < cutIns[dataIndex].size()) {
            cutIn = ((Length) cutIns[dataIndex].get(nextFilter)).value(UNITS.NANOMETER).doubleValue();
        } else {
            break;
        }
    }
    return nextFilter;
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
        store.setDetectorModel(detectors.get(detector), seriesIndex, dIndex);
        store.setDetectorZoom(zooms[dataIndex], seriesIndex, dIndex);
        store.setDetectorType(DetectorType.PMT, seriesIndex, dIndex);

        if (activeDetector[dataIndex] != null) {
            int detectorIndex = activeDetector[dataIndex].size() - getEffectiveSizeC() + dIndex;
            if (detectorIndex >= 0 &&
                detectorIndex < activeDetector[dataIndex].size() &&
                activeDetector[dataIndex].get(detectorIndex) &&
                detectorOffsets[dataIndex] != null &&
                nextChannel < detectorOffsets[dataIndex].length) {
                store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
            }
        }
    }
}

private void populateChannelsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    int firstDetector = activeDetectors == null ? 0 : activeDetectors.size() - getEffectiveSizeC();
    int nextDetector = firstDetector;
    int nextFilter = calculateInitialFilterIndex(dataIndex);
    int nextFilterDetector = calculateInitialFilterDetectorIndex(dataIndex, activeDetectors);

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        nextDetector = findNextActiveDetector(nextDetector, activeDetectors);
        
        if (shouldSetDetectorSettings(nextDetector, activeDetectors, dataIndex)) {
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

        if (channelNames[dataIndex] != null) {
            store.setChannelName(channelNames[dataIndex][c], seriesIndex, c);
        }
        
        if (pinholes[dataIndex] != null) {
            store.setChannelPinholeSize(new Length(pinholes[dataIndex], UNITS.MICROMETER), seriesIndex, c);
        }
        
        if (exWaves[dataIndex] != null && exWaves[dataIndex][c] != null && exWaves[dataIndex][c] > 1) {
            Length ex = FormatTools.getExcitationWavelength(exWaves[dataIndex][c]);
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, seriesIndex, c);
            }
        }

        // channel coloring is implicit if the image is stored as RGB
        Color channelColor = getChannelColor(realChannel[dataIndex][c]);
        if (!isRGB()) {
            store.setChannelColor(channelColor, seriesIndex, c);
        }

        if (channelColor.getValue() != -1 && nextFilter >= 0) {
            nextFilter = populateChannelFilterReferences(store, seriesIndex, c, dataIndex, 
                                                          nextFilter, nextFilterDetector, firstDetector);
        }
    }
}

private int calculateInitialFilterIndex(int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    if (activeDetectors != null && activeDetectors.size() > cutIns[dataIndex].size() &&
        activeDetectors.get(activeDetectors.size() - 1) &&
        activeDetectors.get(activeDetectors.size() - 2)) {
        return filterModels[dataIndex].size();
    }
    return 0;
}

private int calculateInitialFilterDetectorIndex(int dataIndex, List<Boolean> activeDetectors) {
    if (activeDetectors != null && activeDetectors.size() > cutIns[dataIndex].size() &&
        activeDetectors.get(activeDetectors.size() - 1) &&
        activeDetectors.get(activeDetectors.size() - 2)) {
        int nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
        }
        return nextFilterDetector;
    }
    return 0;
}

private int findNextActiveDetector(int nextDetector, List<Boolean> activeDetectors) {
    if (activeDetectors != null) {
        while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
               !activeDetectors.get(nextDetector)) {
            nextDetector++;
        }
    }
    return nextDetector;
}

private boolean shouldSetDetectorSettings(int nextDetector, List<Boolean> activeDetectors, int dataIndex) {
    return activeDetectors != null && 
           nextDetector < activeDetectors.size() && 
           detectorModels[dataIndex] != null &&
           nextDetector - (activeDetectors.size() - getEffectiveSizeC()) < detectorModels[dataIndex].size();
}

private int populateChannelFilterReferences(MetadataStore store, int seriesIndex, int channelIndex, 
                                           int dataIndex, int nextFilter, int nextFilterDetector, int firstDetector) {
    if (nextDetector - firstDetector != getSizeC() &&
        cutIns[dataIndex] != null && nextDetector >= cutIns[dataIndex].size()) {
        while (nextFilterDetector < firstDetector) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
            store.setFilterID(filterID, seriesIndex, nextFilter);
            nextFilterDetector++;
            nextFilter++;
        }
    }
    
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    while (activeDetectors != null &&
           nextFilterDetector < activeDetectors.size() &&
           !activeDetectors.get(nextFilterDetector)) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        nextFilterDetector++;
        nextFilter++;
    }
    
    String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
    store.setFilterID(filterID, seriesIndex, nextFilter);
    store.setLightPathEmissionFilterRef(filterID, seriesIndex, channelIndex, 0);
    nextFilterDetector++;
    return nextFilter + 1;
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
        
        populatePlaneTimestamps(store, seriesIndex, image, dataIndex);
        populatePlaneExposureTimes(store, seriesIndex, image, dataIndex);
    }
}

private void populatePlaneTimestamps(MetadataStore store, int seriesIndex, int imageIndex, int dataIndex) {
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

private void populatePlaneExposureTimes(MetadataStore store, int seriesIndex, int imageIndex, int dataIndex) {
    if (expTimes[dataIndex] != null) {
        int c = getZCTCoords(imageIndex)[1];
        if (expTimes[dataIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[dataIndex][c], UNITS.SECOND), seriesIndex, imageIndex);
        }
    }
}

private void populateROIsMetadata(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        int localRoiCount = 0;
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount + localRoiCount++, roi);
            }
        }
    }
}