protected void initMetadata(int series) throws FormatException, IOException {
    setupBasicMetadata(series);
    processImageMetadata(series);
    processLSMMetadata(series);
    finalizeMetadata(series);
}

private void setupBasicMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);

    in.close();
    in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
    in.order(isLittleEndian());

    tiffParser = new TiffParser(in);

    PhotoInterp photo = ifd.getPhotometricInterpretation();
    int samples = ifd.getSamplesPerPixel();

    CoreMetadata ms = core.get(series);
    ms.sizeX = (int) ifd.getImageWidth();
    ms.sizeY = (int) ifd.getImageLength();
    ms.rgb = samples > 1 || photo == PhotoInterp.RGB;
    ms.interleaved = false;
    ms.sizeC = isRGB() ? samples : 1;
    ms.pixelType = ifd.getPixelType();

    // Known DataType values suggest that uint32 data is not possible.
    // We know that some TIFF metadata (e.g. RowsPerStrip) is missing
    // or incorrect for many .lsm files, and a uint32 pixel type here
    // suggests that the SampleFormat tag is missing.
    // For now, assume that all 32 bit data is floating point.
    if (ms.pixelType == FormatTools.UINT32) {
        ms.pixelType = FormatTools.FLOAT;
    }

    ms.imageCount = ifds.size();
    ms.sizeZ = getImageCount();
    ms.sizeT = 1;
}

private void processImageMetadata(int series) throws FormatException, IOException {
    LOGGER.info("Reading LSM metadata for series #{}", series);

    MetadataStore store = makeFilterMetadata();
    int instrument = getEffectiveSeries(series);

    String imageName = extractImageName(series);
    
    // link Instrument and Image
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);

    imageNames.add(imageName);
}

private String extractImageName(int series) {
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

private void processLSMMetadata(int series) throws FormatException, IOException {
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);
    
    RandomAccessInputStream ras = getCZTag(ifd);
    if (ras == null) {
        return;
    }

    try {
        readBasicDimensions(ras, series);
        readScanType(ras, series);
        readChannelInfo(ras, series);
        readOffsets(ras, series);
        readModuloDimensions(ras, series);
        readReferencedStructures(ras, series, ifd);
    } finally {
        ras.close();
    }
}

private void readBasicDimensions(RandomAccessInputStream ras, int series) 
        throws IOException {
    CoreMetadata ms = core.get(series);
    
    ras.seek(16);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();

    int dataType = ras.readInt();
    handleDataType(dataType);
}

private void handleDataType(int dataType) {
    switch (dataType) {
        case 2:
            addSeriesMeta("DataType", "12 bit unsigned integer");
            break;
        case 5:
            addSeriesMeta("DataType", "32 bit float");
            break;
        case 0:
            addSeriesMeta("DataType", "varying data types");
            break;
        default:
            addSeriesMeta("DataType", "8 bit unsigned integer");
    }
}

private void readScanType(RandomAccessInputStream ras, int series) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readExtendedMetadata(ras);
    } else {
        ras.seek(88);
    }

    int scanType = ras.readShort();
    handleScanType(scanType, series);
}

