private void initMetadata(String xml) throws FormatException, IOException {
    initializeOMEXMLService();
    MetadataStore store = makeFilterMetadata();
    
    xml = prepareXMLString(xml);
    LOGGER.trace(xml);
    
    translateMetadata(getMetadataRoot(xml));
    populateImageNamesMetadata();
    setSeries(0);
    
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

private String prepareXMLString(String xml) {
    String wrappedXml = "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + xml + "</LEICA>";
    return XMLTools.sanitizeXML(wrappedXml);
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
        setupChannelPriorities(nextLut, index, ms);
        sortChannelsByPriority(index, ms);
    }
}

private void setupChannelPriorities(int nextLut, int index, CoreMetadata ms) {
    for (int q = 0; q < ms.sizeC; q++) {
        String lut = getNextLutName(nextLut++);
        realChannel[index][q] = getChannelPriority(lut);
    }
}

private String getNextLutName(int nextLut) {
    return nextLut < lutNames.size() ? lutNames.get(nextLut).toLowerCase() : "";
}

private int getChannelPriority(String lut) {
    return CHANNEL_PRIORITIES.containsKey(lut) ? CHANNEL_PRIORITIES.get(lut) : 0;
}

private void sortChannelsByPriority(int index, CoreMetadata ms) {
    int[] sorted = new int[ms.sizeC];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        sorted[q] = findMinimumUnassignedChannel(index, ms.sizeC, sorted);
    }
}

private int findMinimumUnassignedChannel(int index, int sizeC, int[] sorted) {
    int min = Integer.MAX_VALUE;
    int minIndex = -1;
    
    for (int n = 0; n < sizeC; n++) {
        if (realChannel[index][n] < min && !DataTools.containsValue(sorted, n)) {
            min = realChannel[index][n];
            minIndex = n;
        }
    }
    return minIndex;
}

private void populateSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        populateInstrumentMetadata(store, i, index);
        populateLasersMetadata(store, i, index);
        populateImagePropertiesMetadata(store, i, index);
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
    
    adjustFilterLists(dataIndex);
    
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

