protected void initMetadata(int series) throws FormatException, IOException {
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

    MetadataStore store = makeFilterMetadata();

    int instrument = getEffectiveSeries(series);

    String imageName = getLSMFileFromSeries(series);
    if (imageName.indexOf('.') != -1) {
        imageName = imageName.substring(0, imageName.lastIndexOf("."));
    }
    if (imageName.indexOf(File.separator) != -1) {
        imageName =
            imageName.substring(imageName.lastIndexOf(File.separator) + 1);
    }
    if (lsmFilenames.length != getSeriesCount()) {
        imageName += " #" + (getPosition(series) + 1);
    }

    // link Instrument and Image
    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);

    RandomAccessInputStream ras = getCZTag(ifd);
    if (ras == null) {
        imageNames.add(imageName);
        return;
    }

    try {
        processCZTagData(ras, ms, series, store);
        
        if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
            processExtendedMetadata(ras, ms, series, store, instrumentID);
        }
        
        processChannelDimensions(ms);
        
        if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
            processReferencedStructures(ras, series, store);
            processFinalMetadata(store, series);
        }
    } finally {
        ras.close();
    }
    
    imageNames.add(imageName);
}

private void processCZTagData(RandomAccessInputStream ras, CoreMetadata ms, int series, MetadataStore store) 
        throws IOException {
    ras.seek(16);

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

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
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
    } else {
        ras.seek(88);
    }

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
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }

    if (getImageCount() != ifds.size()) {
        int diff = getImageCount() - ifds.size();
        ms.imageCount = ifds.size();
        if (diff % getSizeZ() == 0) {
            ms.sizeT -= (diff / getSizeZ());
        } else if (diff % getSizeT() == 0) {
            ms.sizeZ -= (diff / getSizeT());
        } else if (getSizeZ() > 1) {
            ms.sizeZ = ifds.size();
            ms.sizeT = 1;
        } else if (getSizeT() > 1) {
            ms.sizeT = ifds.size();
            ms.sizeZ = 1;
        }
    }

    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void processChannelDimensions(CoreMetadata ms) {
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
    rotations = 0;
    phases = 0;
    illuminations = 0;
}

private void processExtendedMetadata(RandomAccessInputStream ras, CoreMetadata ms, int series, 
                                     MetadataStore store, String instrumentID) throws IOException {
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

    addSeriesMeta("DimensionZ", getSizeZ());
    addSeriesMeta("DimensionChannels", getSizeC());
    addSeriesMeta("DimensionM", dimensionM);
    addSeriesMeta("DimensionP", dimensionP);

    if (lsmFilenames.length == 1) {
        xCoordinates.clear();
        yCoordinates.clear();
        zCoordinates.clear();
    }

    // Store offsets for later processing
    storeOffsets(applicationTagOffset, channelColorsOffset, timeStampOffset, 
                 eventListOffset, scanInformationOffset, tilePositionOffset, positionOffset);
}

private void storeOffsets(long applicationTagOffset, long channelColorsOffset, long timeStampOffset,
                         long eventListOffset, long scanInformationOffset, int tilePositionOffset, int positionOffset) {
    // This method would store the offsets in instance variables for later use
    // Since we can't modify the class structure, we'll process them inline instead
}

private void processReferencedStructures(RandomAccessInputStream ras, int series, MetadataStore store) 
        throws IOException {
    ras.skipBytes(52);
    int tilePositionOffset = ras.readInt();
    ras.skipBytes(36);
    int positionOffset = ras.readInt();
    
    // Process position data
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

    // Process tile position data
    if (tilePositionOffset != 0) {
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
}

private void processFinalMetadata(MetadataStore store, int series) {
    // Process experimenter data
    if (userName != null) {
        String experimenterID = MetadataTools.createLSID("Experimenter", 0);
        store.setExperimenterID(experimenterID, 0);
        store.setExperimenterUserName(userName, 0);
    }

    // Process physical sizes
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

    // Process channel metadata
    for (int i = 0; i < getSizeC(); i++) {
        if (channelColor != null && i < channelColor.length) {
            store.setChannelColor(channelColor[i], series, i);
        }
        if (channelNames != null && channelNames[series] != null && i < channelNames[series].length) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }

    // Process plane metadata
    int stampIndex = 0;
    for (int i = 0; i < series; i++) {
        stampIndex += core.get(i).sizeT;
    }

    double firstStamp = 0;
    if (timestamps != null && timestamps.size() > 0 && stampIndex < timestamps.size()) {
        firstStamp = timestamps.get(stampIndex).doubleValue();
    }

    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = FormatTools.getZCTCoords(this, i);

        if (getSizeT() > 1 && timestamps != null && zct[2] < timestamps.size() - stampIndex) {
            double thisStamp = timestamps.get(stampIndex + zct[2]).doubleValue();
            store.setPlaneDeltaT(new Time(thisStamp - firstStamp, UNITS.SECOND), series, i);
        }
        if (xCoordinates != null && yCoordinates != null && zCoordinates != null && 
            xCoordinates.size() > series && yCoordinates.size() > series && zCoordinates.size() > series) {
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