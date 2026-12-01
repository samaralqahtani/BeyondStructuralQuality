private void initMetadata(String xml) throws FormatException, IOException {
    try {
        initializeOMEXMLService();
    } catch (DependencyException | ServiceException e) {
        throw new FormatException("Could not create OME-XML store.", e);
    }

    MetadataStore store = makeFilterMetadata();
    xml = wrapAndSanitizeXML(xml);
    LOGGER.trace(xml);

    translateMetadata(getMetadataRoot(xml));
    populateSeriesMetadata(store);
    setupChannelMapping();

    MetadataTools.populatePixels(store, this, true, false);
    processSeriesMetadata(store);
}

private void initializeOMEXMLService() throws DependencyException, ServiceException {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
}

private String wrapAndSanitizeXML(String xml) {
    return "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + XMLTools.sanitizeXML(xml) + "</LEICA>";
}

private void populateSeriesMetadata(MetadataStore store) {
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
            setupChannelForTile(index, nextLut);
        }
    }
}

private void setupChannelForTile(int index, int nextLut) {
    CoreMetadata ms = core.get(index);
    realChannel[index] = new int[ms.sizeC];

    for (int q = 0; q < ms.sizeC; q++) {
        String lut = nextLut < lutNames.size() ? lutNames.get(nextLut++).toLowerCase() : "";
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, Integer.MAX_VALUE);
    }

    sortChannels(realChannel[index]);
}

private void sortChannels(int[] channels) {
    int[] sorted = new int[channels.length];
    Arrays.fill(sorted, -1);

    for (int q = 0; q < sorted.length; q++) {
        int min = Integer.MAX_VALUE;
        int minIndex = -1;
        for (int n = 0; n < channels.length; n++) {
            if (channels[n] < min && !DataTools.containsValue(sorted, n)) {
                min = channels[n];
                minIndex = n;
            }
        }
        sorted[q] = minIndex;
    }
}

private void processSeriesMetadata(MetadataStore store) {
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
    store.setImageInstrumentRef(instrumentID, seriesIndex);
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
    store.setObjectiveSettingsID(objectiveID, seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[index], seriesIndex);
}

private void processFilterMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    if (cutIns[index] != null && filterModels[index] != null) {
        adjustFilterSizes(index);
        for (int filter = 0; filter < cutIns[index].size(); filter++) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
            store.setFilterID(filterID, seriesIndex, filter);
            store.setFilterModel((String) filterModels[index].get(filter), seriesIndex, filter);
            store.setTransmittanceRangeCutIn((Length) cutIns[index].get(filter), seriesIndex, filter);
            store.setTransmittanceRangeCutOut((Length) cutOuts[index].get(filter), seriesIndex, filter);
        }
    }
}

private void adjustFilterSizes(int index) {
    int diff = cutIns[index].size() - filterModels[index].size();
    for (int q = 0; q < diff; q++) {
        cutIns[index].remove(filterModels[index].size());
    }
}

private void processLaserMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    List<Double> lasers = laserWavelength[index];
    List<Double> laserIntensities = laserIntensity[index];
    List<Boolean> active = laserActive[index];
    List<Boolean> frap = laserFrap[index];

    if (lasers != null) {
        cleanLaserWavelengths(lasers);
        setupLasers(store, seriesIndex, lasers);
        processLaserIntensities(store, seriesIndex, lasers, laserIntensities, active, frap);
    }
}

private void cleanLaserWavelengths(List<Double> lasers) {
    lasers.removeIf(wavelength -> wavelength == 0);
}

private void setupLasers(MetadataStore store, int seriesIndex, List<Double> lasers) {
    for (int laser = 0; laser < lasers.size(); laser++) {
        String id = MetadataTools.createLSID("LightSource", seriesIndex, laser);
        store.setLaserID(id, seriesIndex, laser);
        store.setLaserType(LaserType.OTHER, seriesIndex, laser);
        store.setLaserLaserMedium(LaserMedium.OTHER, seriesIndex, laser);
        store.setLaserWavelength(FormatTools.getWavelength(lasers.get(laser)), seriesIndex, laser);
    }
}

private void processLaserIntensities(MetadataStore store, int seriesIndex, List<Double> lasers, List<Double> laserIntensities, List<Boolean> active, List<Boolean> frap) {
    // Implementation for processing laser intensities
    // Refactor this block further if needed
}

private void processImageMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);

    store.setImageDescription(descriptions[index], seriesIndex);
    if (acquiredDate[index] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
                (long) (acquiredDate[index] * 1000), DateTools.COBOL,
                DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    store.setImageName(imageNames[index].trim(), seriesIndex);
}

private void processDetectorMetadata(MetadataStore store, int seriesIndex) {
    // Implementation for processing detector metadata
    // Refactor this block further if needed
}

private void processPlaneMetadata(MetadataStore store, int seriesIndex) {
    // Implementation for processing plane metadata
    // Refactor this block further if needed
}

private void processROIMetadata(MetadataStore store, int seriesIndex, int roiCount) {
    // Implementation for processing ROI metadata
    // Refactor this block further if needed
}