private void readExtendedMetadata(RandomAccessInputStream ras) throws IOException {
    ras.seek(0);
    addSeriesMeta("MagicNumber ", ras.readInt());
    addSeriesMeta("StructureSize", ras.readInt());
    addSeriesMeta("DimensionX", ras.readInt());
    addSeriesMeta("DimensionY", ras.readInt());

    ras.seek(32);
    addSeriesMeta("ThumbnailX", ras.readInt());
    addSeriesMeta("ThumbnailY", ras.readInt());

    // pixel sizes are stored in meters, we need them in microns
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

private void handleScanType(int scanType, int series) {
    CoreMetadata ms = core.get(series);
    
    switch (scanType) {
        case 0:
            addSeriesMeta("ScanType", "x-y-z scan");
            ms.dimensionOrder = "XYZCT";
            break;
        case 1:
            addSeriesMeta("ScanType", "z scan (x-z plane)");
            ms.dimensionOrder = "XYZCT";
            break;
        case 2:
            addSeriesMeta("ScanType", "line scan");
            ms.dimensionOrder = "XYZCT";
            break;
        case 3:
            addSeriesMeta("ScanType", "time series x-y");
            ms.dimensionOrder = "XYTCZ";
            break;
        case 4:
            addSeriesMeta("ScanType", "time series x-z");
            ms.dimensionOrder = "XYZTC";
            break;
        case 5:
            addSeriesMeta("ScanType", "time series 'Mean of ROIs'");
            ms.dimensionOrder = "XYTCZ";
            break;
        case 6:
            addSeriesMeta("ScanType", "time series x-y-z");
            ms.dimensionOrder = "XYZTC";
            break;
        case 7:
            addSeriesMeta("ScanType", "spline scan");
            ms.dimensionOrder = "XYCTZ";
            break;
        case 8:
            addSeriesMeta("ScanType", "spline scan x-z");
            ms.dimensionOrder = "XYCZT";
            break;
        case 9:
            addSeriesMeta("ScanType", "time series spline plane x-z");
            ms.dimensionOrder = "XYTCZ";
            break;
        case 10:
            addSeriesMeta("ScanType", "point mode");
            ms.dimensionOrder = "XYZCT";
            break;
        default:
            addSeriesMeta("ScanType", "x-y-z scan");
            ms.dimensionOrder = "XYZCT";
    }
}

private void readChannelInfo(RandomAccessInputStream ras, int series) throws IOException {
    CoreMetadata ms = core.get(series);
    
    ms.indexed = lut != null && lut[series] != null;
    if (isIndexed()) {
        ms.rgb = false;
    }
    if (getSizeC() == 0) ms.sizeC = 1;

    if (isRGB()) {
        // shuffle C to front of order string
        ms.dimensionOrder = getDimensionOrder().replaceAll("C", "");
        ms.dimensionOrder = getDimensionOrder().replaceAll("XY", "XYC");
    }

    calculateImageCount(ms, series);
    adjustDimensionsForIFDs(ms, series);
}

private void calculateImageCount(CoreMetadata ms, int series) {
    if (getEffectiveSizeC() == 0) {
        ms.imageCount = getSizeZ() * getSizeT();
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }
}

private void adjustDimensionsForIFDs(CoreMetadata ms, int series) {
    IFDList ifds = ifdsList.get(series);
    
    if (getImageCount() != ifds.size()) {
        int diff = getImageCount() - ifds.size();
        ms.imageCount = ifds.size();
        adjustDimension(ms, diff);
    }

    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void adjustDimension(CoreMetadata ms, int diff) {
    if (diff % getSizeZ() == 0) {
        ms.sizeT -= (diff / getSizeZ());
    } else if (diff % getSizeT() == 0) {
        ms.sizeZ -= (diff / getSizeT());
    } else if (getSizeZ() > 1) {
        ms.sizeZ = getImageCount();
        ms.sizeT = 1;
    } else if (getSizeT() > 1) {
        ms.sizeT = getImageCount();
        ms.sizeZ = 1;
    }
}

private void readOffsets(RandomAccessInputStream ras, int series) throws IOException {
    channelColor = new Color[getSizeC()];

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readDetailedOffsets(ras, series);
    } else {
        ras.skipBytes(182);
    }
}

private void readDetailedOffsets(RandomAccessInputStream ras, int series) throws IOException {
    int spectralScan = ras.readShort();
    if (spectralScan != 1) {
        addSeriesMeta("SpectralScan", "no spectral scan");
    } else {
        addSeriesMeta("SpectralScan", "acquired with spectral scan");
    }

    int type = ras.readInt();
    handleDataType2(type);

    long[] overlayOffsets = new long[9];
    String[] overlayKeys = new String[]{"VectorOverlay", "InputLut",
        "OutputLut", "ROI", "BleachROI", "MeanOfRoisOverlay",
        "TopoIsolineOverlay", "TopoProfileOverlay", "LinescanOverlay"};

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
        for (int i = 0; i < overlayOffsets.length; i++) {
            parseOverlays(series, overlayOffsets[i], overlayKeys[i], makeFilterMetadata());
        }
    }

    addSeriesMeta("ToolbarFlags", ras.readInt());

    long channelWavelengthOffset = ras.readInt();
    ras.skipBytes(64);
}

