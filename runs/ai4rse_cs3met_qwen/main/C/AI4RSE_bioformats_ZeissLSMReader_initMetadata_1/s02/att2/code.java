protected void initMetadata(int series) throws FormatException, IOException {
    setupCoreMetadata(series);
    
    MetadataStore store = makeFilterMetadata();
    String imageName = setupImageMetadata(store, series);
    
    RandomAccessInputStream ras = getCZTag(core.get(series).ifds.get(0));
    if (ras == null) {
        imageNames.add(imageName);
        return;
    }
    
    try {
        processCZTagMetadata(ras, series, store);
        processScanInformation(ras, series, store);
        processChannelData(ras, series, store);
        processPositionInformation(ras, series);
        processSupplementaryMetadata(ras, series, store);
        imageNames.add(imageName);
        applyPhysicalSizes(store, series);
    } finally {
        ras.close();
    }
}

private void setupCoreMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);

    in.close();
    in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
    in.order(isLittleEndian());
    tiffParser = new TiffParser(in);
    
    CoreMetadata ms = core.get(series);
    PhotoInterp photo = ifd.getPhotometricInterpretation();
    int samples = ifd.getSamplesPerPixel();

    ms.sizeX = (int) ifd.getImageWidth();
    ms.sizeY = (int) ifd.getImageLength();
    ms.rgb = samples > 1 || photo == PhotoInterp.RGB;
    ms.interleaved = false;
    ms.sizeC = isRGB() ? samples : 1;
    ms.pixelType = ifd.getPixelType();

    if (ms.pixelType == FormatTools.UINT32) {
        ms.pixelType = FormatTools.FLOAT;
    }

    ms.imageCount = ifds.size();
    ms.sizeZ = getImageCount();
    ms.sizeT = 1;
    
    LOGGER.info("Reading LSM metadata for series #{}", series);
}

private String setupImageMetadata(MetadataStore store, int series) throws FormatException {
    int instrument = getEffectiveSeries(series);
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
    
    return buildImageName(series);
}

private String buildImageName(int series) {
    String imageName = getLSMFileFromSeries(series);
    if (imageName.indexOf('.') != -1) {
        imageName = imageName.substring(0, imageName.lastIndexOf("."));
    }
    if (imageName.indexOf(File.separator) != -1) {
        imageName = imageName.substring(imageName.lastIndexOf(File.separator) + 1);
    }
    if (lsmFilenames.length != getSeriesCount()) {
        imageName += " #" + (getPosition(series) + 1);
    }
    return imageName;
}

private void processCZTagMetadata(RandomAccessInputStream ras, int series, MetadataStore store) 
        throws IOException {
    ras.seek(16);
    CoreMetadata ms = core.get(series);
    
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();

    handleDataType(ras);
    handleExtendedMetadata(ras);
    handleScanType(ras, ms);
    
    finalizeDimensionSettings(ms, series);
}

private void handleDataType(RandomAccessInputStream ras) throws IOException {
    int dataType = ras.readInt();
    String dataTypeDesc = switch (dataType) {
        case 2 -> "12 bit unsigned integer";
        case 5 -> "32 bit float";
        case 0 -> "varying data types";
        default -> "8 bit unsigned integer";
    };
    addSeriesMeta("DataType", dataTypeDesc);
}

private void handleExtendedMetadata(RandomAccessInputStream ras) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readExtendedMetadataFields(ras);
    } else {
        ras.seek(88);
    }
}

