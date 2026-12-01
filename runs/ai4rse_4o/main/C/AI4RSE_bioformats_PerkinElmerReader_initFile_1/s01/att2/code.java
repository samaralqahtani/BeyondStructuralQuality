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
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);

    List<Double> exposureTimes = new ArrayList<>();
    List<Double> zPositions = new ArrayList<>();
    List<Double> emWaves = new ArrayList<>();
    List<Double> exWaves = new ArrayList<>();

    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }

    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].contains("Exposure")) {
            parseExposureData(tokens, j, exposureTimes, emWaves, exWaves);
            j--;
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            parseZPositions(tokens, j, zPositions);
        } else if (!tokens[j].trim().isEmpty()) {
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }

    ms0.exposureTimes = exposureTimes;
    ms0.zPositions = zPositions;
    ms0.emWaves = emWaves;
    ms0.exWaves = exWaves;
}

private void parseExposureData(String[] tokens, int index, List<Double> exposureTimes, List<Double> emWaves, List<Double> exWaves) {
    int ndx = tokens[index].indexOf("Exposure") + 9;
    String exposure = tokens[index].substring(ndx, tokens[index].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (tokens[index].contains("nm")) {
        parseWavelengths(tokens, index, emWaves, exWaves);
    }
}

private void parseWavelengths(String[] tokens, int index, List<Double> emWaves, List<Double> exWaves) {
    int nmIndex = tokens[index].indexOf("nm");
    int paren = tokens[index].lastIndexOf("(", nmIndex);
    int slash = tokens[index].lastIndexOf("/", nmIndex);
    if (slash == -1) slash = nmIndex;
    emWaves.add(DataTools.parseDouble(tokens[index].substring(paren + 1, slash).trim()));

    if (tokens[index].indexOf("nm", nmIndex + 3) != -1) {
        nmIndex = tokens[index].indexOf("nm", nmIndex + 3);
        paren = tokens[index].lastIndexOf(" ", nmIndex);
        slash = tokens[index].lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex + 2;
        exWaves.add(DataTools.parseDouble(tokens[index].substring(paren + 1, slash).trim()));
    }
}

private void parseZPositions(String[] tokens, int index, List<Double> zPositions) {
    for (int q = index + 2; q < tokens.length; q++) {
        if (!tokens[q].trim().isEmpty()) {
            try {
                zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            } catch (NumberFormatException e) {
                LOGGER.debug("Failed to parse Z position", e);
            }
        }
    }
}