private void initMetadata(String xml) throws FormatException, IOException {
    initializeOMEXMLService();
    MetadataStore store = makeFilterMetadata();

    xml = wrapAndSanitizeXML(xml);
    LOGGER.trace(xml);

    translateMetadata(getMetadataRoot(xml));
    populateImageNamesMetadata(store);

    setupChannelMapping();

    MetadataTools.populatePixels(store, this, true, false);

    populateSeriesMetadata(store);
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
        setupChannelPrioritiesForSeries(index, nextLut);
        nextLut += core.get(i).sizeC;
    }
}

private void setupChannelPrioritiesForSeries(int index, int startLutIndex) {
    CoreMetadata ms = core.get(getCoreIndexForTile(index));
    realChannel[index] = new int[ms.sizeC];

    for (int q = 0; q < ms.sizeC; q++) {
        String lut = getLutName(startLutIndex + q);
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, 0);
    }

    sortChannelsByPriority(index, ms.sizeC);
}

private int getCoreIndexForTile(int index) {
    for (int i = 0; i < core.size(); i++) {
        if (getTileIndex(i) == index) {
            return i;
        }
    }
    return 0;
}

private String getLutName(int lutIndex) {
    if (lutIndex < lutNames.size()) {
        return lutNames.get(lutIndex).toLowerCase();
    }
    return "";
}

private void sortChannelsByPriority(int index, int sizeC) {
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
}