private void readExtendedMetadataFields(RandomAccessInputStream ras) throws IOException {
    ras.seek(0);
    addSeriesMeta("MagicNumber", ras.readInt());
    addSeriesMeta("StructureSize", ras.readInt());
    addSeriesMeta("DimensionX", ras.readInt());
    addSeriesMeta("DimensionY", ras.readInt());

    ras.seek(32);
    addSeriesMeta("ThumbnailX", ras.readInt());
    addSeriesMeta("ThumbnailY", ras.readInt());

    pixelSizeX = ras.readDouble() * 1000000;
    pixelSizeY = ras.readDouble() * 1000000;
    pixelSizeZ = ras.readDouble() * 1000000;

    addSeriesMeta("VoxelSizeX", pixelSizeX);
    addSeriesMeta("VoxelSizeY", pixelSizeY);
    addSeriesMeta("VoxelSizeZ", pixelSizeZ);

    originX = ras.readDouble() * 1000000;
    originY = ras.readDouble() * 1000000;
    originZ = ras.readDouble() * 1000000;

    addSeriesMeta("OriginX", originX);
    addSeriesMeta("OriginY", originY);
    addSeriesMeta("OriginZ", originZ);
}

private void handleScanType(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
    int scanType = ras.readShort();
    ScanTypeInfo info = getScanTypeInfo(scanType);
    addSeriesMeta("ScanType", info.description);
    ms.dimensionOrder = info.dimensionOrder;
}

private record ScanTypeInfo(String description, String dimensionOrder) {}

private ScanTypeInfo getScanTypeInfo(int scanType) {
    return switch (scanType) {
        case 0 -> new ScanTypeInfo("x-y-z scan", "XYZCT");
        case 1 -> new ScanTypeInfo("z scan (x-z plane)", "XYZCT");
        case 2 -> new ScanTypeInfo("line scan", "XYZCT");
        case 3 -> new ScanTypeInfo("time series x-y", "XYTCZ");
        case 4 -> new ScanTypeInfo("time series x-z", "XYZTC");
        case 5 -> new ScanTypeInfo("time series 'Mean of ROIs'", "XYTCZ");
        case 6 -> new ScanTypeInfo("time series x-y-z", "XYZTC");
        case 7 -> new ScanTypeInfo("spline scan", "XYCTZ");
        case 8 -> new ScanTypeInfo("spline scan x-z", "XYCZT");
        case 9 -> new ScanTypeInfo("time series spline plane x-z", "XYTCZ");
        case 10 -> new ScanTypeInfo("point mode", "XYZCT");
        default -> new ScanTypeInfo("x-y-z scan", "XYZCT");
    };
}

private void finalizeDimensionSettings(CoreMetadata ms, int series) {
    ms.indexed = lut != null && lut[series] != null;
    if (isIndexed()) {
        ms.rgb = false;
    }
    if (getSizeC() == 0) ms.sizeC = 1;

    if (isRGB()) {
        ms.dimensionOrder = getDimensionOrder().replaceAll("C", "")
                                              .replaceAll("XY", "XYC");
    }
    
    calculateImageCount(ms);
}

private void calculateImageCount(CoreMetadata ms) {
    int calculatedCount = (getEffectiveSizeC() == 0) 
        ? getSizeZ() * getSizeT() 
        : getSizeZ() * getSizeT() * getEffectiveSizeC();

    ms.imageCount = calculatedCount;
    
    if (getImageCount() != ms.ifds.size()) {
        adjustImageCountForMismatch(ms);
    }

    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void adjustImageCountForMismatch(CoreMetadata ms) {
    int diff = getImageCount() - ms.ifds.size();
    ms.imageCount = ms.ifds.size();
    
    if (diff % getSizeZ() == 0) {
        ms.sizeT -= (diff / getSizeZ());
    } else if (diff % getSizeT() == 0) {
        ms.sizeZ -= (diff / getSizeT());
    } else if (getSizeZ() > 1) {
        ms.sizeZ = ms.ifds.size();
        ms.sizeT = 1;
    } else if (getSizeT() > 1) {
        ms.sizeT = ms.ifds.size();
        ms.sizeZ = 1;
    }
}

private void processScanInformation(RandomAccessInputStream ras, int series, MetadataStore store) 
        throws IOException {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        ras.skipBytes(182);
        return;
    }
    
    ScanHeaderOffsets offsets = readScanHeader(ras);
    processSpectralScanInfo(ras);
    processDataTypeClassification(ras);
    processOverlayData(ras, series, store, offsets);
    processModuloDimensions(ras, series);
}

