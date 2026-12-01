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
    populateMetadata(store);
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
        String lut = (nextLut < lutNames.size()) ? lutNames.get(nextLut++).toLowerCase() : "";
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

private void populateMetadata(MetadataStore store) throws FormatException {
    MetadataTools.populatePixels(store, this, true, false);

    for (int i = 0; i < getSeriesCount(); i++) {
        setSeries(i);
        populateInstrumentMetadata(store, i);
        populateImageMetadata(store, i);
        populateChannelMetadata(store, i);
        populatePlaneMetadata(store, i);
        populateROIMetadata(store, i);
    }
}

private void populateInstrumentMetadata(MetadataStore store, int seriesIndex) {
    String instrumentID = MetadataTools.createLSID("Instrument", seriesIndex);
    store.setInstrumentID(instrumentID, seriesIndex);

    int index = getTileIndex(seriesIndex);
    store.setMicroscopeModel(microscopeModels[index], seriesIndex);
    store.setMicroscopeType(MetadataTools.getMicroscopeType("Other"));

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

private void populateImageMetadata(MetadataStore store, int seriesIndex) {
    store.setImageInstrumentRef(MetadataTools.createLSID("Instrument", seriesIndex), seriesIndex);
    store.setObjectiveSettingsID(MetadataTools.createLSID("Objective", seriesIndex, 0), seriesIndex);
    store.setObjectiveSettingsRefractiveIndex(refractiveIndex[getTileIndex(seriesIndex)], seriesIndex);

    store.setImageDescription(descriptions[getTileIndex(seriesIndex)], seriesIndex);
    if (acquiredDate[getTileIndex(seriesIndex)] > 0) {
        store.setImageAcquisitionDate(new Timestamp(DateTools.convertDate(
            (long) (acquiredDate[getTileIndex(seriesIndex)] * 1000), DateTools.COBOL,
            DateTools.ISO8601_FORMAT, false)), seriesIndex);
    }
    store.setImageName(imageNames[getTileIndex(seriesIndex)].trim(), seriesIndex);
}

private void populateChannelMetadata(MetadataStore store, int seriesIndex) {
    // Implementation for channel metadata population
}

private void populatePlaneMetadata(MetadataStore store, int seriesIndex) {
    // Implementation for plane metadata population
}

private void populateROIMetadata(MetadataStore store, int seriesIndex) {
    if (imageROIs[getTileIndex(seriesIndex)] != null) {
        int roiCount = 0;
        for (int roi = 0; roi < imageROIs[getTileIndex(seriesIndex)].length; roi++) {
            if (imageROIs[getTileIndex(seriesIndex)][roi] != null) {
                imageROIs[getTileIndex(seriesIndex)][roi].storeROI(store, seriesIndex, roiCount++, roi);
            }
        }
    }
}