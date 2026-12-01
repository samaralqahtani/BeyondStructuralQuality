protected void initFile(String id) throws FormatException, IOException {
    if (isFileAlreadyInitialized(id)) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlCompanionFile(id);

    super.initFile(id);
    initializeWorkingDirectory(id);

    LOGGER.info("Searching for all metadata companion files");
    List<PixelsFile> tempFiles = locateMetadataFiles(id);

    files = tempFiles.toArray(new PixelsFile[0]);
    extCount = calculateUniqueExtensions(files);

    CoreMetadata ms0 = initializeCoreMetadata();

    LOGGER.info("Parsing metadata values");
    parseMetadataFiles();

    LOGGER.info("Populating metadata");
    validateTiffFiles();

    if (isTiff) {
        initializeTiffReader(ms0);
    } else {
        initializeNonTiffReader(ms0);
    }

    adjustMetadataDimensions(ms0);

    MetadataStore store = populateMetadataStore(ms0);

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateAdditionalMetadata(store, ms0);
    }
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
    if (!workingDirPath.isEmpty()) workingDirPath += File.separator;

    String[] files = workingDir.list(true);
    if (!new Location(id).exists()) {
        files = Location.getIdMap().keySet().toArray(new String[0]);
    }

    allFiles = new ArrayList<>();
}

private List<PixelsFile> locateMetadataFiles(String id) throws IOException {
    String[] files = new Location(id).getParentFile().list(true);
    Arrays.sort(files);

    String prefix = null;
    List<PixelsFile> tempFiles = new ArrayList<>();
    for (String file : files) {
        if (isRelevantFile(file, id, prefix)) {
            prefix = extractPrefix(file);
            PixelsFile pixelsFile = createPixelsFile(file);
            tempFiles.add(pixelsFile);
        }
    }
    return tempFiles;
}

private boolean isRelevantFile(String file, String id, String prefix) {
    String baseName = extractBaseName(file);
    String check = extractBaseName(id);
    return baseName.startsWith(check) || check.startsWith(baseName) || (prefix != null && baseName.startsWith(prefix));
}

private String extractBaseName(String file) {
    int dot = file.lastIndexOf(".");
    return dot < 0 ? file : file.substring(0, dot);
}

private String extractPrefix(String file) {
    int dot = file.lastIndexOf(".");
    return dot < 0 ? file : file.substring(0, dot);
}

private PixelsFile createPixelsFile(String file) {
    PixelsFile pixelsFile = new PixelsFile();
    pixelsFile.path = file;
    return pixelsFile;
}

private int calculateUniqueExtensions(PixelsFile[] files) {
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
    }
    return ms0;
}

private void parseMetadataFiles() throws IOException {
    for (String file : allFiles) {
        if (checkSuffix(file, TIM_SUFFIX)) parseTimFile(file);
        if (checkSuffix(file, CSV_SUFFIX)) parseCSVFile(file);
        if (checkSuffix(file, ZPO_SUFFIX)) parseZpoFile(file);
    }
}

private void validateTiffFiles() throws FormatException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
}

private void initializeTiffReader(CoreMetadata ms0) throws IOException {
    tiff = new MinimalTiffReader();
    tiff.setId(getFile(0));
    ms0.pixelType = tiff.getPixelType();
}

private void initializeNonTiffReader(CoreMetadata ms0) throws IOException {
    int bpp = calculateBytesPerPixel();
    ms0.pixelType = FormatTools.pixelTypeFromBytes(bpp, false, false);
}

private int calculateBytesPerPixel() throws IOException {
    try (RandomAccessInputStream tmp = new RandomAccessInputStream(getFile(0))) {
        int bpp = (int) (tmp.length() - 6) / (getSizeX() * getSizeY());
        return bpp % 3 == 0 ? bpp / 3 : bpp;
    }
}

private void adjustMetadataDimensions(CoreMetadata ms0) {
    if (getSizeZ() <= 0) ms0.sizeZ = 1;
    if (getSizeC() <= 0) ms0.sizeC = 1;
    if (getSizeT() <= 0 || getImageCount() % (getSizeZ() * getSizeC()) == 0) {
        ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
    } else {
        ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
    }
}

private MetadataStore populateMetadataStore(CoreMetadata ms0) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    return store;
}

private void populateAdditionalMetadata(MetadataStore store, CoreMetadata ms0) {
    populatePhysicalDimensions(store);
    populateInstrumentMetadata(store);
    populateChannelMetadata(store);
    populatePlaneMetadata(store, ms0);
}

private void populatePhysicalDimensions(MetadataStore store) {
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

    if (sizeX != null) store.setPixelsPhysicalSizeX(sizeX, 0);
    if (sizeY != null) store.setPixelsPhysicalSizeY(sizeY, 0);
}

private void populateInstrumentMetadata(MetadataStore store) {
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

private void populatePlaneMetadata(MetadataStore store, CoreMetadata ms0) {
    long start = startTime != null ? DateTools.getTime(startTime, DATE_FORMAT) : 0;
    long end = finishTime != null ? DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT) : 0;
    double secondsPerPlane = (double) (end - start) / getImageCount() / 1000;

    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = getZCTCoords(i);
        store.setPlaneDeltaT(new Time(i * secondsPerPlane, UNITS.SECOND), 0, i);

        if (zct[1] < exposureTimes.size() && exposureTimes.get(zct[1]) != null) {
            store.setPlaneExposureTime(new Time(exposureTimes.get(zct[1]), UNITS.SECOND), 0, i);
        }

        if (zct[0] < zPositions.size()) {
            Double zPosition = zPositions.get(zct[0]);
            Length zl = zPosition != null ? new Length(zPosition, UNITS.REFERENCEFRAME) : null;
            store.setPlanePositionX(new Length(0d, UNITS.REFERENCEFRAME), 0, i);
            store.setPlanePositionY(new Length(0d, UNITS.REFERENCEFRAME), 0, i);
            store.setPlanePositionZ(zl, 0, i);
        }
    }
}