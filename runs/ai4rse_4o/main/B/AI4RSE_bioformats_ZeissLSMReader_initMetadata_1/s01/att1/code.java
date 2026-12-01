protected void initMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    initializeCoreMetadata(series);
    MetadataStore store = makeFilterMetadata();
    String imageName = prepareImageName(series);
    storeImageAndInstrumentMetadata(store, series, imageName);
    RandomAccessInputStream ras = getCZTag(ifdsList.get(series).get(0));
    if (ras == null) {
        imageNames.add(imageName);
        return;
    }
    parseBasicMetadata(ras, series);
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseDetailedMetadata(ras, series, store);
    }
    finalizeMetadata(series, store, imageName);
    ras.close();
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

private String prepareImageName(int series) {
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
    ras.seek(16);
    CoreMetadata ms = core.get(series);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();
    int dataType = ras.readInt();
    addSeriesMeta("DataType", resolveDataType(dataType));
}

private String resolveDataType(int dataType) {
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
    parseSpectralScan(ras);
    parseOverlaysAndTags(ras, series, store);
    parseChannelColorsAndNames(ras, series);
    parseTimestamps(ras);
    parseEventList(ras);
    parseScanInformation(ras, series, store);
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
    ras.seek(88);
    int scanType = ras.readShort();
    CoreMetadata ms = core.get(series);
    ms.dimensionOrder = resolveScanType(scanType);
    addSeriesMeta("ScanType", ms.dimensionOrder);
}

private String resolveScanType(int scanType) {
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

private void parseSpectralScan(RandomAccessInputStream ras) throws IOException {
    int spectralScan = ras.readShort();
    addSeriesMeta("SpectralScan", spectralScan == 1 ? "acquired with spectral scan" : "no spectral scan");
}

private void parseOverlaysAndTags(RandomAccessInputStream ras, int series, MetadataStore store) throws IOException {
    long[] overlayOffsets = new long[9];
    String[] overlayKeys = {"VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI", "MeanOfRoisOverlay",
            "TopoIsolineOverlay", "TopoProfileOverlay", "LinescanOverlay"};
    for (int i = 0; i < overlayOffsets.length; i++) {
        overlayOffsets[i] = ras.readInt();
    }
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
        for (int i = 0; i < overlayOffsets.length; i++) {
            parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
        }
    }
}

private void parseChannelColorsAndNames(RandomAccessInputStream ras, int series) throws IOException {
    long channelColorsOffset = ras.readInt();
    if (channelColorsOffset != 0) {
        in.seek(channelColorsOffset + 12);
        parseChannelColors(ras, series);
        parseChannelNames(ras, series, channelColorsOffset);
    }
}

private void parseChannelColors(RandomAccessInputStream ras, int series) throws IOException {
    int colorsOffset = ras.readInt();
    if (colorsOffset > 0) {
        in.seek(colorsOffset);
        lut[getSeries()] = new byte[getSizeC() * 3][256];
        for (int i = 0; i < getSizeC(); i++) {
            int color = in.readInt();
            channelColor[i] = resolveChannelColor(color, i);
        }
    }
}

private Color resolveChannelColor(int color, int index) {
    int red = color & 0xff;
    int green = (color & 0xff00) >> 8;
    int blue = (color & 0xff0000) >> 16;
    if (red == 0 && green == 0 && blue == 0) {
        if (index > 0 && isSIM) {
            return channelColor[index - 1];
        }
        return new Color(255, 255, 255, 255);
    }
    return new Color(red, green, blue, 255);
}

private void parseChannelNames(RandomAccessInputStream ras, int series, long channelColorsOffset) throws IOException {
    int namesOffset = ras.readInt();
    if (namesOffset > 0) {
        in.seek(channelColorsOffset + namesOffset);
        channelNames[series] = new String[getSizeC()];
        for (int i = 0; i < getSizeC(); i++) {
            String name = in.readString(in.readInt());
            channelNames[series][i] = name.trim();
            addSeriesMetaList("ChannelName", name);
        }
    }
}

private void parseTimestamps(RandomAccessInputStream ras) throws IOException {
    long timeStampOffset = ras.readInt();
    if (timeStampOffset != 0) {
        in.seek(timeStampOffset + 4);
        int nStamps = in.readInt();
        for (int i = 0; i < nStamps; i++) {
            double stamp = in.readDouble();
            timestamps.add(stamp);
            addSeriesMetaList("TimeStamp", stamp);
        }
    }
}

