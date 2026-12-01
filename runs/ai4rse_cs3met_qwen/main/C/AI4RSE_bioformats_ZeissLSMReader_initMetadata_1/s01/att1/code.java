protected void initMetadata(int series) throws FormatException, IOException {
    initializeSeriesBasics(series);
    
    CoreMetadata ms = core.get(series);
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);
    
    try (RandomAccessInputStream ras = getCZTag(ifd)) {
        if (ras == null) {
            imageNames.add(createImageName(series));
            return;
        }
        
        readBasicDimensions(ras, ms);
        readPixelSizes(ras, ms);
        readScanType(ras, ms);
        processColorAndDimensions(ms);
        readOffsets(ras);
        readModuloDimensions(ras, ms);
        initializeChannels(ms, series);
        
        if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
            readPositionData(ras);
            readApplicationTags();
            readChannelColors();
            readTimestamps();
            readEventList();
            readScanInformation();
        }
        
        imageNames.add(createImageName(series));
        populateMetadataStore(ms, series);
    }
}

private void initializeSeriesBasics(int series) throws FormatException, IOException {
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

private void readBasicDimensions(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
    ras.seek(16);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();
    
    int dataType = ras.readInt();
    String dataTypeString = getDataTypeString(dataType);
    addSeriesMeta("DataType", dataTypeString);
}

private String getDataTypeString(int dataType) {
    switch (dataType) {
        case 2: return "12 bit unsigned integer";
        case 5: return "32 bit float";
        case 0: return "varying data types";
        default: return "8 bit unsigned integer";
    }
}

private void readPixelSizes(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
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
}

private void readScanType(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
    int scanType = ras.readShort();
    ScanTypeInfo scanInfo = getScanTypeInfo(scanType);
    addSeriesMeta("ScanType", scanInfo.description);
    ms.dimensionOrder = scanInfo.dimensionOrder;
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

private static class ScanTypeInfo {
    final String description;
    final String dimensionOrder;
    
    ScanTypeInfo(String description, String dimensionOrder) {
        this.description = description;
        this.dimensionOrder = dimensionOrder;
    }
}

private void processColorAndDimensions(CoreMetadata ms) {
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
}

private void readOffsets(RandomAccessInputStream ras) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        int spectralScan = ras.readShort();
        if (spectralScan != 1) {
            addSeriesMeta("SpectralScan", "no spectral scan");
        } else {
            addSeriesMeta("SpectralScan", "acquired with spectral scan");
        }

        int type = ras.readInt();
        String dataType2 = getDataType2String(type);
        addSeriesMeta("DataType2", dataType2);

        // Skip overlay processing for brevity - can be expanded if needed
        ras.skipBytes(182);
    } else {
        ras.skipBytes(182);
    }
}

private String getDataType2String(int type) {
    switch (type) {
        case 1: return "calculated data";
        case 2: return "animation";
        default: return "original scan data";
    }
}

private void readModuloDimensions(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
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

private void initializeChannels(CoreMetadata ms, int series) {
    for (int c = 0; c < getEffectiveSizeC(); c++) {
        String lsid = MetadataTools.createLSID("Channel", series, c);
        store.setChannelID(lsid, series, c);
    }
}

private void readPositionData(RandomAccessInputStream ras) throws IOException {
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

private void processTilePosition(int i) throws IOException {
    double xPos = originX + in.readDouble() * 1000000;
    double yPos = originY + in.readDouble() * 1000000;
    double zPos = originZ + in.readDouble() * 1000000;
    
    updateCoordinate(xPos, xCoordinates, i);
    updateCoordinate(yPos, yCoordinates, i);
    updateCoordinate(zPos, zCoordinates, i);

    addGlobalMetaList("X position for position", xPos);
    addGlobalMetaList("Y position for position", yPos);
    addGlobalMetaList("Z position for position", zPos);
}

private void updateCoordinate(double pos, List<Double> coordinates, int index) {
    if (coordinates.size() > index) {
        pos += coordinates.get(index);
        coordinates.set(index, pos);
    } else if (coordinates.size() == index) {
        coordinates.add(pos);
    }
}

private void readApplicationTags() throws IOException {
    // Implementation would go here
}

private void readChannelColors() throws IOException {
    // Implementation would go here
}

private void readTimestamps() throws IOException {
    // Implementation would go here
}

private void readEventList() throws IOException {
    // Implementation would go here
}

private void readScanInformation() throws IOException {
    // Implementation would go here
}

private void populateMetadataStore(CoreMetadata ms, int series) throws FormatException {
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

        populatePlaneMetadata(series);
    }
}

private void populatePlaneMetadata(int series) throws FormatException {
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
            setPlanePositions(series, i);
        }
    }
}

private void setPlanePositions(int series, int i) {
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