private void adjustFilterLists(int dataIndex) {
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
    setupLaserMetadata(store, seriesIndex, dataIndex, lasers);
    
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    final List<Boolean> active = laserActive[dataIndex];
    final List<Boolean> frap = laserFrap[dataIndex];
    
    Set<Integer> ignoredChannels = new HashSet<>();
    final List<Integer> validIntensities = getValidIntensities(dataIndex, lasers, laserIntensities, ignoredChannels);
    
    Set<Integer> toRemove = identifyInvalidIntensitiesToRemove(dataIndex, validIntensities, active);
    if (toRemove.size() > 0) {
        validIntensities.removeAll(toRemove);
    }
    
    boolean noNames = checkIfNoChannelNames(dataIndex, frap);
    setupValidLaserIntensities(store, seriesIndex, dataIndex, validIntensities, lasers, laserIntensities, ignoredChannels, noNames);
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

private void setupLaserMetadata(MetadataStore store, int seriesIndex, int dataIndex, List<Double> lasers) {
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

private List<Integer> getValidIntensities(int dataIndex, List<Double> lasers, List<Double> laserIntensities, 
                                          Set<Integer> ignoredChannels) {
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
    return validIntensities;
}

private Set<Integer> identifyInvalidIntensitiesToRemove(int dataIndex, List<Integer> validIntensities, List<Boolean> active) {
    Set<Integer> toRemove = new HashSet<>();
    int size = validIntensities.size();
    int activeSize = active.size();
    
    for (int j = 0; j < size; j++) {
        if (j < activeSize && !active.get(j)) {
            toRemove.add(validIntensities.get(j));
        }
        
        int jj = j + 1;
        if (jj < size) {
            int sizePerLaser = laserWavelength[dataIndex].size();
            int v = validIntensities.get(j) / sizePerLaser;
            int vv = validIntensities.get(jj) / sizePerLaser;
            
            if (vv == v) {
                toRemove.add(validIntensities.get(j));
                toRemove.add(validIntensities.get(jj));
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

private void setupValidLaserIntensities(MetadataStore store, int seriesIndex, int dataIndex, 
                                       List<Integer> validIntensities, List<Double> lasers, 
                                       List<Double> laserIntensities, Set<Integer> ignoredChannels, 
                                       boolean noNames) {
    int nextChannel = 0;
    int nextFilter = 0;
    int sizePerLaser = lasers.size();
    
    for (int k = 0; k < validIntensities.size(); k++, nextChannel++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = laserIntensities.get(laserArrayIndex);
        int laser = laserArrayIndex % sizePerLaser;
        Double wavelength = lasers.get(laser);
        
        if (wavelength != 0) {
            nextChannel = getNextValidChannel(nextChannel, ignoredChannels, dataIndex, noNames);
            
            if (nextChannel < getEffectiveSizeC()) {
                setupLaserChannelMetadata(store, seriesIndex, dataIndex, nextChannel, laser, intensity, wavelength, nextFilter);
                nextFilter = updateNextFilter(nextFilter, dataIndex, wavelength);
            }
        }
    }
}

private int getNextValidChannel(int nextChannel, Set<Integer> ignoredChannels, int dataIndex, boolean noNames) {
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

private void setupLaserChannelMetadata(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex, 
                                      int laserIndex, double intensity, Double wavelength, int nextFilter) {
    String id = MetadataTools.createLSID("LightSource", seriesIndex, laserIndex);
    store.setChannelLightSourceSettingsID(id, seriesIndex, channelIndex);
    store.setChannelLightSourceSettingsAttenuation(
        new PercentFraction((float) intensity / 100f), seriesIndex, channelIndex);
    
    Length ex = FormatTools.getExcitationWavelength(wavelength);
    if (ex != null) {
        store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
    }
}

private int updateNextFilter(int nextFilter, int dataIndex, Double wavelength) {
    if (wavelength > 0) {
        if (cutIns[dataIndex] == null || nextFilter >= cutIns[dataIndex].size()) {
            return nextFilter;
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
            String fid = MetadataTools.createLSID("Filter", dataIndex, nextFilter);
            nextFilter++;
        }
    }
    return nextFilter;
}

private void populateImagePropertiesMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", dataIndex);
    store.setImageInstrumentRef(instrumentID, seriesIndex);
    
    String objectiveID = MetadataTools.createLSID("Objective", dataIndex, 0);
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
    populateTimeIncrement(store, seriesIndex, dataIndex);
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
}

private void populateTimeIncrement(MetadataStore store, int seriesIndex, int dataIndex) {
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

private void populateDetectorOffsets(MetadataStore store, int seriesIndex, int dataIndex, int nextChannel, int dIndex) {
    if (activeDetector[dataIndex] != null) {
        int detectorIndex = activeDetector[dataIndex].size() - getEffectiveSizeC() + dIndex;
        if (detectorIndex >= 0 &&
            detectorIndex < activeDetector[dataIndex].size() &&
            (Boolean) activeDetector[dataIndex].get(detectorIndex) &&
            detectorOffsets[dataIndex] != null &&
            nextChannel < detectorOffsets[dataIndex].length) {
            store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
        }
    }
}

private void populateChannelsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    ChannelMetadataContext context = new ChannelMetadataContext(activeDetectors, dataIndex);
    
    int nextFilter = setupInitialFilterState(context, dataIndex);
    
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        populateSingleChannelMetadata(store, seriesIndex, dataIndex, context, c, nextFilter);
        nextFilter = updateFilterForNextChannel(context, nextFilter);
    }
}

private int setupInitialFilterState(ChannelMetadataContext context, int dataIndex) {
    int nextFilterDetector = 0;
    int nextFilter = 0;
    
    if (context.activeDetectors != null &&
        context.activeDetectors.size() > cutIns[dataIndex].size() &&
        context.activeDetectors.get(context.activeDetectors.size() - 1) &&
        context.activeDetectors.get(context.activeDetectors.size() - 2)) {
        
        nextFilterDetector = context.activeDetectors.size() - cutIns[dataIndex].size();
        
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
            nextFilter += filterModels[dataIndex].size();
        }
    }
    
    context.nextFilterDetector = nextFilterDetector;
    return nextFilter;
}

private void populateSingleChannelMetadata(MetadataStore store, int seriesIndex, int dataIndex, 
                                           ChannelMetadataContext context, int channelIndex, int nextFilter) {
    updateDetectorForChannel(store, seriesIndex, dataIndex, context, channelIndex);
    populateChannelProperties(store, seriesIndex, dataIndex, channelIndex);
    populateChannelColoring(store, seriesIndex, dataIndex, channelIndex);
    populateChannelFilterReference(store, seriesIndex, dataIndex, context, channelIndex, nextFilter);
}

private void updateDetectorForChannel(MetadataStore store, int seriesIndex, int dataIndex, 
                                     ChannelMetadataContext context, int channelIndex) {
    if (context.activeDetectors != null) {
        while (context.nextDetector >= 0 && context.nextDetector < context.activeDetectors.size() &&
               !(Boolean) context.activeDetectors.get(context.nextDetector)) {
            context.nextDetector++;
        }
        
        if (context.nextDetector < context.activeDetectors.size() && 
            detectorModels[dataIndex] != null &&
            context.nextDetector - context.firstDetector < detectorModels[dataIndex].size()) {
            
            String detectorID = MetadataTools.createLSID("Detector", seriesIndex, context.nextDetector - context.firstDetector);
            store.setDetectorSettingsID(detectorID, seriesIndex, channelIndex);
            context.nextDetector++;
            
            if (detectorOffsets[dataIndex] != null && channelIndex < detectorOffsets[dataIndex].length) {
                store.setDetectorSettingsOffset(detectorOffsets[dataIndex][channelIndex], seriesIndex, channelIndex);
            }
            
            if (gains[dataIndex] != null) {
                store.setDetectorSettingsGain(gains[dataIndex][channelIndex], seriesIndex, channelIndex);
            }
        }
    }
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

private void populateChannelColoring(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channelIndex]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channelIndex);
    }
}

private void populateChannelFilterReference(MetadataStore store, int seriesIndex, int dataIndex, 
                                           ChannelMetadataContext context, int channelIndex, int nextFilter) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channelIndex]);
    if (channelColor.getValue() != -1 && nextFilter >= 0) {
        if (context.nextDetector - context.firstDetector != getSizeC() &&
            cutIns[dataIndex] != null && context.nextDetector >= cutIns[dataIndex].size()) {
            
            while (context.nextFilterDetector < context.firstDetector) {
                String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
                store.setFilterID(filterID, seriesIndex, nextFilter);
                context.nextFilterDetector++;
                nextFilter++;
            }
        }
        
        while (context.activeDetectors != null &&
               context.nextFilterDetector < context.activeDetectors.size() &&
               !(Boolean) context.activeDetectors.get(context.nextFilterDetector)) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
            store.setFilterID(filterID, seriesIndex, nextFilter);
            context.nextFilterDetector++;
            nextFilter++;
        }
        
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        store.setLightPathEmissionFilterRef(filterID, seriesIndex, channelIndex, 0);
        context.nextFilterDetector++;
    }
}

private int updateFilterForNextChannel(ChannelMetadataContext context, int currentFilter) {
    context.nextFilterDetector++;
    return currentFilter + 1;
}

private void populatePlanesMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        populateSinglePlaneMetadata(store, seriesIndex, dataIndex, image);
    }
}

private void populateSinglePlaneMetadata(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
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
    
    populatePlaneTimestamps(store, seriesIndex, dataIndex, imageIndex);
    populatePlaneExposureTimes(store, seriesIndex, dataIndex, imageIndex);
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

private static class ChannelMetadataContext {
    final List<Boolean> activeDetectors;
    final int firstDetector;
    int nextDetector;
    int nextFilterDetector;
    
    ChannelMetadataContext(List<Boolean> activeDetectors, int dataIndex) {
        this.activeDetectors = activeDetectors;
        this.firstDetector = activeDetectors == null ? 0 : 
                             activeDetectors.size() - getEffectiveSizeC();
        this.nextDetector = this.firstDetector;
    }
}