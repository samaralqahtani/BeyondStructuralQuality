protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    parser.setCommentDelimiter(null);
    isOIB = checkSuffix(id, OIB_SUFFIX);

    if (isOIB) {
        initPOIService();
    }

    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    initializeCollections();

    String oifName = resolveOIFName(id, mappedOIF);
    String path = determineFilePath(oifName, mappedOIF);

    try {
        validateOIFFile(oifName);
    } catch (IOException e) {
        oifName = oifName.replaceAll(".oif", ".OIF");
    }

    parseOIFFile(oifName, path);
    processPreviewNames();
    initializeCoreMetadata();
    readAdditionalMetadata(path);
    calculateAxisSizes();
    setupThumbnailMapping();
    initializeLookupTable();
    populateMetadataStore(makeFilterMetadata(), path);
}

private void initializeCollections() {
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
    previewNames = new ArrayList<>();
    filenames = new HashMap<>();
    roiFilenames = new HashMap<>();
    lutNames = new ArrayList<>();
    tiffs = new ArrayList<>();
}

private String resolveOIFName(String id, boolean mappedOIF) throws FormatException, IOException {
    if (isOIB) {
        return mapOIBFiles();
    } else {
        if (!checkSuffix(id, OIF_SUFFIX)) {
            currentId = findOIFFile(id);
            initFile(currentId);
        }
        return currentId;
    }
}

private String determineFilePath(String oifName, boolean mappedOIF) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        return oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void validateOIFFile(String oifName) throws IOException {
    try (RandomAccessInputStream s = getFile(oifName)) {
        // Validation successful
    }
}

private void parseOIFFile(String oifName, String path) throws FormatException, IOException {
    IniList iniFile = getIniFile(oifName);
    parseProfileSaveInfo(iniFile, path);
    parseAxisParameters(iniFile);
    parseReferenceImageParameters(iniFile);
    parseLaserParameters(iniFile);
    parseChannelParameters(iniFile);
    parseAdditionalMetadata(iniFile);
}

private void parseProfileSaveInfo(IniList iniFile, String path) {
    IniTable saveInfo = iniFile.getTable("ProfileSaveInfo");
    SortedMap<Integer, String> previewFileNames = new TreeMap<>();
    for (String key : saveInfo.keySet()) {
        String value = sanitizeValue(saveInfo.get(key)).trim();
        handleProfileSaveKey(key, value, path, previewFileNames);
    }
    previewNames.addAll(previewFileNames.values());
}

private void handleProfileSaveKey(String key, String value, String path, SortedMap<Integer, String> previewFileNames) {
    if (key.startsWith("IniFileName") && !key.contains("Thumb") && !isPreviewName(value)) {
        filenames.put(Integer.parseInt(key.substring(11)), value);
    } else if (key.startsWith("RoiFileName") && !key.contains("Thumb") && !isPreviewName(value)) {
        try {
            roiFilenames.put(Integer.parseInt(key.substring(11)), value);
        } catch (NumberFormatException ignored) {
        }
    } else if (key.equals("PtyFileNameS")) {
        ptyStart = value;
    } else if (key.equals("PtyFileNameE")) {
        ptyEnd = value;
    } else if (key.equals("PtyFileNameT2")) {
        ptyPattern = value;
    } else if (key.contains("Thumb")) {
        if (thumbId == null) thumbId = value.trim();
    } else if (key.startsWith("LutFileName")) {
        lutNames.add(path + value);
    } else if (isPreviewName(value)) {
        addPreviewFile(path, value, key, previewFileNames);
    }
}

private void addPreviewFile(String path, String value, String key, SortedMap<Integer, String> previewFileNames) {
    try (RandomAccessInputStream s = getFile(path + value.trim())) {
        Integer previewIndex = getPreviewNameIndex(key);
        if (previewIndex != null) {
            previewFileNames.put(previewIndex, path + value.trim());
        } else {
            previewNames.add(path + value.trim());
        }
    } catch (IOException | FormatException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

// Other helper methods (parseAxisParameters, parseReferenceImageParameters, parseLaserParameters, etc.) remain unchanged
// Ensure all methods are modular and handle specific tasks