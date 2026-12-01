protected void initMetadata(int series) throws FormatException, IOException {
    setupSeriesAndStream(series);
    processImageDimensions(series);
    processBasicMetadata(series);
    
    RandomAccessInputStream ras = getCZTag(core.get(series).ifdList.get(0));
    if (ras == null) {
        imageNames.add(createImageName(series));
        return;
    }
    
    readCZTagData(ras, series);
    ras.close();
}

private void setupSeriesAndStream(int series) throws FormatException, IOException {
    setSeries(series);
    CoreMetadata ms = core.get(series);
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);

    in.close();
    in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
    in.order(isLittleEndian());
    tiffParser = new TiffParser(in);

    ms.ifdList = ifds;
}

private void processImageDimensions(int series) {
    CoreMetadata ms = core.get(series);
    IFD ifd = ms.ifdList.get(0);
    
    PhotoInterp photo = ifd.getPhotometricInterpretation();
    int samples = ifd.getSamplesPerPixel();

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

    ms.imageCount = ms.ifdList.size();
    ms.sizeZ = getImageCount();
    ms.sizeT = 1;
}

private void processBasicMetadata(int series) throws FormatException {
    LOGGER.info("Reading LSM metadata for series #{}", series);
    
    MetadataStore store = makeFilterMetadata();
    int instrument = getEffectiveSeries(series);
    String imageName = createImageName(series);

    // Link Instrument and Image
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
    
    imageNames.add(imageName);
}

private String createImageName(int series) {
    String imageName = getLSMFileFromSeries(series);
    
    int lastDot = imageName.lastIndexOf(".");
    if (lastDot != -1) {
        imageName = imageName.substring(0, lastDot);
    }
    
    int lastSeparator = imageName.lastIndexOf(File.separator);
    if (lastSeparator != -1) {
        imageName = imageName.substring(lastSeparator + 1);
    }
    
    if (lsmFilenames.length != getSeriesCount()) {
        imageName += " #" + (getPosition(series) + 1);
    }
    
    return imageName;
}

private void readCZTagData(RandomAccessInputStream ras, int series) throws IOException, FormatException {
    ras.seek(16);
    
    CoreMetadata ms = core.get(series);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();

    processDataType(ras);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readDetailedMetadata(ras, series);
    } else {
        ras.seek(88);
    }
    
    processScanType(ras, ms);
    finalizeImageConfiguration(ms);
    
    long channelColorsOffset = 0;
    long timeStampOffset = 0;
    long eventListOffset = 0;
    long scanInformationOffset = 0;
    long channelWavelengthOffset = 0;
    long applicationTagOffset = 0;
    channelColor = new Color[getSizeC()];

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processExtendedMetadata(ras, series, ms, channelColorsOffset, timeStampOffset, 
                              eventListOffset, scanInformationOffset, channelWavelengthOffset, 
                              applicationTagOffset);
    } else {
        ras.skipBytes(182);
    }
    
    processModuloDimensions(ras, ms);
    createChannelIDs(series);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processPositionData(series);
        processChannelColorsAndNames(channelColorsOffset, series);
        processTimestamps(timeStampOffset, series);
        processEvents(eventListOffset, series);
        processScanInformation(scanInformationOffset, series);
    }
    
    populateMetadataStore(series);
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

