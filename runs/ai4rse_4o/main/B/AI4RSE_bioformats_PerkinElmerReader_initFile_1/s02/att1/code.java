protected void initFile(String id) throws FormatException, IOException {
    if (isFileAlreadyInitialized(id)) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlCompanionFile(id);

    super.initFile(id);

    initializeWorkingDirectory(id);
    LOGGER.info("Searching for all metadata companion files");

    List<PixelsFile> tempFiles = findMetadataFiles(id);
    files = tempFiles.toArray(new PixelsFile[0]);

    LOGGER.info("Finding image files");
    calculateExtensionCount();

    CoreMetadata ms0 = core.get(0);
    initializeCoreMetadata(ms0);

    tiff = new MinimalTiffReader();
    parseMetadataFiles();

    LOGGER.info("Parsing metadata values");
    parseHtmlFile(ms0);

    LOGGER.info("Populating metadata");
    validateTiffFiles();

    configurePixelType(ms0);
    adjustMetadataSizes(ms0);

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

private void initializeWorkingDirectory(String id) throws IOException {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;

    String[] files = workingDir.list(true);
    if (!new Location(id).exists()) {
        files = Location.getIdMap().keySet().toArray(new String[0]);
        workingDirPath = "";
    }
    allFiles = new ArrayList<>();
}

private List<PixelsFile> findMetadataFiles(String id) throws IOException {
    List<PixelsFile> tempFiles = new ArrayList<>();
    String[] files = new Location(id).getParentFile().list(true);
    Arrays.sort(files);

    String baseName = extractBaseName(id);
    String prefix = null;

    for (String file : files) {
        if (isMatchingFile(file, baseName, prefix)) {
            prefix = extractPrefix(file);
            PixelsFile pixelsFile = createPixelsFile(file);
            tempFiles.add(pixelsFile);
        }
    }
    return tempFiles;
}

private String extractBaseName(String id) {
    int dot = id.lastIndexOf(".");
    String baseName = dot < 0 ? id : id.substring(0, dot);
    return baseName.substring(baseName.lastIndexOf(File.separator) + 1);
}

private boolean isMatchingFile(String file, String baseName, String prefix) {
    String fileName = extractFileName(file);
    return fileName.startsWith(baseName) || baseName.startsWith(fileName) || (prefix != null && fileName.startsWith(prefix));
}

private String extractFileName(String file) {
    int dot = file.lastIndexOf(".");
    return dot < 0 ? file : file.substring(0, dot);
}

private String extractPrefix(String file) {
    int dot = file.lastIndexOf(".");
    return file.substring(0, dot);
}

private PixelsFile createPixelsFile(String file) {
    PixelsFile pixelsFile = new PixelsFile();
    pixelsFile.path = file;
    parseFileIndices(file, pixelsFile);
    return pixelsFile;
}

private void parseFileIndices(String file, PixelsFile pixelsFile) {
    int dot = file.lastIndexOf(".");
    try {
        if (dot - 4 >= 0 && file.charAt(dot - 4) == '_') {
            pixelsFile.firstIndex = Integer.parseInt(file.substring(dot - 3, dot));
        } else {
            pixelsFile.firstIndex = -1;
        }
        String ext = dot + 1 < file.length() ? file.substring(dot + 1) : "";
        pixelsFile.extIndex = Integer.parseInt(ext, 16);
        isTiff = false;
    } catch (NumberFormatException e) {
        LOGGER.debug("Failed to parse file extension", e);
    }
}

private void calculateExtensionCount() {
    List<Integer> foundExts = new ArrayList<>();
    for (PixelsFile file : files) {
        if (!foundExts.contains(file.extIndex)) {
            foundExts.add(file.extIndex);
        }
    }
    extCount = foundExts.size();
}

private void initializeCoreMetadata(CoreMetadata ms0) {
    ms0.imageCount = 0;
    for (PixelsFile file : files) {
        allFiles.add(file.path);
        ms0.imageCount++;
        if (file.firstIndex < 0 && files.length > extCount) {
            ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
}

private void parseMetadataFiles() throws IOException {
    for (String file : allFiles) {
        addUsedFile(file, null);
    }
}

private void parseHtmlFile(CoreMetadata ms0) throws IOException, FormatException {
    String htmFile = findFileBySuffix(HTM_SUFFIX);
    if (htmFile != null) {
        parseHtmlMetadata(htmFile, ms0);
    } else {
        throw new FormatException("Valid header files not found.");
    }
}

private String findFileBySuffix(String[] suffixes) {
    for (String file : allFiles) {
        if (checkSuffix(file, suffixes)) {
            return file;
        }
    }
    return null;
}

private void parseHtmlMetadata(String htmFile, CoreMetadata ms0) throws IOException {
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    List<Double> exposureTimes = new ArrayList<>();
    List<Double> zPositions = new ArrayList<>();
    List<Double> emWaves = new ArrayList<>();
    List<Double> exWaves = new ArrayList<>();

    for (int i = 0; i < tokens.length; i++) {
        if (tokens[i].contains("Exposure")) {
            parseExposureData(tokens, i, exposureTimes, emWaves, exWaves);
        } else if (tokens[i].equals("Slice Z positions")) {
            parseZPositions(tokens, i, zPositions);
        } else {
            parseKeyValue(tokens[i], tokens[i + 1]);
        }
    }
    populatePlaneMetadata(ms0, exposureTimes, zPositions, emWaves, exWaves);
}

private void parseExposureData(String[] tokens, int index, List<Double> exposureTimes, List<Double> emWaves, List<Double> exWaves) {
    String exposure = extractExposureValue(tokens[index]);
    exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (tokens[index].contains("nm")) {
        parseWavelengths(tokens[index], emWaves, exWaves);
    }
}

private String extractExposureValue(String token) {
    int startIndex = token.indexOf("Exposure") + 9;
    String exposure = token.substring(startIndex, token.indexOf(" ", startIndex)).trim();
    return exposure.endsWith(",") ? exposure.substring(0, exposure.length() - 1) : exposure;
}

private void parseWavelengths(String token, List<Double> emWaves, List<Double> exWaves) {
    int nmIndex = token.indexOf("nm");
    int paren = token.lastIndexOf("(", nmIndex);
    int slash = token.lastIndexOf("/", nmIndex);
    if (slash == -1) slash = nmIndex;
    emWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));

    if (token.indexOf("nm", nmIndex + 3) != -1) {
        nmIndex = token.indexOf("nm", nmIndex + 3);
        paren = token.lastIndexOf(" ", nmIndex);
        slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex + 2;
        exWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    }
}

private void parseZPositions(String[] tokens, int index, List<Double> zPositions) {
    for (int i = index + 2; i < tokens.length; i++) {
        if (!tokens[i].trim().isEmpty()) {
            try {
                zPositions.add(DataTools.parseDouble(tokens[i].trim()));
            } catch (NumberFormatException e) {
                LOGGER.debug("Failed to parse Z position", e);
            }
        }
    }
}

private void populatePlaneMetadata(CoreMetadata ms0, List<Double> exposureTimes, List<Double> zPositions, List<Double> emWaves, List<Double> exWaves) {
    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = getZCTCoords(i);
        populatePlaneTiming(i, zct, exposureTimes);
        populatePlanePosition(i, zct, zPositions);
    }
}

