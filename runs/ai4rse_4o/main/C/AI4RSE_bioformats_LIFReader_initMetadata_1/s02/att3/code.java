private void initMetadata(String xml) throws FormatException, IOException {
    try {
        initializeOMEXMLService();
    } catch (DependencyException | ServiceException exc) {
        throw new FormatException("Could not create OME-XML store.", exc);
    }

    MetadataStore store = makeFilterMetadata();
    xml = prepareXML(xml);
    LOGGER.trace(xml);

    try {
        translateMetadata(getMetadataRoot(xml));
    } catch (FormatException e) {
        throw new FormatException("Error translating metadata.", e);
    }

    processImageNames(store);
    setupChannelMapping();
    MetadataTools.populatePixels(store, this, true, false);

    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        try {
            processInstrumentMetadata(store, i);
            processObjectiveMetadata(store, i);
            processFilterMetadata(store, i);
            processLaserMetadata(store, i);
            processImageMetadata(store, i);
            processDetectorMetadata(store, i);
            processChannelMetadata(store, i);
            processPlaneMetadata(store, i);
            processROIMetadata(store, i, roiCount);
        } catch (FormatException e) {
            throw new FormatException("Error processing metadata for series " + i, e);
        }
    }
}

private void initializeOMEXMLService() throws DependencyException, ServiceException {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
}

private String prepareXML(String xml) {
    return "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + XMLTools.sanitizeXML(xml) + "</LEICA>";
}

private void processImageNames(MetadataStore store) {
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
        if (realChannel[index] != null) continue;

        CoreMetadata ms = core.get(i);
        realChannel[index] = new int[ms.sizeC];
        setupChannelPriorities(ms, index, nextLut);
    }
}

private void setupChannelPriorities(CoreMetadata ms, int index, int nextLut) {
    for (int q = 0; q < ms.sizeC; q++) {
        String lut = nextLut < lutNames.size() ? lutNames.get(nextLut++).toLowerCase() : "";
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, Integer.MAX_VALUE);
    }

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

private void processInstrumentMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
}

private void processObjectiveMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    int index = getTileIndex(seriesIndex);
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);

    store.setObjectiveID(objectiveID, seriesIndex, 0);
    store.setObjectiveLensNA(lensNA[index], seriesIndex, 0);
    store.setObjectiveSerialNumber(serialNumber[index], seriesIndex, 0);
    store.setObjectiveNominalMagnification(magnification[index], seriesIndex, 0);
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersions[index]), seriesIndex, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(corrections[index]), seriesIndex, 0);
    store.setObjectiveModel(objectiveModels[index], seriesIndex, 0);
}

private void processFilterMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    int index = getTileIndex(seriesIndex);
    if (cutIns[index] == null || filterModels[index] == null) return;

    adjustCutIns(index);
    for (int filter = 0; filter < cutIns[index].size(); filter++) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
        store.setFilterID(filterID, seriesIndex, filter);
        store.setFilterModel((String) filterModels[index].get(filter), seriesIndex, filter);
        store.setTransmittanceRangeCutIn((Length) cutIns[index].get(filter), seriesIndex, filter);
        store.setTransmittanceRangeCutOut((Length) cutOuts[index].get(filter), seriesIndex, filter);
    }
}

private void adjustCutIns(int index) {
    if (cutIns[index].size() >= filterModels[index].size() * 2) {
        int diff = cutIns[index].size() - filterModels[index].size();
        for (int q = 0; q < diff; q++) {
            cutIns[index].remove(filterModels[index].size());
        }
    }
}

private void processLaserMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    int index = getTileIndex(seriesIndex);
    List<Double> lasers = laserWavelength[index];
    List<Double> laserIntensities = laserIntensity[index];
    List<Boolean> active = laserActive[index];
    List<Boolean> frap = laserFrap[index];

    if (lasers != null) {
        cleanLaserWavelengths(lasers);
        setupLaserMetadata(store, seriesIndex, lasers, laserIntensities, active, frap);
    }
}

private void cleanLaserWavelengths(List<Double> lasers) {
    lasers.removeIf(wavelength -> wavelength == 0);
}

