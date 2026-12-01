protected void initMetadata(int series) throws FormatException, IOException {
    setupBasicMetadata(series);
    
    MetadataStore store = makeFilterMetadata();
    int instrument = getEffectiveSeries(series);
    
    linkInstrumentAndImage(store, series, instrument);
    
    RandomAccessInputStream ras = getCZTag(core.get(series).ifdList.get(0));
    if (ras == null) {
        imageNames.add(createImageName(series));
        return;
    }
    
    readCZTagData(ras, series);
    ras.close();
    
    processScanInformation(ras, store, series);
    processAdditionalMetadata(ras, store, series);
    
    imageNames.add(createImageName(series));
    populateMetadataWithPhysicalSizes(store, series);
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
    
    LOGGER.info("Reading LSM metadata for series #{}", series);
}

private void linkInstrumentAndImage(MetadataStore store, int series, int instrument) {
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
}

private String createImageName(int series) {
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

private void readCZTagData(RandomAccessInputStream ras, int series) throws IOException {
    ras.seek(16);

    CoreMetadata ms = core.get(series);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();

    int dataType = ras.readInt();
    addSeriesMeta("DataType", getDataTypeDescription(dataType));

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readBasicMetadata(ras);
        readPixelSizes(ras);
        readOrigins(ras);
    } else {
        ras.seek(88);
    }

    int scanType = ras.readShort();
    processScanType(scanType, ms);
    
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

    calculateImageCount(ms);
    adjustDimensionsIfNecessary(ms);
    
    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private String getDataTypeDescription(int dataType) {
    switch (dataType) {
        case 2: return "12 bit unsigned integer";
        case 5: return "32 bit float";
        case 0: return "varying data types";
        default: return "8 bit unsigned integer";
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
}

private void readPixelSizes(RandomAccessInputStream ras) throws IOException {
    // pixel sizes are stored in meters, we need them in microns
    pixelSizeX = ras.readDouble() * 1000000;
    pixelSizeY = ras.readDouble() * 1000000;
    pixelSizeZ = ras.readDouble() * 1000000;

    addSeriesMeta("VoxelSizeX", pixelSizeX);
    addSeriesMeta("VoxelSizeY", pixelSizeY);
    addSeriesMeta("VoxelSizeZ", pixelSizeZ);
}

private void readOrigins(RandomAccessInputStream ras) throws IOException {
    originX = ras.readDouble() * 1000000;
    originY = ras.readDouble() * 1000000;
    originZ = ras.readDouble() * 1000000;

    addSeriesMeta("OriginX", originX);
    addSeriesMeta("OriginY", originY);
    addSeriesMeta("OriginZ", originZ);
}

private void processScanType(int scanType, CoreMetadata ms) {
    String scanTypeDescription;
    switch (scanType) {
        case 0:
            scanTypeDescription = "x-y-z scan";
            ms.dimensionOrder = "XYZCT";
            break;
        case 1:
            scanTypeDescription = "z scan (x-z plane)";
            ms.dimensionOrder = "XYZCT";
            break;
        case 2:
            scanTypeDescription = "line scan";
            ms.dimensionOrder = "XYZCT";
            break;
        case 3:
            scanTypeDescription = "time series x-y";
            ms.dimensionOrder = "XYTCZ";
            break;
        case 4:
            scanTypeDescription = "time series x-z";
            ms.dimensionOrder = "XYZTC";
            break;
        case 5:
            scanTypeDescription = "time series 'Mean of ROIs'";
            ms.dimensionOrder = "XYTCZ";
            break;
        case 6:
            scanTypeDescription = "time series x-y-z";
            ms.dimensionOrder = "XYZTC";
            break;
        case 7:
            scanTypeDescription = "spline scan";
            ms.dimensionOrder = "XYCTZ";
            break;
        case 8:
            scanTypeDescription = "spline scan x-z";
            ms.dimensionOrder = "XYCZT";
            break;
        case 9:
            scanTypeDescription = "time series spline plane x-z";
            ms.dimensionOrder = "XYTCZ";
            break;
        case 10:
            scanTypeDescription = "point mode";
            ms.dimensionOrder = "XYZCT";
            break;
        default:
            scanTypeDescription = "x-y-z scan";
            ms.dimensionOrder = "XYZCT";
    }
    addSeriesMeta("ScanType", scanTypeDescription);
}

private void calculateImageCount(CoreMetadata ms) {
    if (getEffectiveSizeC() == 0) {
        ms.imageCount = getSizeZ() * getSizeT();
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }
}

private void adjustDimensionsIfNecessary(CoreMetadata ms) {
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

private void processScanInformation(RandomAccessInputStream ras, MetadataStore store, int series) throws IOException {
    long channelColorsOffset = 0;
    long timeStampOffset = 0;
    long eventListOffset = 0;
    long scanInformationOffset = 0;
    long channelWavelengthOffset = 0;
    long applicationTagOffset = 0;
    channelColor = new Color[getSizeC()];

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processExtendedMetadata(ras, store, series, channelColorsOffset, timeStampOffset,
                               eventListOffset, scanInformationOffset, channelWavelengthOffset,
                               applicationTagOffset);
    } else {
        ras.skipBytes(182);
    }
}

private void processExtendedMetadata(RandomAccessInputStream ras, MetadataStore store, int series,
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
    addSeriesMeta("DataType2", getDataType2Description(type));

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
            parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
        }
    }

    addSeriesMeta("ToolbarFlags", ras.readInt());

    channelWavelengthOffset = ras.readInt();
    ras.skipBytes(64);
}

private String getDataType2Description(int type) {
    switch (type) {
        case 1: return "calculated data";
        case 2: return "animation";
        default: return "original scan data";
    }
}

private void processAdditionalMetadata(RandomAccessInputStream ras, MetadataStore store, int series) throws IOException {
    CoreMetadata ms = core.get(series);
    
    if (getSizeC() > 1) {
        if (!splitPlanes) splitPlanes = isRGB();
        ms.rgb = false;
        if (splitPlanes) ms.imageCount *= getSizeC();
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
        store.setChannelID(lsid, series, c);
    }
}

private void populateMetadataWithPhysicalSizes(MetadataStore store, int series) {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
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

        for (int i = 0; i < getSizeC(); i++) {
            store.setChannelColor(channelColor[i], series, i);
            if (channelNames[series] != null) {
                store.setChannelName(channelNames[series][i], series, i);
            }
        }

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

                if (xCoord == null) {
                    store.setPlanePositionX(null, series, i);
                } else {
                    final Length x = new Length(xCoord, UNITS.REFERENCEFRAME);
                    store.setPlanePositionX(x, series, i);
                }
                if (yCoord == null) {
                    store.setPlanePositionY(null, series, i);
                } else {
                    final Length y = new Length(yCoord, UNITS.REFERENCEFRAME);
                    store.setPlanePositionY(y, series, i);
                }
                if (zCoord == null) {
                    store.setPlanePositionZ(null, series, i);
                } else {
                    final Length z = new Length(zCoord, UNITS.REFERENCEFRAME);
                    store.setPlanePositionZ(z, series, i);
                }
            }
        }
    }
}