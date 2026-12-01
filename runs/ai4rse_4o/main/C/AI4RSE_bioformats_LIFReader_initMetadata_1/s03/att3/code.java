private void initMetadata(String xml) throws FormatException, IOException {
    try {
        initializeOMEXMLService();
    } catch (DependencyException | ServiceException exc) {
        throw new FormatException("Could not create OME-XML store.", exc);
    }

    MetadataStore store = makeFilterMetadata();
    xml = prepareXML(xml);
    LOGGER.trace(xml);

    translateMetadata(getMetadataRoot(xml));
    processImageNames();
    setupChannelMapping();
    MetadataTools.populatePixels(store, this, true, false);
    processSeriesMetadata(store);
}

private void initializeOMEXMLService() throws DependencyException, ServiceException {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
}

private String prepareXML(String xml) {
    return "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + XMLTools.sanitizeXML(xml) + "</LEICA>";
}

private void processImageNames() {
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
        if (realChannel[index] == null) {
            setupRealChannelMapping(index, nextLut);
        }
    }
}

private void setupRealChannelMapping(int index, int nextLut) {
    CoreMetadata ms = core.get(index);
    realChannel[index] = new int[ms.sizeC];
    int[] sorted = new int[ms.sizeC];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < ms.sizeC; q++) {
        String lut = getNextLut(nextLut);
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, Integer.MAX_VALUE);
    }

    sortChannels(ms.sizeC, sorted, realChannel[index]);
}

private String getNextLut(int nextLut) {
    if (nextLut < lutNames.size()) {
        return lutNames.get(nextLut++).toLowerCase();
    }
    return "";
}

private void sortChannels(int sizeC, int[] sorted, int[] realChannel) {
    for (int q = 0; q < sizeC; q++) {
        int min = Integer.MAX_VALUE;
        int minIndex = -1;
        for (int n = 0; n < sizeC; n++) {
            if (realChannel[n] < min && !DataTools.containsValue(sorted, n)) {
                min = realChannel[n];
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
        processFilterMetadata(store, i);
        processLaserMetadata(store, i);
        processImageMetadata(store, i);
        processDetectorMetadata(store, i);
        processPlaneMetadata(store, i);
        processROIMetadata(store, i, roiCount);
    }
}

private void processInstrumentMetadata(MetadataStore store, int seriesIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
}

private void processObjectiveMetadata(MetadataStore store, int seriesIndex) {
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

private void processFilterMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    if (cutIns[index] != null && filterModels[index] != null) {
        adjustFilterCutIns(index);
        for (int filter = 0; filter < cutIns[index].size(); filter++) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
            store.setFilterID(filterID, seriesIndex, filter);
            store.setFilterModel((String) filterModels[index].get(filter), seriesIndex, filter);
            store.setTransmittanceRangeCutIn((Length) cutIns[index].get(filter), seriesIndex, filter);
            store.setTransmittanceRangeCutOut((Length) cutOuts[index].get(filter), seriesIndex, filter);
        }
    }
}

private void adjustFilterCutIns(int index) {
    if (cutIns[index].size() >= filterModels[index].size() * 2) {
        int diff = cutIns[index].size() - filterModels[index].size();
        for (int q = 0; q < diff; q++) {
            cutIns[index].remove(filterModels[index].size());
        }
    }
}

private void processLaserMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    final List<Double> lasers = laserWavelength[index];
    if (lasers != null) {
        cleanLaserWavelengths(lasers);
        for (int laser = 0; laser < lasers.size(); laser++) {
            String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
            store.setLaserID(id, seriesIndex, laser);
            store.setLaserType(LaserType.OTHER, seriesIndex, laser);
            store.setLaserLaserMedium(LaserMedium.OTHER, seriesIndex, laser);
            store.setLaserWavelength(FormatTools.getWavelength(lasers.get(laser)), seriesIndex, laser);
        }
    }
}

private void cleanLaserWavelengths(List<Double> lasers) {
    lasers.removeIf(wavelength -> wavelength == 0);
}

