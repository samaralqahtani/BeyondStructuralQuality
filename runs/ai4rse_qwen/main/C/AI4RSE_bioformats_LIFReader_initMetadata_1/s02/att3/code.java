private void initMetadata(String xml) throws FormatException, IOException {
    initializeOMEXMLService();
    MetadataStore store = makeFilterMetadata();

    xml = wrapAndSanitizeXML(xml);
    LOGGER.trace(xml);

    translateMetadata(getMetadataRoot(xml));
    populateImageNamesMetadata();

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

private void populateImageNamesMetadata() {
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
        String lut = getLutName(startLutIndex + q);
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, 0);
    }

    realChannel[index] = getSortedChannelIndices(realChannel[index]);
}

private int getCoreIndexForTile(int tileIndex) {
    for (int i = 0; i < core.size(); i++) {
        if (getTileIndex(i) == tileIndex) {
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

private int[] getSortedChannelIndices(int[] priorities) {
    int[] sorted = new int[priorities.length];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        sorted[q] = findNextMinimumIndex(priorities, sorted, q);
    }
    return sorted;
}

private int findNextMinimumIndex(int[] priorities, int[] sorted, int currentIndex) {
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

private void populateSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);
        
        populateInstrumentMetadata(store, i, index);
        populateImageMetadata(store, i, index);
        populatePixelsMetadata(store, i, index);
        populateDetectorsMetadata(store, i, index);
        populateChannelsMetadata(store, i, index);
        populatePlanesMetadata(store, i, index);
        populateROIsMetadata(store, i, index, roiCount);
    }
}

private void populateInstrumentMetadata(MetadataStore store, int series, int index) {
    String instrumentID = MetadataTools.createLSID("Instrument", series);
    store.setInstrumentID(instrumentID, series);

    store.setMicroscopeModel(microscopeModels[index], series);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), series);

    String objectiveID = MetadataTools.createLSID("Objective", series, 0);
    store.setObjectiveID(objectiveID, series, 0);
    store.setObjectiveLensNA(lensNA[index], series, 0);
    store.setObjectiveSerialNumber(serialNumber[index], series, 0);
    
    if (magnification[index] != null) {
        store.setObjectiveNominalMagnification(magnification[index], series, 0);
    }
    
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersions[index]), series, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(corrections[index]), series, 0);
    store.setObjectiveModel(objectiveModels[index], series, 0);
    
    populateFiltersMetadata(store, series, index);
    populateLasersMetadata(store, series, index);
}

private void populateFiltersMetadata(MetadataStore store, int series, int index) {
    if (cutIns[index] == null || filterModels[index] == null) {
        return;
    }
    
    if (cutIns[index].size() >= filterModels[index].size() * 2) {
        int diff = cutIns[index].size() - filterModels[index].size();
        for (int q = 0; q < diff; q++) {
            cutIns[index].remove(filterModels[index].size());
        }
    }
    
    for (int filter = 0; filter < cutIns[index].size(); filter++) {
        String filterID = MetadataTools.createLSID("Filter", series, filter);
        store.setFilterID(filterID, series, filter);
        
        if (filterModels[index] != null && filter < filterModels[index].size()) {
            store.setFilterModel((String) filterModels[index].get(filter), series, filter);
        }
        
        store.setTransmittanceRangeCutIn((Length) cutIns[index].get(filter), series, filter);
        store.setTransmittanceRangeCutOut((Length) cutOuts[index].get(filter), series, filter);
    }
}

private void populateLasersMetadata(MetadataStore store, int series, int index) throws FormatException {
    final List<Double> lasers = laserWavelength[index];
    final List<Double> laserIntensities = laserIntensity[index];
    final List<Boolean> active = laserActive[index];
    final List<Boolean> frap = laserFrap[index];
    
    if (lasers == null) {
        return;
    }
    
    // Remove zero wavelength lasers
    int laserIndex = 0;
    while (laserIndex < lasers.size()) {
        if (lasers.get(laserIndex) == 0) {
            lasers.remove(laserIndex);
        } else {
            laserIndex++;
        }
    }
    
    // Create laser light sources
    for (int laser = 0; laser < lasers.size(); laser++) {
        String id = MetadataTools.createLSID("LightSource", series, laser);
        store.setLaserID(id, series, laser);
        store.setLaserType(LaserType.OTHER, series, laser);
        store.setLaserLaserMedium(LaserMedium.OTHER, series, laser);
        
        Double wavelength = lasers.get(laser);
        Length wave = FormatTools.getWavelength(wavelength);
        if (wave != null) {
            store.setLaserWavelength(wave, series, laser);
        }
    }
    
    // Process laser intensities and channel assignments
    processLaserIntensities(store, series, index, lasers, laserIntensities, active, frap);
}

