protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    parser.setCommentDelimiter(null);

    isOIB = checkSuffix(id, OIB_SUFFIX);
    if (isOIB) {
        initPOIService();
    }

    boolean mappedOIF = determineMappedOIF(id);
    initializeCollections();

    String oifName = resolveOIFName(id, isOIB);
    String oifPath = resolveOIFPath(oifName, mappedOIF);
    String path = resolveBasePath(oifPath, isOIB);

    handleOIFFile(oifName);

    parseOIFFile(oifName, path, mappedOIF);
    initializeMetadata(path, mappedOIF);

    LOGGER.info("Initializing helper readers");
    handlePreviewSeries();

    LOGGER.info("Reading additional metadata");
    processINIFileData(path, mappedOIF);

    LOGGER.info("Populating metadata");
    calculateAxisSizes();
    setupThumbnailFileMapping();
    initializeLookupTable();
    populateMetadataStore();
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

private String resolveOIFName(String id, boolean isOIB) throws FormatException, IOException {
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

private String resolveBasePath(String oifPath, boolean isOIB) {
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void handleOIFFile(String oifName) throws IOException {
    try (RandomAccessInputStream s = getFile(oifName)) {
        // File exists, no further action needed
    } catch (IOException e) {
        oifName = oifName.replaceAll(".oif", ".OIF");
    }
}

private void parseOIFFile(String oifName, String path, boolean mappedOIF) throws FormatException, IOException {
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
    String[] saveKeys = saveInfo.keySet().toArray(new String[0]);
    SortedMap<Integer, String> previewFileNames = new TreeMap<>();

    for (String key : saveKeys) {
        String value = sanitizeValue(saveInfo.get(key).toString()).trim();
        handleSaveKey(key, value, path, previewFileNames);
    }

    previewNames.addAll(previewFileNames.values());
    if (filenames.isEmpty()) {
        addPtyFiles();
    }
}

private void handleSaveKey(String key, String value, String path, SortedMap<Integer, String> previewFileNames) {
    try {
        if (key.startsWith("IniFileName") && !key.contains("Thumb") && !isPreviewName(value)) {
            filenames.put(Integer.parseInt(key.substring(11)), value);
        } else if (key.startsWith("RoiFileName") && !key.contains("Thumb") && !isPreviewName(value)) {
            roiFilenames.put(Integer.parseInt(key.substring(11)), value);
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
            handlePreviewFile(key, value, path, previewFileNames);
        }
    } catch (NumberFormatException e) {
        LOGGER.debug("Error parsing save key: " + key, e);
    }
}

private void handlePreviewFile(String key, String value, String path, SortedMap<Integer, String> previewFileNames) {
    try (RandomAccessInputStream s = getFile(path + value.trim())) {
        if (s != null) {
            Integer previewIndex = getPreviewNameIndex(key);
            if (previewIndex != null) {
                previewFileNames.put(previewIndex, path + value.trim());
            } else {
                previewNames.add(path + value.trim());
            }
        }
    } catch (FormatException | IOException e) {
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
        boolean laserEnabled = "1".equals(laser.get("Laser Enable"));
        if (laserEnabled) {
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
        parseGUIChannels(iniFile);
        parseLightChannels(iniFile);
    }
}

private void parseGUIChannels(IniList iniFile) {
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

private void parseLightChannels(IniList iniFile) {
    int index = 1;
    IniTable channel = iniFile.getTable("Channel " + index + " Parameters");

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
        channel = iniFile.getTable("Channel " + index + " Parameters");
    }
}

private void parseAdditionalMetadata(IniList iniFile) {
    HashMap<String, String> iniMap = iniFile.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

private void handlePreviewSeries() {
    if (!previewNames.isEmpty()) {
        processPreviewSeries();
    }
}

private void processPreviewSeries() {
    final List<String> validPreviews = new ArrayList<>();
    for (String preview : previewNames) {
        String ss = replaceExtension(preview, "pty", "tif");
        if (ss.endsWith(".tif")) {
            validPreviews.add(ss);
        }
    }
    previewNames = validPreviews;

    if (!previewNames.isEmpty()) {
        initializePreviewMetadata();
    }
}

private void initializePreviewMetadata() {
    core.clear();
    core.add(new CoreMetadata());
    core.add(new CoreMetadata());

    IFDList ifds = null;
    CoreMetadata ms1 = core.get(1);

    for (String previewName : previewNames) {
        try (RandomAccessInputStream preview = getFile(previewName)) {
            TiffParser tp = new TiffParser(preview);
            ifds = tp.getMainIFDs();
        } catch (IOException | FormatException e) {
            LOGGER.debug("Error reading preview file: " + previewName, e);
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

private void processINIFileData(String path, boolean mappedOIF) {
    // Implementation for processing INI file data and populating TIFFs and planes
    // This method should encapsulate the logic for reading INI files, handling TIFFs,
    // and populating the planes list.
}

private void calculateAxisSizes() {
    // Implementation for calculating axis sizes and updating metadata
    // This method should encapsulate the logic for determining the sizes of X, Y, Z, C, and T axes.
}

private void setupThumbnailFileMapping() {
    // Implementation for setting up thumbnail file mapping
    // This method should encapsulate the logic for handling thumbnail files.
}

private void initializeLookupTable() {
    // Implementation for initializing the lookup table (LUT)
    // This method should encapsulate the logic for reading LUT files and populating the LUT array.
}

private void populateMetadataStore() {
    MetadataStore store = makeFilterMetadata();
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
        populateMetadataStore(store, resolveBasePath(currentId, isOIB));
    }
}