private void handleDataType2(int type) {
    switch (type) {
        case 1:
            addSeriesMeta("DataType2", "calculated data");
            break;
        case 2:
            addSeriesMeta("DataType2", "animation");
            break;
        default:
            addSeriesMeta("DataType2", "original scan data");
    }
}

private void readModuloDimensions(RandomAccessInputStream ras, int series) throws IOException {
    // NB: the Zeiss LSM 5.5 specification indicates that there should be
    //     15 32-bit integers here; however, there are actually 16 32-bit
    //     integers before the tile position offset.
    //     We have confirmed with Zeiss that this is correct, and the 6.0
    //     specification was updated to contain the correct information.

    // rotations and phases may be reversed
    // we only have examples where both values are equal
    rotations = ras.readInt();
    phases = ras.readInt();
    illuminations = ras.readInt();

    CoreMetadata ms = core.get(series);
    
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
}

private void readReferencedStructures(RandomAccessInputStream ras, int series, IFD ifd) 
        throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        ras.skipBytes(52);
        int tilePositionOffset = ras.readInt();
        ras.skipBytes(36);
        int positionOffset = ras.readInt();
        readPositionData(positionOffset, tilePositionOffset);
    }
}

private void readPositionData(int positionOffset, int tilePositionOffset) throws IOException {
    addSeriesMeta("DimensionZ", getSizeZ());
    addSeriesMeta("DimensionChannels", getSizeC());
    addSeriesMeta("DimensionM", dimensionM);
    addSeriesMeta("DimensionP", dimensionP);

    if (lsmFilenames.length == 1) {
        xCoordinates.clear();
        yCoordinates.clear();
        zCoordinates.clear();
    }

    if (positionOffset != 0) {
        readPositionCoordinates(positionOffset);
    }

    if (tilePositionOffset != 0) {
        readTilePositionCoordinates(tilePositionOffset);
    }
}

private void readPositionCoordinates(int positionOffset) throws IOException {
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

private void readTilePositionCoordinates(int tilePositionOffset) throws IOException {
    in.seek(tilePositionOffset);
    int nTiles = in.readInt();
    for (int i = 0; i < nTiles; i++) {
        double xPos = originX + in.readDouble() * 1000000;
        double yPos = originY + in.readDouble() * 1000000;
        double zPos = originZ + in.readDouble() * 1000000;
        updateCoordinate(xPos, yPos, zPos, i);
    }
}

private void updateCoordinate(double xPos, double yPos, double zPos, int index) {
    if (xCoordinates.size() > index) {
        xPos += xCoordinates.get(index);
        xCoordinates.set(index, xPos);
    } else if (xCoordinates.size() == index) {
        xCoordinates.add(xPos);
    }
    if (yCoordinates.size() > index) {
        yPos += yCoordinates.get(index);
        yCoordinates.set(index, yPos);
    } else if (yCoordinates.size() == index) {
        yCoordinates.add(yPos);
    }
    if (zCoordinates.size() > index) {
        zPos += zCoordinates.get(index);
        zCoordinates.set(index, zPos);
    } else if (zCoordinates.size() == index) {
        zCoordinates.add(zPos);
    }

    addGlobalMetaList("X position for position", xPos);
    addGlobalMetaList("Y position for position", yPos);
    addGlobalMetaList("Z position for position", zPos);
}

private void finalizeMetadata(int series) throws FormatException, IOException {
    // Implementation would continue with remaining logic...
    // This is a simplified version showing the refactoring approach
}