private void populateSeriesMetadata(MetadataStore store) throws FormatException {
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
        
        roiCount += countValidROIs(index);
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
    
    cleanupFilterData(dataIndex);
    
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

private void cleanupFilterData(int dataIndex) {
    if (cutIns[dataIndex].size() >= filterModels[dataIndex].size() * 2) {
        int diff = cutIns[dataIndex].size() - filterModels[dataIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[dataIndex].remove(filterModels[dataIndex].size());
        }
    }
}

private void populateLasersMetadata(MetadataStore store, int seriesIndex, int dataIndex) throws FormatException {
    final List<Double> lasers = laserWavelength[dataIndex];
    if (lasers == null) {
        return;
    }
    
    cleanupZeroWavelengthLasers(lasers);
    registerLasers(store, seriesIndex, dataIndex, lasers);
    
    LaserProcessingContext context = createLaserProcessingContext(dataIndex, lasers);
    processLaserIntensities(context);
    
    boolean noNames = checkIfNoChannelNames(dataIndex, context.frap);
    int nextFilter = 0;
    int nextChannel = 0;
    
    for (int k = 0; k < context.validIntensities.size(); k++) {
        processValidLaserIntensity(store, seriesIndex, dataIndex, context, 
                                 context.validIntensities.get(k), noNames, nextFilter, nextChannel);
        nextChannel++;
    }
}

private void cleanupZeroWavelengthLasers(List<Double> lasers) {
    Iterator<Double> iterator = lasers.iterator();
    while (iterator.hasNext()) {
        if (iterator.next() == 0) {
            iterator.remove();
        }
    }
}

private void registerLasers(MetadataStore store, int seriesIndex, int dataIndex, List<Double> lasers) {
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

private static class LaserProcessingContext {
    final List<Double> laserIntensities;
    final List<Boolean> active;
    final List<Boolean> frap;
    final int laserSize;
    final Set<Integer> ignoredChannels = new HashSet<>();
    final List<Integer> validIntensities = new ArrayList<>();
    
    LaserProcessingContext(List<Double> laserIntensities, List<Boolean> active, List<Boolean> frap, int laserSize) {
        this.laserIntensities = laserIntensities;
        this.active = active;
        this.frap = frap;
        this.laserSize = laserSize;
    }
}

private LaserProcessingContext createLaserProcessingContext(int dataIndex, List<Double> lasers) {
    return new LaserProcessingContext(
        laserIntensity[dataIndex],
        laserActive[dataIndex],
        laserFrap[dataIndex],
        lasers.size()
    );
}

private void processLaserIntensities(LaserProcessingContext context) {
    Set<Integer> channels = new HashSet<>();
    
    for (int laser = 0; laser < context.laserIntensities.size(); laser++) {
        double intensity = context.laserIntensities.get(laser);
        int channel = laser / context.laserSize;
        
        if (intensity < 100) {
            context.validIntensities.add(laser);
            channels.add(channel);
        }
        context.ignoredChannels.add(channel);
    }
    
    context.ignoredChannels.removeAll(channels);
    removeDuplicateWavelengthChannels(context);
}

private void removeDuplicateWavelengthChannels(LaserProcessingContext context) {
    int size = context.validIntensities.size();
    Set<Integer> toRemove = new HashSet<>();
    
    for (int j = 0; j < size; j++) {
        if (j < context.active.size() && !context.active.get(j)) {
            toRemove.add(context.validIntensities.get(j));
        }
        
        int jj = j + 1;
        if (jj < size) {
            int v = context.validIntensities.get(j) / context.laserSize;
            int vv = context.validIntensities.get(jj) / context.laserSize;
            if (vv == v) {
                toRemove.add(context.validIntensities.get(j));
                toRemove.add(context.validIntensities.get(jj));
                context.ignoredChannels.add(j);
            }
        }
    }
    
    if (toRemove.size() > 0) {
        context.validIntensities.removeAll(toRemove);
    }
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
        for (Boolean frapValue : frap) {
            if (!frapValue) {
                noNames = true;
                break;
            }
        }
    }
    
    return noNames;
}

private void processValidLaserIntensity(MetadataStore store, int seriesIndex, int dataIndex, 
                                      LaserProcessingContext context, int laserArrayIndex, 
                                      boolean noNames, int nextFilter, int nextChannel) {
    double intensity = context.laserIntensities.get(laserArrayIndex);
    int laser = laserArrayIndex % context.laserSize;
    Double wavelength = laserWavelength[dataIndex].get(laser);
    
    if (wavelength != 0) {
        skipIgnoredChannels(context, nextChannel, dataIndex, noNames);
        
        if (nextChannel < getEffectiveSizeC()) {
            registerChannelLightSource(store, seriesIndex, nextChannel, dataIndex, laser, intensity, wavelength, nextFilter);
        }
    }
}

private void skipIgnoredChannels(LaserProcessingContext context, int nextChannel, int dataIndex, boolean noNames) {
    while (context.ignoredChannels.contains(nextChannel)) {
        nextChannel++;
    }
    
    while (channelNames != null && nextChannel < getEffectiveSizeC() &&
           channelNames[dataIndex] != null &&
           ((channelNames[dataIndex][nextChannel] == null ||
           channelNames[dataIndex][nextChannel].equals("")) && !noNames)) {
        nextChannel++;
    }
}

private void registerChannelLightSource(MetadataStore store, int seriesIndex, int channelIndex, 
                                      int dataIndex, int laserIndex, double intensity, 
                                      Double wavelength, int nextFilter) {
    String id = MetadataTools.createLSID("LightSource", seriesIndex, laserIndex);
    store.setChannelLightSourceSettingsID(id, seriesIndex, channelIndex);
    store.setChannelLightSourceSettingsAttenuation(
        new PercentFraction((float) intensity / 100f), seriesIndex, channelIndex);

    Length ex = FormatTools.getExcitationWavelength(wavelength);
    if (ex != null) {
        store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
    }

    if (wavelength > 0 && cutIns[dataIndex] != null && nextFilter < cutIns[dataIndex].size()) {
        adjustFilterIfNeeded(dataIndex, wavelength, nextFilter);
        if (nextFilter < cutIns[dataIndex].size()) {
            String fid = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
            //store.setLightPathEmissionFilterRef(fid, seriesIndex, channelIndex, 0);
        }
    }
}

private void adjustFilterIfNeeded(int dataIndex, Double wavelength, int nextFilter) {
    Double cutIn = ((Length) cutIns[dataIndex].get(nextFilter)).value(UNITS.NANOMETER).doubleValue();
    while (cutIn - wavelength > 20) {
        nextFilter++;
        if (nextFilter < cutIns[dataIndex].size()) {
            cutIn = ((Length) cutIns[dataIndex].get(nextFilter)).value(UNITS.NANOMETER).doubleValue();
        } else {
            break;
        }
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

private void populateDetectorsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<String> detectors = detectorModels[dataIndex];
    if (detectorModels[dataIndex] == null) {
        return;
    }
    
    int nextChannel = 0;
    int start = Math.max(0, detectors.size() - getEffectiveSizeC());
    
    for (int detector = start; detector < detectors.size(); detector++) {
        registerDetector(store, seriesIndex, dataIndex, nextChannel, start, detector);
        nextChannel++;
    }
}

private void registerDetector(MetadataStore store, int seriesIndex, int dataIndex, 
                             int nextChannel, int start, int detector) {
    int dIndex = detector - start;
    String detectorID = MetadataTools.createLSID("Detector", seriesIndex, dIndex);
    store.setDetectorID(detectorID, seriesIndex, dIndex);
    store.setDetectorModel(detectorModels[dataIndex].get(detector), seriesIndex, dIndex);
    store.setDetectorZoom(zooms[dataIndex], seriesIndex, dIndex);
    store.setDetectorType(DetectorType.PMT, seriesIndex, dIndex);

    if (activeDetector[dataIndex] != null) {
        int detectorIndex = activeDetector[dataIndex].size() - getEffectiveSizeC() + dIndex;
        if (detectorIndex >= 0 && detectorIndex < activeDetector[dataIndex].size() &&
            Boolean.TRUE.equals(activeDetector[dataIndex].get(detectorIndex)) &&
            detectorOffsets[dataIndex] != null && nextChannel < detectorOffsets[dataIndex].length) {
            store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel], seriesIndex, dIndex);
        }
    }
}