private void processLaserIntensities(MetadataStore store, int series, int index, 
        List<Double> lasers, List<Double> laserIntensities, List<Boolean> active, List<Boolean> frap) {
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
    
    // Remove channels without valid intensities
    ignoredChannels.removeAll(channels);
    
    // Remove entries if channel has 2 wavelengths (e.g., 30% 458 70% 633)
    int s = validIntensities.size();
    Set<Integer> toRemove = new HashSet<>();
    int as = active.size();
    
    for (int j = 0; j < s; j++) {
        if (j < as && !active.get(j)) {
            toRemove.add(validIntensities.get(j));
        }
        
        int jj = j + 1;
        if (jj < s) {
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
    
    boolean noNames = checkIfNoChannelNames(index);
    
    if (!noNames && frap != null) {
        for (int k = 0; k < frap.size(); k++) {
            if (!frap.get(k)) {
                noNames = true;
                break;
            }
        }
    }
    
    assignLaserIntensitiesToChannels(store, series, index, lasers, laserIntensities, 
                                   validIntensities, ignoredChannels, noNames);
}

private boolean checkIfNoChannelNames(int index) {
    boolean noNames = true;
    if (channelNames[index] != null) {
        for (String name : channelNames[index]) {
            if (name != null && !name.equals("")) {
                noNames = false;
                break;
            }
        }
    }
    return noNames;
}

private void assignLaserIntensitiesToChannels(MetadataStore store, int series, int index,
        List<Double> lasers, List<Double> laserIntensities, List<Integer> validIntensities,
        Set<Integer> ignoredChannels, boolean noNames) {
    int nextChannel = 0;
    int nextFilter = 0;
    
    for (int k = 0; k < validIntensities.size(); k++, nextChannel++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = laserIntensities.get(laserArrayIndex);
        int laser = laserArrayIndex % lasers.size();
        Double wavelength = lasers.get(laser);
        
        if (wavelength != 0) {
            while (ignoredChannels.contains(nextChannel)) {
                nextChannel++;
            }
            
            while (channelNames != null && nextChannel < getEffectiveSizeC() &&
                   channelNames[index] != null &&
                   ((channelNames[index][nextChannel] == null ||
                     channelNames[index][nextChannel].equals("")) && !noNames)) {
                nextChannel++;
            }
            
            if (nextChannel < getEffectiveSizeC()) {
                String id = MetadataTools.createLSID("LightSource", series, laser);
                store.setChannelLightSourceSettingsID(id, series, nextChannel);
                store.setChannelLightSourceSettingsAttenuation(
                    new PercentFraction((float) intensity / 100f), series, nextChannel);

                Length ex = FormatTools.getExcitationWavelength(wavelength);
                if (ex != null) {
                    store.setChannelExcitationWavelength(ex, series, nextChannel);
                }

                if (wavelength > 0) {
                    assignEmissionFilter(store, series, index, nextChannel, wavelength, nextFilter);
                }
            }
        }
    }
}

private void assignEmissionFilter(MetadataStore store, int series, int index, int channel,
        Double wavelength, int nextFilter) {
    if (cutIns[index] == null || nextFilter >= cutIns[index].size()) {
        return;
    }
    
    Double cutIn = ((Length) cutIns[index].get(nextFilter))
        .value(UNITS.NANOMETER).doubleValue();
    
    while (cutIn - wavelength > 20) {
        nextFilter++;
        if (nextFilter < cutIns[index].size()) {
            cutIn = ((Length) cutIns[index].get(nextFilter))
                .value(UNITS.NANOMETER).doubleValue();
        } else {
            break;
        }
    }
    
    if (nextFilter < cutIns[index].size()) {
        String fid = MetadataTools.createLSID("Filter", series, nextFilter);
        store.setLightPathEmissionFilterRef(fid, series, channel, 0);
    }
}

private void populateImageMetadata(MetadataStore store, int series, int index) {
    store.setImageInstrumentRef(MetadataTools.createLSID("Instrument", series), series);
    store.setObjectiveSettingsID(MetadataTools.createLSID("Objective", series, 0), series);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[index], series);

    store.setImageDescription(descriptions[index], series);
    
    if (acquiredDate[index] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
            (long) (acquiredDate[index] * 1000), DateTools.COBOL,
            DateTools.ISO8601_FORMAT, false)), series);
    }
    
    store.setImageName(imageNames[index].trim(), series);
}

