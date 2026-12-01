protected void initFile(String id) throws FormatException, IOException {
    if (isFileAlreadyInitialized(id)) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlFile(id);

    super.initFile(id);

    initializeFileLists(id);

    LOGGER.info("Searching for all metadata companion files");
    List<PixelsFile> tempFiles = findCompanionFiles(id);

    files = tempFiles.toArray(new PixelsFile[0]);
    extCount = calculateExtensionCount(files);

    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);

    tiff = new MinimalTiffReader();
    parseMetadataFiles(id, ms0);

    LOGGER.info("Populating metadata");
    validateTiffFiles(ms0);

    populateMetadataStore(ms0);
}

private boolean isFileAlreadyInitialized(String id) {
    return currentId != null && (id.equals(currentId) || isUsedFile(id));
}

private String findHtmlFile(String id) throws IOException {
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

private void initializeFileLists(String id) {
    allFiles = new ArrayList<>();
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.isEmpty()) workingDirPath += File.separator;

    String[] files = workingDir.list(true);
    if (!new Location(id).exists()) {
        files = Location.getIdMap().keySet().toArray(new String[0]);
    }
}

private List<PixelsFile> findCompanionFiles(String id) {
    List<PixelsFile> tempFiles = new ArrayList<>();
    String[] files = getWorkingDirectoryFiles(id);
    String prefix = null;

    Arrays.sort(files);
    for (String file : files) {
        if (isCompanionFile(file, id, prefix)) {
            prefix = extractPrefix(file);
            PixelsFile pixelsFile = createPixelsFile(file);
            tempFiles.add(pixelsFile);
        }
    }
    return tempFiles;
}

private String[] getWorkingDirectoryFiles(String id) {
    Location workingDir = new Location(id).getAbsoluteFile().getParentFile();
    return workingDir.list(true);
}

private boolean isCompanionFile(String file, String id, String prefix) {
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
    return dot < 0 ? null : file.substring(0, dot);
}

private PixelsFile createPixelsFile(String file) {
    PixelsFile pixelsFile = new PixelsFile();
    pixelsFile.path = file;
    // Additional logic for setting firstIndex and extIndex
    return pixelsFile;
}

private int calculateExtensionCount(PixelsFile[] files) {
    Set<Integer> uniqueExtensions = new HashSet<>();
    for (PixelsFile file : files) {
        uniqueExtensions.add(file.extIndex);
    }
    return uniqueExtensions.size();
}

private int calculateImageCount(PixelsFile[] files, int extCount) {
    int imageCount = 0;
    for (PixelsFile file : files) {
        imageCount++;
        if (file.firstIndex < 0 && files.length > extCount) {
            imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return imageCount;
}

private void parseMetadataFiles(String id, CoreMetadata ms0) throws FormatException {
    String[] metadataFiles = findMetadataFiles(id);
    parseTimFile(metadataFiles[0]);
    parseCSVFile(metadataFiles[1]);
    parseZpoFile(metadataFiles[2]);
    parseHtmlFile(metadataFiles[3], ms0);
}

private String[] findMetadataFiles(String id) {
    // Logic to find .tim, .csv, .zpo, and .htm files
    return new String[]{null, null, null, null};
}

private void parseHtmlFile(String htmFile, CoreMetadata ms0) throws FormatException {
    if (htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }
    // Logic to parse HTML file and populate metadata
}

private void validateTiffFiles(CoreMetadata ms0) throws FormatException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
    if (isTiff) {
        tiff.setId(getFile(0));
        ms0.pixelType = tiff.getPixelType();
    } else {
        ms0.pixelType = determinePixelType();
    }
    setDefaultDimensions(ms0);
}

private int determinePixelType() throws IOException {
    try (RandomAccessInputStream stream = new RandomAccessInputStream(getFile(0))) {
        int bpp = (int) (stream.length() - 6) / (getSizeX() * getSizeY());
        if (bpp % 3 == 0) bpp /= 3;
        return FormatTools.pixelTypeFromBytes(bpp, false, false);
    }
}

private void setDefaultDimensions(CoreMetadata ms0) {
    if (getSizeZ() <= 0) ms0.sizeZ = 1;
    if (getSizeC() <= 0) ms0.sizeC = 1;
    if (getSizeT() <= 0 || getImageCount() % (getSizeZ() * getSizeC()) == 0) {
        ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
    } else {
        ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
    }
}

private void populateMetadataStore(CoreMetadata ms0) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    populateImageMetadata(store);
    populateChannelMetadata(store);
    populatePlaneMetadata(store, ms0);
}

private void populateImageMetadata(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateChannelMetadata(MetadataStore store) {
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        // Logic to populate channel metadata
    }
}

private void populatePlaneMetadata(MetadataStore store, CoreMetadata ms0) {
    for (int i = 0; i < getImageCount(); i++) {
        // Logic to populate plane metadata
    }
}