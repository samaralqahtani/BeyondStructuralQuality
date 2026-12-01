private void initMetadata(String xml) throws FormatException, IOException {
    setupOMEXMLService();
    MetadataStore store = makeFilterMetadata();

    xml = prepareXMLString(xml);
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

private String prepareXMLString(String xml) {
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

    sortChannelsByPriority(index, ms);
}

private String getLUTName(int lutIndex) {
    if (lutIndex < lutNames.size()) {
        return lutNames.get(lutIndex).toLowerCase();
    }
    return "";
}

private int getCoreIndexForTile(int tileIndex) {
    for (int i = 0; i < core.size(); i++) {
        if (getTileIndex(i) == tileIndex) {
            return i;
        }
    }
    return 0;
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

private void processSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        processInstrumentMetadata(store, i, index);
        processLasersAndFilters(store, i, index);
        processImageMetadata(store, i, index);
        processPlanesMetadata(store, i, index);
        processROIs(store, i, index, roiCount);
        
        roiCount += getCountOfValidROIs(index);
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
}

private void processLasersAndFilters(MetadataStore store, int seriesIndex, int dataIndex) {
    if (cutIns[dataIndex] != null && filterModels[dataIndex] != null) {
        processFilters(store, seriesIndex, dataIndex);
    }
    
    if (laserWavelength[dataIndex] != null) {
        processLasers(store, seriesIndex, dataIndex);
        processLaserIntensities(store, seriesIndex, dataIndex);
    }
}

private void processFilters(MetadataStore store, int seriesIndex, int dataIndex) {
    adjustCutInsIfNeeded(dataIndex);
    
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

private void adjustCutInsIfNeeded(int dataIndex) {
    if (cutIns[dataIndex].size() >= filterModels[dataIndex].size() * 2) {
        int diff = cutIns[dataIndex].size() - filterModels[dataIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[dataIndex].remove(filterModels[dataIndex].size());
        }
    }
}

private void processLasers(MetadataStore store, int seriesIndex, int dataIndex) {
    List<Double> lasers = laserWavelength[dataIndex];
    removeZeroWavelengthLasers(lasers);
    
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

private void removeZeroWavelengthLasers(List<Double> lasers) {
    Iterator<Double> iterator = lasers.iterator();
    while (iterator.hasNext()) {
        if (iterator.next() == 0) {
            iterator.remove();
        }
    }
}

private void processLaserIntensities(MetadataStore store, int seriesIndex, int dataIndex) {
    LaserIntensityProcessor processor = new LaserIntensityProcessor(
        laserWavelength[dataIndex], 
        laserIntensity[dataIndex], 
        laserActive[dataIndex], 
        laserFrap[dataIndex],
        channelNames[dataIndex],
        getEffectiveSizeC()
    );
    
    processor.processValidIntensities();
    applyLaserSettings(store, seriesIndex, dataIndex, processor);
}

private void applyLaserSettings(MetadataStore store, int seriesIndex, int dataIndex, 
                               LaserIntensityProcessor processor) {
    int nextChannel = 0;
    int nextFilter = 0;
    List<Integer> validIntensities = processor.getValidIntensities();
    List<Double> lasers = laserWavelength[dataIndex];
    List<Double> laserIntensities = laserIntensity[dataIndex];
    
    for (int k = 0; k < validIntensities.size(); k++, nextChannel++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = laserIntensities.get(laserArrayIndex);
        int laser = laserArrayIndex % lasers.size();
        Double wavelength = lasers.get(laser);
        
        if (wavelength != 0) {
            nextChannel = getNextValidChannel(nextChannel, dataIndex, processor.shouldUseNames());
            
            if (nextChannel < getEffectiveSizeC()) {
                applyChannelLaserSettings(store, seriesIndex, dataIndex, nextChannel, 
                                        laser, intensity, wavelength, nextFilter);
                nextFilter++;
            }
        }
    }
}

private int getNextValidChannel(int currentChannel, int dataIndex, boolean useNames) {
    int nextChannel = currentChannel;
    
    while (shouldSkipChannel(nextChannel, dataIndex, useNames)) {
        nextChannel++;
    }
    
    return nextChannel;
}

private boolean shouldSkipChannel(int channel, int dataIndex, boolean useNames) {
    return channelNames != null && channel < getEffectiveSizeC() && 
           channelNames[dataIndex] != null && 
           ((channelNames[dataIndex][channel] == null || 
             channelNames[dataIndex][channel].equals("")) && !useNames);
}

private void applyChannelLaserSettings(MetadataStore store, int seriesIndex, int dataIndex, 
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

    if (wavelength > 0 && cutIns[dataIndex] != null && filterIndex < cutIns[dataIndex].size()) {
        Double cutIn = ((Length) cutIns[dataIndex].get(filterIndex)).value(UNITS.NANOMETER).doubleValue();
        while (cutIn - wavelength > 20) {
            filterIndex++;
            if (filterIndex < cutIns[dataIndex].size()) {
                cutIn = ((Length) cutIns[dataIndex].get(filterIndex)).value(UNITS.NANOMETER).doubleValue();
            } else {
                break;
            }
        }
        if (filterIndex < cutIns[dataIndex].size()) {
            String fid = MetadataTools.createLSID("Filter", seriesIndex, filterIndex);
            store.setLightPathEmissionFilterRef(fid, seriesIndex, channelIndex, 0);
        }
    }
}

private void processImageMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);
    
    store.setImageInstrumentRef(instrumentID, seriesIndex);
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
    setDetectors(store, seriesIndex, dataIndex);
    setChannels(store, seriesIndex, dataIndex);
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

private void setDetectors(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<String> detectors = detectorModels[dataIndex];
    if (detectors != null) {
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
                if (isValidDetectorOffset(detectorIndex, dataIndex, nextChannel)) {
                    store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
                }
            }
        }
    }
}