private record ScanHeaderOffsets(long channelColors, long scanInfo, long appTag, 
                                long timestamp, long eventList, long wavelength) {}

private ScanHeaderOffsets readScanHeader(RandomAccessInputStream ras) throws IOException {
    long[] overlayOffsets = new long[9];
    overlayOffsets[0] = ras.readInt();
    overlayOffsets[1] = ras.readInt();
    overlayOffsets[2] = ras.readInt();

    long channelColorsOffset = ras.readInt();
    addSeriesMeta("TimeInterval", ras.readDouble());
    ras.skipBytes(4);
    long scanInformationOffset = ras.readInt();
    long applicationTagOffset = ras.readInt();
    long timeStampOffset = ras.readInt();
    long eventListOffset = ras.readInt();
    overlayOffsets[3] = ras.readInt();
    overlayOffsets[4] = ras.readInt();
    ras.skipBytes(4);

    addSeriesMeta("DisplayAspectX", ras.readDouble());
    addSeriesMeta("DisplayAspectY", ras.readDouble());
    addSeriesMeta("DisplayAspectZ", ras.readDouble());
    addSeriesMeta("DisplayAspectTime", ras.readDouble());

    overlayOffsets[5] = ras.readInt();
    overlayOffsets[6] = ras.readInt();
    overlayOffsets[7] = ras.readInt();
    overlayOffsets[8] = ras.readInt();

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
        String[] overlayKeys = {"VectorOverlay", "InputLut", "OutputLut", "ROI", 
                               "BleachROI", "MeanOfRoisOverlay", "TopoIsolineOverlay", 
                               "TopoProfileOverlay", "LinescanOverlay"};
        for (int i = 0; i < overlayOffsets.length; i++) {
            parseOverlays(series, overlayOffsets[i], overlayKeys[i], makeFilterMetadata());
        }
    }

    addSeriesMeta("ToolbarFlags", ras.readInt());
    long channelWavelengthOffset = ras.readInt();
    ras.skipBytes(64);
    
    return new ScanHeaderOffsets(channelColorsOffset, scanInformationOffset, 
                                applicationTagOffset, timeStampOffset, 
                                eventListOffset, channelWavelengthOffset);
}

private void processSpectralScanInfo(RandomAccessInputStream ras) throws IOException {
    int spectralScan = ras.readShort();
    addSeriesMeta("SpectralScan", 
                 spectralScan != 1 ? "no spectral scan" : "acquired with spectral scan");
}

private void processDataTypeClassification(RandomAccessInputStream ras) throws IOException {
    int type = ras.readInt();
    String typeDescription = switch (type) {
        case 1 -> "calculated data";
        case 2 -> "animation";
        default -> "original scan data";
    };
    addSeriesMeta("DataType2", typeDescription);
}

private void processOverlayData(RandomAccessInputStream ras, int series, 
                               MetadataStore store, ScanHeaderOffsets offsets) throws IOException {
    // Overlay processing already done in readScanHeader
}

private void processModuloDimensions(RandomAccessInputStream ras, int series) throws IOException {
    CoreMetadata ms = core.get(series);
    
    rotations = ras.readInt();
    phases = ras.readInt();
    illuminations = ras.readInt();

    if (rotations > 1) {
        ms.moduloZ.step = ms.sizeZ;
        ms.moduloZ.end = ms.sizeZ * (rotations - 1);
        ms.moduloZ.type = FormatTools.ROTATION;
        ms.sizeZ *= rotations;
    }

    if (illuminations > 1) {
        ms.moduloC.step = ms.sizeC;
        ms.moduloC.end = ms.sizeC * (illuminations - 1);
        ms.moduloC.type = FormatTools.ILLUMINATION;
        ms.moduloC.parentType = FormatTools.CHANNEL;
        ms.sizeC *= illuminations;
    }

    if (phases > 1) {
        ms.moduloT.step = ms.sizeT;
        ms.moduloT.end = ms.sizeT * (phases - 1);
        ms.moduloT.type = FormatTools.PHASE;
        ms.sizeT *= phases;
    }

    for (int c = 0; c < getEffectiveSizeC(); c++) {
        String lsid = MetadataTools.createLSID("Channel", series, c);
        makeFilterMetadata().setChannelID(lsid, series, c);
    }
    
    ras.skipBytes(52);
}

