protected void initMetadata(int series) throws FormatException, IOException {
    initializeCoreMetadata(series);
    
    LOGGER.info("Reading LSM metadata for series #{}", series);
    
    MetadataStore store = makeFilterMetadata();
    String imageName = extractImageName(series);
    String instrumentID = setupInstrumentAndImage(store, series, imageName);
    
    RandomAccessInputStream ras = getCZTag(core.get(series).ifds.get(0));
    if (ras == null) {
        imageNames.add(imageName);
        return;
    }
    
    try {
        processCZTagData(ras, series);
        
        if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
            readExtendedMetadata(ras, store, series);
        }
        
        finalizeImageConfiguration(series);
        processChannelMetadata(ras, store, series);
        processPositionData(store, series);
        processScanInformation(ras, store, series, instrumentID);
        applyMetadataToStore(store, series, imageName);
    } finally {
        ras.close();
    }
}

private void initializeCoreMetadata(int series) throws FormatException, IOException {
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

private String setupInstrumentAndImage(MetadataStore store, int series, String imageName) {
    int instrument = getEffectiveSeries(series);
    
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
    store.setImageName(imageName, series);
    
    return instrumentID;
}

private void processCZTagData(RandomAccessInputStream ras, int series) throws IOException {
    ras.seek(16);
    
    CoreMetadata ms = core.get(series);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();

    int dataType = ras.readInt();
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

private void readExtendedMetadata(RandomAccessInputStream ras, int series) throws IOException {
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

private void processScanType(RandomAccessInputStream ras, int series) throws IOException {
    int scanType = ras.readShort();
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

private void finalizeImageConfiguration(int series) {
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

    if (getEffectiveSizeC() == 0) {
        ms.imageCount = getSizeZ() * getSizeT();
    }
    else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }

    if (getImageCount() != core.get(series).ifds.size()) {
        adjustDimensionsForMismatch(series);
    }

    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void adjustDimensionsForMismatch(int series) {
    CoreMetadata ms = core.get(series);
    int diff = getImageCount() - core.get(series).ifds.size();
    ms.imageCount = core.get(series).ifds.size();
    
    if (diff % getSizeZ() == 0) {
        ms.sizeT -= (diff / getSizeZ());
    }
    else if (diff % getSizeT() == 0) {
        ms.sizeZ -= (diff / getSizeT());
    }
    else if (getSizeZ() > 1) {
        ms.sizeZ = core.get(series).ifds.size();
        ms.sizeT = 1;
    }
    else if (getSizeT() > 1) {
        ms.sizeT = core.get(series).ifds.size();
        ms.sizeZ = 1;
    }
}

private void processChannelMetadata(RandomAccessInputStream ras, MetadataStore store, int series) throws IOException {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        ras.skipBytes(182);
        return;
    }
    
    processExtendedChannelData(ras, series);
    
    if (getSizeC() > 1) {
        if (!splitPlanes) splitPlanes = isRGB();
        core.get(series).rgb = false;
        if (splitPlanes) core.get(series).imageCount *= getSizeC();
    }
    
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
    
    updateModuloDimensions(series);
}

private void processExtendedChannelData(RandomAccessInputStream ras, int series) throws IOException {
    int spectralScan = ras.readShort();
    if (spectralScan != 1) {
        addSeriesMeta("SpectralScan", "no spectral scan");
    }
    else addSeriesMeta("SpectralScan", "acquired with spectral scan");

    int type = ras.readInt();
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

    long[] overlayOffsets = new long[9];
    String[] overlayKeys = new String[] {"VectorOverlay", "InputLut",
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
        for (int i=0; i<overlayOffsets.length; i++) {
            parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
        }
    }

    addSeriesMeta("ToolbarFlags", ras.readInt());

    long channelWavelengthOffset = ras.readInt();
    ras.skipBytes(64);
}

private void updateModuloDimensions(int series) {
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
}

private void processPositionData(MetadataStore store, int series) throws IOException {
    // Stub for position data processing
}

private void processScanInformation(RandomAccessInputStream ras, MetadataStore store, 
                                   int series, String instrumentID) throws IOException {
    // Stub for scan information processing
}

private void applyMetadataToStore(MetadataStore store, int series, String imageName) {
    // Stub for applying metadata to store
}