private void parseEventList(RandomAccessInputStream ras) throws IOException {
    long eventListOffset = ras.readInt();
    if (eventListOffset != 0) {
        in.seek(eventListOffset + 4);
        int numEvents = in.readInt();
        for (int i = 0; i < numEvents; i++) {
            parseEvent(ras);
        }
    }
}

private void parseEvent(RandomAccessInputStream ras) throws IOException {
    int size = in.readInt();
    double eventTime = in.readDouble();
    int eventType = in.readInt();
    addSeriesMetaList("Event Time", eventTime);
    addSeriesMetaList("Event Type", eventType);
    in.skipBytes(size - 16);
}

private void parseScanInformation(RandomAccessInputStream ras, int series, MetadataStore store) throws IOException {
    long scanInformationOffset = ras.readInt();
    if (scanInformationOffset != 0) {
        in.seek(scanInformationOffset);
        List<SubBlock> blocks = parseSubBlocks(ras);
        processSubBlocks(blocks, series, store);
    }
}

private List<SubBlock> parseSubBlocks(RandomAccessInputStream ras) throws IOException {
    List<SubBlock> blocks = new ArrayList<>();
    while (in.getFilePointer() < in.length() - 12) {
        int entry = in.readInt();
        int blockType = in.readInt();
        int dataSize = in.readInt();
        if (blockType == TYPE_SUBBLOCK) {
            SubBlock block = createSubBlock(entry);
            if (block != null) {
                blocks.add(block);
            }
        } else if (dataSize > 0) {
            in.skipBytes(dataSize);
        }
    }
    return blocks;
}

private SubBlock createSubBlock(int entry) {
    switch (entry) {
        case SUBBLOCK_RECORDING: return new Recording();
        case SUBBLOCK_LASER: return new Laser();
        case SUBBLOCK_TRACK: return new Track();
        case SUBBLOCK_DETECTION_CHANNEL: return new DetectionChannel();
        case SUBBLOCK_ILLUMINATION_CHANNEL: return new IlluminationChannel();
        case SUBBLOCK_BEAM_SPLITTER: return new BeamSplitter();
        case SUBBLOCK_DATA_CHANNEL: return new DataChannel();
        case SUBBLOCK_TIMER: return new Timer();
        case SUBBLOCK_MARKER: return new Marker();
        default: return null;
    }
}

private void processSubBlocks(List<SubBlock> blocks, int series, MetadataStore store) {
    List<SubBlock> nonAcquiredBlocks = new ArrayList<>();
    for (SubBlock block : blocks) {
        block.addToHashtable();
        if (!block.acquire) {
            nonAcquiredBlocks.add(block);
        }
    }
    for (SubBlock block : blocks) {
        if (block.acquire) {
            populateMetadataStore(block, store, series);
        }
    }
    for (SubBlock block : nonAcquiredBlocks) {
        populateMetadataStore(block, store, series);
    }
}

private void finalizeMetadata(int series, MetadataStore store, String imageName) {
    imageNames.add(imageName);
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
    int stampIndex = 0;
    for (int i = 0; i < series; i++) {
        stampIndex += core.get(i).sizeT;
    }
    double firstStamp = timestamps.isEmpty() || stampIndex >= timestamps.size() ? 0 : timestamps.get(stampIndex);
    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = FormatTools.getZCTCoords(this, i);
        if (getSizeT() > 1 && zct[2] < timestamps.size() - stampIndex) {
            double thisStamp = timestamps.get(stampIndex + zct[2]);
            store.setPlaneDeltaT(new Time(thisStamp - firstStamp, UNITS.SECOND), series, i);
        }
        setPlanePosition(store, series, i);
    }
}

private void setPlanePosition(MetadataStore store, int series, int planeIndex) {
    if (xCoordinates.size() > series) {
        Double xCoord = xCoordinates.get(series);
        Double yCoord = yCoordinates.get(series);
        Double zCoord = zCoordinates.get(series);
        store.setPlanePositionX(xCoord == null ? null : new Length(xCoord, UNITS.REFERENCEFRAME), series, planeIndex);
        store.setPlanePositionY(yCoord == null ? null : new Length(yCoord, UNITS.REFERENCEFRAME), series, planeIndex);
        store.setPlanePositionZ(zCoord == null ? null : new Length(zCoord, UNITS.REFERENCEFRAME), series, planeIndex);
    }
}