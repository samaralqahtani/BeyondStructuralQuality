private void initMetadata(String xml) throws FormatException, IOException {
    try {
        initializeOMEXMLService();
    } catch (DependencyException | ServiceException exc) {
        throw new FormatException("Could not create OME-XML store.", exc);
    }

    MetadataStore store = makeFilterMetadata();
    xml = prepareXML(xml);
    translateMetadata(getMetadataRoot(xml));
    processImageNames();
    initializeChannelMapping();
    MetadataTools.populatePixels(store, this, true, false);
    processSeriesMetadata(store);
}

private void initializeOMEXMLService() throws DependencyException, ServiceException {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
}

private String prepareXML(String xml) {
    xml = "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + xml + "</LEICA>";
    return XMLTools.sanitizeXML(xml);
}

private void processImageNames() {
    for (int i = 0; i < imageNames.length; i++) {
        setSeries(i);
        addSeriesMeta("Image name", imageNames[i]);
    }
    setSeries(0);
}

private void initializeChannelMapping() {
    realChannel = new int[tileCount.length][];
    int nextLut = 0;

    for (int i = 0; i < core.size(); i++) {
        int index = getTileIndex(i);
        if (realChannel[index] != null) continue;

        CoreMetadata ms = core.get(i);
        realChannel[index] = new int[ms.sizeC];
        assignChannelPriorities(ms, index, nextLut);
        sortChannels(ms, index);
    }
}

private void assignChannelPriorities(CoreMetadata ms, int index, int nextLut) {
    for (int q = 0; q < ms.sizeC; q++) {
        String lut = nextLut < lutNames.size() ? lutNames.get(nextLut++).toLowerCase() : "";
        if (!CHANNEL_PRIORITIES.containsKey(lut)) lut = "";
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, Integer.MAX_VALUE);
    }
}

private void sortChannels(CoreMetadata ms, int index) {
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
        processInstrumentMetadata(store, i);
        processObjectiveMetadata(store, i);
        processFilterSettings(store, i);
        processLaserSettings(store, i);
        processImageMetadata(store, i);
        processDetectorSettings(store, i);
        processPlaneMetadata(store, i);
        roiCount = processROIs(store, i, roiCount);
    }
}

private void processInstrumentMetadata(MetadataStore store, int seriesIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
    int tileIndex = getTileIndex(seriesIndex);
    store.setMicroscopeModel(microscopeModels[tileIndex], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), seriesIndex);
}

private void processObjectiveMetadata(MetadataStore store, int seriesIndex) {
    int tileIndex = getTileIndex(seriesIndex);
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

private void processFilterSettings(MetadataStore store, int seriesIndex) {
    int tileIndex = getTileIndex(seriesIndex);
    if (cutIns[tileIndex] != null && filterModels[tileIndex] != null) {
        adjustFilterSettings(tileIndex);
        for (int filter = 0; filter < cutIns[tileIndex].size(); filter++) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
            store.setFilterID(filterID, seriesIndex, filter);
            if (filterModels[tileIndex] != null && filter < filterModels[tileIndex].size()) {
                store.setFilterModel((String) filterModels[tileIndex].get(filter), seriesIndex, filter);
            }
            store.setTransmittanceRangeCutIn((Length) cutIns[tileIndex].get(filter), seriesIndex, filter);
            store.setTransmittanceRangeCutOut((Length) cutOuts[tileIndex].get(filter), seriesIndex, filter);
        }
    }
}

private void adjustFilterSettings(int tileIndex) {
    if (cutIns[tileIndex].size() >= filterModels[tileIndex].size() * 2) {
        int diff = cutIns[tileIndex].size() - filterModels[tileIndex].size();
        for (int q = 0; q < diff; q++) {
            cutIns[tileIndex].remove(filterModels[tileIndex].size());
        }
    }
}

private void processLaserSettings(MetadataStore store, int seriesIndex) {
    int tileIndex = getTileIndex(seriesIndex);
    List<Double> lasers = laserWavelength[tileIndex];
    List<Double> laserIntensities = laserIntensity[tileIndex];
    List<Boolean> active = laserActive[tileIndex];
    List<Boolean> frap = laserFrap[tileIndex];

    if (lasers != null) {
        cleanLaserWavelengths(lasers);
        assignLaserMetadata(store, seriesIndex, lasers, laserIntensities, active, frap);
    }
}

