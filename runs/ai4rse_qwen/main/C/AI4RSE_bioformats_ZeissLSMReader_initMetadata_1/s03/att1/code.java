protected void initMetadata(int series) throws FormatException, IOException {
    initializeCoreMetadata(series);
    
    LOGGER.info("Reading LSM metadata for series #{}", series);
    
    MetadataStore store = makeFilterMetadata();
    String imageName = extractImageName(series);
    
    // Link Instrument and Image
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    int instrument = getEffectiveSeries(series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
    
    RandomAccessInputStream ras = getCZTag(core.get(series).ifdList.get(0));
    if (ras == null) {
        imageNames.add(imageName);
        return;
    }
    
    processCZTag(ras, series);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processExtendedMetadata(ras, store, series);
    }
    
    finalizeMetadata(store, series, imageName);
    ras.close();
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

private void processCZTag(RandomAccessInputStream ras, int series) throws IOException {
    ras.seek(16);
    
    CoreMetadata ms = core.get(series);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();
    
    int dataType = ras.readInt();
    addSeriesMeta("DataType", getDataTypeDescription(dataType));
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readBasicMetadata(ras);
    } else {
        ras.seek(88);
    }
    
    int scanType = ras.readShort();
    ScanTypeInfo scanInfo = getScanTypeInfo(scanType);
    addSeriesMeta("ScanType", scanInfo.description);
    ms.dimensionOrder = scanInfo.dimensionOrder;
    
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
    
    updateImageCounts(ms);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processAdvancedMetadata(ras, series);
    } else {
        ras.skipBytes(182);
    }
    
    processModuloDimensions(ras, ms);
}

private String getDataTypeDescription(int dataType) {
    switch (dataType) {
        case 2: return "12 bit unsigned integer";
        case 5: return "32 bit float";
        case 0: return "varying data types";
        default: return "8 bit unsigned integer";
    }
}

private static class ScanTypeInfo {
    final String description;
    final String dimensionOrder;
    
    ScanTypeInfo(String description, String dimensionOrder) {
        this.description = description;
        this.dimensionOrder = dimensionOrder;
    }
}

private ScanTypeInfo getScanTypeInfo(int scanType) {
    switch (scanType) {
        case 0: return new ScanTypeInfo("x-y-z scan", "XYZCT");
        case 1: return new ScanTypeInfo("z scan (x-z plane)", "XYZCT");
        case 2: return new ScanTypeInfo("line scan", "XYZCT");
        case 3: return new ScanTypeInfo("time series x-y", "XYTCZ");
        case 4: return new ScanTypeInfo("time series x-z", "XYZTC");
        case 5: return new ScanTypeInfo("time series 'Mean of ROIs'", "XYTCZ");
        case 6: return new ScanTypeInfo("time series x-y-z", "XYZTC");
        case 7: return new ScanTypeInfo("spline scan", "XYCTZ");
        case 8: return new ScanTypeInfo("spline scan x-z", "XYCZT");
        case 9: return new ScanTypeInfo("time series spline plane x-z", "XYTCZ");
        case 10: return new ScanTypeInfo("point mode", "XYZCT");
        default: return new ScanTypeInfo("x-y-z scan", "XYZCT");
    }
}

