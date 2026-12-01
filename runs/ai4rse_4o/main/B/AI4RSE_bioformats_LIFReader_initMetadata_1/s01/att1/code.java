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
    initializeChannelMapping();
    populatePixelsMetadata(store);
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

private void initializeChannelMapping() {
    realChannel = new int[tileCount.length][];
    int nextLut = 0;

    for (int i = 0; i < core.size(); i++) {
        int index = getTileIndex(i);
        if (realChannel[index] != null) continue;

        CoreMetadata ms = core.get(i);
        realChannel[index] = new int[ms.sizeC];
        mapChannels(ms, index, nextLut);
    }
}

private void mapChannels(CoreMetadata ms, int index, int nextLut) {
    for (int q = 0; q < ms.sizeC; q++) {
        String lut = nextLut < lutNames.size() ? lutNames.get(nextLut++).toLowerCase() : "";
        realChannel[index][q] = CHANNEL_PRIORITIES.getOrDefault(lut, Integer.MAX_VALUE);
    }
    sortChannels(ms, index);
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

private void populatePixelsMetadata(MetadataStore store) {
    MetadataTools.populatePixels(store, this, true, false);
}

private void processSeriesMetadata(MetadataStore store) throws FormatException {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        processInstrumentMetadata(store, i);
        processObjectiveMetadata(store, i);
        processFilterMetadata(store, i);
        processLaserMetadata(store, i);
        processChannelMetadata(store, i);
        processPlaneMetadata(store, i);
        processROIMetadata(store, i, roiCount);
    }
}

private void processInstrumentMetadata(MetadataStore store, int seriesIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
    int index = getTileIndex(seriesIndex);
    store.setMicroscopeModel(microscopeModels[index], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"), seriesIndex);
}

private void processObjectiveMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);
    store.setObjectiveID(objectiveID, seriesIndex, 0);
    store.setObjectiveLensNA(lensNA[index], seriesIndex, 0);
    store.setObjectiveSerialNumber(serialNumber[index], seriesIndex, 0);
    if (magnification[index] != null) {
        store.setObjectiveNominalMagnification(magnification[index], seriesIndex, 0);
    }
    store.setObjectiveImmersion(MetadataTools.getImmersion(immersions[index]), seriesIndex, 0);
    store.setObjectiveCorrection(MetadataTools.getCorrection(corrections[index]), seriesIndex, 0);
    store.setObjectiveModel(objectiveModels[index], seriesIndex, 0);
}

private void processFilterMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    if (cutIns[index] != null && filterModels[index] != null) {
        adjustFilterMetadata(store, seriesIndex, index);
    }
}

private void adjustFilterMetadata(MetadataStore store, int seriesIndex, int index) {
    int diff = cutIns[index].size() - filterModels[index].size();
    for (int q = 0; q < diff; q++) {
        cutIns[index].remove(filterModels[index].size());
    }
    for (int filter = 0; filter < cutIns[index].size(); filter++) {
        String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
        store.setFilterID(filterID, seriesIndex, filter);
        if (filterModels[index] != null && filter < filterModels[index].size()) {
            store.setFilterModel((String) filterModels[index].get(filter), seriesIndex, filter);
        }
        store.setTransmittanceRangeCutIn((Length) cutIns[index].get(filter), seriesIndex, filter);
        store.setTransmittanceRangeCutOut((Length) cutOuts[index].get(filter), seriesIndex, filter);
    }
}

private void processLaserMetadata(MetadataStore store, int seriesIndex) throws FormatException {
    int index = getTileIndex(seriesIndex);
    List<Double> lasers = laserWavelength[index];
    List<Double> laserIntensities = laserIntensity[index];
    List<Boolean> active = laserActive[index];
    List<Boolean> frap = laserFrap[index];

    if (lasers != null) {
        cleanLaserData(lasers);
        mapLaserMetadata(store, seriesIndex, lasers, laserIntensities, active, frap);
    }
}

private void cleanLaserData(List<Double> lasers) {
    lasers.removeIf(wavelength -> wavelength == 0);
}

private void mapLaserMetadata(MetadataStore store, int seriesIndex, List<Double> lasers, List<Double> laserIntensities, List<Boolean> active, List<Boolean> frap) {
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
    mapLaserIntensities(store, seriesIndex, lasers, laserIntensities, active, frap);
}

private void mapLaserIntensities(MetadataStore store, int seriesIndex, List<Double> lasers, List<Double> laserIntensities, List<Boolean> active, List<Boolean> frap) {
    // Implementation for mapping laser intensities
}

private void processChannelMetadata(MetadataStore store, int seriesIndex) {
    // Implementation for processing channel metadata
}

private void processPlaneMetadata(MetadataStore store, int seriesIndex) {
    // Implementation for processing plane metadata
}

private void processROIMetadata(MetadataStore store, int seriesIndex, int roiCount) {
    // Implementation for processing ROI metadata
}