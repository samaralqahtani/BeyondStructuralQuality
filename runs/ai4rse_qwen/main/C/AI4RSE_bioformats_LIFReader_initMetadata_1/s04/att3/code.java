private void initMetadata(String xml) throws FormatException, IOException {
    setupOMEXMLService();
    MetadataStore store = makeFilterMetadata();

    xml = prepareXMLString(xml);
    LOGGER.trace(xml);

    translateMetadata(getMetadataRoot(xml));
    populateImageNamesMetadata();

    realChannel = setupChannelMapping();
    MetadataTools.populatePixels(store, this, true, false);

    populateSeriesMetadata(store);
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

private void populateImageNamesMetadata() {
    for (int i = 0; i < imageNames.length; i++) {
        setSeries(i);
        addSeriesMeta("Image name", imageNames[i]);
    }
    setSeries(0);
}

private int[][] setupChannelMapping() {
    int[][] channelMapping = new int[tileCount.length][];
    int nextLut = 0;

    for (int i = 0; i < core.size(); i++) {
        int index = getTileIndex(i);
        if (channelMapping[index] != null) {
            continue;
        }
        
        CoreMetadata ms = core.get(i);
        channelMapping[index] = new int[ms.sizeC];

        for (int q = 0; q < ms.sizeC; q++) {
            String lut = getNextLutName(nextLut++);
            channelMapping[index][q] = getChannelPriority(lut);
        }

        channelMapping[index] = getSortedChannelIndices(channelMapping[index], ms.sizeC);
    }
    
    return channelMapping;
}

private String getNextLutName(int lutIndex) {
    return lutIndex < lutNames.size() ? lutNames.get(lutIndex).toLowerCase() : "";
}

private int getChannelPriority(String lut) {
    return CHANNEL_PRIORITIES.containsKey(lut) ? CHANNEL_PRIORITIES.get(lut) : 0;
}

private int[] getSortedChannelIndices(int[] channelPriorities, int sizeC) {
    int[] sorted = new int[sizeC];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        int min = Integer.MAX_VALUE;
        int minIndex = -1;
        for (int n = 0; n < sizeC; n++) {
            if (channelPriorities[n] < min && !DataTools.containsValue(sorted, n)) {
                min = channelPriorities[n];
                minIndex = n;
            }
        }
        sorted[q] = minIndex;
    }
    
    return sorted;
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
    
    populateFiltersMetadata(store, seriesIndex, dataIndex);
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
    setupLaserDefinitions(store, seriesIndex, dataIndex, lasers);
    
    Set<Integer> ignoredChannels = new HashSet<>();
    final List<Integer> validIntensities = new ArrayList<>();
    
    processLaserIntensities(dataIndex, lasers, ignoredChannels, validIntensities);
    removeInvalidEntries(dataIndex, ignoredChannels, validIntensities);
    
    boolean noNames = checkIfNoChannelNames(dataIndex);
    if (!noNames && laserFrap[dataIndex] != null) {
        for (int k = 0; k < laserFrap[dataIndex].size(); k++) {
            if (!((Boolean) laserFrap[dataIndex].get(k)).booleanValue()) {
                noNames = true;
                break;
            }
        }
    }
    
    int nextChannel = 0;
    int nextFilter = 0;
    
    applyValidIntensities(store, seriesIndex, dataIndex, lasers, validIntensities, 
                         ignoredChannels, noNames, nextChannel, nextFilter);
}

private void removeZeroWavelengthLasers(List<Double> lasers) {
    int laserIndex = 0;
    while (laserIndex < lasers.size()) {
        if ((Double) lasers.get(laserIndex) == 0) {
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
        
        Double wavelength = (Double) lasers.get(laser);
        Length wave = FormatTools.getWavelength(wavelength);
        if (wave != null) {
            store.setLaserWavelength(wave, seriesIndex, laser);
        }
    }
}

private void processLaserIntensities(int dataIndex, List<Double> lasers, Set<Integer> ignoredChannels, 
                                   List<Integer> validIntensities) {
    final List<Double> laserIntensities = laserIntensity[dataIndex];
    final List<Boolean> active = laserActive[dataIndex];
    int size = lasers.size();
    
    Set<Integer> channels = new HashSet<>();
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

private void removeInvalidEntries(int dataIndex, Set<Integer> ignoredChannels, List<Integer> validIntensities) {
    Set<Integer> toRemove = new HashSet<>();
    int s = validIntensities.size();
    List<Boolean> active = laserActive[dataIndex];

    for (int j = 0; j < s; j++) {
        if (j < active.size() && !((Boolean) active.get(j)).booleanValue()) {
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
                ignoredChannels.add(v);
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

private void applyValidIntensities(MetadataStore store, int seriesIndex, int dataIndex, 
                                 List<Double> lasers, List<Integer> validIntensities, 
                                 Set<Integer> ignoredChannels, boolean noNames, 
                                 int nextChannel, int nextFilter) {
    for (int k = 0; k < validIntensities.size(); k++) {
        int laserArrayIndex = validIntensities.get(k);
        double intensity = (Double) laserIntensity[dataIndex].get(laserArrayIndex);
        int laser = laserArrayIndex % lasers.size();
        Double wavelength = (Double) lasers.get(laser);
        if (wavelength != 0) {
            while (ignoredChannels.contains(nextChannel)) {
                nextChannel++;
            }
            while (channelNames != null && nextChannel < getEffectiveSizeC() &&
              channelNames[dataIndex] != null &&
              ((channelNames[dataIndex][nextChannel] == null ||
              channelNames[dataIndex][nextChannel].equals("")) && !noNames))
            {
                nextChannel++;
            }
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
                    if (cutIns[dataIndex] == null || nextFilter >= cutIns[dataIndex].size()) {
                        continue;
                    }
                    Double cutIn =
                      (Double) ((Length) cutIns[dataIndex].get(nextFilter)).value(UNITS.NANOMETER);
                    while (cutIn - wavelength > 20) {
                        nextFilter++;
                        if (nextFilter < cutIns[dataIndex].size()) {
                            cutIn = (Double) ((Length)
                              cutIns[dataIndex].get(nextFilter)).value(UNITS.NANOMETER);
                        }
                        else {
                            break;
                        }
                    }
                    if (nextFilter < cutIns[dataIndex].size()) {
                        String fid =
                          MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
                        nextFilter++;
                    }
                }
            }
        }
    }
}

private void populateImagePropertiesMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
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
    final List<String> detectors = (List<String>) detectorModels[dataIndex];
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
            if (detectorIndex >= 0 && detectorIndex < activeDetector[dataIndex].size() &&
                ((Boolean) activeDetector[dataIndex].get(detectorIndex)).booleanValue() &&
                detectorOffsets[dataIndex] != null && nextChannel < detectorOffsets[dataIndex].length) {
                store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
            }
        }
    }
}

