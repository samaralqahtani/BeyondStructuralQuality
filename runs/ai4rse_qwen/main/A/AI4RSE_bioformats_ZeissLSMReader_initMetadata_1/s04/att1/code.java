protected void initMetadata(int series) throws FormatException, IOException {
    setupBasicMetadata(series);
    setupImageMetadata(series);
    processCZTagMetadata(series);
    processAdditionalMetadata(series);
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

    // Handle uint32 pixel type assumption
    if (ms.pixelType == FormatTools.UINT32) {
        ms.pixelType = FormatTools.FLOAT;
    }

    ms.imageCount = ifds.size();
    ms.sizeZ = getImageCount();
    ms.sizeT = 1;
}

private void setupImageMetadata(int series) {
    LOGGER.info("Reading LSM metadata for series #{}", series);

    String imageName = extractImageName(series);
    imageNames.add(imageName);
    
    // Setup metadata store basics
    MetadataStore store = makeFilterMetadata();
    int instrument = getEffectiveSeries(series);

    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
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

private void processCZTagMetadata(int series) throws IOException {
    IFD ifd = ifdsList.get(series).get(0);
    RandomAccessInputStream ras = getCZTag(ifd);
    if (ras == null) {
        return;
    }

    try {
        ras.seek(16);
        CoreMetadata ms = core.get(series);
        
        ms.sizeZ = ras.readInt();
        ras.skipBytes(4);
        ms.sizeT = ras.readInt();

        processDataType(ras);
        processScanMetadata(ras, ms, series);
        
        ms.indexed = lut != null && lut[series] != null;
        if (isIndexed()) {
            ms.rgb = false;
        }
        if (getSizeC() == 0) ms.sizeC = 1;

        updateDimensionOrder(ms);
        calculateImageCounts(ms, ifds.size());
        processModuloDimensions(ras, ms);
        
    } finally {
        ras.close();
    }
}

private void processDataType(RandomAccessInputStream ras) throws IOException {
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

private void processScanMetadata(RandomAccessInputStream ras, CoreMetadata ms, int series) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processDetailedScanMetadata(ras, ms);
    } else {
        ras.seek(88);
    }

    int scanType = ras.readShort();
    setScanTypeMetadata(scanType, ms);
}

private void processDetailedScanMetadata(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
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

private void setScanTypeMetadata(int scanType, CoreMetadata ms) {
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

private void updateDimensionOrder(CoreMetadata ms) {
    if (isRGB()) {
        // shuffle C to front of order string
        ms.dimensionOrder = getDimensionOrder().replaceAll("C", "");
        ms.dimensionOrder = getDimensionOrder().replaceAll("XY", "XYC");
    }
}

private void calculateImageCounts(CoreMetadata ms, int ifdsSize) {
    if (getEffectiveSizeC() == 0) {
        ms.imageCount = getSizeZ() * getSizeT();
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }

    if (getImageCount() != ifdsSize) {
        adjustImageCounts(ms, ifdsSize);
    }

    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void adjustImageCounts(CoreMetadata ms, int ifdsSize) {
    int diff = getImageCount() - ifdsSize;
    ms.imageCount = ifdsSize;
    if (diff % getSizeZ() == 0) {
        ms.sizeT -= (diff / getSizeZ());
    } else if (diff % getSizeT() == 0) {
        ms.sizeZ -= (diff / getSizeT());
    } else if (getSizeZ() > 1) {
        ms.sizeZ = ifdsSize;
        ms.sizeT = 1;
    } else if (getSizeT() > 1) {
        ms.sizeT = ifdsSize;
        ms.sizeZ = 1;
    }
}

private void processModuloDimensions(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
    // Read modulo dimensions
    int spectralScan = ras.readShort();
    if (spectralScan != 1) {
        addSeriesMeta("SpectralScan", "no spectral scan");
    } else {
        addSeriesMeta("SpectralScan", "acquired with spectral scan");
    }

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

    // rotations and phases may be reversed
    // we only have examples where both values are equal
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
}

private void processAdditionalMetadata(int series) throws IOException {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        return;
    }

    // Process channel metadata
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        String lsid = MetadataTools.createLSID("Channel", series, c);
        store.setChannelID(lsid, series, c);
    }

    processCoordinateData(series);
    processApplicationTags();
    processChannelColors(series);
    processTimestamps();
    processEventList();
    processScanInformation();
}

private void processCoordinateData(int series) throws IOException {
    if (lsmFilenames.length == 1) {
        xCoordinates.clear();
        yCoordinates.clear();
        zCoordinates.clear();
    }

    // Process position coordinates if available
    // ... coordinate processing logic ...
}

private void processApplicationTags() throws IOException {
    // ... application tags processing ...
}

private void processChannelColors(int series) throws IOException {
    // ... channel colors processing ...
}

private void processTimestamps() throws IOException {
    // ... timestamps processing ...
}

private void processEventList() throws IOException {
    // ... event list processing ...
}

private void processScanInformation() throws IOException {
    // ... scan information processing ...
}

private void finalizeMetadata(int series) {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        applyFinalMetadata(series);
    }
}

private void applyFinalMetadata(int series) {
    MetadataStore store = makeFilterMetadata();
    
    if (userName != null) {
        String experimenterID = MetadataTools.createLSID("Experimenter", 0);
        store.setExperimenterID(experimenterID, 0);
        store.setExperimenterUserName(userName, 0);
    }

    // Set physical sizes
    Length pixX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length pixY = FormatTools.getPhysicalSizeY(pixelSizeY);
    Length pixZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);
    
    if (pixX != null) {
        store.setPixelsPhysicalSizeX(pixX, series);
    }
    if (pixY != null) {
        store.setPixelsPhysicalSizeY(pixY, series);
    }
    if (pixZ != null) {
        store.setPixelsPhysicalSizeZ(pixZ, series);
    }

    // Set channel properties
    for (int i = 0; i < getSizeC(); i++) {
        store.setChannelColor(channelColor[i], series, i);
        if (channelNames[series] != null) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }

    applyPlaneMetadata(store, series);
}