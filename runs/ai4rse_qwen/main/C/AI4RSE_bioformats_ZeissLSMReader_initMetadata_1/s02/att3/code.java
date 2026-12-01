protected void initMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);

    initializeInputStream(series);
    initializeTiffParser();
    
    CoreMetadata ms = core.get(series);
    setupBasicMetadata(ms, ifd);
    
    LOGGER.info("Reading LSM metadata for series #{}", series);
    MetadataStore store = makeFilterMetadata();
    
    String imageName = buildImageName(series);
    int instrument = getEffectiveSeries(series);
    linkInstrumentAndImage(store, series, instrument);
    
    RandomAccessInputStream ras = getCZTag(ifd);
    if (ras == null) {
      imageNames.add(imageName);
      return;
    }

    try {
      processCZTagMetadata(ras, ms, series, store);
      imageNames.add(imageName);
      processExtendedMetadata(ras, ms, series, store, imageName);
    } finally {
      ras.close();
    }
}

private void initializeInputStream(int series) throws IOException {
    in.close();
    in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
    in.order(isLittleEndian());
}

private void initializeTiffParser() {
    tiffParser = new TiffParser(in);
}

private void setupBasicMetadata(CoreMetadata ms, IFD ifd) throws FormatException {
    PhotoInterp photo = ifd.getPhotometricInterpretation();
    int samples = ifd.getSamplesPerPixel();
    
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
    
    ms.imageCount = ifdsList.get(getCoreIndex()).size();
    ms.sizeZ = getImageCount();
    ms.sizeT = 1;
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

private void linkInstrumentAndImage(MetadataStore store, int series, int instrument) {
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
}

private void processCZTagMetadata(RandomAccessInputStream ras, CoreMetadata ms, 
                                  int series, MetadataStore store) throws IOException {
    ras.seek(16);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();
    
    int dataType = ras.readInt();
    handleDataType(dataType);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
      readBasicMetadata(ras);
    } else {
      ras.seek(88);
    }
    
    int scanType = ras.readShort();
    handleScanType(scanType, ms);
    
    setupDimensionOrder(ms);
    handleImageCountAdjustments(ms, series);
    
    channelColor = new Color[getSizeC()];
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

private void readBasicMetadata(RandomAccessInputStream ras) throws IOException {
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

private void handleScanType(int scanType, CoreMetadata ms) {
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

private void setupDimensionOrder(CoreMetadata ms) {
    ms.indexed = lut != null && lut[getCoreIndex()] != null;
    if (isIndexed()) {
      ms.rgb = false;
    }
    if (getSizeC() == 0) ms.sizeC = 1;
    
    if (isRGB()) {
      // shuffle C to front of order string
      ms.dimensionOrder = getDimensionOrder().replaceAll("C", "");
      ms.dimensionOrder = getDimensionOrder().replaceAll("XY", "XYC");
    }
}

private void handleImageCountAdjustments(CoreMetadata ms, int series) {
    if (getEffectiveSizeC() == 0) {
      ms.imageCount = getSizeZ() * getSizeT();
    } else {
      ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }
    
    int ifdsSize = ifdsList.get(series).size();
    if (getImageCount() != ifdsSize) {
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
    
    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void processExtendedMetadata(RandomAccessInputStream ras, CoreMetadata ms, 
                                    int series, MetadataStore store, String imageName) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
      processDetailedMetadata(ras, ms, series, store);
      processPositionData(store, series);
      processChannelData(store, series);
      processTimestamps(store, series);
      processEvents(store, series);
      processScanInformation(store, series);
    }
    
    createChannelIDs(store, series);
    processFinalMetadata(store, series, imageName);
}

private void processDetailedMetadata(RandomAccessInputStream ras, CoreMetadata ms, 
                                    int series, MetadataStore store) throws IOException {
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
      for (int i = 0; i < overlayOffsets.length; i++) {
        parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
      }
    }
    
    addSeriesMeta("ToolbarFlags", ras.readInt());
    
    long channelWavelengthOffset = ras.readInt();
    ras.skipBytes(64);
    
    handleMultiChannelSetup(ms);
    handleModuloDimensions(ms);
    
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
    
    if (positionOffset != 0) {
      processPositionOffsets(positionOffset);
    }
    
    if (tilePositionOffset != 0) {
      processTilePositionOffsets(tilePositionOffset);
    }
    
    if (applicationTagOffset != 0) {
      in.seek(applicationTagOffset);
      parseApplicationTags();
    }
    
    if (channelColorsOffset != 0) {
      processChannelColors(channelColorsOffset, series);
    }
    
    if (timeStampOffset != 0) {
      processTimeStamps(timeStampOffset);
    }
    
    if (eventListOffset != 0) {
      processEventList(eventListOffset);
    }
    
    if (scanInformationOffset != 0) {
      processScanInformationBlocks(scanInformationOffset, store, series);
    }
}

private void handleMultiChannelSetup(CoreMetadata ms) {
    if (getSizeC() > 1) {
      if (!splitPlanes) splitPlanes = isRGB();
      ms.rgb = false;
      if (splitPlanes) ms.imageCount *= getSizeC();
    }
}

private void handleModuloDimensions(CoreMetadata ms) {
    // NB: the Zeiss LSM 5.5 specification indicates that there should be
    //     15 32-bit integers here; however, there are actually 16 32-bit
    //     integers before the tile position offset.
    //     We have confirmed with Zeiss that this is correct, and the 6.0
    //     specification was updated to contain the correct information.
    
    // rotations and phases may be reversed
    // we only have examples where both values are equal
    rotations = in.readInt();
    phases = in.readInt();
    illuminations = in.readInt();
    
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

private void processPositionOffsets(int positionOffset) throws IOException {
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

private void processTilePositionOffsets(int tilePositionOffset) throws IOException {
    in.seek(tilePositionOffset);
    int nTiles = in.readInt();
    for (int i = 0; i < nTiles; i++) {
      double xPos = originX + in.readDouble() * 1000000;
      double yPos = originY + in.readDouble() * 1000000;
      double zPos = originZ + in.readDouble() * 1000000;
      if (xCoordinates.size() > i) {
        xPos += xCoordinates.get(i);
        xCoordinates.set(i, xPos);
      } else if (xCoordinates.size() == i) {
        xCoordinates.add(xPos);
      }
      if (yCoordinates.size() > i) {
        yPos += yCoordinates.get(i);
        yCoordinates.set(i, yPos);
      } else if (yCoordinates.size() == i) {
        yCoordinates.add(yPos);
      }
      if (zCoordinates.size() > i) {
        zPos += zCoordinates.get(i);
        zCoordinates.set(i, zPos);
      } else if (zCoordinates.size() == i) {
        zCoordinates.add(zPos);
      }
      
      addGlobalMetaList("X position for position", xPos);
      addGlobalMetaList("Y position for position", yPos);
      addGlobalMetaList("Z position for position", zPos);
    }
}

private void processChannelColors(long channelColorsOffset, int series) throws IOException {
    in.seek(channelColorsOffset + 12);
    int colorsOffset = in.readInt();
    int namesOffset = in.readInt();
    
    // read the color of each channel
    if (colorsOffset > 0) {
      in.seek(channelColorsOffset + colorsOffset);
      lut[getSeries()] = new byte[getSizeC() * 3][256];
      core.get(getSeries()).indexed = true;
      processChannelColorData(colorsOffset, series);
    }
    
    // read the name of each channel
    if (namesOffset > 0) {
      in.seek(channelColorsOffset + namesOffset);
      channelNames[series] = new String[getSizeC()];
      processChannelNameData(namesOffset, series);
    }
}

private void processChannelColorData(int colorsOffset, int series) throws IOException {
    for (int i = 0; i < getSizeC(); i++) {
      if (i >= channelColor.length) {
        continue;
      }
      int color = in.readInt();
      
      int red = color & 0xff;
      int green = (color & 0xff00) >> 8;
      int blue = (color & 0xff0000) >> 16;
      
      // specially handle the case when the stored color is black
      // if this is not the first channel, copy the color from the
      // previous channel (necessary for SIM data)
      // otherwise set the color to white, as this will display better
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

private void processChannelNameData(int namesOffset, int series) throws IOException {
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

private void processTimeStamps(long timeStampOffset) throws IOException {
    in.seek(timeStampOffset + 4);
    int nStamps = in.readInt();
    for (int i = 0; i < nStamps; i++) {
      double stamp = in.readDouble();
      addSeriesMetaList("TimeStamp", stamp);
      timestamps.add(stamp);
    }
}

private void processEventList(long eventListOffset) throws IOException {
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

private void processScanInformationBlocks(long scanInformationOffset, MetadataStore store, int series) throws IOException {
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

private void processSubBlocks(List<SubBlock> blocks, MetadataStore store, int series) {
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
      // every valid IlluminationChannel must be immediately followed by
      // a valid DataChannel or IlluminationChannel
      if ((block instanceof IlluminationChannel) && i < blocks.size() - 1) {
        SubBlock nextBlock = blocks.get(i + 1);
        if (!(nextBlock instanceof DataChannel) &&
          !(nextBlock instanceof IlluminationChannel)) {
          ((IlluminationChannel) block).wavelength = null;
        }
      }
      // every valid DetectionChannel must be immediately preceded by
      // a valid Track or DetectionChannel
      else if ((block instanceof DetectionChannel) && i > 0) {
        SubBlock prevBlock = blocks.get(i - 1);
        if (!(prevBlock instanceof Track) &&
          !(prevBlock instanceof DetectionChannel)) {
          block.acquire = false;
          nonAcquiredBlocks.add(block);
        }
      }
      if (block.acquire) populateMetadataStore(block, store, series);
    }
    
    for (SubBlock block : nonAcquiredBlocks) {
      populateMetadataStore(block, store, series);
    }
}

private void createChannelIDs(MetadataStore store, int series) {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
      String lsid = MetadataTools.createLSID("Channel", series, c);
      store.setChannelID(lsid, series, c);
    }
}

private void processPositionData(MetadataStore store, int series) {
    if (userName != null) {
      String experimenterID = MetadataTools.createLSID("Experimenter", 0);
      store.setExperimenterID(experimenterID, 0);
      store.setExperimenterUserName(userName, 0);
    }
    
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

private void processChannelData(MetadataStore store, int series) {
    for (int i = 0; i < getSizeC(); i++) {
      store.setChannelColor(channelColor[i], series, i);
      if (channelNames[series] != null) {
        store.setChannelName(channelNames[series][i], series, i);
      }
    }
}

private void processTimestamps(MetadataStore store, int series) {
    int stampIndex = 0;
    for (int i = 0; i < series; i++) {
      stampIndex += core.get(i).sizeT;
    }
    
    double firstStamp = 0;
    if (timestamps.size() > 0 && stampIndex < timestamps.size()) {
      firstStamp = timestamps.get(stampIndex).doubleValue();
    }
    
    processPlaneTimestamps(store, series, stampIndex, firstStamp);
}

private void processPlaneTimestamps(MetadataStore store, int series, int stampIndex, double firstStamp) {
    for (int i = 0; i < getImageCount(); i++) {
      int[] zct = FormatTools.getZCTCoords(this, i);
      
      if (getSizeT() > 1 && zct[2] < timestamps.size() - stampIndex) {
        double thisStamp = timestamps.get(stampIndex + zct[2]).doubleValue();
        store.setPlaneDeltaT(new Time(thisStamp - firstStamp, UNITS.SECOND), series, i);
      }
      processPlanePositions(store, series, i);
    }
}

private void processPlanePositions(MetadataStore store, int series, int planeIndex) {
    if (xCoordinates.size() > series) {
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
}

private void processFinalMetadata(MetadataStore store, int series, String imageName) {
    // This method is intentionally left empty as the final processing
    // has been distributed to other methods
}