private void populateChannelsMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<Boolean> activeDetectors = (List<Boolean>) activeDetector[dataIndex];
    int firstDetector = activeDetectors == null ? 0 : activeDetectors.size() - getEffectiveSizeC();
    int nextDetector = firstDetector;
    int nextFilter = 0;
    int nextFilterDetector = 0;

    if (activeDetectors != null &&
        activeDetectors.size() > cutIns[dataIndex].size() &&
        activeDetectors.size() > 1 &&
        ((Boolean) activeDetectors.get(activeDetectors.size() - 1)).booleanValue() &&
        ((Boolean) activeDetectors.get(activeDetectors.size() - 2)).booleanValue())
    {
        nextFilterDetector = activeDetectors.size() - cutIns[dataIndex].size();

        if (cutIns[dataIndex].size() > filterModels[dataIndex].size()) {
            nextFilterDetector += filterModels[dataIndex].size();
            nextFilter += filterModels[dataIndex].size();
        }
    }

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        nextDetector = processChannelDetector(store, seriesIndex, dataIndex, activeDetectors, 
                              firstDetector, nextDetector, c);
        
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

        Color channelColor = getChannelColor(realChannel[dataIndex][c]);
        if (!isRGB()) {
            store.setChannelColor(channelColor, seriesIndex, c);
        }

        if (channelColor.getValue() != -1 && nextFilter >= 0) {
            nextFilter = updateFilterReferences(store, seriesIndex, dataIndex, activeDetectors, 
                                  firstDetector, nextFilterDetector, nextFilter, c);
            nextFilterDetector++;
        }
    }
}

private int processChannelDetector(MetadataStore store, int seriesIndex, int dataIndex, 
                                  List<Boolean> activeDetectors, int firstDetector, 
                                  int nextDetector, int channelIndex) {
    if (activeDetectors != null) {
        while (nextDetector >= 0 && nextDetector < activeDetectors.size() &&
               !((Boolean) activeDetectors.get(nextDetector)).booleanValue()) {
            nextDetector++;
        }
        
        if (nextDetector < activeDetectors.size() && detectorModels[dataIndex] != null &&
            nextDetector - firstDetector < ((List<?>) detectorModels[dataIndex]).size()) {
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
    return nextDetector;
}

private int updateFilterReferences(MetadataStore store, int seriesIndex, int dataIndex, 
                                  List<Boolean> activeDetectors, int firstDetector, 
                                  int nextFilterDetector, int nextFilter, int channelIndex) {
    if (nextFilterDetector < firstDetector) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        nextFilterDetector++;
        nextFilter++;
    }
    
    while (activeDetectors != null && nextFilterDetector < activeDetectors.size() &&
           !((Boolean) activeDetectors.get(nextFilterDetector)).booleanValue()) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
        store.setFilterID(filterID, seriesIndex, nextFilter);
        nextFilterDetector++;
        nextFilter++;
    }
    
    String filterID = MetadataTools.createLSID("Filter", seriesIndex, nextFilter);
    store.setFilterID(filterID, seriesIndex, nextFilter);
    store.setLightPathEmissionFilterRef(filterID, seriesIndex, channelIndex, 0);
    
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
        
        processTimestamps(store, seriesIndex, dataIndex, image);
        processExposureTimes(store, seriesIndex, dataIndex, image);
    }
}

private void processTimestamps(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    if (timestamps[dataIndex] != null && timestamps[dataIndex][imageIndex] != null) {
        double timestamp = (Double) timestamps[dataIndex][imageIndex];
        if (timestamps[dataIndex][0] == acquiredDate[dataIndex]) {
            timestamp -= acquiredDate[dataIndex];
        } else if (timestamp == acquiredDate[dataIndex] && imageIndex > 0) {
            timestamp = (Double) timestamps[dataIndex][0];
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

private void populateROIsMetadata(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}