private void readDetailedMetadata(RandomAccessInputStream ras, int series) throws IOException {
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

private void processScanType(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
    int scanType = ras.readShort();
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

private void finalizeImageConfiguration(CoreMetadata ms) {
    ms.indexed = lut != null && lut[getSeries()] != null;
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
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }

    adjustImageCountIfNecessary(ms);
    
    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void adjustImageCountIfNecessary(CoreMetadata ms) {
    if (getImageCount() != ms.ifdList.size()) {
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
}

private void processExtendedMetadata(RandomAccessInputStream ras, int series, CoreMetadata ms,
                                    long channelColorsOffset, long timeStampOffset, long eventListOffset,
                                    long scanInformationOffset, long channelWavelengthOffset, 
                                    long applicationTagOffset) throws IOException {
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

    long[] overlayOffsets = new long[9];
    String[] overlayKeys = new String[]{"VectorOverlay", "InputLut",
        "OutputLut", "ROI", "BleachROI", "MeanOfRoisOverlay",
        "TopoIsolineOverlay", "TopoProfileOverlay", "LinescanOverlay"};

    overlayOffsets[0] = ras.readInt();
    overlayOffsets[1] = ras.readInt();
    overlayOffsets[2] = ras.readInt();

    channelColorsOffset = ras.readInt();

    addSeriesMeta("TimeInterval", ras.readDouble());
    ras.skipBytes(4);
    scanInformationOffset = ras.readInt();
    applicationTagOffset = ras.readInt();
    timeStampOffset = ras.readInt();
    eventListOffset = ras.readInt();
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

    channelWavelengthOffset = ras.readInt();
    ras.skipBytes(64);
}

private void processModuloDimensions(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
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

private void createChannelIDs(int series) throws FormatException {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        String lsid = MetadataTools.createLSID("Channel", series, c);
        makeFilterMetadata().setChannelID(lsid, series, c);
    }
}

private void processPositionData(int series) throws IOException {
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

    if (tilePositionOffset != 0) {
        in.seek(tilePositionOffset);
        int nTiles = in.readInt();
        for (int i = 0; i < nTiles; i++) {
            processTilePosition(i);
        }
    }
}

private void processTilePosition(int index) throws IOException {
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
        value += coordinates.get(index);
        coordinates.set(index, value);
    } else if (coordinates.size() == index) {
        coordinates.add(value);
    }
}

private void processChannelColorsAndNames(long channelColorsOffset, int series) throws IOException {
    if (channelColorsOffset != 0) {
        in.seek(channelColorsOffset + 12);
        int colorsOffset = in.readInt();
        int namesOffset = in.readInt();

        // read the color of each channel
        if (colorsOffset > 0) {
            readChannelColors(channelColorsOffset, colorsOffset, series);
        }

        // read the name of each channel
        if (namesOffset > 0) {
            readChannelNames(channelColorsOffset, namesOffset, series);
        }
    }
}

private void readChannelColors(long channelColorsOffset, int colorsOffset, int series) throws IOException {
    in.seek(channelColorsOffset + colorsOffset);
    lut[getSeries()] = new byte[getSizeC() * 3][256];
    core.get(getSeries()).indexed = true;
    
    for (int i = 0; i < getSizeC(); i++) {
        if (i >= channelColor.length) {
            continue;
        }
        int color = in.readInt();
        processChannelColor(color, i, series);
    }
}

private void processChannelColor(int color, int index, int series) {
    int red = color & 0xff;
    int green = (color & 0xff00) >> 8;
    int blue = (color & 0xff0000) >> 16;

    // specially handle the case when the stored color is black
    // if this is not the first channel, copy the color from the
    // previous channel (necessary for SIM data)
    // otherwise set the color to white, as this will display better
    if (red == 0 && green == 0 && blue == 0) {
        if (index > 0 && isSIM) {
            red = channelColor[index - 1].getRed();
            green = channelColor[index - 1].getGreen();
            blue = channelColor[index - 1].getBlue();
        } else {
            red = 255;
            green = 255;
            blue = 255;
        }
    }

    channelColor[index] = new Color(red, green, blue, 255);

    for (int j = 0; j < 256; j++) {
        lut[getSeries()][index * 3][j] = (byte) ((red / 255.0) * j);
        lut[getSeries()][index * 3 + 1][j] = (byte) ((green / 255.0) * j);
        lut[getSeries()][index * 3 + 2][j] = (byte) ((blue / 255.0) * j);
    }
}

private void readChannelNames(long channelColorsOffset, int namesOffset, int series) throws IOException {
    in.seek(channelColorsOffset + namesOffset);
    channelNames[series] = new String[getSizeC()];

    for (int i = 0; i < getSizeC(); i++) {
        if (in.getFilePointer() >= in.length() - 1) break;
        // we want to read until we find a null char
        int length = in.readInt();
        String name = in.readString(length);
        while ((name.length() > 0) &&
            (name.codePointAt(name.length() - 1) == 0)) {
            name = name.substring(0, name.length() - 1);
        }
        if (name.length() <= 128) {
            addSeriesMetaList("ChannelName", name);
        }
        channelNames[series][i] = name;
    }
}

private void processTimestamps(long timeStampOffset, int series) throws IOException {
    if (timeStampOffset != 0) {
        in.seek(timeStampOffset + 4);
        int nStamps = in.readInt();
        for (int i = 0; i < nStamps; i++) {
            double stamp = in.readDouble();
            addSeriesMetaList("TimeStamp", stamp);
            timestamps.add(stamp);
        }
    }
}

private void processEvents(long eventListOffset, int series) throws IOException {
    if (eventListOffset != 0) {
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
                processEvent(i);
            }
        }
    }
}

private void processEvent(int index) throws IOException {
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
    if (in.getFilePointer() < 0) throw new IOException("Invalid file pointer");
}

private void processScanInformation(long scanInformationOffset, int series) throws IOException {
    if (scanInformationOffset != 0) {
        in.seek(scanInformationOffset);
        processSubBlocks(series);
    }
}

private void processSubBlocks(int series) throws IOException {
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

    processMetadataBlocks(blocks, series);
}

