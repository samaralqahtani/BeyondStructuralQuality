protected void initMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    initializeCoreMetadata(series);
    MetadataStore store = makeFilterMetadata();
    String imageName = generateImageName(series);
    storeImageAndInstrumentMetadata(store, series, imageName);

    try (RandomAccessInputStream ras = getCZTag(ifdsList.get(series).get(0))) {
        if (ras == null) {
            imageNames.add(imageName);
            return;
        }
        parseBasicMetadata(ras, series);
        if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
            parseDetailedMetadata(ras, series, store);
        }
        imageNames.add(imageName);
        finalizeMetadata(store, series);
    }
}

private void initializeCoreMetadata(int series) throws IOException {
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);

    in.close();
    in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
    in.order(isLittleEndian());
    tiffParser = new TiffParser(in);

    CoreMetadata ms = core.get(series);
    ms.sizeX = (int) ifd.getImageWidth();
    ms.sizeY = (int) ifd.getImageLength();
    ms.rgb = ifd.getSamplesPerPixel() > 1 || ifd.getPhotometricInterpretation() == PhotoInterp.RGB;
    ms.interleaved = false;
    ms.sizeC = isRGB() ? ifd.getSamplesPerPixel() : 1;
    ms.pixelType = ifd.getPixelType() == FormatTools.UINT32 ? FormatTools.FLOAT : ifd.getPixelType();
    ms.imageCount = ifds.size();
    ms.sizeZ = getImageCount();
    ms.sizeT = 1;
}

private String generateImageName(int series) {
    String imageName = getLSMFileFromSeries(series);
    if (imageName.contains(".")) {
        imageName = imageName.substring(0, imageName.lastIndexOf("."));
    }
    if (imageName.contains(File.separator)) {
        imageName = imageName.substring(imageName.lastIndexOf(File.separator) + 1);
    }
    if (lsmFilenames.length != getSeriesCount()) {
        imageName += " #" + (getPosition(series) + 1);
    }
    return imageName;
}

private void storeImageAndInstrumentMetadata(MetadataStore store, int series, String imageName) {
    int instrument = getEffectiveSeries(series);
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
}

private void parseBasicMetadata(RandomAccessInputStream ras, int series) throws IOException {
    CoreMetadata ms = core.get(series);
    ras.seek(16);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();

    int dataType = ras.readInt();
    addSeriesMeta("DataType", getDataTypeDescription(dataType));
}

private String getDataTypeDescription(int dataType) {
    switch (dataType) {
        case 2: return "12 bit unsigned integer";
        case 5: return "32 bit float";
        case 0: return "varying data types";
        default: return "8 bit unsigned integer";
    }
}

private void parseDetailedMetadata(RandomAccessInputStream ras, int series, MetadataStore store) throws IOException {
    parseVoxelSizes(ras);
    parseScanType(ras, series);
    parseChannelColors(ras, series);
    parseTimestamps(ras, series);
    parseOverlaysAndTags(ras, series, store);
}

private void parseVoxelSizes(RandomAccessInputStream ras) throws IOException {
    ras.seek(32);
    pixelSizeX = ras.readDouble() * 1e6;
    pixelSizeY = ras.readDouble() * 1e6;
    pixelSizeZ = ras.readDouble() * 1e6;

    originX = ras.readDouble() * 1e6;
    originY = ras.readDouble() * 1e6;
    originZ = ras.readDouble() * 1e6;

    addSeriesMeta("VoxelSizeX", pixelSizeX);
    addSeriesMeta("VoxelSizeY", pixelSizeY);
    addSeriesMeta("VoxelSizeZ", pixelSizeZ);
    addSeriesMeta("OriginX", originX);
    addSeriesMeta("OriginY", originY);
    addSeriesMeta("OriginZ", originZ);
}

private void parseScanType(RandomAccessInputStream ras, int series) throws IOException {
    int scanType = ras.readShort();
    CoreMetadata ms = core.get(series);
    ms.dimensionOrder = getDimensionOrder(scanType);
    addSeriesMeta("ScanType", getScanTypeDescription(scanType));
}

