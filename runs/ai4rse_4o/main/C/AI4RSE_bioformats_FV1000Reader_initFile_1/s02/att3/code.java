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

private void parseAxisParameters(IniList iniFile) {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];

    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = iniFile.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");

        double end = DataTools.parseDouble(commonParams.get("EndPosition"));
        double start = DataTools.parseDouble(commonParams.get("StartPosition"));
        pixelSize[i] = end - start;
    }
}

private void parseReferenceImageParameters(IniList iniFile) {
    IniTable referenceParams = iniFile.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void parseLaserParameters(IniList iniFile) {
    int index = 0;
    IniTable laser = iniFile.getTable("Laser " + index + " Parameters");
    while (laser != null) {
        if ("1".equals(laser.get("Laser Enable"))) {
            wavelengths.add(DataTools.parseDouble(laser.get("LaserWavelength")));
        }

        creationDate = laser.get("ImageCaputreDate");
        if (creationDate == null) {
            creationDate = laser.get("ImageCaptureDate");
        }

        index++;
        laser = iniFile.getTable("Laser " + index + " Parameters");
    }
}

private void parseChannelParameters(IniList iniFile) {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        int index = 1;
        IniTable guiChannel = iniFile.getTable("GUI Channel " + index + " Parameters");
        while (guiChannel != null) {
            ChannelData channel = new ChannelData();
            channel.gain = DataTools.parseDouble(guiChannel.get("AnalogPMTGain"));
            channel.voltage = DataTools.parseDouble(guiChannel.get("AnalogPMTVoltage"));
            channel.barrierFilter = channel.getFilter(guiChannel.get("BF Name"));
            channel.active = Integer.parseInt(guiChannel.get("CH Activate")) != 0;
            channel.name = guiChannel.get("CH Name");
            channel.dyeName = guiChannel.get("DyeName");
            channel.emissionFilter = channel.getFilter(guiChannel.get("EmissionDM Name"));
            channel.emWave = DataTools.parseDouble(guiChannel.get("EmissionWavelength"));
            channel.excitationFilter = channel.getFilter(guiChannel.get("ExcitationDM Name"));
            channel.exWave = DataTools.parseDouble(guiChannel.get("ExcitationWavelength"));
            channels.add(channel);
            index++;
            guiChannel = iniFile.getTable("GUI Channel " + index + " Parameters");
        }
    }
}

private void parseAdditionalMetadata(IniList iniFile) {
    HashMap<String, String> iniMap = iniFile.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

// Other helper methods (processPreviewNames, initializeCoreMetadata, readAdditionalMetadata, calculateAxisSizes, setupThumbnailMapping, initializeLookupTable, etc.) are implemented similarly, focusing on modularity and single responsibility.