private void processChannelData(RandomAccessInputStream ras, int series, MetadataStore store) 
        throws IOException {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) return;
    
    int tilePositionOffset = ras.readInt();
    ras.skipBytes(36);
    int positionOffset = ras.readInt();
    
    addSeriesMeta("DimensionZ", getSizeZ());
    addSeriesMeta("DimensionChannels", getSizeC());
    addSeriesMeta("DimensionM", dimensionM);
    addSeriesMeta("DimensionP", dimensionP);
    
    if (lsmFilenames.length == 1) {
        xCoordinates.clear();
        yCoordinates.clear();
        zCoordinates.clear();
    }
    
    processCoordinateData(positionOffset, tilePositionOffset);
}

private void processCoordinateData(int positionOffset, int tilePositionOffset) throws IOException {
    if (positionOffset != 0) {
        processPositionCoordinates(positionOffset);
    }
    
    if (tilePositionOffset != 0) {
        processTileCoordinates(tilePositionOffset);
    }
}

private void processPositionCoordinates(int positionOffset) throws IOException {
    in.seek(positionOffset);
    int nPositions = in.readInt();
    for (int i = 0; i < nPositions; i++) {
        double xPos = originX + in.readDouble() * 1000000;
        double yPos = originY + in.readDouble() * 1000000;
        double zPos = originZ + in.readDouble() * 1000000;
        xCoordinates.add(xPos);
        yCoordinates.add(yPos);
        zCoordinates.add(zPos);

        addGlobalMetaList("X position for position", xPos);
        addGlobalMetaList("Y position for position", yPos);
        addGlobalMetaList("Z position for position", zPos);
    }
}

private void processTileCoordinates(int tilePositionOffset) throws IOException {
    in.seek(tilePositionOffset);
    int nTiles = in.readInt();
    for (int i = 0; i < nTiles; i++) {
        processSingleTileCoordinate(i);
    }
}

private void processSingleTileCoordinate(int index) throws IOException {
    double xPos = originX + in.readDouble() * 1000000;
    double yPos = originY + in.readDouble() * 1000000;
    double zPos = originZ + in.readDouble() * 1000000;
    
    updateCoordinateList(xCoordinates, xPos, index);
    updateCoordinateList(yCoordinates, yPos, index);
    updateCoordinateList(zCoordinates, zPos, index);

    addGlobalMetaList("X position for position", xPos);
    addGlobalMetaList("Y position for position", yPos);
    addGlobalMetaList("Z position for position", zPos);
}

private void updateCoordinateList(List<Double> coordinates, double value, int index) {
    if (coordinates.size() > index) {
        coordinates.set(index, coordinates.get(index) + value);
    } else if (coordinates.size() == index) {
        coordinates.add(value);
    }
}

private void processSupplementaryMetadata(RandomAccessInputStream ras, int series, 
                                        MetadataStore store) throws IOException {
    // Additional metadata processing would go here
}

private void applyPhysicalSizes(MetadataStore store, int series) throws FormatException {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) return;
    
    Length pixX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length pixY = FormatTools.getPhysicalSizeY(pixelSizeY);
    Length pixZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);
    
    if (pixX != null) store.setPixelsPhysicalSizeX(pixX, series);
    if (pixY != null) store.setPixelsPhysicalSizeY(pixY, series);
    if (pixZ != null) store.setPixelsPhysicalSizeZ(pixZ, series);
}