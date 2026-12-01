protected void initFile(String id) throws FormatException, IOException {
    if (isFileAlreadyInitialized(id)) return;

    LOGGER.info("Finding HTML companion file");
    id = initializeHtmlFile(id);

    super.initFile(id);
    initializeWorkingDirectory(id);

    LOGGER.info("Searching for all metadata companion files");
    List<String> fileList = getSortedFileList(id);

    LOGGER.info("Finding image files");
    List<PixelsFile> tempFiles = processFiles(fileList, id);

    files = tempFiles.toArray(new PixelsFile[0]);
    extCount = calculateExtensionCount(files);

    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);

    tiff = new MinimalTiffReader();
    parseMetadataFiles(id, ms0);

    LOGGER.info("Populating metadata");
    validateTiffFiles();
    initializePixelType(ms0);

    adjustImageDimensions(ms0);
    adjustExtensionCount();

    populateMetadataStore(ms0);
}

private boolean isFileAlreadyInitialized(String id) {
    return currentId != null && (id.equals(currentId) || isUsedFile(id));
}

private String initializeHtmlFile(String id) throws IOException {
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

private void initializeWorkingDirectory(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.isEmpty()) workingDirPath += File.separator;
    allFiles = new ArrayList<>();
}

private List<String> getSortedFileList(String id) {
    Location workingDir = new Location(id).getAbsoluteFile().getParentFile();
    String[] files = workingDir.list(true);
    if (!new Location(id).exists()) {
        files = Location.getIdMap().keySet().toArray(new String[0]);
    }
    Arrays.sort(files);
    return Arrays.asList(files);
}

private List<PixelsFile> processFiles(List<String> fileList, String id) {
    List<PixelsFile> tempFiles = new ArrayList<>();
    String prefix = null;
    String check = extractFileNameWithoutExtension(id);

    for (String file : fileList) {
        String fileNameWithoutExtension = extractFileNameWithoutExtension(file);
        if (isMatchingFile(fileNameWithoutExtension, check, prefix)) {
            prefix = fileNameWithoutExtension;
            processFile(file, tempFiles);
        }
    }
    return tempFiles;
}

private String extractFileNameWithoutExtension(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot < 0 ? fileName : fileName.substring(0, dot);
}

private boolean isMatchingFile(String fileName, String check, String prefix) {
    return fileName.startsWith(check) || check.startsWith(fileName) ||
           (prefix != null && fileName.startsWith(prefix));
}

private void processFile(String file, List<PixelsFile> tempFiles) {
    PixelsFile pixelsFile = new PixelsFile();
    pixelsFile.path = file;

    if (checkSuffix(file, TiffReader.TIFF_SUFFIXES)) {
        processTiffFile(file, pixelsFile);
    } else {
        processNonTiffFile(file, pixelsFile);
    }
    tempFiles.add(pixelsFile);
}

private void processTiffFile(String file, PixelsFile pixelsFile) {
    int dot = file.lastIndexOf(".");
    pixelsFile.firstIndex = extractIndex(file, dot - 4, dot - 3);
    pixelsFile.extIndex = extractIndex(file, dot - 9, dot - 8);
}

private void processNonTiffFile(String file, PixelsFile pixelsFile) {
    try {
        int dot = file.lastIndexOf(".");
        pixelsFile.firstIndex = extractIndex(file, dot - 4, dot - 3);
        pixelsFile.extIndex = Integer.parseInt(file.substring(dot + 1), 16);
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

private int calculateExtensionCount(PixelsFile[] files) {
    return (int) Arrays.stream(files)
            .map(file -> file.extIndex)
            .distinct()
            .count();
}

private int calculateImageCount(PixelsFile[] files, int extCount) {
    int imageCount = files.length;
    if (files.length > extCount) {
        imageCount += ((files.length - 1) / (extCount - 1)) - 1;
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
    // Logic to find and return metadata files (e.g., .tim, .csv, .zpo, .htm)
    return new String[]{null, null, null, null};
}

private void validateTiffFiles() throws FormatException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
}

private void initializePixelType(CoreMetadata ms0) throws IOException {
    if (isTiff) {
        tiff.setId(getFile(0));
        ms0.pixelType = tiff.getPixelType();
    } else {
        ms0.pixelType = calculatePixelType();
    }
}

private int calculatePixelType() throws IOException {
    try (RandomAccessInputStream stream = new RandomAccessInputStream(getFile(0))) {
        int bpp = (int) (stream.length() - 6) / (getSizeX() * getSizeY());
        if (bpp % 3 == 0) bpp /= 3;
        return FormatTools.pixelTypeFromBytes(bpp, false, false);
    }
}

private void adjustImageDimensions(CoreMetadata ms0) {
    if (getSizeZ() <= 0) ms0.sizeZ = 1;
    if (getSizeC() <= 0) ms0.sizeC = 1;
    if (getSizeT() <= 0 || getImageCount() % (getSizeZ() * getSizeC()) == 0) {
        ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
    } else {
        ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
    }
}

private void adjustExtensionCount() {
    if (!isTiff && extCount > getSizeT()) {
        extCount = getSizeT() * getSizeC();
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