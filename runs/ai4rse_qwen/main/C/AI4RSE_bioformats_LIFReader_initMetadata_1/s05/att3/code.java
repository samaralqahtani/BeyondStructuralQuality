private void initMetadata(String xml) throws FormatException, IOException {
    setupOMEXMLService();
    MetadataStore store = makeFilterMetadata();
    
    xml = prepareXMLContent(xml);
    LOGGER.trace(xml);
    
    translateMetadata(getMetadataRoot(xml));
    populateImageNamesMetadata();
    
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
    // the XML blocks stored in a LIF file are invalid,
    // because they don't have a root node
    xml = "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + xml + "</LEICA>";
    return XMLTools.sanitizeXML(xml);
}

private void populateImageNamesMetadata() {
    for (int i = 0; i < imageNames.length; i++) {
        setSeries(i);
        addSeriesMeta("Image name", imageNames[i]);
    }
    setSeries(0);
}

private void setupChannelMapping() {
    // set up mapping to rearrange channels
    // for instance, the green channel may be #0, and the red channel may be #1
    realChannel = new int[tileCount.length][];
    int nextLut = 0;

    for (int i = 0; i < core.size(); i++) {
        int index = getTileIndex(i);
        if (realChannel[index] != null) {
            continue;
        }
        CoreMetadata ms = core.get(i);
        realChannel[index] = new int[ms.sizeC];
        setupChannelPriorities(index, ms.sizeC, nextLut);
        nextLut += ms.sizeC;
        
        int[] sorted = createSortedChannelIndices(index, ms.sizeC);
        // Note: sorted array is created but not used in original code
    }
}

private void setupChannelPriorities(int index, int sizeC, int startLut) {
    for (int q = 0; q < sizeC; q++) {
        String lut = "";
        if (startLut + q < lutNames.size()) {
            lut = lutNames.get(startLut + q).toLowerCase();
        }
        if (!CHANNEL_PRIORITIES.containsKey(lut)) {
            lut = "";
        }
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

private void processSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        processInstrumentMetadata(store, i, index);
        processLasersMetadata(store, i, index);
        processImageMetadata(store, i, index);
        processDetectorsMetadata(store, i, index);
        processChannelsMetadata(store, i, index);
        processPlanesMetadata(store, i, index);
        roiCount = processROIsMetadata(store, i, index, roiCount);
    }
}

private void processInstrumentMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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
    
    store.setImageInstrumentRef(instrumentID, seriesIndex);
    store.setObjectiveSettingsID(objectiveID, seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[dataIndex], seriesIndex);
}

private void processFiltersMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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

private void processLasersMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Double> lasers = laserWavelength[dataIndex];
    if (lasers == null) {
        return;
    }
    
    removeZeroWavelengthLasers(lasers);
    setupLaserLightSources(store, seriesIndex, dataIndex, lasers);
    
    List<Integer> validIntensities = calculateValidIntensities(dataIndex, lasers.size());
    Set<Integer> ignoredChannels = calculateIgnoredChannels(dataIndex, lasers.size(), validIntensities);
    removeInvalidIntensities(dataIndex, validIntensities, ignoredChannels, lasers.size());
    
    boolean noNames = checkIfNoChannelNames(dataIndex);
    if (!noNames && laserFrap[dataIndex] != null) {
        noNames = checkFRAPCondition(dataIndex);
    }
    
    applyLaserSettings(store, seriesIndex, dataIndex, validIntensities, lasers, noNames);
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

