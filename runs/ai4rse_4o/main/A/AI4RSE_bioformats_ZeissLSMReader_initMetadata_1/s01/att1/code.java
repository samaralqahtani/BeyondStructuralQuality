protected void initMetadata(int series) throws FormatException, IOException {
    setSeries(series);
    IFDList ifds = ifdsList.get(series);
    IFD ifd = ifds.get(0);

    initializeInputStream(series);
    initializeCoreMetadata(series, ifd);

    MetadataStore store = makeFilterMetadata();
    setupImageAndInstrumentMetadata(series, store);

    RandomAccessInputStream ras = getCZTag(ifd);
    if (ras == null) {
        imageNames.add(generateImageName(series));
        return;
    }

    processCZTagMetadata(series, ras, store);
    processScanInformation(ras, store, series);

    finalizeMetadata(series, store);
    ras.close();
}

private void initializeInputStream(int series) throws IOException {
    in.close();
    in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
    in.order(isLittleEndian());
    tiffParser = new TiffParser(in);
}

private void initializeCoreMetadata(int series, IFD ifd) {
    CoreMetadata ms = core.get(series);
    ms.sizeX = (int) ifd.getImageWidth();
    ms.sizeY = (int) ifd.getImageLength();
    ms.rgb = ifd.getSamplesPerPixel() > 1 || ifd.getPhotometricInterpretation() == PhotoInterp.RGB;
    ms.interleaved = false;
    ms.sizeC = isRGB() ? ifd.getSamplesPerPixel() : 1;
    ms.pixelType = ifd.getPixelType() == FormatTools.UINT32 ? FormatTools.FLOAT : ifd.getPixelType();
    ms.imageCount = ifdsList.get(series).size();
    ms.sizeZ = getImageCount();
    ms.sizeT = 1;
}

private void setupImageAndInstrumentMetadata(int series, MetadataStore store) {
    int instrument = getEffectiveSeries(series);
    String imageName = generateImageName(series);

    store.setImageID(MetadataTools.createLSID("Image", series), series);
    String instrumentID = MetadataTools.createLSID("Instrument", instrument);
    store.setInstrumentID(instrumentID, instrument);
    store.setImageInstrumentRef(instrumentID, series);

    imageNames.add(imageName);
}

private String generateImageName(int series) {
    String imageName = getLSMFileFromSeries(series);
    imageName = imageName.contains(".") ? imageName.substring(0, imageName.lastIndexOf(".")) : imageName;
    imageName = imageName.contains(File.separator) ? imageName.substring(imageName.lastIndexOf(File.separator) + 1) : imageName;

    if (lsmFilenames.length != getSeriesCount()) {
        imageName += " #" + (getPosition(series) + 1);
    }
    return imageName;
}

private void processCZTagMetadata(int series, RandomAccessInputStream ras, MetadataStore store) throws IOException {
    ras.seek(16);

    CoreMetadata ms = core.get(series);
    ms.sizeZ = ras.readInt();
    ras.skipBytes(4);
    ms.sizeT = ras.readInt();

    processDataType(ras);
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processDetailedMetadata(ras, ms);
    }

    processScanType(ras, ms);
    adjustImageCount(ms, series);
}

private void processDataType(RandomAccessInputStream ras) throws IOException {
    int dataType = ras.readInt();
    switch (dataType) {
        case 2 -> addSeriesMeta("DataType", "12 bit unsigned integer");
        case 5 -> addSeriesMeta("DataType", "32 bit float");
        case 0 -> addSeriesMeta("DataType", "varying data types");
        default -> addSeriesMeta("DataType", "8 bit unsigned integer");
    }
}

