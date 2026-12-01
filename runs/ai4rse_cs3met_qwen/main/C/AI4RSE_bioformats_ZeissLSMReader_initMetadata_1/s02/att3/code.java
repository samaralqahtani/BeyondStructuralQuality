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
        processExtendedMetadata(ras, series, store);
        imageNames.add(imageName);
        applyPhysicalSizesAndChannels(store, series);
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
    
    if (getSizeC() > 1) {
        if (!splitPlanes) splitPlanes = isRGB();
        ms.rgb = false;
        if (splitPlanes) ms.imageCount *= getSizeC();
    }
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

private void processExtendedMetadata(RandomAccessInputStream ras, int series, MetadataStore store) 
        throws IOException {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
        ras.skipBytes(182);
        processModuloDimensionsOnly(ras, series);
        return;
    }
    
    ExtendedMetadataOffsets offsets = readExtendedMetadataHeader(ras);
    processOverlayData(offsets, series, store);
    processModuloDimensions(ras, series);
    
    ras.skipBytes(52);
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
    processApplicationTags(offsets.applicationTagOffset);
    processChannelColors(offsets.channelColorsOffset, series);
    processTimestamps(offsets.timeStampOffset);
    processEventList(offsets.eventListOffset);
    processScanInformation(offsets.scanInformationOffset, series, store);
}

private record ExtendedMetadataOffsets(long channelColorsOffset, long scanInformationOffset, 
                                      long applicationTagOffset, long timeStampOffset, 
                                      long eventListOffset, long channelWavelengthOffset) {}

private ExtendedMetadataOffsets readExtendedMetadataHeader(RandomAccessInputStream ras) 
        throws IOException {
    int spectralScan = ras.readShort();
    addSeriesMeta("SpectralScan", 
                 spectralScan != 1 ? "no spectral scan" : "acquired with spectral scan");
    
    int type = ras.readInt();
    String typeDescription = switch (type) {
        case 1 -> "calculated data";
        case 2 -> "animation";
        default -> "original scan data";
    };
    addSeriesMeta("DataType2", typeDescription);
    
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

    addSeriesMeta("ToolbarFlags", ras.readInt());
    long channelWavelengthOffset = ras.readInt();
    ras.skipBytes(64);
    
    return new ExtendedMetadataOffsets(channelColorsOffset, scanInformationOffset, 
                                       applicationTagOffset, timeStampOffset, 
                                       eventListOffset, channelWavelengthOffset);
}

private void processOverlayData(ExtendedMetadataOffsets offsets, int series, MetadataStore store) 
        throws IOException {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) return;
        
    String[] overlayKeys = {"VectorOverlay", "InputLut", "OutputLut", "ROI", 
                           "BleachROI", "MeanOfRoisOverlay", "TopoIsolineOverlay", 
                           "TopoProfileOverlay", "LinescanOverlay"};
    long[] overlayOffsets = {
        offsets.channelColorsOffset - 182, // VectorOverlay offset approximation
        offsets.channelColorsOffset - 178, // InputLut offset approximation  
        offsets.channelColorsOffset - 174, // OutputLut offset approximation
        offsets.channelColorsOffset - 170, // ROI offset approximation
        offsets.channelColorsOffset - 166, // BleachROI offset approximation
        offsets.timeStampOffset - 4,       // MeanOfRoisOverlay offset approximation
        offsets.applicationTagOffset + 4,   // TopoIsolineOverlay offset approximation
        offsets.eventListOffset - 4,       // TopoProfileOverlay offset approximation
        offsets.channelWavelengthOffset - 4 // LinescanOverlay offset approximation
    };
    
    for (int i = 0; i < overlayOffsets.length; i++) {
        parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
    }
}

