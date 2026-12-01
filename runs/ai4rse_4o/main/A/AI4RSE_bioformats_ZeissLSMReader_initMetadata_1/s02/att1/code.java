protected void initMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    initializeCoreMetadata(series);
    MetadataStore store = setupMetadataStore(series);
    RandomAccessInputStream ras = getCZTag(ifdsList.get(series).get(0));

    if (ras == null) {
        finalizeMetadata(series, store, null);
        return;
    }

    ras.seek(16);
    parseDimensions(ras, series);
    parseDataType(ras, series);
    parseAdditionalMetadata(ras, series);

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseVoxelSizes(ras);
        parseOrigins(ras);
    }

    parseScanType(ras, series);
    adjustImageCounts(series);
    parseOffsets(ras, series, store);
    finalizeMetadata(series, store, ras);
}

private void initializeCoreMetadata(int series) throws IOException {
    IFD ifd = ifdsList.get(series).get(0);
    CoreMetadata ms = core.get(series);

    in.close();
    in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
    in.order(isLittleEndian());
    tiffParser = new TiffParser(in);

    ms.sizeX = (int) ifd.getImageWidth();
    ms.sizeY = (int) ifd.getImageLength();
    ms.rgb = ifd.getSamplesPerPixel() > 1 || ifd.getPhotometricInterpretation() == PhotoInterp.RGB;
    ms.interleaved = false;
    ms.sizeC = isRGB() ? ifd.getSamplesPerPixel() : 1;
    ms.pixelType = ifd.getPixelType() == FormatTools.UINT32 ? FormatTools.FLOAT : ifd.getPixelType();
    ms.imageCount = ifdsList.get(series).size();
    ms.sizeZ = getImageCount();
    ms.sizeT = 1;

    LOGGER.info("Reading LSM metadata for series #{}", series);
}

private MetadataStore setupMetadataStore(int series) {
    MetadataStore store = makeFilterMetadata();
    int instrument = getEffectiveSeries(series);
    String imageName = generateImageName(series);

    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);

    imageNames.add(imageName);
    return store;
}

private String generateImageName(int series) {
    String imageName = getLSMFileFromSeries(series);
    imageName = imageName.contains(".") ? imageName.substring(0, imageName.lastIndexOf(".")) : imageName;
    imageName = imageName.contains(File.separator) ? imageName.substring(imageName.lastIndexOf(File.separator) + 1) : imageName;

    if (lsmFilenames.length != getSeriesCount()) {
        imageName += " #" + (getPosition(series) + 1);
    }
    return imageName;
}

private void parseDimensions(RandomAccessInputStream ras, int series) throws IOException {
    CoreMetadata ms = core.get(series);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();
}

private void parseDataType(RandomAccessInputStream ras, int series) throws IOException {
    int dataType = ras.readInt();
    switch (dataType) {
        case 2 -> addSeriesMeta("DataType", "12 bit unsigned integer");
        case 5 -> addSeriesMeta("DataType", "32 bit float");
        case 0 -> addSeriesMeta("DataType", "varying data types");
        default -> addSeriesMeta("DataType", "8 bit unsigned integer");
    }
}

private void parseAdditionalMetadata(RandomAccessInputStream ras, int series) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        ras.seek(0);
        addSeriesMeta("MagicNumber", ras.readInt());
        addSeriesMeta("StructureSize", ras.readInt());
        addSeriesMeta("DimensionX", ras.readInt());
        addSeriesMeta("DimensionY", ras.readInt());
    }
}

private void parseVoxelSizes(RandomAccessInputStream ras) throws IOException {
    ras.seek(32);
    pixelSizeX = ras.readDouble() * 1_000_000;
    pixelSizeY = ras.readDouble() * 1_000_000;
    pixelSizeZ = ras.readDouble() * 1_000_000;

    addSeriesMeta("VoxelSizeX", pixelSizeX);
    addSeriesMeta("VoxelSizeY", pixelSizeY);
    addSeriesMeta("VoxelSizeZ", pixelSizeZ);
}

private void parseOrigins(RandomAccessInputStream ras) throws IOException {
    originX = ras.readDouble() * 1_000_000;
    originY = ras.readDouble() * 1_000_000;
    originZ = ras.readDouble() * 1_000_000;

    addSeriesMeta("OriginX", originX);
    addSeriesMeta("OriginY", originY);
    addSeriesMeta("OriginZ", originZ);
}

private void parseScanType(RandomAccessInputStream ras, int series) throws IOException {
    CoreMetadata ms = core.get(series);
    int scanType = ras.readShort();
    switch (scanType) {
        case 0, 1, 2 -> ms.dimensionOrder = "XYZCT";
        case 3, 5, 9 -> ms.dimensionOrder = "XYTCZ";
        case 4, 6 -> ms.dimensionOrder = "XYZTC";
        case 7 -> ms.dimensionOrder = "XYCTZ";
        case 8 -> ms.dimensionOrder = "XYCZT";
        default -> ms.dimensionOrder = "XYZCT";
    }
}

private void adjustImageCounts(int series) {
    CoreMetadata ms = core.get(series);
    if (getEffectiveSizeC() == 0) {
        ms.imageCount = getSizeZ() * getSizeT();
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }
}

private void parseOffsets(RandomAccessInputStream ras, int series, MetadataStore store) throws IOException {
    long channelColorsOffset = ras.readInt();
    long timeStampOffset = ras.readInt();
    long eventListOffset = ras.readInt();
    long scanInformationOffset = ras.readInt();
    long applicationTagOffset = ras.readInt();

    if (channelColorsOffset != 0) parseChannelColors(ras, series, channelColorsOffset);
    if (timeStampOffset != 0) parseTimestamps(ras, timeStampOffset);
    if (eventListOffset != 0) parseEventList(ras, eventListOffset);
    if (scanInformationOffset != 0) parseScanInformation(ras, series, store, scanInformationOffset);
    if (applicationTagOffset != 0) parseApplicationTags(ras, applicationTagOffset);
}

private void finalizeMetadata(int series, MetadataStore store, RandomAccessInputStream ras) throws IOException {
    if (ras != null) ras.close();

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        storePhysicalSizes(series, store);
        storeChannelMetadata(series, store);
        storePlaneMetadata(series, store);
    }
}

private void storePhysicalSizes(int series, MetadataStore store) {
    Length pixX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length pixY = FormatTools.getPhysicalSizeY(pixelSizeY);
    Length pixZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);

    if (pixX != null) store.setPixelsPhysicalSizeX(pixX, series);
    if (pixY != null) store.setPixelsPhysicalSizeY(pixY, series);
    if (pixZ != null) store.setPixelsPhysicalSizeZ(pixZ, series);
}

private void storeChannelMetadata(int series, MetadataStore store) {
    for (int i = 0; i < getSizeC(); i++) {
        store.setChannelColor(channelColor[i], series, i);
        if (channelNames[series] != null) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }
}

private void storePlaneMetadata(int series, MetadataStore store) {
    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = FormatTools.getZCTCoords(this, i);
        if (getSizeT() > 1 && zct[2] < timestamps.size()) {
            double deltaT = timestamps.get(zct[2]) - timestamps.get(0);
            store.setPlaneDeltaT(new Time(deltaT, UNITS.SECOND), series, i);
        }
    }
}