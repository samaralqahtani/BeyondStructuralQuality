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
    setupChannelMapping();
    MetadataTools.populatePixels(store, this, true, false);
    populateMetadataStore(store);
}

private void initializeOMEXMLService() throws DependencyException, ServiceException {
    ServiceFactory factory = new ServiceFactory();
    OMEXMLService service = factory.getInstance(OMEXMLService.class);
    service.createOMEXMLMetadata();
}

private String prepareXML(String xml) {
    xml = "<?xml version=\"1.0\" encoding=\"" + ENCODING + "\"?><LEICA>" + xml + "</LEICA>";
    xml = XMLTools.sanitizeXML(xml);
    LOGGER.trace(xml);
    return xml;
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

private void populateMetadataStore(MetadataStore store) {
    int roiCount = 0;
    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        populateInstrumentMetadata(store, i);
        populateObjectiveMetadata(store, i);
        populateFilterMetadata(store, i);
        populateLaserMetadata(store, i);
        populateImageMetadata(store, i);
        populateDetectorMetadata(store, i);
        populateChannelMetadata(store, i);
        populatePlaneMetadata(store, i);
        populateROIMetadata(store, i, roiCount);
    }
}

private void populateInstrumentMetadata(MetadataStore store, int seriesIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);
    int index = getTileIndex(seriesIndex);
    store.setMicroscopeModel(microscopeModels[index], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"));
}

private void populateObjectiveMetadata(MetadataStore store, int seriesIndex) {
    String objectiveID = MetadataTools.createLSID("Objective", seriesIndex, 0);
    int index = getTileIndex(seriesIndex);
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

private void populateFilterMetadata(MetadataStore store, int seriesIndex) {
    int index = getTileIndex(seriesIndex);
    if (cutIns[index] != null && filterModels[index] != null) {
        adjustFilterSizes(index);
        for (int filter = 0; filter < cutIns[index].size(); filter++) {
            String filterID = MetadataTools.createLSID("Filter", seriesIndex, filter);
            store.setFilterID(filterID, seriesIndex, filter);
            if (filterModels[index] != null && filter < filterModels[index].size()) {
                store.setFilterModel(filterModels[index].get(filter), seriesIndex, filter);
            }
            store.setTransmittanceRangeCutIn(cutIns[index].get(filter), seriesIndex, filter);
            store.setTransmittanceRangeCutOut(cutOuts[index].get(filter), seriesIndex, filter);
        }
    }
}

private void adjustFilterSizes(int index) {
    if (cutIns[index].size() >= filterModels[index].size() * 2) {
        int diff = cutIns[index].size() - filterModels[index].size();
        for (int q = 0; q < diff; q++) {
            cutIns[index].remove(filterModels[index].size());
        }
    }
}

// Additional helper methods for lasers, detectors, channels, planes, and ROIs would follow a similar pattern,
// breaking down the logic into smaller, more manageable methods for clarity and maintainability.