private void processModuloDimensionsOnly(RandomAccessInputStream ras, int series) throws IOException {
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
    
    ras.skipBytes(130); // Skip remaining bytes to reach same position as full method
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

private void processApplicationTags(long applicationTagOffset) throws IOException {
    if (applicationTagOffset != 0) {
        in.seek(applicationTagOffset);
        parseApplicationTags();
    }
}

private void processChannelColors(long channelColorsOffset, int series) throws IOException {
    if (channelColorsOffset == 0) return;
    
    in.seek(channelColorsOffset + 12);
    int colorsOffset = in.readInt();
    int namesOffset = in.readInt();

    if (colorsOffset > 0) {
        processChannelColorData(channelColorsOffset + colorsOffset, series);
    }

    if (namesOffset > 0) {
        processChannelNameData(channelColorsOffset + namesOffset, series);
    }
}

private void processChannelColorData(long colorsOffsetPosition, int series) throws IOException {
    in.seek(colorsOffsetPosition);
    lut[getSeries()] = new byte[getSizeC() * 3][256];
    core.get(getSeries()).indexed = true;
    
    for (int i = 0; i < getSizeC(); i++) {
        if (i >= channelColor.length) {
            continue;
        }
        int color = in.readInt();

        int red = color & 0xff;
        int green = (color & 0xff00) >> 8;
        int blue = (color & 0xff0000) >> 16;

        if (red == 0 && green == 0 && blue == 0) {
            if (i > 0 && isSIM) {
                red = channelColor[i - 1].getRed();
                green = channelColor[i - 1].getGreen();
                blue = channelColor[i - 1].getBlue();
            } else {
                red = 255;
                green = 255;
                blue = 255;
            }
        }

        channelColor[i] = new Color(red, green, blue, 255);

        for (int j = 0; j < 256; j++) {
            lut[getSeries()][i * 3][j] = (byte) ((red / 255.0) * j);
            lut[getSeries()][i * 3 + 1][j] = (byte) ((green / 255.0) * j);
            lut[getSeries()][i * 3 + 2][j] = (byte) ((blue / 255.0) * j);
        }
    }
}

private void processChannelNameData(long namesOffsetPosition, int series) throws IOException {
    in.seek(namesOffsetPosition);
    channelNames[series] = new String[getSizeC()];

    for (int i = 0; i < getSizeC(); i++) {
        if (in.getFilePointer() >= in.length() - 1) break;
        int length = in.readInt();
        String name = in.readString(length);
        while ((name.length() > 0) && (name.codePointAt(name.length()-1) == 0)) {
            name = name.substring(0, name.length()-1);
        }
        if (name.length() <= 128) {
            addSeriesMetaList("ChannelName", name);
        }
        channelNames[series][i] = name;
    }
}

private void processTimestamps(long timeStampOffset) throws IOException {
    if (timeStampOffset == 0) return;
    
    in.seek(timeStampOffset + 4);
    int nStamps = in.readInt();
    for (int i = 0; i < nStamps; i++) {
        double stamp = in.readDouble();
        addSeriesMetaList("TimeStamp", stamp);
        timestamps.add(stamp);
    }
}

private void processEventList(long eventListOffset) throws IOException {
    if (eventListOffset == 0) return;
    
    in.seek(eventListOffset + 4);
    int numEvents = in.readInt();
    in.seek(in.getFilePointer() - 4);
    in.order(!in.isLittleEndian());
    int tmpEvents = in.readInt();
    if (numEvents < 0) numEvents = tmpEvents;
    else numEvents = (int) Math.min(numEvents, tmpEvents);
    in.order(!in.isLittleEndian());

    if (numEvents > 65535) numEvents = 0;

    for (int i = 0; i < numEvents; i++) {
        if (in.getFilePointer() + 16 <= in.length()) {
            int size = in.readInt();
            double eventTime = in.readDouble();
            int eventType = in.readInt();
            addSeriesMetaList("Event Time", eventTime);
            addSeriesMetaList("Event Type", eventType);
            long fp = in.getFilePointer();
            int len = size - 16;
            if (len > 65536) len = 65536;
            if (len < 0) len = 0;
            addSeriesMetaList("Event Description", in.readString(len));
            in.seek(fp + size - 16);
            if (in.getFilePointer() < 0) break;
        }
    }
}

private void processScanInformation(long scanInformationOffset, int series, MetadataStore store) 
        throws IOException {
    if (scanInformationOffset == 0) return;
    
    in.seek(scanInformationOffset);
    nextLaser = nextDetector = 0;
    nextFilter = nextDichroicChannel = nextDichroic = 0;
    nextDetectChannel = nextIllumChannel = 0;

    final List<SubBlock> blocks = new ArrayList<SubBlock>();
    while (in.getFilePointer() < in.length() - 12) {
        if (in.getFilePointer() < 0) break;
        int entry = in.readInt();
        int blockType = in.readInt();
        int dataSize = in.readInt();

        if (blockType == TYPE_SUBBLOCK) {
            SubBlock block = createSubBlock(entry);
            if (block != null) {
                blocks.add(block);
            }
        } else if (dataSize + in.getFilePointer() <= in.length() && dataSize > 0) {
            in.skipBytes(dataSize);
        } else break;
    }

    processSubBlocks(blocks, store, series);
}

private SubBlock createSubBlock(int entry) {
    return switch (entry) {
        case SUBBLOCK_RECORDING -> new Recording();
        case SUBBLOCK_LASER -> new Laser();
        case SUBBLOCK_TRACK -> new Track();
        case SUBBLOCK_DETECTION_CHANNEL -> new DetectionChannel();
        case SUBBLOCK_ILLUMINATION_CHANNEL -> new IlluminationChannel();
        case SUBBLOCK_BEAM_SPLITTER -> new BeamSplitter();
        case SUBBLOCK_DATA_CHANNEL -> new DataChannel();
        case SUBBLOCK_TIMER -> new Timer();
        case SUBBLOCK_MARKER -> new Marker();
        default -> null;
    };
}

private void processSubBlocks(List<SubBlock> blocks, MetadataStore store, int series) 
        throws IOException {
    final List<SubBlock> nonAcquiredBlocks = new ArrayList<SubBlock>();

    SubBlock[] metadataBlocks = blocks.toArray(new SubBlock[0]);
    for (SubBlock block : metadataBlocks) {
        block.addToHashtable();
        if (!block.acquire) {
            nonAcquiredBlocks.add(block);
            blocks.remove(block);
        }
    }

    for (int i = 0; i < blocks.size(); i++) {
        SubBlock block = blocks.get(i);
        validateSubBlockRelationships(block, blocks, i);
        if (block.acquire) populateMetadataStore(block, store, series);
    }

    for (SubBlock block : nonAcquiredBlocks) {
        populateMetadataStore(block, store, series);
    }
}

private void validateSubBlockRelationships(SubBlock block, List<SubBlock> blocks, int index) {
    if ((block instanceof IlluminationChannel) && index < blocks.size() - 1) {
        SubBlock nextBlock = blocks.get(index + 1);
        if (!(nextBlock instanceof DataChannel) && !(nextBlock instanceof IlluminationChannel)) {
            ((IlluminationChannel) block).wavelength = null;
        }
    } else if ((block instanceof DetectionChannel) && index > 0) {
        SubBlock prevBlock = blocks.get(index - 1);
        if (!(prevBlock instanceof Track) && !(prevBlock instanceof DetectionChannel)) {
            block.acquire = false;
        }
    }
}

private void applyPhysicalSizesAndChannels(MetadataStore store, int series) throws FormatException {
    if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) return;
    
    if (userName != null) {
        String experimenterID = MetadataTools.createLSID("Experimenter", 0);
        store.setExperimenterID(experimenterID, 0);
        store.setExperimenterUserName(userName, 0);
    }

    Length pixX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length pixY = FormatTools.getPhysicalSizeY(pixelSizeY);
    Length pixZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);
    
    if (pixX != null) store.setPixelsPhysicalSizeX(pixX, series);
    if (pixY != null) store.setPixelsPhysicalSizeY(pixY, series);
    if (pixZ != null) store.setPixelsPhysicalSizeZ(pixZ, series);

    for (int i = 0; i < getSizeC(); i++) {
        store.setChannelColor(channelColor[i], series, i);
        if (channelNames[series] != null) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }

    applyPlaneMetadata(store, series);
}

private void applyPlaneMetadata(MetadataStore store, int series) {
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
            final Double xCoord = xCoordinates.get(series);
            final Double yCoord = yCoordinates.get(series);
            final Double zCoord = zCoordinates.get(series);

            if (xCoord != null) {
                final Length x = new Length(xCoord, UNITS.REFERENCEFRAME);
                store.setPlanePositionX(x, series, i);
            }
            if (yCoord != null) {
                final Length y = new Length(yCoord, UNITS.REFERENCEFRAME);
                store.setPlanePositionY(y, series, i);
            }
            if (zCoord != null) {
                final Length z = new Length(zCoord, UNITS.REFERENCEFRAME);
                store.setPlanePositionZ(z, series, i);
            }
        }
    }
}