private void populateChannelsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    List<Boolean> activeDetectors = activeDetector[dataIndex];
    int firstDetector = calculateFirstDetector(activeDetectors);
    int nextDetector = firstDetector;
    int[] nextFilters = calculateNextFilters(dataIndex, activeDetectors);

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        processChannel(store, seriesIndex, dataIndex, activeDetectors, 
                      firstDetector, nextDetector, nextFilters, c);
        nextDetector++;
    }
}

private int calculateFirstDetector(List<Boolean> activeDetectors) {
    return activeDetectors == null ? 0 : Math.max(0, activeDetectors.size() - getEffectiveSizeC());
}

private int[] calculateNextFilters(int dataIndex, List<Boolean> activeDetectors) {
    int[] result = {0, 0};
    
    if (activeDetectors != null && activeDetectors.size() > cutIns[dataIndex].size() &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 1)) &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 2))) {
        
        result[0] = activeDetectors.size() - cutIns[dataIndex].size();
        
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            result[0] += filterModels[dataIndex].size();
            result[1] += filterModels[dataIndex].size();
        }
    }
    
    return result;
}

private void processChannel(MetadataStore store, int seriesIndex, int dataIndex, 
                           List<Boolean> activeDetectors, int firstDetector, 
                           int nextDetector, int[] nextFilters, int channelIndex) {
    
    if (activeDetectors != null) {
        processActiveDetector(store, seriesIndex, dataIndex, activeDetectors, 
                            firstDetector, nextDetector, channelIndex);
    }

    setChannelProperties(store, seriesIndex, dataIndex, channelIndex);
    setChannelColoring(store, seriesIndex, dataIndex, channelIndex);
    processChannelFiltering(store, seriesIndex, dataIndex, activeDetectors, 
                          firstDetector, nextFilters, channelIndex);
}