private SubBlock createSubBlock(int entry) {
    switch (entry) {
        case SUBBLOCK_RECORDING:
            return new Recording();
        case SUBBLOCK_LASER:
            return new Laser();
        case SUBBLOCK_TRACK:
            return new Track();
        case SUBBLOCK_DETECTION_CHANNEL:
            return new DetectionChannel();
        case SUBBLOCK_ILLUMINATION_CHANNEL:
            return new IlluminationChannel();
        case SUBBLOCK_BEAM_SPLITTER:
            return new BeamSplitter();
        case SUBBLOCK_DATA_CHANNEL:
            return new DataChannel();
        case SUBBLOCK_TIMER:
            return new Timer();
        case SUBBLOCK_MARKER:
            return new Marker();
        default:
            return null;
    }
}

private void processMetadataBlocks(List<SubBlock> blocks, int series) throws FormatException {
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
        validateBlockSequence(block, blocks, i);
        if (block.acquire) populateMetadataStore(block, makeFilterMetadata(), series);
    }

    for (SubBlock block : nonAcquiredBlocks) {
        populateMetadataStore(block, makeFilterMetadata(), series);
    }
}

private void validateBlockSequence(SubBlock block, List<SubBlock> blocks, int index) {
    // every valid IlluminationChannel must be immediately followed by
    // a valid DataChannel or IlluminationChannel
    if ((block instanceof IlluminationChannel) && index < blocks.size() - 1) {
        SubBlock nextBlock = blocks.get(index + 1);
        if (!(nextBlock instanceof DataChannel) &&
            !(nextBlock instanceof IlluminationChannel)) {
            ((IlluminationChannel) block).wavelength = null;
        }
    }
    // every valid DetectionChannel must be immediately preceded by
    // a valid Track or DetectionChannel
    else if ((block instanceof DetectionChannel) && index > 0) {
        SubBlock prevBlock = blocks.get(index - 1);
        if (!(prevBlock instanceof Track) &&
            !(prevBlock instanceof DetectionChannel)) {
            block.acquire = false;
        }
    }
}

private void populateMetadataStore(int series) throws FormatException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateExperimenterMetadata();
        populatePhysicalSizes(series);
        populateChannelMetadata(series);
        populatePlaneMetadata(series);
    }
}

private void populateExperimenterMetadata() throws FormatException {
    if (userName != null) {
        String experimenterID = MetadataTools.createLSID("Experimenter", 0);
        MetadataStore store = makeFilterMetadata();
        store.setExperimenterID(experimenterID, 0);
        store.setExperimenterUserName(userName, 0);
    }
}

private void populatePhysicalSizes(int series) throws FormatException {
    MetadataStore store = makeFilterMetadata();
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

private void populateChannelMetadata(int series) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    for (int i = 0; i < getSizeC(); i++) {
        store.setChannelColor(channelColor[i], series, i);
        if (channelNames[series] != null) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }
}

private void populatePlaneMetadata(int series) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    int stampIndex = calculateStampIndex(series);
    double firstStamp = getFirstTimestamp(stampIndex);

    for (int i = 0; i < getImageCount(); i++) {
        processPlaneMetadata(store, series, i, stampIndex, firstStamp);
    }
}

private int calculateStampIndex(int series) {
    int stampIndex = 0;
    for (int i = 0; i < series; i++) {
        stampIndex += core.get(i).sizeT;
    }
    return stampIndex;
}

private double getFirstTimestamp(int stampIndex) {
    if (timestamps.size() > 0 && stampIndex < timestamps.size()) {
        return timestamps.get(stampIndex).doubleValue();
    }
    return 0;
}

private void processPlaneMetadata(MetadataStore store, int series, int imageIndex, 
                                 int stampIndex, double firstStamp) throws FormatException {
    int[] zct = FormatTools.getZCTCoords(this, imageIndex);

    if (getSizeT() > 1 && zct[2] < timestamps.size() - stampIndex) {
        double thisStamp = timestamps.get(stampIndex + zct[2]).doubleValue();
        store.setPlaneDeltaT(new Time(thisStamp - firstStamp, UNITS.SECOND), series, imageIndex);
    }
    
    if (xCoordinates.size() > series) {
        setPlanePositions(store, series, imageIndex);
    }
}

private void setPlanePositions(MetadataStore store, int series, int imageIndex) throws FormatException {
    final Double xCoord = xCoordinates.get(series);
    final Double yCoord = yCoordinates.get(series);
    final Double zCoord = zCoordinates.get(series);

    if (xCoord != null) {
        final Length x = new Length(xCoord, UNITS.REFERENCEFRAME);
        store.setPlanePositionX(x, series, imageIndex);
    } else {
        store.setPlanePositionX(null, series, imageIndex);
    }
    
    if (yCoord != null) {
        final Length y = new Length(yCoord, UNITS.REFERENCEFRAME);
        store.setPlanePositionY(y, series, imageIndex);
    } else {
        store.setPlanePositionY(null, series, imageIndex);
    }
    
    if (zCoord != null) {
        final Length z = new Length(zCoord, UNITS.REFERENCEFRAME);
        store.setPlanePositionZ(z, series, imageIndex);
    } else {
        store.setPlanePositionZ(null, series, imageIndex);
    }
}