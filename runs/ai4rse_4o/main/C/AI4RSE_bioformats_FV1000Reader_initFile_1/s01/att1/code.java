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
    String oifPath = resolveOIFPath(oifName, mappedOIF);
    String path = isOIB ? "" : extractPath(oifPath);

    validateOIFFile(oifName);

    parseOIFFile(oifName, path);
    parseAxisParameters();
    parseReferenceImageParameters();
    parseLaserParameters();
    parseChannelParameters();
    parseMetadata(mappedOIF, path);

    LOGGER.info("Initializing helper readers");
    initializePreviewSeries(path);

    LOGGER.info("Reading additional metadata");
    parseTIFFFiles(path, mappedOIF, oifName);

    LOGGER.info("Populating metadata");
    calculateAxisSizes();
    initializeThumbnail(path);
    initializeLookupTable();
    initializeSeriesMetadata();

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    populateImageMetadata(store);
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMetadataStore(store, path);
    }
}

private void initializeCollections() {
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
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

private String resolveOIFPath(String oifName, boolean mappedOIF) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return oifPath;
}

private String extractPath(String oifPath) {
    return oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void validateOIFFile(String oifName) throws IOException {
    try (RandomAccessInputStream s = getFile(oifName)) {
        // Validation successful
    } catch (IOException e) {
        oifName = oifName.replaceAll(".oif", ".OIF");
    }
}

private void parseOIFFile(String oifName, String path) throws FormatException, IOException {
    IniList iniFile = getIniFile(oifName);
    parseProfileSaveInfo(iniFile, path);
}

private void parseProfileSaveInfo(IniList iniFile, String path) {
    IniTable saveInfo = iniFile.getTable("ProfileSaveInfo");
    String[] saveKeys = saveInfo.keySet().toArray(new String[0]);
    SortedMap<Integer, String> previewFileNames = new TreeMap<>();

    for (String key : saveKeys) {
        String value = sanitizeValue(saveInfo.get(key).toString()).trim();
        processSaveKey(key, value, path, previewFileNames);
    }

    previewNames.addAll(previewFileNames.values());
    if (filenames.isEmpty()) {
        addPtyFiles();
    }
}

private void processSaveKey(String key, String value, String path, SortedMap<Integer, String> previewFileNames) {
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
        if (thumbId == null) {
            thumbId = value.trim();
        }
    } else if (key.startsWith("LutFileName")) {
        lutNames.add(path + value);
    } else if (isPreviewName(value)) {
        processPreviewName(key, value, path, previewFileNames);
    }
}

private void processPreviewName(String key, String value, String path, SortedMap<Integer, String> previewFileNames) {
    try (RandomAccessInputStream s = getFile(path + value.trim())) {
        Integer previewIndex = getPreviewNameIndex(key);
        if (previewIndex != null) {
            previewFileNames.put(previewIndex, path + value.trim());
        } else {
            previewNames.add(path + value.trim());
        }
    } catch (FormatException | IOException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

private void parseAxisParameters() {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];

    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = getIniFileTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");

        double end = DataTools.parseDouble(commonParams.get("EndPosition"));
        double start = DataTools.parseDouble(commonParams.get("StartPosition"));
        pixelSize[i] = end - start;
    }
}

private void parseReferenceImageParameters() {
    IniTable referenceParams = getIniFileTable("Reference Image Parameter");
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
    IniTable laser = getIniFileTable("Laser " + index + " Parameters");

    while (laser != null) {
        if ("1".equals(laser.get("Laser Enable"))) {
            wavelengths.add(DataTools.parseDouble(laser.get("LaserWavelength")));
        }

        creationDate = laser.get("ImageCaputreDate");
        if (creationDate == null) {
            creationDate = laser.get("ImageCaptureDate");
        }

        index++;
        laser = getIniFileTable("Laser " + index + " Parameters");
    }
}

private void parseChannelParameters() {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseGUIChannels();
        parseIlluminations();
    }
}

private void parseGUIChannels() {
    int index = 1;
    IniTable guiChannel = getIniFileTable("GUI Channel " + index + " Parameters");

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
        guiChannel = getIniFileTable("GUI Channel " + index + " Parameters");
    }
}

private void parseIlluminations() {
    int index = 1;
    IniTable channel = getIniFileTable("Channel " + index + " Parameters");

    while (channel != null) {
        String illumination = channel.get("LightType");
        if (illumination != null) {
            illumination = illumination.toLowerCase();
            if (illumination.contains("fluorescence")) {
                illumination = "Epifluorescence";
            } else if (illumination.contains("transmitted")) {
                illumination = "Transmitted";
            } else {
                illumination = null;
            }
        }
        illuminations.add(illumination);

        index++;
        channel = getIniFileTable("Channel " + index + " Parameters");
    }
}

private IniTable getIniFileTable(String tableName) {
    return getIniFile(currentId).getTable(tableName);
}

private void parseMetadata(boolean mappedOIF, String path) {
    HashMap<String, String> iniMap = getIniFile(currentId).flattenIntoHashMap();
    metadata.putAll(iniMap);

    if (mappedOIF) {
        usedFiles = new ArrayList<>();
        usedFiles.add(isOIB ? currentId : path);
    }
}

private void initializePreviewSeries(String path) {
    if (!previewNames.isEmpty()) {
        List<String> validPreviews = new ArrayList<>();
        for (String preview : previewNames) {
            String sanitized = replaceExtension(preview, "pty", "tif");
            if (sanitized.endsWith(".tif")) {
                validPreviews.add(sanitized);
            }
        }
        previewNames = validPreviews;

        if (!previewNames.isEmpty()) {
            core.clear();
            core.add(new CoreMetadata());
            core.add(new CoreMetadata());
            populatePreviewMetadata(path);
        }
    }
}

private void populatePreviewMetadata(String path) {
    CoreMetadata ms1 = core.get(1);
    IFDList ifds = null;

    for (String previewName : previewNames) {
        try (RandomAccessInputStream preview = getFile(previewName)) {
            TiffParser tp = new TiffParser(preview);
            ifds = tp.getMainIFDs();
        } catch (IOException | FormatException e) {
            LOGGER.debug("Error parsing preview metadata", e);
        }

        if (ifds != null) {
            ms1.imageCount += ifds.size();
        }
    }

    if (ifds != null && !ifds.isEmpty()) {
        ms1.sizeX = (int) ifds.get(0).getImageWidth();
        ms1.sizeY = (int) ifds.get(0).getImageLength();
        ms1.sizeZ = 1;
        ms1.sizeT = 1;
        ms1.sizeC = ms1.imageCount;
        ms1.rgb = false;

        int bits = ifds.get(0).getBitsPerSample()[0];
        while ((bits % 8) != 0) bits++;
        bits /= 8;
        ms1.pixelType = FormatTools.pixelTypeFromBytes(bits, false, false);
        ms1.dimensionOrder = "XYCZT";
        ms1.indexed = false;
    }
}

private void parseTIFFFiles(String path, boolean mappedOIF, String oifName) throws FormatException {
    // Implementation for parsing TIFF files
}

private void calculateAxisSizes() {
    // Implementation for calculating axis sizes
}

private void initializeThumbnail(String path) {
    // Implementation for initializing thumbnail
}

private void initializeLookupTable() {
    // Implementation for initializing lookup table
}

private void initializeSeriesMetadata() {
    // Implementation for initializing series metadata
}

private void populateImageMetadata(MetadataStore store) {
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
}