private void processActiveDetector(MetadataStore store, int seriesIndex, int dataIndex, 
                                 List<Boolean> activeDetectors, int firstDetector, 
                                 int nextDetector, int channelIndex) {
    while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
           !Boolean.TRUE.equals(activeDetectors.get(nextDetector))) {
        nextDetector++;
    }
    
    if (nextDetector < activeDetectors.size() && detectorModels[dataIndex] != null &&
        nextDetector - firstDetector < detectorModels[dataIndex].size()) {
        
        String detectorID = MetadataTools.createLSID("Detector", seriesIndex, nextDetector - firstDetector);
        store.setDetectorSettingsID(detectorID, seriesIndex, channelIndex);
        
        if (detectorOffsets[dataIndex] != null && channelIndex < detectorOffsets[dataIndex].length) {
            store.setDetectorSettingsOffset(detectorOffsets[dataIndex][channelIndex], seriesIndex, channelIndex);
        }
        
        if (gains[dataIndex] != null) {
            store.setDetectorSettingsGain(gains[dataIndex][channelIndex], seriesIndex, channelIndex);
        }
    }
}

private void setChannelProperties(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex) {
    if (channelNames[dataIndex] != null) {
        store.setChannelName(channelNames[dataIndex][channelIndex], seriesIndex, channelIndex);
    }
    
    if (pinholes[dataIndex] != null) {
        store.setChannelPinholeSize(new Length(pinholes[dataIndex], UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    if (exWaves[dataIndex] != null && exWaves[dataIndex][channelIndex] != null && exWaves[dataIndex][channelIndex] > 1) {
        Length ex = FormatTools.getExcitationWavelength(exWaves[dataIndex][channelIndex]);
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
        }
    }
}

private void setChannelColoring(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channelIndex]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channelIndex);
    }
}

private void processChannelFiltering(MetadataStore store, int seriesIndex, int dataIndex, 
                                   List<Boolean> activeDetectors, int firstDetector, 
                                   int[] nextFilters, int channelIndex) {
    int nextFilter = nextFilters[1];
    int nextFilterDetector = nextFilters[0];
    
    if (shouldProcessFilter(dataIndex, firstDetector, nextFilter, nextFilterDetector)) {
        processFilterRegistration(store, seriesIndex, dataIndex, activeDetectors, 
                                 firstDetector, nextFilter, nextFilterDetector, channelIndex);
    }
}

private boolean shouldProcessFilter(int dataIndex, int firstDetector, int nextFilter, int nextFilterDetector) {
    return getChannelColor(realChannel[dataIndex][0]).getValue() != -1 && nextFilter >= 0;
}

private void processFilterRegistration(MetadataStore store, int seriesIndex, int dataIndex, 
                                     List<Boolean> activeDetectors, int firstDetector, 
                                     int nextFilter, int nextFilterDetector, int channelIndex) {
    
    if (nextFilterDetector < firstDetector) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        nextFilterDetector++;
        nextFilter++;
    }
    
    skipInactiveDetectors(store, seriesIndex, activeDetectors, nextFilterDetector, nextFilter);
    
    String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
    store.setFilterID(filterID, seriesIndex, nextFilter);
    store.setLightPathEmissionFilterRef(filterID, seriesIndex, channelIndex, 0);
}

private void skipInactiveDetectors(MetadataStore store, int seriesIndex, 
                                 List<Boolean> activeDetectors, int nextFilterDetector, int nextFilter) {
    while (activeDetectors != null && nextFilterDetector < activeDetectors.size() &&
           !Boolean.TRUE.equals(activeDetectors.get(nextFilterDetector))) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        nextFilterDetector++;
        nextFilter++;
    }
}

private void populatePlanesMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        setPlanePositions(store, seriesIndex, dataIndex, image);
        setPlaneTiming(store, seriesIndex, dataIndex, image);
    }
}

private void setPlanePositions(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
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
        store.setPlanePositionX(xPos, seriesIndex, imageIndex);
    }
    if (yPos != null) {
        store.setPlanePositionY(yPos, seriesIndex, imageIndex);
    }
    store.setPlanePositionZ(posZ[dataIndex], seriesIndex, imageIndex);
}

private void setPlaneTiming(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    setPlaneDeltaT(store, seriesIndex, dataIndex, imageIndex);
    setPlaneExposureTime(store, seriesIndex, dataIndex, imageIndex);
}

private void setPlaneDeltaT(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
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