private void setupLaserLightSources(MetadataStore store, int seriesIndex, int dataIndex, List<Double> lasers) {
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

private List<Integer> calculateValidIntensities(int dataIndex, int laserSize) {
    final List<Integer> validIntensities = new ArrayList<>();
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    Set<Integer> channels = new HashSet<>();
    
    for (int laser = 0; laser < laserIntensities.size(); laser++) {
        double intensity = laserIntensities.get(laser);
        int channel = laser / laserSize;
        if (intensity < 100) {
            validIntensities.add(laser);
            channels.add(channel);
        }
    }
    return validIntensities;
}

private Set<Integer> calculateIgnoredChannels(int dataIndex, int laserSize, List<Integer> validIntensities) {
    Set<Integer> ignoredChannels = new HashSet<>();
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    
    for (int laser = 0; laser < laserIntensities.size(); laser++) {
        int channel = laser / laserSize;
        ignoredChannels.add(channel);
    }
    
    Set<Integer> channels = new HashSet<>();
    for (Integer intensityIndex : validIntensities) {
        channels.add(intensityIndex / laserSize);
    }
    ignoredChannels.removeAll(channels);
    return ignoredChannels;
}

private void removeInvalidIntensities(int dataIndex, List<Integer> validIntensities, 
                                    Set<Integer> ignoredChannels, int laserSize) {
    final List<Boolean> active = laserActive[dataIndex];
    Set<Integer> toRemove = new HashSet<>();
    int s = validIntensities.size();
    int as = active.size();
    
    for (int j = 0; j < s; j++) {
        if (j < as && !active.get(j)) {
            toRemove.add(validIntensities.get(j));
        }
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

private boolean checkFRAPCondition(int dataIndex) {
    for (int k = 0; k < laserFrap[dataIndex].size(); k++) {
        if (!laserFrap[dataIndex].get(k)) {
            return true;
        }
    }
    return false;
}

private void applyLaserSettings(MetadataStore store, int seriesIndex, int dataIndex, 
                               List<Integer> validIntensities, List<Double> lasers, boolean noNames) {
    int nextChannel = 0;
    int nextFilter = 0;
    
    for (int k = 0; k < validIntensities.size(); k++, nextChannel++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = laserIntensity[dataIndex].get(laserArrayIndex);
        int laser = laserArrayIndex % lasers.size();
        Double wavelength = lasers.get(laser);
        
        if (wavelength != 0) {
            nextChannel = findNextValidChannel(dataIndex, nextChannel, noNames);
            
            if (nextChannel < getEffectiveSizeC()) {
                String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
                store.setChannelLightSourceSettingsID(id, seriesIndex, nextChannel);
                store.setChannelLightSourceSettingsAttenuation(
                    new PercentFraction((float) intensity / 100f), seriesIndex, nextChannel);

                Length ex = FormatTools.getExcitationWavelength(wavelength);
                if (ex != null) {
                    store.setChannelExcitationWavelength(ex, seriesIndex, nextChannel);
                }

                if (wavelength > 0) {
                    applyFilterSettings(store, seriesIndex, dataIndex, nextFilter, wavelength);
                    nextFilter++;
                }
            }
        }
    }
}

private int findNextValidChannel(int dataIndex, int nextChannel, boolean noNames) {
    while (channelNames != null && nextChannel < getEffectiveSizeC() &&
           channelNames[dataIndex] != null &&
           ((channelNames[dataIndex][nextChannel] == null ||
           channelNames[dataIndex][nextChannel].equals("")) && !noNames)) {
        nextChannel++;
    }
    return nextChannel;
}

private void applyFilterSettings(MetadataStore store, int seriesIndex, int dataIndex, 
                               int nextFilter, Double wavelength) {
    if (cutIns[dataIndex] == null || nextFilter >= cutIns[dataIndex].size()) {
        return;
    }
    
    Double cutIn = cutIns[dataIndex].get(nextFilter).value(UNITS.NANOMETER).doubleValue();
    while (cutIn - wavelength > 20) {
        nextFilter++;
        if (nextFilter < cutIns[dataIndex].size()) {
            cutIn = cutIns[dataIndex].get(nextFilter).value(UNITS.NANOMETER).doubleValue();
        } else {
            break;
        }
    }
    
    if (nextFilter < cutIns[dataIndex].size()) {
        String fid = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        //store.setLightPathEmissionFilterRef(fid, seriesIndex, nextChannel, 0);
    }
}

private void processImageMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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

private void processDetectorsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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
                Boolean.TRUE.equals(activeDetector[dataIndex].get(detectorIndex)) &&
                detectorOffsets[dataIndex] != null &&
                nextChannel < detectorOffsets[dataIndex].length) {
                store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
            }
        }
    }
}

private void processChannelsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    int firstDetector = activeDetectors == null ? 0 :
        activeDetectors.size() - getEffectiveSizeC();
    int nextDetector = firstDetector;

    int nextFilter = calculateInitialFilterIndex(dataIndex, activeDetectors);
    int nextFilterDetector = calculateInitialFilterDetectorIndex(dataIndex, activeDetectors);

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        nextDetector = findNextActiveDetector(store, seriesIndex, dataIndex, c, nextDetector, firstDetector);
        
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
            nextFilter = applyChannelFilterSettings(store, seriesIndex, dataIndex, c, nextFilter, 
                                                  nextFilterDetector, firstDetector, activeDetectors);
        }
    }
}

private int calculateInitialFilterIndex(int dataIndex, List<Boolean> activeDetectors) {
    int nextFilter = 0;
    int nextFilterDetector = 0;
    
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 1)) &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 2))) {
        nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();

        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
            nextFilter += filterModels[dataIndex].size();
        }
    }
    return nextFilter;
}

private int calculateInitialFilterDetectorIndex(int dataIndex, List<Boolean> activeDetectors) {
    int nextFilterDetector = 0;
    
    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 1)) &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 2))) {
        nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();

        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
        }
    }
    return nextFilterDetector;
}

private int findNextActiveDetector(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex,
                                 int nextDetector, int firstDetector) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    
    if (activeDetectors != null) {
        while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
               !Boolean.TRUE.equals(activeDetectors.get(nextDetector))) {
            nextDetector++;
        }
        
        if (nextDetector < activeDetectors.size() && 
            detectorModels[dataIndex] != null &&
            nextDetector - firstDetector < detectorModels[dataIndex].size()) {
            String detectorID = MetadataTools.createLSID("Detector", seriesIndex, nextDetector - firstDetector);
            store.setDetectorSettingsID(detectorID, seriesIndex, channelIndex);
            nextDetector++;

            if (detectorOffsets[dataIndex] != null && channelIndex < detectorOffsets[dataIndex].length) {
                store.setDetectorSettingsOffset(detectorOffsets[dataIndex][channelIndex], seriesIndex, channelIndex);
            }

            if (gains[dataIndex] != null) {
                store.setDetectorSettingsGain(gains[dataIndex][channelIndex], seriesIndex, channelIndex);
            }
        }
    }
    return nextDetector;
}

private int applyChannelFilterSettings(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex,
                                     int nextFilter, int nextFilterDetector, int firstDetector, 
                                     List<Boolean> activeDetectors) {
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
           !Boolean.TRUE.equals(activeDetectors.get(nextFilterDetector))) {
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

private void processPlanesMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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

private void processTimestamps(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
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

private void processExposureTimes(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    if (expTimes[dataIndex] != null) {
        int c = getZCTCoords(imageIndex)[1];
        if (expTimes[dataIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[dataIndex][c], UNITS.SECOND), seriesIndex, imageIndex);
        }
    }
}

private int processROIsMetadata(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
    return roiCount;
}