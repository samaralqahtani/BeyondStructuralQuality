protected void initFile(String id) throws FormatException, IOException {
    if (isFileAlreadyInitialized(id)) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlCompanionFile(id);

    super.initFile(id);

    allFiles = new ArrayList<>();
    Location workingDir = getWorkingDirectory(id);
    String[] fileList = getFileList(id, workingDir);

    LOGGER.info("Searching for all metadata companion files");
    MetadataFiles metadataFiles = locateMetadataFiles(fileList, workingDir, id);

    files = parsePixelsFiles(fileList, workingDir, metadataFiles.prefix);
    extCount = calculateExtensionCount(files);

    CoreMetadata ms0 = initializeCoreMetadata();

    tiff = new MinimalTiffReader();
    parseMetadataFiles(metadataFiles, workingDir);

    if (metadataFiles.htmFile != null) {
        parseHtmlFile(metadataFiles.htmFile, ms0);
    } else {
        throw new FormatException("Valid header files not found.");
    }

    parseDetails(ms0);

    LOGGER.info("Populating metadata");
    validateTiffFiles();

    configureTiffReader(ms0);
    adjustCoreMetadata(ms0);

    populateMetadataStore(ms0);
}

private boolean isFileAlreadyInitialized(String id) {
    return currentId != null && (id.equals(currentId) || isUsedFile(id));
}

private String findHtmlCompanionFile(String id) throws IOException {
    if (!checkSuffix(id, HTM_SUFFIX)) {
        Location parent = new Location(id).getAbsoluteFile().getParentFile();
        String[] files = parent.list();
        for (String file : files) {
            if (checkSuffix(file, HTM_SUFFIX) && !file.startsWith(".")) {
                return new Location(parent.getAbsolutePath(), file).getAbsolutePath();
            }
        }
    }
    return id;
}

private Location getWorkingDirectory(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    return workingDir != null ? workingDir : new Location(".");
}

private String[] getFileList(String id, Location workingDir) throws IOException {
    String[] fileList = workingDir.list(true);
    if (!new Location(id).exists()) {
        fileList = Location.getIdMap().keySet().toArray(new String[0]);
    }
    return fileList;
}

private MetadataFiles locateMetadataFiles(String[] fileList, Location workingDir, String id) {
    MetadataFiles metadataFiles = new MetadataFiles();
    Arrays.sort(fileList);

    String check = extractFilePrefix(id);
    for (String file : fileList) {
        String filePrefix = extractFilePrefix(file);
        if (isMatchingFilePrefix(check, filePrefix, metadataFiles.prefix)) {
            metadataFiles.prefix = filePrefix;
            metadataFiles.updateFileReferences(file, workingDir.getPath());
        }
    }
    return metadataFiles;
}