private void populatePixelsMetadata(MetadataStore store, int series, int index) {
    Length sizeX = FormatTools.getPhysicalSizeX(physicalSizeXs.get(index));
    Length sizeY = FormatTools.getPhysicalSizeY(physicalSizeYs.get(index));
    Length sizeZ = FormatTools.getPhysicalSizeZ(zSteps[index]);

    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, series);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, series);
    }
    if (sizeZ != null) {
        store.setPixelsPhysicalSizeZ(sizeZ, series);
    }
    if (tSteps[index] != null) {
        store.setPixelsTimeIncrement(new Time(tSteps[index], UNITS.SECOND), series);
    }
}

private void populateDetectorsMetadata(MetadataStore store, int series, int index) {
    final List<String> detectors = detectorModels[index];
    if (detectors == null) return;

    int nextChannel = 0;
    int start = Math.max(0, detectors.size() - getEffectiveSizeC());
    
    for (int detector = start; detector < detectors.size(); detector++) {
        populateSingleDetector(store, series, index, detector, start, nextChannel++);
    }
}

private void populateSingleDetector(MetadataStore store, int series, int index, 
        int detectorIndex, int startIndex, int channelIndex) {
    int dIndex = detectorIndex - startIndex;
    String detectorID = MetadataTools.createLSID("Detector", series, dIndex);
    store.setDetectorID(detectorID, series, dIndex);
    store.setDetectorModel((String) detectorModels[index].get(detectorIndex), series, dIndex);
    store.setDetectorZoom(zooms[index], series, dIndex);
    store.setDetectorType(DetectorType.PMT, series, dIndex);

    if (shouldSetDetectorOffset(index, channelIndex)) {
        store.setDetectorOffset(detectorOffsets[index][channelIndex], series, dIndex);
    }
}

private boolean shouldSetDetectorOffset(int index, int channelIndex) {
    return activeDetector[index] != null &&
           activeDetector[index].size() >= getEffectiveSizeC() &&
           channelIndex < detectorOffsets[index].length;
}

private void populateChannelsMetadata(MetadataStore store, int series, int index) {
    List<Boolean> activeDetectors = activeDetector[index];
    int firstDetector = calculateFirstDetector(activeDetectors);
    int nextDetector = firstDetector;
    int[] filterIndices = calculateFilterIndices(index, activeDetectors);

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        populateSingleChannel(store, series, index, c, activeDetectors, 
                             nextDetector++, firstDetector, filterIndices);
    }
}

private int calculateFirstDetector(List<Boolean> activeDetectors) {
    return activeDetectors == null ? 0 : Math.max(0, activeDetectors.size() - getEffectiveSizeC());
}

private int[] calculateFilterIndices(int index, List<Boolean> activeDetectors) {
    int nextFilter = 0;
    int nextFilterDetector = 0;

    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[index].size() &&
        activeDetectors.size() > 1 &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 1)) &&
        Boolean.TRUE.equals(activeDetectors.get(activeDetectors.size() - 2))) {
        
        nextFilterDetector = activeDetectors.size() - cutIns[index].size();
        
        if (cutIns[index].size() > filterModels[index].size()) {
            nextFilterDetector += filterModels[index].size();
            nextFilter += filterModels[index].size();
        }
    }
    
    return new int[]{nextFilter, nextFilterDetector};
}

private void populateSingleChannel(MetadataStore store, int series, int index, int channel,
        List<Boolean> activeDetectors, int nextDetector, int firstDetector, int[] filterIndices) {
    
    if (activeDetectors != null && nextDetector < activeDetectors.size()) {
        populateChannelDetectorSettings(store, series, index, channel, 
                                       nextDetector, firstDetector);
    }

    populateChannelProperties(store, series, index, channel);
    populateChannelColor(store, series, index, channel);
    populateChannelFilter(store, series, index, channel, filterIndices);
}

private void populateChannelDetectorSettings(MetadataStore store, int series, int index, 
        int channel, int nextDetector, int firstDetector) {
    String detectorID = MetadataTools.createLSID("Detector", series, nextDetector - firstDetector);
    store.setDetectorSettingsID(detectorID, series, channel);

    if (detectorOffsets[index] != null && channel < detectorOffsets[index].length) {
        store.setDetectorSettingsOffset(detectorOffsets[index][channel], series, channel);
    }

    if (gains[index] != null) {
        store.setDetectorSettingsGain(gains[index][channel], series, channel);
    }
}

private void populateChannelProperties(MetadataStore store, int series, int index, int channel) {
    if (channelNames[index] != null) {
        store.setChannelName(channelNames[index][channel], series, channel);
    }
    
    if (pinholes[index] != null) {
        store.setChannelPinholeSize(new Length(pinholes[index], UNITS.MICROMETER), series, channel);
    }
    
    if (exWaves[index] != null && exWaves[index][channel] != null && exWaves[index][channel] > 1) {
        Length ex = FormatTools.getExcitationWavelength(exWaves[index][channel]);
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, series, channel);
        }
    }
}

