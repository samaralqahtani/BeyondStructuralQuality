protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    parser.setCommentDelimiter(null);

    isOIB = checkSuffix(id, OIB_SUFFIX);
    if (isOIB) {
        initPOIService();
    }

    boolean mappedOIF = determineMappedOIF(id);
    initializeCollections();

    String oifName = initializeOIFName(id, mappedOIF);
    String path = determinePath(oifName, mappedOIF);

    oifName = validateOIFFile(oifName);

    parseOIFFile(oifName, path, mappedOIF);
    parseAxisParameters();
    parseReferenceImageParameters();

    parseLaserParameters();
    parseChannelParameters();
    parseAdditionalMetadata();

    initializeHelperReaders();
    populatePreviewMetadata();

    initializeThumbnail(path);
    readAdditionalMetadata(path);

    calculateAxisSizes();
    initializeThumbnailMapping();
    initializeLookupTable();

    populateMetadataStore(makeFilterMetadata(), path);
}

private boolean determineMappedOIF(String id) {
    return !isOIB && !new File(id).getAbsoluteFile().exists();
}

private void initializeCollections() {
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
}

private String initializeOIFName(String id, boolean mappedOIF) throws IOException, FormatException {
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

private String determinePath(String oifName, boolean mappedOIF) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        return oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private String validateOIFFile(String oifName) {
    try (RandomAccessInputStream s = getFile(oifName)) {
        s.close();
    } catch (IOException e) {
        oifName = oifName.replaceAll(".oif", ".OIF");
    }
    return oifName;
}

private void parseOIFFile(String oifName, String path, boolean mappedOIF) throws IOException, FormatException {
    IniList iniFile = getIniFile(oifName);
    parseProfileSaveInfo(iniFile, path);
    parseAxisTables(iniFile);
    parseLaserTables(iniFile);
    parseChannelTables(iniFile);
    parseMetadataTables(iniFile);
}

private void parseProfileSaveInfo(IniList iniFile, String path) {
    IniTable saveInfo = iniFile.getTable("ProfileSaveInfo");
    for (String key : saveInfo.keySet()) {
        String value = sanitizeValue(saveInfo.get(key).toString()).trim();
        processSaveInfoKey(key, value, path);
    }
}

private void processSaveInfoKey(String key, String value, String path) {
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
        thumbId = value.trim();
    } else if (key.startsWith("LutFileName")) {
        lutNames.add(path + value);
    } else if (isPreviewName(value)) {
        addPreviewFile(path, value, key);
    }
}

private void addPreviewFile(String path, String value, String key) {
    try (RandomAccessInputStream s = getFile(path + value.trim())) {
        if (s != null) {
            Integer previewIndex = getPreviewNameIndex(key);
            if (previewIndex != null) {
                previewFileNames.put(previewIndex, path + value.trim());
            } else {
                previewNames.add(path + value.trim());
            }
        }
    } catch (IOException | FormatException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

private void parseAxisTables(IniList iniFile) {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];

    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable axisParams = iniFile.getTable("Axis " + i + " Parameters Common");
        code[i] = axisParams.get("AxisCode");
        size[i] = axisParams.get("MaxSize");
        pixelSize[i] = calculatePixelSize(axisParams);
    }
}

private Double calculatePixelSize(IniTable axisParams) {
    double end = DataTools.parseDouble(axisParams.get("EndPosition"));
    double start = DataTools.parseDouble(axisParams.get("StartPosition"));
    return end - start;
}

private void parseReferenceImageParameters() {
    IniTable referenceParams = iniFile.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    validBits = parseValidBits(referenceParams.get("ValidBitCounts"));
}

private int parseValidBits(String validBitCounts) {
    return validBitCounts != null ? Integer.parseInt(validBitCounts) : 0;
}

private void parseLaserParameters() {
    int index = 0;
    IniTable laser = iniFile.getTable("Laser " + index + " Parameters");
    while (laser != null) {
        processLaserParameters(laser);
        index++;
        laser = iniFile.getTable("Laser " + index + " Parameters");
    }
}

private void processLaserParameters(IniTable laser) {
    if (laser.get("Laser Enable").equals("1")) {
        wavelengths.add(DataTools.parseDouble(laser.get("LaserWavelength")));
    }
    creationDate = laser.get("ImageCaputreDate");
    if (creationDate == null) {
        creationDate = laser.get("ImageCaptureDate");
    }
}

private void parseChannelParameters() {
    parseGUIChannels();
    parseChannels();
}

private void parseGUIChannels() {
    int index = 1;
    IniTable guiChannel = iniFile.getTable("GUI Channel " + index + " Parameters");
    while (guiChannel != null) {
        channels.add(parseChannelData(guiChannel));
        index++;
        guiChannel = iniFile.getTable("GUI Channel " + index + " Parameters");
    }
}

private ChannelData parseChannelData(IniTable guiChannel) {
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
    return channel;
}

private void parseChannels() {
    int index = 1;
    IniTable channel = iniFile.getTable("Channel " + index + " Parameters");
    while (channel != null) {
        illuminations.add(parseIllumination(channel));
        index++;
        channel = iniFile.getTable("Channel " + index + " Parameters");
    }
}

private String parseIllumination(IniTable channel) {
    String illumination = channel.get("LightType");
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
    HashMap<String, String> iniMap = iniFile.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

private void initializeHelperReaders() {
    LOGGER.info("Initializing helper readers");
    // Additional helper reader initialization logic
}

private void populatePreviewMetadata() {
    if (!previewNames.isEmpty()) {
        processPreviewNames();
    }
}

private void processPreviewNames() {
    List<String> validPreviewNames = new ArrayList<>();
    for (String previewName : previewNames) {
        String updatedName = replaceExtension(previewName, "pty", "tif");
        if (updatedName.endsWith(".tif")) {
            validPreviewNames.add(updatedName);
        }
    }
    previewNames = validPreviewNames;
    if (!previewNames.isEmpty()) {
        populateCoreMetadata();
    }
}

private void populateCoreMetadata() {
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
            LOGGER.debug("Error parsing preview file", e);
        }
    }
    // Additional core metadata population logic
}

private void initializeThumbnail(String path) {
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, path);
    }
}

private void readAdditionalMetadata(String path) {
    LOGGER.info("Reading additional metadata");
    // Additional metadata reading logic
}

private void calculateAxisSizes() {
    LOGGER.info("Calculating axis sizes");
    // Axis size calculation logic
}

private void initializeThumbnailMapping() {
    LOGGER.info("Initializing thumbnail mapping");
    // Thumbnail mapping logic
}

private void initializeLookupTable() {
    LOGGER.info("Initializing lookup table");
    // Lookup table initialization logic
}

private void populateMetadataStore(MetadataStore store, String path) {
    LOGGER.info("Populating metadata store");
    MetadataTools.populatePixels(store, this, true);
    if (creationDate != null) {
        creationDate = creationDate.replaceAll("'", "");
        creationDate = DateTools.formatDate(creationDate, DATE_FORMAT);
    }
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageName("Series " + (i + 1), i);
        if (creationDate != null) {
            store.setImageAcquisitionDate(new Timestamp(creationDate), i);
        }
    }
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMetadataStore(store, path);
    }
}