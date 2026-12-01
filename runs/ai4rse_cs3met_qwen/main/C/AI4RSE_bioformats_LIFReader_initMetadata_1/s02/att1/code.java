private void initMetadata(String xml) throws FormatException, IOException {
    setupOMEXMLService();
    MetadataStore store = makeFilterMetadata();

    xml = wrapAndSanitizeXML(xml);
    LOGGER.trace(xml);

    translateMetadata(getMetadataRoot(xml));
    addImageNameMetadata();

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

private String wrapAndSanitizeXML(String xml) {
    xml = "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + xml + "</LEICA>";
    return XMLTools.sanitizeXML(xml);
}

private void addImageNameMetadata() {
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

        assignChannelPriorities(index, ms, nextLut);
        sortChannelsByPriority(index, ms);
    }
}

private void assignChannelPriorities(int index, CoreMetadata ms, int nextLut) {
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
        sorted[q] = findNextMinimumChannel(index, ms, sorted);
    }
}

private int findNextMinimumChannel(int index, CoreMetadata ms, int[] sorted) {
    int min = Integer.MAX_VALUE;
    int minIndex = -1;
    for (int n = 0; n < ms.sizeC; n++) {
        if (realChannel[index][n] < min && !DataTools.containsValue(sorted, n)) {
            min = realChannel[index][n];
            minIndex = n;
        }
    }
    return minIndex;
}

private void processSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        int index = getTileIndex(i);

        processInstrumentMetadata(store, i, index);
        processLasersAndFilters(store, i, index);
        processImageMetadata(store, i, index);
        processDetectors(store, i, index);
        processChannels(store, i, index);
        processPlanes(store, i, index);
        processROIs(store, i, index, roiCount++);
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
        processLaserLines(store, seriesIndex, dataIndex);
    }
}

private void processFilters(MetadataStore store, int seriesIndex, int dataIndex) {
    adjustCutInsForFilters(dataIndex);
    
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

private void adjustCutInsForFilters(int dataIndex) {
    if (cutIns[dataIndex].size() >= filterModels[dataIndex].size() * 2) {
        int diff = cutIns[dataIndex].size() - filterModels[dataIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[dataIndex].remove(filterModels[dataIndex].size());
        }
    }
}

private void processLaserLines(MetadataStore store, int seriesIndex, int dataIndex) {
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
    int laserIndex = 0;
    while (laserIndex < lasers.size()) {
        if (lasers.get(laserIndex) == 0) {
            lasers.remove(laserIndex);
        } else {
            laserIndex++;
        }
    }
}

private void processImageMetadata(MetadataStore store, int seriesIndex, int dataIndex) {
    store.setImageInstrumentRef(MetadataTools.createLSID("Instrument", seriesIndex), seriesIndex);
    store.setObjectiveSettingsID(MetadataTools.createLSID("Objective", seriesIndex, 0), seriesIndex);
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

private void processDetectors(MetadataStore store, int seriesIndex, int dataIndex) {
    final List<String> detectors = detectorModels[dataIndex];
    if (detectors == null) return;

    int nextChannel = 0;
    int start = Math.max(0, detectors.size() - getEffectiveSizeC());
    
    for (int detector = start; detector < detectors.size(); detector++) {
        processSingleDetector(store, seriesIndex, dataIndex, detectors, nextChannel, start, detector);
    }
}

private void processSingleDetector(MetadataStore store, int seriesIndex, int dataIndex, 
                                   List<String> detectors, int nextChannel, int start, int detector) {
    int dIndex = detector - start;
    String detectorID = MetadataTools.createLSID("Detector", seriesIndex, dIndex);
    store.setDetectorID(detectorID, seriesIndex, dIndex);
    store.setDetectorModel(detectors.get(detector), seriesIndex, dIndex);
    store.setDetectorZoom(zooms[dataIndex], seriesIndex, dIndex);
    store.setDetectorType(DetectorType.PMT, seriesIndex, dIndex);

    if (shouldSetDetectorOffset(dataIndex, nextChannel)) {
        store.setDetectorOffset(detectorOffsets[dataIndex][nextChannel++], seriesIndex, dIndex);
    }
}

private boolean shouldSetDetectorOffset(int dataIndex, int nextChannel) {
    return activeDetector[dataIndex] != null &&
           activeDetector[dataIndex].size() - getEffectiveSizeC() + nextChannel < activeDetector[dataIndex].size() &&
           (Boolean) activeDetector[dataIndex].get(activeDetector[dataIndex].size() - getEffectiveSizeC() + nextChannel) &&
           detectorOffsets[dataIndex] != null &&
           nextChannel < detectorOffsets[dataIndex].length;
}

private void processChannels(MetadataStore store, int seriesIndex, int dataIndex) {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        processSingleChannel(store, seriesIndex, dataIndex, c);
    }
}

private void processSingleChannel(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex) {
    if (channelNames[dataIndex] != null) {
        store.setChannelName(channelNames[dataIndex][channelIndex], seriesIndex, channelIndex);
    }
    
    if (pinholes[dataIndex] != null) {
        store.setChannelPinholeSize(new Length(pinholes[dataIndex], UNITS.MICROMETER), seriesIndex, channelIndex);
    }
    
    setChannelExcitationWavelength(store, seriesIndex, dataIndex, channelIndex);
    
    // channel coloring is implicit if the image is stored as RGB
    Color channelColor = getChannelColor(realChannel[dataIndex][channelIndex]);
    if (!isRGB()) {
        store.setChannelColor(channelColor, seriesIndex, channelIndex);
    }
}

private void setChannelExcitationWavelength(MetadataStore store, int seriesIndex, int dataIndex, int channelIndex) {
    if (exWaves[dataIndex] != null && exWaves[dataIndex][channelIndex] != null && exWaves[dataIndex][channelIndex] > 1) {
        Length ex = FormatTools.getExcitationWavelength(exWaves[dataIndex][channelIndex]);
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, seriesIndex, channelIndex);
        }
    }
}

private void processPlanes(MetadataStore store, int seriesIndex, int dataIndex) {
    for (int image = 0; image < getImageCount(); image++) {
        processSinglePlane(store, seriesIndex, dataIndex, image);
    }
}

private void processSinglePlane(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
    Length xPos = calculatePlaneXPosition(dataIndex);
    Length yPos = calculatePlaneYPosition(dataIndex);
    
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
    
    setPlaneTimestamp(store, seriesIndex, dataIndex, imageIndex);
    setPlaneExposureTime(store, seriesIndex, dataIndex, imageIndex);
}

private Length calculatePlaneXPosition(int dataIndex) {
    if (dataIndex < fieldPosX.size() && fieldPosX.get(dataIndex) != null) {
        return fieldPosX.get(dataIndex);
    }
    return posX[dataIndex];
}

private Length calculatePlaneYPosition(int dataIndex) {
    if (dataIndex < fieldPosY.size() && fieldPosY.get(dataIndex) != null) {
        return fieldPosY.get(dataIndex);
    }
    return posY[dataIndex];
}

private void setPlaneTimestamp(MetadataStore store, int seriesIndex, int dataIndex, int imageIndex) {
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

private void processROIs(MetadataStore store, int seriesIndex, int dataIndex, int roiCount) {
    if (imageROIs[dataIndex] != null) {
        for (int roi = 0; roi < imageROIs[dataIndex].length; roi++) {
            if (imageROIs[dataIndex][roi] != null) {
                imageROIs[dataIndex][roi].storeROI(store, seriesIndex, roiCount, roi);
            }
        }
    }
}