private void populateChannelColor(MetadataStore store, int series, int index, int channel) {
    Color channelColor = getChannelColor(realChannel[index][channel]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, series, channel);
    }
}

private void populateChannelFilter(MetadataStore store, int series, int index, int channel,
        int[] filterIndices) {
    int nextFilter = filterIndices[0];
    int nextFilterDetector = filterIndices[1];
    
    List<Boolean> activeDetectors = activeDetector[index];
    int firstDetector = calculateFirstDetector(activeDetectors);
    int effectiveSizeC = getEffectiveSizeC();
    
    Color channelColor = getChannelColor(realChannel[index][channel]);
    if (channelColor.getValue() != -1 && nextFilter >= 0) {
        if (activeDetectors != null) {
            if (nextFilterDetector < activeDetectors.size()) {
                while (nextFilterDetector < activeDetectors.size() &&
                       !Boolean.TRUE.equals(activeDetectors.get(nextFilterDetector))) {
                    String filterID = MetadataTools.createLSID("Filter", series, nextFilter);
                    store.setFilterID(filterID, series, nextFilter);
                    nextFilterDetector++;
                    nextFilter++;
                }
                
                if (nextFilterDetector < activeDetectors.size()) {
                    String filterID = MetadataTools.createLSID("Filter", series, nextFilter);
                    store.setFilterID(filterID, series, nextFilter);
                    store.setLightPathEmissionFilterRef(filterID, series, channel, 0);
                    nextFilterDetector++;
                    nextFilter++;
                }
            }
        }
    }
    
    filterIndices[0] = nextFilter;
    filterIndices[1] = nextFilterDetector;
}

private void populatePlanesMetadata(MetadataStore store, int series, int index) {
    for (int image = 0; image < getImageCount(); image++) {
        populateSinglePlane(store, series, index, image);
    }
}

private void populateSinglePlane(MetadataStore store, int series, int index, int image) {
    Length xPos = calculatePlaneXPosition(index, series);
    Length yPos = calculatePlaneYPosition(index, series);

    if (xPos != null) {
        store.setPlanePositionX(xPos, series, image);
    }
    if (yPos != null) {
        store.setPlanePositionY(yPos, series, image);
    }
    store.setPlanePositionZ(posZ[index], series, image);

    populatePlaneTimestamp(store, series, index, image);
    populatePlaneExposureTime(store, series, index, image);
}

private Length calculatePlaneXPosition(int index, int series) {
    Length xPos = posX[index];
    if (series < fieldPosX.size() && fieldPosX.get(series) != null) {
        xPos = fieldPosX.get(series);
    }
    
    if (swapXY[index]) {
        Length temp = xPos;
        xPos = posY[index];
        yPos = temp;
    }
    
    return checkFlip(flipX[index], xPos);
}

private Length calculatePlaneYPosition(int index, int series) {
    Length yPos = posY[index];
    if (series < fieldPosY.size() && fieldPosY.get(series) != null) {
        yPos = fieldPosY.get(series);
    }
    
    if (swapXY[index]) {
        yPos = posX[index];
    }
    
    return checkFlip(flipY[index], yPos);
}

private void populatePlaneTimestamp(MetadataStore store, int series, int index, int image) {
    if (timestamps[index] != null && timestamps[index][image] != null) {
        double timestamp = calculateAdjustedTimestamp(index, image);
        store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), series, image);
    }
}

private double calculateAdjustedTimestamp(int index, int image) {
    double timestamp = timestamps[index][image];
    if (timestamps[index][0] == acquiredDate[index]) {
        timestamp -= acquiredDate[index];
    } else if (timestamp == acquiredDate[index] && image > 0) {
        timestamp = timestamps[index][0];
    }
    return timestamp;
}

private void populatePlaneExposureTime(MetadataStore store, int series, int index, int image) {
    if (expTimes[index] != null) {
        int channel = getZCTCoords(image)[1];
        if (channel < expTimes[index].length && expTimes[index][channel] != null) {
            store.setPlaneExposureTime(new Time(expTimes[index][channel], UNITS.SECOND), series, image);
        }
    }
}

private void populateROIsMetadata(MetadataStore store, int series, int index, int roiCount) {
    if (imageROIs[index] != null) {
        for (int roi = 0; roi < imageROIs[index].length; roi++) {
            if (imageROIs[index][roi] != null) {
                imageROIs[index][roi].storeROI(store, series, roiCount++, roi);
            }
        }
    }
}