private void setupLaserMetadata(MetadataStore store, int seriesIndex, List<Double> lasers, List<Double> laserIntensities, List<Boolean> active, List<Boolean> frap) throws FormatException {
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

private void processImageMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    int index = getTileIndex(seriesIndex);
    store.setImageInstrumentRef(MetadataTools.createLSID("Instrument", seriesIndex), seriesIndex);
    store.setObjectiveSettingsID(MetadataTools.createLSID("Objective", seriesIndex, 0), seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[index], seriesIndex);
    store.setImageDescription(descriptions[index], seriesIndex);

    if (acquiredDate[index] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate((long) (acquiredDate[index] * 1000), DateTools.COBOL, DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    store.setImageName(imageNames[index].trim(), seriesIndex);
    setPhysicalSizes(store, seriesIndex, index);
}

private void setPhysicalSizes(MetadataStore store, int seriesIndex, int index) throws FormatException {
    Length sizeX = FormatTools.getPhysicalSizeX(physicalSizeXs.get(index));
    Length sizeY = FormatTools.getPhysicalSizeY(physicalSizeYs.get(index));
    Length sizeZ = FormatTools.getPhysicalSizeZ(zSteps[index]);

    if (sizeX != null) store.setPixelsPhysicalSizeX(sizeX, seriesIndex);
    if (sizeY != null) store.setPixelsPhysicalSizeY(sizeY, seriesIndex);
    if (sizeZ != null) store.setPixelsPhysicalSizeZ(sizeZ, seriesIndex);
    if (tSteps[index] != null) {
        store.setPixelsTimeIncrement(new Time(tSteps[index], UNITS.SECOND), seriesIndex);
    }
}

private void processDetectorMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    int index = getTileIndex(seriesIndex);
    List<String> detectors = detectorModels[index];
    if (detectors == null) return;

    for (int detector = 0; detector < detectors.size(); detector++) {
        String detectorID = MetadataTools.createLSID("Detector", seriesIndex, detector);
        store.setDetectorID(detectorID, seriesIndex, detector);
        store.setDetectorModel(detectors.get(detector), seriesIndex, detector);
        store.setDetectorZoom(zooms[index], seriesIndex, detector);
        store.setDetectorType(DetectorType.PMT, seriesIndex, detector);
    }
}

private void processChannelMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    int index = getTileIndex(seriesIndex);
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        if (channelNames[index] != null) {
            store.setChannelName(channelNames[index][c], seriesIndex, c);
        }
        if (pinholes[index] != null) {
            store.setChannelPinholeSize(new Length(pinholes[index], UNITS.MICROMETER), seriesIndex, c);
        }
        if (exWaves[index] != null && exWaves[index][c] != null && exWaves[index][c] > 1) {
            Length ex = FormatTools.getExcitationWavelength(exWaves[index][c]);
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, seriesIndex, c);
            }
        }
        Color channelColor = getChannelColor(realChannel[index][c]);
        if (!isRGB()) {
            store.setChannelColor(channelColor, seriesIndex, c);
        }
    }
}

private void processPlaneMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    int index = getTileIndex(seriesIndex);
    for (int image = 0; image < getImageCount(); image++) {
        Length xPos = getPositionX(index, seriesIndex);
        Length yPos = getPositionY(index, seriesIndex);

        xPos = checkFlip(flipX[index], xPos);
        yPos = checkFlip(flipY[index], yPos);

        if (xPos != null) store.setPlanePositionX(xPos, seriesIndex, image);
        if (yPos != null) store.setPlanePositionY(yPos, seriesIndex, image);
        store.setPlanePositionZ(posZ[index], seriesIndex, image);

        setPlaneTimestamps(store, index, seriesIndex, image);
        setPlaneExposureTimes(store, index, seriesIndex, image);
    }
}

private Length getPositionX(int index, int seriesIndex) {
    return (seriesIndex < fieldPosX.size() && fieldPosX.get(seriesIndex) != null) ? fieldPosX.get(seriesIndex) : posX[index];
}

private Length getPositionY(int index, int seriesIndex) {
    return (seriesIndex < fieldPosY.size() && fieldPosY.get(seriesIndex) != null) ? fieldPosY.get(seriesIndex) : posY[index];
}

private void setPlaneTimestamps(MetadataStore store, int index, int seriesIndex, int image) throws FormatException {
    if (timestamps[index] != null && timestamps[index][image] != null) {
        double timestamp = timestamps[index][image];
        if (timestamps[index][0] == acquiredDate[index]) {
            timestamp -= acquiredDate[index];
        } else if (timestamp == acquiredDate[index] && image > 0) {
            timestamp = timestamps[index][0];
        }
        store.setPlaneDeltaT(new Time(timestamp, UNITS.SECOND), seriesIndex, image);
    }
}

private void setPlaneExposureTimes(MetadataStore store, int index, int seriesIndex, int image) throws FormatException {
    if (expTimes[index] != null) {
        int c = getZCTCoords(image)[1];
        if (expTimes[index][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[index][c], UNITS.SECOND), seriesIndex, image);
        }
    }
}

private void processROIMetadata(MetadataStore store, int seriesIndex, int roiCount) throws FormatException {
    int index = getTileIndex(seriesIndex);
    if (imageROIs[index] != null) {
        for (int roi = 0; roi < imageROIs[index].length; roi++) {
            if (imageROIs[index][roi] != null) {
                imageROIs[index][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}