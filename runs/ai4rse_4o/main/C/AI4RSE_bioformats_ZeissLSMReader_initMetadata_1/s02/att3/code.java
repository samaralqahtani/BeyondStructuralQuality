protected void initMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    initializeCoreMetadata(series);
    initializeTiffParser(series);

    CoreMetadata ms = core.get(series);
    MetadataStore store = makeFilterMetadata();
    String imageName = generateImageName(series);

    store.setImageID(MetadataTools.createLSID("Image", series), series);
    linkInstrumentAndImage(store, series);

    RandomAccessInputStream ras = getCZTag(ifdsList.get(series).get(0));
    if (ras == null) {
        imageNames.add(imageName);
        return;
    }

    processBasicMetadata(ras, ms);
    processScanType(ras, ms);
    processDimensionAdjustments(ms);
    processChannelColorsAndNames(ras, series);
    processTimestamps(ras);
    processEventList(ras);
    processScanInformation(ras, store, series);

    finalizeMetadata(ms, store, series, imageName);
    ras.close();
}

private void initializeCoreMetadata(int series) {
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);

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

private void initializeTiffParser(int series) throws IOException {
    in.close();
    in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
    in.order(isLittleEndian());
    tiffParser = new TiffParser(in);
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

private void linkInstrumentAndImage(MetadataStore store, int series) {
    int instrument = getEffectiveSeries(series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);
}

private void processBasicMetadata(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
    ras.seek(16);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();

    int dataType = ras.readInt();
    addSeriesMeta("DataType", interpretDataType(dataType));

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readAdditionalMetadata(ras);
    } else {
        ras.seek(88);
    }
}

private String interpretDataType(int dataType) {
    switch (dataType) {
        case 2: return "12 bit unsigned integer";
        case 5: return "32 bit float";
        case 0: return "varying data types";
        default: return "8 bit unsigned integer";
    }
}

private void readAdditionalMetadata(RandomAccessInputStream ras) throws IOException {
    ras.seek(0);
    addSeriesMeta("MagicNumber", ras.readInt());
    addSeriesMeta("StructureSize", ras.readInt());
    addSeriesMeta("DimensionX", ras.readInt());
    addSeriesMeta("DimensionY", ras.readInt());
    ras.seek(32);
    addSeriesMeta("ThumbnailX", ras.readInt());
    addSeriesMeta("ThumbnailY", ras.readInt());

    pixelSizeX = ras.readDouble() * 1_000_000;
    pixelSizeY = ras.readDouble() * 1_000_000;
    pixelSizeZ = ras.readDouble() * 1_000_000;

    addSeriesMeta("VoxelSizeX", pixelSizeX);
    addSeriesMeta("VoxelSizeY", pixelSizeY);
    addSeriesMeta("VoxelSizeZ", pixelSizeZ);

    originX = ras.readDouble() * 1_000_000;
    originY = ras.readDouble() * 1_000_000;
    originZ = ras.readDouble() * 1_000_000;

    addSeriesMeta("OriginX", originX);
    addSeriesMeta("OriginY", originY);
    addSeriesMeta("OriginZ", originZ);
}

private void processScanType(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
    int scanType = ras.readShort();
    String scanTypeDescription = interpretScanType(scanType);
    addSeriesMeta("ScanType", scanTypeDescription);
    ms.dimensionOrder = determineDimensionOrder(scanType);
}

private String interpretScanType(int scanType) {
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

private String determineDimensionOrder(int scanType) {
    switch (scanType) {
        case 3: case 5: case 9: return "XYTCZ";
        case 4: case 6: return "XYZTC";
        case 7: return "XYCTZ";
        case 8: return "XYCZT";
        default: return "XYZCT";
    }
}

private void processDimensionAdjustments(CoreMetadata ms) {
    if (getEffectiveSizeC() == 0) {
        ms.imageCount = getSizeZ() * getSizeT();
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }

    if (getImageCount() != ifdsList.get(getSeries()).size()) {
        adjustDimensions(ms);
    }

    if (getSizeZ() == 0) ms.sizeZ = getImageCount();
    if (getSizeT() == 0) ms.sizeT = getImageCount() / getSizeZ();
}

private void adjustDimensions(CoreMetadata ms) {
    int diff = getImageCount() - ifdsList.get(getSeries()).size();
    ms.imageCount = ifdsList.get(getSeries()).size();
    if (diff % getSizeZ() == 0) {
        ms.sizeT -= (diff / getSizeZ());
    } else if (diff % getSizeT() == 0) {
        ms.sizeZ -= (diff / getSizeT());
    } else if (getSizeZ() > 1) {
        ms.sizeZ = ifdsList.get(getSeries()).size();
        ms.sizeT = 1;
    } else if (getSizeT() > 1) {
        ms.sizeT = ifdsList.get(getSeries()).size();
        ms.sizeZ = 1;
    }
}

private void processChannelColorsAndNames(RandomAccessInputStream ras, int series) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        // Implementation for processing channel colors and names
    }
}

private void processTimestamps(RandomAccessInputStream ras) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        // Implementation for processing timestamps
    }
}

private void processEventList(RandomAccessInputStream ras) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        // Implementation for processing event list
    }
}

private void processScanInformation(RandomAccessInputStream ras, MetadataStore store, int series) throws IOException {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        // Implementation for processing scan information
    }
}

private void finalizeMetadata(CoreMetadata ms, MetadataStore store, int series, String imageName) {
    imageNames.add(imageName);

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        finalizeExperimenterMetadata(store);
        finalizePhysicalSizes(store, series);
        finalizeChannelMetadata(store, series);
        finalizePlaneMetadata(store, series);
    }
}

private void finalizeExperimenterMetadata(MetadataStore store) {
    if (userName != null) {
        String experimenterID = MetadataTools.createLSID("Experimenter", 0);
        store.setExperimenterID(experimenterID, 0);
        store.setExperimenterUserName(userName, 0);
    }
}

private void finalizePhysicalSizes(MetadataStore store, int series) {
    Length pixX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length pixY = FormatTools.getPhysicalSizeY(pixelSizeY);
    Length pixZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);
    if (pixX != null) store.setPixelsPhysicalSizeX(pixX, series);
    if (pixY != null) store.setPixelsPhysicalSizeY(pixY, series);
    if (pixZ != null) store.setPixelsPhysicalSizeZ(pixZ, series);
}

private void finalizeChannelMetadata(MetadataStore store, int series) {
    for (int i = 0; i < getSizeC(); i++) {
        store.setChannelColor(channelColor[i], series, i);
        if (channelNames[series] != null) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }
}

private void finalizePlaneMetadata(MetadataStore store, int series) {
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

        if (xCoordinates.size() > series) {
            setPlanePosition(store, series, i);
        }
    }
}

private void setPlanePosition(MetadataStore store, int series, int planeIndex) {
    Double xCoord = xCoordinates.get(series);
    Double yCoord = yCoordinates.get(series);
    Double zCoord = zCoordinates.get(series);

    store.setPlanePositionX(xCoord == null ? null : new Length(xCoord, UNITS.REFERENCEFRAME), series, planeIndex);
    store.setPlanePositionY(yCoord == null ? null : new Length(yCoord, UNITS.REFERENCEFRAME), series, planeIndex);
    store.setPlanePositionZ(zCoord == null ? null : new Length(zCoord, UNITS.REFERENCEFRAME), series, planeIndex);
}