private void processImageMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    store.setImageInstrumentRef(MetadataTools.createLSID("Instrument", seriesIndex), seriesIndex);
    store.setObjectiveSettingsID(MetadataTools.createLSID("Objective", seriesIndex, 0), seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[index], seriesIndex);
    store.setImageDescription(descriptions[index], seriesIndex);
    store.setImageAcquisitionDate(getAcquisitionTimestamp(index), seriesIndex);
    store.setImageName(imageNames[index].trim(), seriesIndex);
    setPhysicalSizes(store, seriesIndex, index);
}

private Timestamp getAcquisitionTimestamp(int index) {
    if (acquiredDate[index] > 0) {
        return new Timestamp(DateTools.convertDate((long) (acquiredDate[index] * 1000), DateTools.COBOL, DateTools.ISO8601_FORMAT, false));
    }
    return null;
}

private void setPhysicalSizes(MetadataStore store, int seriesIndex, int index) {
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(physicalSizeXs.get(index)), seriesIndex);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(physicalSizeYs.get(index)), seriesIndex);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(zSteps[index]), seriesIndex);
    if (tSteps[index] != null) {
        store.setPixelsTimeIncrement(new Time(tSteps[index], UNITS.SECOND), seriesIndex);
    }
}

private void processDetectorMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    final List<String> detectors = detectorModels[index];
    if (detectors != null) {
        for (int d = 0; d < detectors.size(); d++) {
            String detectorID = MetadataTools.createLSID("Detector", seriesIndex, d);
            store.setDetectorID(detectorID, seriesIndex, d);
            store.setDetectorModel(detectors.get(d), seriesIndex, d);
            store.setDetectorZoom(zooms[index], seriesIndex, d);
            store.setDetectorType(DetectorType.PMT, seriesIndex, d);
        }
    }
}

private void processPlaneMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    for (int image = 0; image < getImageCount(); image++) {
        Length xPos = getPlanePositionX(index, seriesIndex, image);
        Length yPos = getPlanePositionY(index, seriesIndex, image);
        store.setPlanePositionX(xPos, seriesIndex, image);
        store.setPlanePositionY(yPos, seriesIndex, image);
        store.setPlanePositionZ(posZ[index], seriesIndex, image);
        setPlaneTimestamps(store, index, seriesIndex, image);
        setPlaneExposure(store, index, seriesIndex, image);
    }
}

private Length getPlanePositionX(int index, int seriesIndex, int image) {
    Length xPos = posX[index];
    if (seriesIndex < fieldPosX.size() && fieldPosX.get(seriesIndex) != null) {
        xPos = fieldPosX.get(seriesIndex);
    }
    if (swapXY[index]) {
        xPos = checkFlip(flipX[index], posY[index]);
    }
    return checkFlip(flipX[index], xPos);
}

private Length getPlanePositionY(int index, int seriesIndex, int image) {
    Length yPos = posY[index];
    if (seriesIndex < fieldPosY.size() && fieldPosY.get(seriesIndex) != null) {
        yPos = fieldPosY.get(seriesIndex);
    }
    if (swapXY[index]) {
        yPos = checkFlip(flipY[index], posX[index]);
    }
    return checkFlip(flipY[index], yPos);
}

private void setPlaneTimestamps(MetadataStore store, int index, int seriesIndex, int image) {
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

private void setPlaneExposure(MetadataStore store, int index, int seriesIndex, int image) {
    if (expTimes[index] != null) {
        int c = getZCTCoords(image)[1];
        if (expTimes[index][c] != null) {
            store.setPlaneExposureTime(new Time(expTimes[index][c], UNITS.SECOND), seriesIndex, image);
        }
    }
}

private void processROIMetadata(MetadataStore store, int seriesIndex, int roiCount) {
    int index = getTileIndex(seriesIndex);
    if (imageROIs[index] != null) {
        for (int roi = 0; roi < imageROIs[index].length; roi++) {
            if (imageROIs[index][roi] != null) {
                imageROIs[index][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}