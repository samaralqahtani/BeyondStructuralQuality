protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    parser.setCommentDelimiter(null);

    isOIB = checkSuffix(id, OIB_SUFFIX);
    if (isOIB) {
        initPOIService();
    }

    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    initializeCollections();

    String oifName = initializeOIFName(id, isOIB, mappedOIF);
    String oifPath = getOIFPath(oifName, mappedOIF);
    String path = isOIB ? "" : getBasePath(oifPath);

    validateOIFFile(oifName);

    parseOIFFile(oifName, path);

    if (filenames.isEmpty()) addPtyFiles();

    parseAxisParameters();

    parseLaserParameters();

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseChannelParameters();
        parseAdditionalMetadata();
    }

    LOGGER.info("Initializing helper readers");
    initializePreviewSeries();

    LOGGER.info("Reading additional metadata");
    parseTIFFFiles(path, mappedOIF);

    LOGGER.info("Populating metadata");
    calculateAxisSizes();

    initializeThumbnailFile();

    initializeLookupTable();

    populateCoreMetadata();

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
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
}

private String initializeOIFName(String id, boolean isOIB, boolean mappedOIF) throws FormatException, IOException {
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

private String getOIFPath(String oifName, boolean mappedOIF) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return oifPath;
}

private String getBasePath(String oifPath) {
    return oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void validateOIFFile(String oifName) throws IOException {
    try (RandomAccessInputStream s = getFile(oifName)) {
        // File validation logic
    } catch (IOException e) {
        oifName = oifName.replaceAll(".oif", ".OIF");
    }
}

private void parseOIFFile(String oifName, String path) throws FormatException, IOException {
    IniList iniFile = getIniFile(oifName);
    parseProfileSaveInfo(iniFile, path);
    parseAxisParameters(iniFile);
    parseReferenceImageParameters(iniFile);
}

private void parseProfileSaveInfo(IniList iniFile, String path) {
    IniTable saveInfo = iniFile.getTable("ProfileSaveInfo");
    for (String key : saveInfo.keySet()) {
        String value = sanitizeValue(saveInfo.get(key).toString()).trim();
        handleProfileSaveKey(key, value, path);
    }
}

private void handleProfileSaveKey(String key, String value, String path) {
    if (key.startsWith("IniFileName") && !isPreviewName(value)) {
        filenames.put(Integer.parseInt(key.substring(11)), value);
    } else if (key.startsWith("RoiFileName") && !isPreviewName(value)) {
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
    } else if (key.startsWith("LutFileName")) {
        lutNames.add(path + value);
    } else if (isPreviewName(value)) {
        addPreviewFile(path, value, key);
    }
}

private void addPreviewFile(String path, String value, String key) {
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
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = iniFile.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");
        pixelSize[i] = calculatePixelSize(commonParams);
    }
}

private Double calculatePixelSize(IniTable commonParams) {
    double end = DataTools.parseDouble(commonParams.get("EndPosition"));
    double start = DataTools.parseDouble(commonParams.get("StartPosition"));
    return end - start;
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

private void parseLaserParameters() {
    int index = 0;
    IniTable laser = f.getTable("Laser " + index + " Parameters");
    while (laser != null) {
        if (laser.get("Laser Enable").equals("1")) {
            wavelengths.add(DataTools.parseDouble(laser.get("LaserWavelength")));
        }
        creationDate = laser.get("ImageCaputreDate");
        if (creationDate == null) {
            creationDate = laser.get("ImageCaptureDate");
        }
        index++;
        laser = f.getTable("Laser " + index + " Parameters");
    }
}

private void parseChannelParameters() {
    parseGUIChannels();
    parseIlluminationChannels();
}

private void parseGUIChannels() {
    int index = 1;
    IniTable guiChannel = f.getTable("GUI Channel " + index + " Parameters");
    while (guiChannel != null) {
        ChannelData channel = new ChannelData();
        populateChannelData(channel, guiChannel);
        channels.add(channel);
        index++;
        guiChannel = f.getTable("GUI Channel " + index + " Parameters");
    }
}

private void populateChannelData(ChannelData channel, IniTable guiChannel) {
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
}

private void parseIlluminationChannels() {
    int index = 1;
    IniTable channel = f.getTable("Channel " + index + " Parameters");
    while (channel != null) {
        String illumination = parseIllumination(channel.get("LightType"));
        illuminations.add(illumination);
        index++;
        channel = f.getTable("Channel " + index + " Parameters");
    }
}

private String parseIllumination(String illumination) {
    if (illumination != null) {
        illumination = illumination.toLowerCase();
        if (illumination.contains("fluorescence")) {
            return "Epifluorescence";
        } else if (illumination.contains("transmitted")) {
            return "Transmitted";
        }
    }
    return null;
}

private void parseAdditionalMetadata() {
    HashMap<String, String> iniMap = f.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

private void initializePreviewSeries() {
    if (!previewNames.isEmpty()) {
        List<String> validPreviews = filterValidPreviews();
        previewNames = validPreviews;
        if (!previewNames.isEmpty()) {
            initializeCoreMetadataForPreviews();
        }
    }
}

private List<String> filterValidPreviews() {
    List<String> validPreviews = new ArrayList<>();
    for (String preview : previewNames) {
        String sanitizedPreview = replaceExtension(preview, "pty", "tif");
        if (sanitizedPreview.endsWith(".tif")) {
            validPreviews.add(sanitizedPreview);
        }
    }
    return validPreviews;
}

private void initializeCoreMetadataForPreviews() {
    core.clear();
    core.add(new CoreMetadata());
    core.add(new CoreMetadata());
    CoreMetadata ms1 = core.get(1);
    for (String previewName : previewNames) {
        try (RandomAccessInputStream preview = getFile(previewName)) {
            TiffParser tp = new TiffParser(preview);
            IFDList ifds = tp.getMainIFDs();
            ms1.imageCount += ifds.size();
        } catch (IOException | FormatException e) {
            LOGGER.debug("Error reading preview", e);
        }
    }
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());
}

private void parseTIFFFiles(String path, boolean mappedOIF) throws FormatException {
    // Implementation for parsing TIFF files
}

private void calculateAxisSizes() {
    // Implementation for calculating axis sizes
}

private void initializeThumbnailFile() {
    // Implementation for initializing thumbnail file
}

private void initializeLookupTable() {
    // Implementation for initializing lookup table
}

private void populateCoreMetadata() {
    // Implementation for populating core metadata
}

private void populateMetadataStore(MetadataStore store, String path) {
    // Implementation for populating metadata store
}