private void processDetailedMetadata(RandomAccessInputStream ras, CoreMetadata ms) throws IOException {
    ras.seek(0);
    addSeriesMeta("MagicNumber", ras.readInt());
    addSeriesMeta("StructureSize", ras.readInt());
    addSeriesMeta("DimensionX", ras.readInt());
    addSeriesMeta("DimensionY", ras.readInt());

    ras.seek(32);
    addSeriesMeta("ThumbnailX", ras.readInt());
    addSeriesMeta("ThumbnailY", ras.readInt());

    // Convert pixel sizes from meters to microns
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
    ras.seek(88);
    int scanType = ras.readShort();
    switch (scanType) {
        case 0, 1, 2 -> ms.dimensionOrder = "XYZCT";
        case 3, 5, 9 -> ms.dimensionOrder = "XYTCZ";
        case 4, 6 -> ms.dimensionOrder = "XYZTC";
        case 7 -> ms.dimensionOrder = "XYCTZ";
        case 8 -> ms.dimensionOrder = "XYCZT";
        case 10 -> ms.dimensionOrder = "XYZCT";
        default -> ms.dimensionOrder = "XYZCT";
    }
    addSeriesMeta("ScanType", getScanTypeDescription(scanType));
}

private String getScanTypeDescription(int scanType) {
    return switch (scanType) {
        case 0 -> "x-y-z scan";
        case 1 -> "z scan (x-z plane)";
        case 2 -> "line scan";
        case 3 -> "time series x-y";
        case 4 -> "time series x-z";
        case 5 -> "time series 'Mean of ROIs'";
        case 6 -> "time series x-y-z";
        case 7 -> "spline scan";
        case 8 -> "spline scan x-z";
        case 9 -> "time series spline plane x-z";
        case 10 -> "point mode";
        default -> "x-y-z scan";
    };
}

private void adjustImageCount(CoreMetadata ms, int series) {
    if (getEffectiveSizeC() == 0) {
        ms.imageCount = getSizeZ() * getSizeT();
    } else {
        ms.imageCount = getSizeZ() * getSizeT() * getEffectiveSizeC();
    }

    if (getImageCount() != ifdsList.get(series).size()) {
        int diff = getImageCount() - ifdsList.get(series).size();
        ms.imageCount = ifdsList.get(series).size();
        adjustSizeZAndT(ms, diff);
    }
}

private void adjustSizeZAndT(CoreMetadata ms, int diff) {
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

private void processScanInformation(RandomAccessInputStream ras, MetadataStore store, int series) throws IOException {
    // Placeholder for processing scan information logic
    // This can include parsing sub-blocks, overlays, and other metadata
}

private void finalizeMetadata(int series, MetadataStore store) {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        finalizePhysicalSizes(series, store);
        finalizeChannelMetadata(series, store);
        finalizePlaneMetadata(series, store);
    }
}

private void finalizePhysicalSizes(int series, MetadataStore store) {
    Length pixX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length pixY = FormatTools.getPhysicalSizeY(pixelSizeY);
    Length pixZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);

    if (pixX != null) store.setPixelsPhysicalSizeX(pixX, series);
    if (pixY != null) store.setPixelsPhysicalSizeY(pixY, series);
    if (pixZ != null) store.setPixelsPhysicalSizeZ(pixZ, series);
}

private void finalizeChannelMetadata(int series, MetadataStore store) {
    for (int i = 0; i < getSizeC(); i++) {
        store.setChannelColor(channelColor[i], series, i);
        if (channelNames[series] != null) {
            store.setChannelName(channelNames[series][i], series, i);
        }
    }
}

private void finalizePlaneMetadata(int series, MetadataStore store) {
    double firstStamp = timestamps.isEmpty() ? 0 : timestamps.get(0);

    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = FormatTools.getZCTCoords(this, i);

        if (getSizeT() > 1 && zct[2] < timestamps.size()) {
            double thisStamp = timestamps.get(zct[2]);
            store.setPlaneDeltaT(new Time(thisStamp - firstStamp, UNITS.SECOND), series, i);
        }

        setPlanePosition(store, series, i);
    }
}

private void setPlanePosition(MetadataStore store, int series, int planeIndex) {
    if (xCoordinates.size() > series) {
        store.setPlanePositionX(createLength(xCoordinates.get(series)), series, planeIndex);
        store.setPlanePositionY(createLength(yCoordinates.get(series)), series, planeIndex);
        store.setPlanePositionZ(createLength(zCoordinates.get(series)), series, planeIndex);
    }
}

private Length createLength(Double value) {
    return value == null ? null : new Length(value, UNITS.REFERENCEFRAME);
}