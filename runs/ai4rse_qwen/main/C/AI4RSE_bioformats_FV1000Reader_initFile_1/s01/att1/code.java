protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeBasicProperties(id);
    setupFileStructure(id);
    
    // Parse OIF configuration and extract metadata
    IniList configFile = getIniFile(getConfigFileName());
    extractFileReferences(configFile);
    
    // Process dimensional parameters and image properties
    processAxisParameters(configFile);
    processLaserParameters(configFile);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processChannelParameters(configFile);
        processAdditionalMetadata(configFile);
    }
    
    // Handle preview images and thumbnails
    processPreviewImages();
    processThumbnail();
    
    // Build list of TIFF files and extract plane data
    buildTiffFileList();
    
    // Calculate final dimensions and validate consistency
    calculateDimensions();
    
    // Initialize lookup tables
    initializeLookupTables();
    
    // Setup IFD lists for image reading
    initializeIfdLists();
    
    // Populate metadata store
    populateMetadataStore(makeFilterMetadata(), getFileBasePath());
}

private void initializeBasicProperties(String id) {
    parser.setCommentDelimiter(null);
    isOIB = checkSuffix(id, OIB_SUFFIX);
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
}

private void setupFileStructure(String id) throws FormatException, IOException {
    if (isOIB) {
        initPOIService();
    }
}

private String getConfigFileName() throws FormatException, IOException {
    if (isOIB) {
        return mapOIBFiles();
    } else {
        // Make sure we have the OIF file, not a TIFF
        if (!checkSuffix(id, OIF_SUFFIX)) {
            currentId = findOIFFile(id);
            initFile(currentId);
        }
        return currentId;
    }
}

private void extractFileReferences(IniList configFile) {
    filenames = new HashMap<>();
    roiFilenames = new HashMap<>();
    lutNames = new ArrayList<>();
    previewNames = new ArrayList<>();
    
    IniTable saveInfo = configFile.getTable("ProfileSaveInfo");
    for (String key : saveInfo.keySet()) {
        String value = saveInfo.get(key).toString();
        value = sanitizeValue(value).trim();
        
        processSaveInfoKey(key, value);
    }
}

private void processSaveInfoKey(String key, String value) {
    if (key.startsWith("IniFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
        filenames.put(Integer.parseInt(key.substring(11)), value);
    } else if (key.startsWith("RoiFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
        try {
            roiFilenames.put(Integer.parseInt(key.substring(11)), value);
        } catch (NumberFormatException e) { }
    } else if (key.equals("PtyFileNameS")) {
        ptyStart = value;
    } else if (key.equals("PtyFileNameE")) {
        ptyEnd = value;
    } else if (key.equals("PtyFileNameT2")) {
        ptyPattern = value;
    } else if (key.indexOf("Thumb") != -1) {
        if (thumbId == null) thumbId = value.trim();
    } else if (key.startsWith("LutFileName")) {
        lutNames.add(getFileBasePath() + value);
    } else if (isPreviewName(value)) {
        processPreviewFile(value, key);
    }
}

private void processPreviewFile(String fileName, String key) {
    try {
        RandomAccessInputStream stream = getFile(getFileBasePath() + fileName.trim());
        if (stream != null) {
            stream.close();
            Integer previewIndex = getPreviewNameIndex(key);
            if (previewIndex != null) {
                // Add to sorted map for ordering
            } else {
                previewNames.add(getFileBasePath() + fileName.trim());
            }
        }
    } catch (FormatException | IOException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

private String getFileBasePath() {
    String oifName = getConfigFileName();
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void processAxisParameters(IniList configFile) {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
    
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = configFile.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");
        
        double end = DataTools.parseDouble(commonParams.get("EndPosition"));
        double start = DataTools.parseDouble(commonParams.get("StartPosition"));
        pixelSize[i] = end - start;
    }
    
    IniTable referenceParams = configFile.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void processLaserParameters(IniList configFile) {
    int index = 0;
    IniTable laser = configFile.getTable("Laser " + index + " Parameters");
    boolean laserEnabled = true;
    
    while (laser != null) {
        laserEnabled = laser.get("Laser Enable").equals("1");
        if (laserEnabled) {
            wavelengths.add(DataTools.parseDouble(laser.get("LaserWavelength")));
        }
        
        creationDate = laser.get("ImageCaputreDate");
        if (creationDate == null) {
            creationDate = laser.get("ImageCaptureDate");
        }
        
        index++;
        laser = configFile.getTable("Laser " + index + " Parameters");
    }
}

private void processChannelParameters(IniList configFile) {
    processGuiChannels(configFile);
    processChannelIlluminations(configFile);
    
    HashMap<String, String> iniMap = configFile.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

private void processGuiChannels(IniList configFile) {
    int index = 1;
    IniTable guiChannel = configFile.getTable("GUI Channel " + index + " Parameters");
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
        guiChannel = configFile.getTable("GUI Channel " + index + " Parameters");
    }
}

private void processChannelIlluminations(IniList configFile) {
    int index = 1;
    IniTable channel = configFile.getTable("Channel " + index + " Parameters");
    while (channel != null) {
        String illumination = channel.get("LightType");
        if (illumination != null) illumination = illumination.toLowerCase();
        if (illumination == null) {
            // Ignored
        } else if (illumination.indexOf("fluorescence") != -1) {
            illumination = "Epifluorescence";
        } else if (illumination.indexOf("transmitted") != -1) {
            illumination = "Transmitted";
        } else {
            illumination = null;
        }
        illuminations.add(illumination);
        index++;
        channel = configFile.getTable("Channel " + index + " Parameters");
    }
}

private void processAdditionalMetadata(IniList configFile) {
    // Stub for processing additional metadata
}

private void processPreviewImages() throws FormatException, IOException {
    if (previewNames.size() > 0) {
        final List<String> v = new ArrayList<>();
        for (String previewName : previewNames) {
            String ss = previewName;
            ss = replaceExtension(ss, "pty", "tif");
            if (ss.endsWith(".tif")) v.add(ss);
        }
        previewNames = v;
        
        if (previewNames.size() > 0) {
            setupPreviewCoreMetadata();
        }
    }
}

private void setupPreviewCoreMetadata() throws IOException {
    core.clear();
    core.add(new CoreMetadata());
    core.add(new CoreMetadata());
    IFDList ifds = null;
    CoreMetadata ms1 = core.get(1);
    
    for (String previewName : previewNames) {
        try (RandomAccessInputStream preview = getFile(previewName)) {
            TiffParser tp = new TiffParser(preview);
            ifds = tp.getMainIFDs();
        }
        ms1.imageCount += ifds.size();
    }
    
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

private void processThumbnail() throws FormatException {
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());
    
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, getFileBasePath());
    }
}

private void buildTiffFileList() throws FormatException, IOException {
    // Implementation for building TIFF file list
}

private void calculateDimensions() {
    // Implementation for calculating final dimensions
}

private void initializeLookupTables() throws IOException, FormatException {
    // Implementation for initializing lookup tables
}

private void initializeIfdLists() throws IOException, FormatException {
    // Implementation for initializing IFD lists
}