private void cleanLaserWavelengths(List<Double> lasers) {
    lasers.removeIf(wavelength -> wavelength == 0);
}

private void assignLaserMetadata(MetadataStore store, int seriesIndex, List<Double> lasers, List<Double> laserIntensities, List<Boolean> active, List<Boolean> frap) {
    for (int laser = 0; laser < lasers.size(); laser++) {
        String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
        store.setLaserID(id, seriesIndex, laser);
        store.setLaserType(LaserType.OTHER, seriesIndex, laser);
        store.setLaserLaserMedium(LaserMedium.OTHER, seriesIndex, laser);
        Length wave = FormatTools.getWavelength(lasers.get(laser));
        if (wave != null) {
            store.setLaserWavelength(wave, seriesIndex, laser);
        }
    }
}

private void processImageMetadata(MetadataStore store, int seriesIndex) {
    int tileIndex = getTileIndex(seriesIndex);
    store.setImageDescription(descriptions[tileIndex], seriesIndex);
    if (acquiredDate[tileIndex] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
            (long) (acquiredDate[tileIndex] * 1000), DateTools.COBOL,
            DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    store.setImageName(imageNames[tileIndex].trim(), seriesIndex);
    setPhysicalSizes(store, seriesIndex, tileIndex);
}

private void setPhysicalSizes(MetadataStore store, int seriesIndex, int tileIndex) {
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

private void processDetectorSettings(MetadataStore store, int seriesIndex) {
    int tileIndex = getTileIndex(seriesIndex);
    List<String> detectors = detectorModels[tileIndex];
    if (detectors != null) {
        for (int detector = 0; detector < detectors.size(); detector++) {
            String detectorID = MetadataTools.createLSID("Detector", seriesIndex, detector);
            store.setDetectorID(detectorID, seriesIndex, detector);
            store.setDetectorModel(detectors.get(detector), seriesIndex, detector);
            store.setDetectorZoom(zooms[tileIndex], seriesIndex, detector);
            store.setDetectorType(DetectorType.PMT, seriesIndex, detector);
        }
    }
}

private void processPlaneMetadata(MetadataStore store, int seriesIndex) {
    int tileIndex = getTileIndex(seriesIndex);
    for (int image = 0; image < getImageCount(); image++) {
        setPlanePositions(store, seriesIndex, image, tileIndex);
        setPlaneTimestamps(store, seriesIndex, image, tileIndex);
        setPlaneExposureTimes(store, seriesIndex, image, tileIndex);
    }
}

private void setPlanePositions(MetadataStore store, int seriesIndex, int image, int tileIndex) {
    Length xPos = posX[tileIndex];
    Length yPos = posY[tileIndex];
    if (swapXY[tileIndex]) {
        Length temp = xPos;
        xPos = yPos;
        yPos = temp;
    }
    xPos = checkFlip(flipX[tileIndex], xPos);
    yPos = checkFlip(flipY[tileIndex], yPos);

    if (xPos != null) {
        store.setPlanePositionX(xPos, seriesIndex, image);
    }
    if (yPos != null) {
        store.setPlanePositionY(yPos, seriesIndex, image);
    }
    store.setPlanePositionZ(posZ[tileIndex], seriesIndex, image);
}

private void setPlaneTimestamps(MetadataStore store, int seriesIndex, int image, int tileIndex) {
    if (timestamps[tileIndex] != null && timestamps[tileIndex][image] != null) {
        double timestamp = timestamps[tileIndex][image];
        if (timestamps[tileIndex][0] == acquiredDate[tileIndex]) {
            timestamp -= acquiredDate[tileIndex];
        }
        store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, image);
    }
}

private void setPlaneExposureTimes(MetadataStore store, int seriesIndex, int image, int tileIndex) {
    if (expTimes[tileIndex] != null) {
        int c = getZCTCoords(image)[1];
        if (expTimes[tileIndex][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[tileIndex][c], UNITS.SECOND), seriesIndex, image);
        }
    }
}

private int processROIs(MetadataStore store, int seriesIndex, int roiCount) {
    int tileIndex = getTileIndex(seriesIndex);
    if (imageROIs[tileIndex] != null) {
        for (int roi = 0; roi < imageROIs[tileIndex].length; roi++) {
            if (imageROIs[tileIndex][roi] != null) {
                imageROIs[tileIndex][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
    return roiCount;
}