private String extractFilePrefix(String filePath) {
    int dot = filePath.lastIndexOf(".");
    String check = dot < 0 ? filePath : filePath.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private boolean isMatchingFilePrefix(String check, String filePrefix, String prefix) {
    return filePrefix.startsWith(check) || check.startsWith(filePrefix) || (prefix != null && filePrefix.startsWith(prefix));
}

private PixelsFile[] parsePixelsFiles(String[] fileList, Location workingDir, String prefix) {
    List<PixelsFile> tempFiles = new ArrayList<>();
    for (String file : fileList) {
        PixelsFile pixelsFile = createPixelsFile(file, workingDir.getPath(), prefix);
        if (pixelsFile != null) {
            tempFiles.add(pixelsFile);
        }
    }
    return tempFiles.toArray(new PixelsFile[0]);
}

private PixelsFile createPixelsFile(String file, String workingDirPath, String prefix) {
    PixelsFile pixelsFile = new PixelsFile();
    pixelsFile.path = workingDirPath + file;

    if (checkSuffix(file, TiffReader.TIFF_SUFFIXES)) {
        parseTiffFileIndices(file, pixelsFile);
    } else {
        parseNonTiffFileIndices(file, pixelsFile);
    }
    return pixelsFile;
}

private void parseTiffFileIndices(String file, PixelsFile pixelsFile) {
    int dot = file.lastIndexOf(".");
    pixelsFile.firstIndex = parseIndex(file, dot - 4, dot);
    pixelsFile.extIndex = parseIndex(file, dot - 9, dot - 4);
}

private void parseNonTiffFileIndices(String file, PixelsFile pixelsFile) {
    int dot = file.lastIndexOf(".");
    pixelsFile.firstIndex = parseIndex(file, dot - 4, dot);
    try {
        pixelsFile.extIndex = Integer.parseInt(file.substring(dot + 1), 16);
        isTiff = false;
    } catch (NumberFormatException e) {
        LOGGER.debug("Failed to parse file extension", e);
    }
}

private int parseIndex(String file, int start, int end) {
    if (start >= 0 && start < file.length() && file.charAt(start) == '_') {
        return Integer.parseInt(file.substring(start + 1, end));
    }
    return -1;
}

private int calculateExtensionCount(PixelsFile[] files) {
    List<Integer> foundExts = new ArrayList<>();
    for (PixelsFile file : files) {
        if (!foundExts.contains(file.extIndex)) {
            foundExts.add(file.extIndex);
        }
    }
    return foundExts.size();
}

private CoreMetadata initializeCoreMetadata() {
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = 0;
    for (PixelsFile file : files) {
        allFiles.add(file.path);
        ms0.imageCount++;
        if (file.firstIndex < 0 && files.length > extCount) {
            ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return ms0;
}

private void parseMetadataFiles(MetadataFiles metadataFiles, Location workingDir) throws IOException {
    addUsedFile(workingDir.getPath(), metadataFiles.cfgFile);
    addUsedFile(workingDir.getPath(), metadataFiles.anoFile);
    addUsedFile(workingDir.getPath(), metadataFiles.recFile);
    addUsedFile(workingDir.getPath(), metadataFiles.timFile);
    addUsedFile(workingDir.getPath(), metadataFiles.csvFile);
    addUsedFile(workingDir.getPath(), metadataFiles.zpoFile);
    addUsedFile(workingDir.getPath(), metadataFiles.htmFile);

    if (metadataFiles.timFile != null) parseTimFile(metadataFiles.timFile);
    if (metadataFiles.csvFile != null) parseCSVFile(metadataFiles.csvFile);
    if (metadataFiles.zpoFile != null && metadataFiles.csvFile == null) parseZpoFile(metadataFiles.zpoFile);
}

private void parseHtmlFile(String htmFile, CoreMetadata ms0) throws IOException {
    HtmlParser parser = new HtmlParser(htmFile, HTML_REGEX);
    parser.parseHtmlContent();
    parser.populateMetadata(ms0, this);
}

private void parseDetails(CoreMetadata ms0) {
    if (details != null) {
        String[] tokens = details.split("\\s");
        int n = 0;
        for (String token : tokens) {
            if (token.equals("Wavelengths")) ms0.sizeC = n;
            else if (token.equals("Frames")) ms0.sizeT = n;
            else if (token.equals("Slices")) ms0.sizeZ = n;
            try {
                n = Integer.parseInt(token);
            } catch (NumberFormatException e) {
                n = 0;
            }
        }
    }
}

private void validateTiffFiles() throws FormatException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
}

private void configureTiffReader(CoreMetadata ms0) throws IOException {
    if (isTiff) {
        tiff.setId(getFile(0));
        ms0.pixelType = tiff.getPixelType();
    } else {
        configureNonTiffReader(ms0);
    }
}

private void configureNonTiffReader(CoreMetadata ms0) throws IOException {
    int bpp;
    try (RandomAccessInputStream tmp = new RandomAccessInputStream(getFile(0))) {
        bpp = (int) (tmp.length() - 6) / (getSizeX() * getSizeY());
    }
    if (bpp % 3 == 0) bpp /= 3;
    ms0.pixelType = FormatTools.pixelTypeFromBytes(bpp, false, false);
}

private void adjustCoreMetadata(CoreMetadata ms0) {
    if (getSizeZ() <= 0) ms0.sizeZ = 1;
    if (getSizeC() <= 0) ms0.sizeC = 1;

    if (getSizeT() <= 0 || getImageCount() % (getSizeZ() * getSizeC()) == 0) {
        ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
    } else {
        ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
        if (getImageCount() > files.length) {
            ms0.imageCount = files.length;
            ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
        }
    }

    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;

    if (getImageCount() != getSizeZ() * getSizeC() * getSizeT()) {
        ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
    }

    if (!isTiff && extCount > getSizeT()) {
        extCount = getSizeT() * getSizeC();
    }
}

private void populateMetadataStore(CoreMetadata ms0) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null) {
            store.setImageAcquisitionDate(timestamp, 0);
        }
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalDimensions(store);
        linkInstrumentAndImage(store);
        populateLogicalChannels(store);
        populatePlaneTimingAndStagePosition(store);
    }
}

private void populatePhysicalDimensions(MetadataStore store) {
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, 0);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, 0);
    }
}

private void linkInstrumentAndImage(MetadataStore store) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateLogicalChannels(MetadataStore store) {
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        populateChannelWavelengths(store, i);
    }
}

private void populateChannelWavelengths(MetadataStore store, int channelIndex) {
    if (channelIndex < emWaves.size()) {
        Length em = FormatTools.getEmissionWavelength(emWaves.get(channelIndex));
        if (em != null) {
            store.setChannelEmissionWavelength(em, 0, channelIndex);
        }
    }
    if (channelIndex < exWaves.size()) {
        Length ex = FormatTools.getExcitationWavelength(exWaves.get(channelIndex));
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, 0, channelIndex);
        }
    }
}

private void populatePlaneTimingAndStagePosition(MetadataStore store) {
    long start = startTime != null ? DateTools.getTime(startTime, DATE_FORMAT) : 0;
    long end = finishTime != null ? DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT) : 0;
    double secondsPerPlane = (double) (end - start) / getImageCount() / 1000;

    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = getZCTCoords(i);
        store.setPlaneDeltaT(new Time(i * secondsPerPlane, UNITS.SECOND), 0, i);
        setPlaneExposureTime(store, zct, i);
        setPlanePosition(store, zct, i);
    }
}

private void setPlaneExposureTime(MetadataStore store, int[] zct, int planeIndex) {
    if (zct[1] < exposureTimes.size() && exposureTimes.get(zct[1]) != null) {
        store.setPlaneExposureTime(new Time(exposureTimes.get(zct[1]), UNITS.SECOND), 0, planeIndex);
    }
}

private void setPlanePosition(MetadataStore store, int[] zct, int planeIndex) {
    if (zct[0] < zPositions.size()) {
        Double zPosition = zPositions.get(zct[0]);
        Length xl = new Length(0d, UNITS.REFERENCEFRAME);
        Length yl = new Length(0d, UNITS.REFERENCEFRAME);
        Length zl = zPosition != null ? new Length(zPosition, UNITS.REFERENCEFRAME) : null;

        store.setPlanePositionX(xl, 0, planeIndex);
        store.setPlanePositionY(yl, 0, planeIndex);
        store.setPlanePositionZ(zl, 0, planeIndex);
    }
}