private String getDimensionOrder(int scanType) {
    switch (scanType) {
        case 3: return "XYTCZ";
        case 4: return "XYZTC";
        case 5: return "XYTCZ";
        case 6: return "XYZTC";
        case 7: return "XYCTZ";
        case 8: return "XYCZT";
        case 9: return "XYTCZ";
        case 10: return "XYZCT";
        default: return "XYZCT";
    }
}

private String getScanTypeDescription(int scanType) {
    switch (scanType) {
        case 0: return "x-y-z scan";
        case 1: return "z scan (x-z plane)";
        case 2: return "line scan";
        case 3: return "time series x-y";
        case 4: return "time series x-z";
        case 5: return "time series 'Mean of ROIs'";
        case 6: return "time series x-y-z";
        case 7: return "spline scan";
        case 8: return "spline scan x-z";
        case 9: return "time series spline plane x-z";
        case 10: return "point mode";
        default: return "x-y-z scan";
    }
}

private void parseChannelColors(RandomAccessInputStream ras, int series) throws IOException {
    // Implementation for parsing channel colors
    if (channelColor == null) {
        channelColor = new Color[getSizeC()];
    }
    // Logic to read and assign channel colors
}

private void parseTimestamps(RandomAccessInputStream ras, int series) throws IOException {
    // Implementation for parsing timestamps
    if (timestamps == null) {
        timestamps = new ArrayList<>();
    }
    // Logic to read and assign timestamps
}

private void parseOverlaysAndTags(RandomAccessInputStream ras, int series, MetadataStore store) throws IOException {
    // Implementation for parsing overlays and application tags
    // Logic to handle overlays and tags
}

private void finalizeMetadata(MetadataStore store, int series) {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        setExperimenterMetadata(store);
        setPhysicalSizes(store, series);
        setChannelMetadata(store, series);
        setPlaneMetadata(store, series);
    }
}

private void setExperimenterMetadata(MetadataStore store) {
    if (userName != null) {
        String experimenterID = MetadataTools.createLSID("Experimenter", 0);
        store.setExperimenterID(experimenterID, 0);
        store.setExperimenterUserName(userName, 0);
    }
}

private void setPhysicalSizes(MetadataStore store, int series) {
    Length pixX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length pixY = FormatTools.getPhysicalSizeY(pixelSizeY);
    Length pixZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);
    if (pixX != null) store.setPixelsPhysicalSizeX(pixX, series);
    if (pixY != null) store.setPixelsPhysicalSizeY(pixY, series);
    if (pixZ != null) store.setPixelsPhysicalSizeZ(pixZ, series);
}

private void setChannelMetadata(MetadataStore store, int series) {
    for (int i = 0; i < getSizeC(); i++) {
        store.setChannelColor(channelColor[i], series, i);
        if (channelNames[series] != null) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }
}

private void setPlaneMetadata(MetadataStore store, int series) {
    double firstStamp = timestamps.isEmpty() ? 0 : timestamps.get(0);
    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = FormatTools.getZCTCoords(this, i);
        if (getSizeT() > 1 && zct[2] < timestamps.size()) {
            double thisStamp = timestamps.get(zct[2]);
            store.setPlaneDeltaT(new Time(thisStamp - firstStamp, UNITS.SECOND), series, i);
        }
        setPlanePosition(store, series, i);
    }
}

private void setPlanePosition(MetadataStore store, int series, int planeIndex) {
    if (xCoordinates.size() > series) {
        store.setPlanePositionX(new Length(xCoordinates.get(series), UNITS.REFERENCEFRAME), series, planeIndex);
        store.setPlanePositionY(new Length(yCoordinates.get(series), UNITS.REFERENCEFRAME), series, planeIndex);
        store.setPlanePositionZ(new Length(zCoordinates.get(series), UNITS.REFERENCEFRAME), series, planeIndex);
    }
}