private boolean isValidDetectorOffset(int detectorIndex, int dataIndex, int channel) {
    return detectorIndex >= 0 && 
           detectorIndex < activeDetector[dataIndex].size() && 
           (Boolean) activeDetector[dataIndex].get(detectorIndex) && 
           detectorOffsets[dataIndex] != null && 
           channel < detectorOffsets[dataIndex].length;
}

private void setChannels(MetadataStore store, int seriesIndex, int dataIndex) {
    int firstDetector = getFirstDetectorIndex(dataIndex);
    int nextDetector = firstDetector;
    int nextFilter = 0;
    int nextFilterDetector = calculateNextFilterDetector(dataIndex);

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        nextDetector = updateDetectorSettings(store, seriesIndex, dataIndex, c, nextDetector);
        
        if (channelNames[dataIndex] != null) {
            store.setChannelName(channelNames[dataIndex][c], seriesIndex, c);
        }
        if (pinholes[dataIndex] != null) {
            store.setChannelPinholeSize(new Length(pinholes[dataIndex], UNITS.MICROMETER), seriesIndex, c);
        }
        setExcitationWavelength(store, seriesIndex, dataIndex, c);
        setColoringMetadata(store, seriesIndex, dataIndex, c, nextFilter);
        
        nextFilter = updateFilterReferences(store, seriesIndex, dataIndex, c, nextFilter, 
                                           nextFilterDetector, firstDetector);
        nextFilterDetector++;
    }
}

private int getFirstDetectorIndex(int dataIndex) {
    return activeDetector[dataIndex] == null ? 0 :
        activeDetector[dataIndex].size() - getEffectiveSizeC();
}

private int calculateNextFilterDetector(int dataIndex) {
    if (activeDetector[dataIndex] != null &&
        activeDetector[dataIndex].size() > cutIns[dataIndex].size() &&
        (Boolean) activeDetector[dataIndex].get(activeDetector[dataIndex].size() - 1) &&
        (Boolean) activeDetector[dataIndex].get(activeDetector[dataIndex].size() - 2)) {
        
        int nextFilterDetector = activeDetector[dataIndex].size() - cutIns[dataIndex].size();
        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
        }
        return nextFilterDetector;
    }
    return 0;
}

private int updateDetectorSettings(MetadataStore store, int seriesIndex, int dataIndex, 
                                  int channel, int nextDetector) {
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    
    if (activeDetectors != null) {
        while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
               !(Boolean) activeDetectors.get(nextDetector)) {
            nextDetector++;
        }
        
        if (nextDetector < activeDetectors.size() && detectorModels[dataIndex] != null &&
            nextDetector - getFirstDetectorIndex(dataIndex) < detectorModels[dataIndex].size()) {
            
            String detectorID = MetadataTools.createLSID("Detector", seriesIndex, 
                                                       nextDetector - getFirstDetectorIndex(dataIndex));
            store.setDetectorSettingsID(detectorID, seriesIndex, channel);
            
            if (detectorOffsets[dataIndex] != null && channel < detectorOffsets[dataIndex].length) {
                store.setDetectorSettingsOffset(detectorOffsets[dataIndex][channel], seriesIndex, channel);
            }
            if (gains[dataIndex] != null) {
                store.setDetectorSettingsGain(gains[dataIndex][channel], seriesIndex, channel);
            }
        }
    }
    return nextDetector;
}

private void setExcitationWavelength(MetadataStore store, int seriesIndex, int dataIndex, int channel) {
    if (exWaves[dataIndex] != null) {
        if (exWaves[dataIndex][channel] != null && exWaves[dataIndex][channel] > 1) {
            Length ex = FormatTools.getExcitationWavelength(exWaves[dataIndex][channel]);
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, seriesIndex, channel);
            }
        }
    }
}

private void setColoringMetadata(MetadataStore store, int seriesIndex, int dataIndex, 
                                int channel, int nextFilter) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channel]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channel);
    }
}

private int updateFilterReferences(MetadataStore store, int seriesIndex, int dataIndex, 
                                  int channel, int nextFilter, int nextFilterDetector, 
                                  int firstDetector) {
    Color channelColor = getChannelColor(realChannel[dataIndex][channel]);
    
    if (channelColor.getValue() != -1 && nextFilter >= 0) {
        nextFilter = handleSpecialFilterCases(store, seriesIndex, dataIndex, nextFilter, 
                                             nextFilterDetector, firstDetector);
        
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        store.setLightPathEmissionFilterRef(filterID, seriesIndex, channel, 0);
    }
    return nextFilter + 1;
}