private void readBasicMetadata(RandomAccessInputStream ras) throws IOException {
    ras.seek(0);
    addSeriesMeta("MagicNumber", ras.readInt());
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

private void updateImageCounts(CoreMetadata ms) {
    if (getEffectiveSizeC() == 0) {
        ms.imageCount = getSizeZ() * getSizeT();
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }
    
    if (getImageCount() != ms.ifdList.size()) {
        adjustDimensionsForMismatch(ms);
    }
    
    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void adjustDimensionsForMismatch(CoreMetadata ms) {
    int diff = getImageCount() - ms.ifdList.size();
    ms.imageCount = ms.ifdList.size();
    if (diff % getSizeZ() == 0) {
        ms.sizeT -= (diff / getSizeZ());
    } else if (diff % getSizeT() == 0) {
        ms.sizeZ -= (diff / getSizeT());
    } else if (getSizeZ() > 1) {
        ms.sizeZ = ms.ifdList.size();
        ms.sizeT = 1;
    } else if (getSizeT() > 1) {
        ms.sizeT = ms.ifdList.size();
        ms.sizeZ = 1;
    }
}

private void processAdvancedMetadata(RandomAccessInputStream ras, int series) throws IOException {
    int spectralScan = ras.readShort();
    if (spectralScan != 1) {
        addSeriesMeta("SpectralScan", "no spectral scan");
    } else {
        addSeriesMeta("SpectralScan", "acquired with spectral scan");
    }
    
    int type = ras.readInt();
    addSeriesMeta("DataType2", getDataType2Description(type));
    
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

private String getDataType2Description(int type) {
    switch (type) {
        case 1: return "calculated data";
        case 2: return "animation";
        default: return "original scan data";
    }
}

private void processModuloDimensions(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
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
        String lsid = MetadataTools.createLSID("Channel", getSeries(), c);
        makeFilterMetadata().setChannelID(lsid, getSeries(), c);
    }
}

private void processExtendedMetadata(RandomAccessInputStream ras, MetadataStore store, int series) throws IOException {
    ras.skipBytes(52);
    
    int tilePositionOffset = ras.readInt();
    ras.skipBytes(36);
    int positionOffset = ras.readInt();
    
    // read referenced structures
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
        processPositionData(positionOffset);
    }
    
    if (tilePositionOffset != 0) {
        processTilePositionData(tilePositionOffset);
    }
    
    // Continue with other extended metadata processing...
}

private void processPositionData(int positionOffset) throws IOException {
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

private void processTilePositionData(int tilePositionOffset) throws IOException {
    in.seek(tilePositionOffset);
    int nTiles = in.readInt();
    for (int i = 0; i < nTiles; i++) {
        double xPos = originX + in.readDouble() * 1000000;
        double yPos = originY + in.readDouble() * 1000000;
        double zPos = originZ + in.readDouble() * 1000000;
        updateCoordinate(xPos, yPos, zPos, i);
        
        addGlobalMetaList("X position for position", xPos);
        addGlobalMetaList("Y position for position", yPos);
        addGlobalMetaList("Z position for position", zPos);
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
}

private void finalizeMetadata(MetadataStore store, int series, String imageName) {
    imageNames.add(imageName);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        if (userName != null) {
            String experimenterID = MetadataTools.createLSID("Experimenter", 0);
            store.setExperimenterID(experimenterID, 0);
            store.setExperimenterUserName(userName, 0);
        }
        
        setPhysicalSizes(store, series);
        setChannelMetadata(store, series);
        setPlaneMetadata(store, series);
    }
}

private void setPhysicalSizes(MetadataStore store, int series) {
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
    int stampIndex = 0;
    for (int i = 0; i < series; i++) {
        stampIndex += core.get(i).sizeT;
    }
    
    double firstStamp = 0;
    if (timestamps.size() > 0 && stampIndex < timestamps.size()) {
        firstStamp = timestamps.get(stampIndex).doubleValue();
    }
    
    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = FormatTools.getZCTCoords(this, i);
        
        if (getSizeT() > 1 && zct[2] < timestamps.size() - stampIndex) {
            double thisStamp = timestamps.get(stampIndex + zct[2]).doubleValue();
            store.setPlaneDeltaT(new Time(thisStamp - firstStamp, UNITS.SECOND), series, i);
        }
        if (xCoordinates.size() > series) {
            setPlanePositions(store, series, i);
        }
    }
}

private void setPlanePositions(MetadataStore store, int series, int planeIndex) {
    final Double xCoord = xCoordinates.get(series);
    final Double yCoord = yCoordinates.get(series);
    final Double zCoord = zCoordinates.get(series);
    
    if (xCoord == null) {
        store.setPlanePositionX(null, series, planeIndex);
    } else {
        final Length x = new Length(xCoord, UNITS.REFERENCEFRAME);
        store.setPlanePositionX(x, series, planeIndex);
    }
    if (yCoord == null) {
        store.setPlanePositionY(null, series, planeIndex);
    } else {
        final Length y = new Length(yCoord, UNITS.REFERENCEFRAME);
        store.setPlanePositionY(y, series, planeIndex);
    }
    if (zCoord == null) {
        store.setPlanePositionZ(null, series, planeIndex);
    } else {
        final Length z = new Length(zCoord, UNITS.REFERENCEFRAME);
        store.setPlanePositionZ(z, series, planeIndex);
    }
}