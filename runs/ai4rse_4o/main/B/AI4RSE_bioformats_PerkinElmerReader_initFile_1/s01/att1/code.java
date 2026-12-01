protected void initFile(String id) throws FormatException, IOException {
    if (isFileAlreadyInitialized(id)) return;

    id = findHtmlCompanionFile(id);
    super.initFile(id);

    initializeFileLists(id);

    LOGGER.info("Searching for all metadata companion files");
    processCompanionFiles(id);

    LOGGER.info("Finding image files");
    processImageFiles();

    LOGGER.info("Parsing metadata values");
    parseMetadataFiles();

    LOGGER.info("Populating metadata");
    validateAndPopulateMetadata();

    populateMetadataStore();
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

private void initializeFileLists(String id) {
    allFiles = new ArrayList<>();
    Location workingDir = getWorkingDirectory(id);
    String[] files = getWorkingDirectoryFiles(id, workingDir);
    processFileNames(files, workingDir.getPath());
}

private Location getWorkingDirectory(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    return workingDir != null ? workingDir : new Location(".");
}

private String[] getWorkingDirectoryFiles(String id, Location workingDir) {
    String[] files = workingDir.list(true);
    if (!new Location(id).exists()) {
        files = Location.getIdMap().keySet().toArray(new String[0]);
    }
    return files;
}

private void processFileNames(String[] files, String workingDirPath) {
    Arrays.sort(files);
    List<PixelsFile> tempFiles = new ArrayList<>();
    String prefix = null;

    for (String file : files) {
        if (isFileRelevant(file, prefix)) {
            prefix = extractPrefix(file);
            processFile(file, workingDirPath, tempFiles);
        }
    }

    files = tempFiles.toArray(new PixelsFile[0]);
    extCount = calculateUniqueExtensions(tempFiles);
}

private boolean isFileRelevant(String file, String prefix) {
    String filePrefix = extractPrefix(file);
    return filePrefix.startsWith(prefix) || prefix.startsWith(filePrefix);
}

private String extractPrefix(String file) {
    int dot = file.lastIndexOf(".");
    return dot < 0 ? file : file.substring(0, dot);
}

private void processFile(String file, String workingDirPath, List<PixelsFile> tempFiles) {
    PixelsFile pixelsFile = new PixelsFile();
    pixelsFile.path = workingDirPath + file;

    if (checkSuffix(file, TiffReader.TIFF_SUFFIXES)) {
        processTiffFile(file, pixelsFile);
    } else {
        processNonTiffFile(file, pixelsFile);
    }

    tempFiles.add(pixelsFile);
}

private void processTiffFile(String file, PixelsFile pixelsFile) {
    int dot = file.lastIndexOf(".");
    pixelsFile.firstIndex = extractIndex(file, dot - 4, dot);
    pixelsFile.extIndex = extractIndex(file, dot - 9, dot - 4);
}

private void processNonTiffFile(String file, PixelsFile pixelsFile) {
    try {
        int dot = file.lastIndexOf(".");
        pixelsFile.firstIndex = extractIndex(file, dot - 4, dot);
        pixelsFile.extIndex = Integer.parseInt(file.substring(dot + 1), 16);
        isTiff = false;
    } catch (NumberFormatException e) {
        LOGGER.debug("Failed to parse file extension", e);
    }
}

private int extractIndex(String file, int start, int end) {
    if (start >= 0 && start < file.length() && file.charAt(start) == '_') {
        return Integer.parseInt(file.substring(start + 1, end));
    }
    return -1;
}

private int calculateUniqueExtensions(List<PixelsFile> tempFiles) {
    List<Integer> foundExts = new ArrayList<>();
    for (PixelsFile file : tempFiles) {
        if (!foundExts.contains(file.extIndex)) {
            foundExts.add(file.extIndex);
        }
    }
    return foundExts.size();
}

private void processCompanionFiles(String id) throws IOException {
    String[] companionFiles = findCompanionFiles(id);
    parseCompanionFiles(companionFiles);
}

private String[] findCompanionFiles(String id) {
    // Logic to find companion files (e.g., .cfg, .ano, .rec, etc.)
    return new String[]{};
}

private void parseCompanionFiles(String[] companionFiles) throws IOException {
    for (String file : companionFiles) {
        if (file != null) {
            parseFile(file);
        }
    }
}

private void parseFile(String file) throws IOException {
    if (file.endsWith(".tim")) parseTimFile(file);
    else if (file.endsWith(".csv")) parseCSVFile(file);
    else if (file.endsWith(".zpo")) parseZpoFile(file);
}

private void processImageFiles() {
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount();
    initializeTiffReader();
}

private int calculateImageCount() {
    // Logic to calculate image count
    return 0;
}

private void initializeTiffReader() {
    tiff = new MinimalTiffReader();
    if (isTiff) {
        tiff.setId(getFile(0));
    }
}

private void parseMetadataFiles() {
    // Logic to parse metadata files (e.g., .htm, .tim, etc.)
}

private void validateAndPopulateMetadata() throws FormatException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
    // Additional validation and metadata population logic
}

private void populateMetadataStore() {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    populateImageMetadata(store);
    populateChannelMetadata(store);
    populatePlaneMetadata(store);
}

private void populateImageMetadata(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateChannelMetadata(MetadataStore store) {
    // Logic to populate channel metadata
}

private void populatePlaneMetadata(MetadataStore store) {
    // Logic to populate plane metadata
}