private void populatePlaneTiming(int index, int[] zct, List<Double> exposureTimes) {
    double secondsPerPlane = calculateSecondsPerPlane();
    store.setPlaneDeltaT(new Time(index * secondsPerPlane, UNITS.SECOND), 0, index);

    if (zct[1] < exposureTimes.size() && exposureTimes.get(zct[1]) != null) {
        store.setPlaneExposureTime(new Time(exposureTimes.get(zct[1]), UNITS.SECOND), 0, index);
    }
}

private double calculateSecondsPerPlane() {
    long start = startTime != null ? DateTools.getTime(startTime, DATE_FORMAT) : 0;
    long end = finishTime != null ? DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT) : 0;
    return (double) (end - start) / getImageCount() / 1000;
}

private void populatePlanePosition(int index, int[] zct, List<Double> zPositions) {
    if (zct[0] < zPositions.size()) {
        Double zPosition = zPositions.get(zct[0]);
        store.setPlanePositionX(new Length(0d, UNITS.REFERENCEFRAME), 0, index);
        store.setPlanePositionY(new Length(0d, UNITS.REFERENCEFRAME), 0, index);
        store.setPlanePositionZ(zPosition != null ? new Length(zPosition, UNITS.REFERENCEFRAME) : null, 0, index);
    }
}

private void validateTiffFiles() throws FormatException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
}

private void configurePixelType(CoreMetadata ms0) throws IOException {
    if (isTiff) {
        tiff.setId(getFile(0));
        ms0.pixelType = tiff.getPixelType();
    } else {
        configureNonTiffPixelType(ms0);
    }
}

private void configureNonTiffPixelType(CoreMetadata ms0) throws IOException {
    int bpp;
    try (RandomAccessInputStream tmp = new RandomAccessInputStream(getFile(0))) {
        bpp = (int) (tmp.length() - 6) / (getSizeX() * getSizeY());
    }
    if (bpp % 3 == 0) bpp /= 3;
    ms0.pixelType = FormatTools.pixelTypeFromBytes(bpp, false, false);
}

private void adjustMetadataSizes(CoreMetadata ms0) {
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
        if (timestamp != null) store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalDimensions(store);
        linkInstrumentAndImage(store);
        populateChannelMetadata(store);
    }
}

private void populatePhysicalDimensions(MetadataStore store) {
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

    if (sizeX != null) store.setPixelsPhysicalSizeX(sizeX, 0);
    if (sizeY != null) store.setPixelsPhysicalSizeY(sizeY, 0);
}

private void linkInstrumentAndImage(MetadataStore store) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateChannelMetadata(MetadataStore store) {
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        if (i < emWaves.size()) {
            Length em = FormatTools.getEmissionWavelength(emWaves.get(i));
            if (em != null) store.setChannelEmissionWavelength(em, 0, i);
        }
        if (i < exWaves.size()) {
            Length ex = FormatTools.getExcitationWavelength(exWaves.get(i));
            if (ex != null) store.setChannelExcitationWavelength(ex, 0, i);
        }
    }
}