private int handleSpecialFilterCases(MetadataStore store, int seriesIndex, int dataIndex, 
                                    int nextFilter, int nextFilterDetector, int firstDetector) {
    int updatedNextFilter = nextFilter;
    
    if (nextDetector - firstDetector != getSizeC() &&
        cutIns[dataIndex] != null && nextDetector >= cutIns[dataIndex].size()) {
        
        while (nextFilterDetector < firstDetector) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, updatedNextFilter);
            store.setFilterID(filterID, seriesIndex, updatedNextFilter);
            nextFilterDetector++;
            updatedNextFilter++;
        }
    }
    
    final List<Boolean> activeDetectors = activeDetector[dataIndex];
    while (activeDetectors != null &&
           nextFilterDetector < activeDetectors.size() &&
           !(Boolean) activeDetectors.get(nextFilterDetector)) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, updatedNextFilter);
        store.setFilterID(filterID, seriesIndex, updatedNextFilter);
        nextFilterDetector++;
        updatedNextFilter++;
    }
    
    return updatedNextFilter;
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
        
        setTimestampMetadata(store, seriesIndex, dataIndex, image);
        setExposureTimeMetadata(store, seriesIndex, dataIndex, image);
    }
}

private void setTimestampMetadata(MetadataStore store, int seriesIndex, int dataIndex, int image) {
    if (timestamps[dataIndex] != null) {
        if (timestamps[dataIndex][image] != null) {
            double timestamp = timestamps[dataIndex][image];
            if (timestamps[dataIndex][0] == acquiredDate[dataIndex]) {
                timestamp -= acquiredDate[dataIndex];
            } else if (timestamp == acquiredDate[dataIndex] && image > 0) {
                timestamp = timestamps[dataIndex][0];
            }
            store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, image);
        }
    }
}

private void setExposureTimeMetadata(MetadataStore store, int seriesIndex, int dataIndex, int image) {
    if (expTimes[dataIndex] != null) {
        int c = getZCTCoords(image)[1];
        if (expTimes[dataIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[dataIndex][c], UNITS.SECOND), seriesIndex, image);
        }
    }
}

private void processROIs(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}

private int getCountOfValidROIs(int dataIndex) {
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

// Helper class to encapsulate laser intensity processing logic
private static class LaserIntensityProcessor {
    private final List<Double> lasers;
    private final List<Double> laserIntensities;
    private final List<Boolean> active;
    private final List<Boolean> frap;
    private final String[] channelNames;
    private final int effectiveSizeC;
    private final List<Integer> validIntensities;
    private final Set<Integer> ignoredChannels;
    private final Set<Integer> channels;

    public LaserIntensityProcessor(List<Double> lasers, List<Double> laserIntensities,
                                  List<Boolean> active, List<Boolean> frap,
                                  String[] channelNames, int effectiveSizeC) {
        this.lasers = lasers;
        this.laserIntensities = laserIntensities;
        this.active = active;
        this.frap = frap;
        this.channelNames = channelNames;
        this.effectiveSizeC = effectiveSizeC;
        this.validIntensities = new ArrayList<>();
        this.ignoredChannels = new HashSet<>();
        this.channels = new HashSet<>();
    }

    public void processValidIntensities() {
        identifyValidIntensities();
        removeInvalidEntries();
        removeEntriesWithMultipleWavelengths();
    }

    private void identifyValidIntensities() {
        int size = lasers.size();
        int channel = 0;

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
    }

    private void removeInvalidEntries() {
        Set<Integer> toRemove = new HashSet<>();
        int s = validIntensities.size();
        int as = active.size();

        for (int j = 0; j < s; j++) {
            if (j < as && !active.get(j)) {
                toRemove.add(validIntensities.get(j));
            }
            int jj = j + 1;
            if (jj < s) {
                int v = validIntensities.get(j) / lasers.size();
                int vv = validIntensities.get(jj) / lasers.size();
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

    private void removeEntriesWithMultipleWavelengths() {
        Set<Integer> toRemove = new HashSet<>();
        int s = validIntensities.size();

        for (int j = 0; j < s; j++) {
            int jj = j + 1;
            if (jj < s) {
                int v = validIntensities.get(j) / lasers.size();
                int vv = validIntensities.get(jj) / lasers.size();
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

    public boolean shouldUseNames() {
        if (channelNames == null) {
            return true;
        }
        
        for (String name : channelNames) {
            if (name != null && !name.equals("")) {
                return hasOnlyFRAPChannels();
            }
        }
        return true;
    }

    private boolean hasOnlyFRAPChannels() {
        if (frap == null) {
            return false;
        }
        
        for (Boolean isFRAP : frap) {
            if (!isFRAP) {
                return false;
            }
        }
        return true;
    }

    public List<Integer> getValidIntensities() {
        return validIntensities;
    }
}