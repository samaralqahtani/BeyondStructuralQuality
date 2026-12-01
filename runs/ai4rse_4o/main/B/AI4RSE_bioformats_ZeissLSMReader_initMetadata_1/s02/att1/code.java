protected void initMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    initializeCoreMetadata(series);
    MetadataStore store = makeFilterMetadata();
    String imageName = generateImageName(series);
    storeImageAndInstrumentMetadata(store, series, imageName);
    RandomAccessInputStream ras = getCZTag(ifdsList.get(series).get(0));

    if (ras == null) {
        imageNames.add(imageName);
        return;
    }

    readBasicMetadata(ras, series);
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readExtendedMetadata(ras, series);
    }

    processScanInformation(ras, series, store);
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

private void readBasicMetadata(RandomAccessInputStream ras, int series) throws IOException {
    CoreMetadata ms = core.get(series);
    ras.seek(16);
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

private void readExtendedMetadata(RandomAccessInputStream ras, int series) throws IOException {
    ras.seek(0);
    addSeriesMeta("MagicNumber", ras.readInt());
    addSeriesMeta("StructureSize", ras.readInt());
    addSeriesMeta("DimensionX", ras.readInt());
    addSeriesMeta("DimensionY", ras.readInt());

    ras.seek(32);
    addSeriesMeta("ThumbnailX", ras.readInt());
    addSeriesMeta("ThumbnailY", ras.readInt());

    pixelSizeX = ras.readDouble() * 1e6;
    pixelSizeY = ras.readDouble() * 1e6;
    pixelSizeZ = ras.readDouble() * 1e6;

    addSeriesMeta("VoxelSizeX", pixelSizeX);
    addSeriesMeta("VoxelSizeY", pixelSizeY);
    addSeriesMeta("VoxelSizeZ", pixelSizeZ);

    originX = ras.readDouble() * 1e6;
    originY = ras.readDouble() * 1e6;
    originZ = ras.readDouble() * 1e6;

    addSeriesMeta("OriginX", originX);
    addSeriesMeta("OriginY", originY);
    addSeriesMeta("OriginZ", originZ);
}

private void processScanInformation(RandomAccessInputStream ras, int series, MetadataStore store) throws IOException {
    long scanInformationOffset = ras.readInt();
    if (scanInformationOffset != 0) {
        in.seek(scanInformationOffset);
        List<SubBlock> blocks = parseSubBlocks();
        processSubBlocks(blocks, store, series);
    }
}

private List<SubBlock> parseSubBlocks() throws IOException {
    List<SubBlock> blocks = new ArrayList<>();
    while (in.getFilePointer() < in.length() - 12) {
        int entry = in.readInt();
        int blockType = in.readInt();
        int dataSize = in.readInt();

        if (blockType == TYPE_SUBBLOCK) {
            SubBlock block = createSubBlock(entry);
            if (block != null) blocks.add(block);
        } else if (dataSize > 0 && dataSize + in.getFilePointer() <= in.length()) {
            in.skipBytes(dataSize);
        } else break;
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

private void processSubBlocks(List<SubBlock> blocks, MetadataStore store, int series) {
    List<SubBlock> nonAcquiredBlocks = new ArrayList<>();
    for (SubBlock block : blocks) {
        block.addToHashtable();
        if (!block.acquire) nonAcquiredBlocks.add(block);
    }

    for (SubBlock block : blocks) {
        if (block.acquire) populateMetadataStore(block, store, series);
    }

    for (SubBlock block : nonAcquiredBlocks) {
        populateMetadataStore(block, store, series);
    }
}

private void finalizeMetadata(int series, MetadataStore store, String imageName) {
    imageNames.add(imageName);
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        storeExperimenterMetadata(store);
        storePhysicalSizes(store, series);
        storeChannelMetadata(store, series);
        storePlaneMetadata(store, series);
    }
}

private void storeExperimenterMetadata(MetadataStore store) {
    if (userName != null) {
        String experimenterID = MetadataTools.createLSID("Experimenter", 0);
        store.setExperimenterID(experimenterID, 0);
        store.setExperimenterUserName(userName, 0);
    }
}

private void storePhysicalSizes(MetadataStore store, int series) {
    Length pixX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length pixY = FormatTools.getPhysicalSizeY(pixelSizeY);
    Length pixZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);
    if (pixX != null) store.setPixelsPhysicalSizeX(pixX, series);
    if (pixY != null) store.setPixelsPhysicalSizeY(pixY, series);
    if (pixZ != null) store.setPixelsPhysicalSizeZ(pixZ, series);
}

private void storeChannelMetadata(MetadataStore store, int series) {
    for (int i = 0; i < getSizeC(); i++) {
        store.setChannelColor(channelColor[i], series, i);
        if (channelNames[series] != null) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }
}

private void storePlaneMetadata(MetadataStore store, int series) {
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
        storePlanePosition(store, series, i);
    }
}

private void storePlanePosition(MetadataStore store, int series, int planeIndex) {
    if (xCoordinates.size() > series) {
        Double xCoord = xCoordinates.get(series);
        Double yCoord = yCoordinates.get(series);
        Double zCoord = zCoordinates.get(series);

        store.setPlanePositionX(xCoord == null ? null : new Length(xCoord, UNITS.REFERENCEFRAME), series, planeIndex);
        store.setPlanePositionY(yCoord == null ? null : new Length(yCoord, UNITS.REFERENCEFRAME), series, planeIndex);
        store.setPlanePositionZ(zCoord == null ? null : new Length(zCoord, UNITS.REFERENCEFRAME), series, planeIndex);
    }
}