protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeBasicProperties(id);
    setupFileStructure(id);
    
    // Parse OIF configuration
    IniList configFile = getIniFile(getConfigFileName());
    parseConfiguration(configFile);
    
    // Process preview images
    processPreviewImages(configFile);
    
    // Read image dimensions and metadata
    readImageDimensions(configFile);
    
    // Setup core metadata
    setupCoreMetadata();
    
    // Process thumbnail data
    processThumbnail();
    
    // Initialize lookup tables
    initializeLookupTables();
    
    // Populate metadata store
    populateMetadataStore(makeFilterMetadata(), getFileBasePath());
}

private void initializeBasicProperties(String id) throws FormatException, IOException {
    parser.setCommentDelimiter(null);
    isOIB = checkSuffix(id, OIB_SUFFIX);
    
    if (isOIB) {
        initPOIService();
    }
    
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
    previewNames = new ArrayList<>();
    filenames = new HashMap<>();
    roiFilenames = new HashMap<>();
    lutNames = new ArrayList<>();
}

private String getConfigFileName() throws FormatException, IOException {
    if (isOIB) {
        return mapOIBFiles();
    } else {
        // Make sure we have the OIF file, not a TIFF
        if (!checkSuffix(currentId, OIF_SUFFIX)) {
            currentId = findOIFFile(currentId);
            initFile(currentId);
        }
        return currentId;
    }
}

private String getFileBasePath() throws FormatException {
    String oifName = currentId;
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    boolean mappedOIF = !isOIB && !new File(oifName).getAbsoluteFile().exists();
    
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    
    return isOIB ? "" : 
           oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void parseConfiguration(IniList configFile) throws FormatException {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
    
    IniTable saveInfo = configFile.getTable("ProfileSaveInfo");
    parseSaveInfo(saveInfo, configFile);
    
    // Parse dimension parameters
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = configFile.getTable("Axis " + i + " Parameters Common");
        if (commonParams != null) {
            code[i] = commonParams.get("AxisCode");
            size[i] = commonParams.get("MaxSize");
            
            double end = DataTools.parseDouble(commonParams.get("EndPosition"));
            double start = DataTools.parseDouble(commonParams.get("StartPosition"));
            pixelSize[i] = end - start;
        }
    }
    
    // Parse reference parameters
    parseReferenceParameters(configFile.getTable("Reference Image Parameter"));
    
    // Parse laser information
    parseLaserInformation(configFile);
    
    // Parse channel information if metadata level allows
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseChannelInformation(configFile);
        HashMap<String, String> iniMap = configFile.flattenIntoHashMap();
        metadata.putAll(iniMap);
    }
}

private void parseSaveInfo(IniTable saveInfo, IniList configFile) {
    if (saveInfo == null) return;
    
    String path = getFileBasePath();
    
    for (String key : saveInfo.keySet()) {
        String value = sanitizeValue(saveInfo.get(key)).trim();
        
        if (key.startsWith("IniFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
            filenames.put(Integer.parseInt(key.substring(11)), value);
        } else if (key.startsWith("RoiFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
            try {
                roiFilenames.put(Integer.parseInt(key.substring(11)), value);
            } catch (NumberFormatException e) {
                // Ignore invalid numbers
            }
        } else if (key.equals("PtyFileNameS")) {
            ptyStart = value;
        } else if (key.equals("PtyFileNameE")) {
            ptyEnd = value;
        } else if (key.equals("PtyFileNameT2")) {
            ptyPattern = value;
        } else if (key.indexOf("Thumb") != -1 && thumbId == null) {
            thumbId = value.trim();
        } else if (key.startsWith("LutFileName")) {
            lutNames.add(path + value);
        } else if (isPreviewName(value)) {
            handlePreviewFile(key, value, path);
        }
    }
    
    if (filenames.isEmpty()) {
        addPtyFiles();
    }
}

private void handlePreviewFile(String key, String value, String path) {
    try {
        RandomAccessInputStream s = getFile(path + value.trim());
        if (s != null) {
            s.close();
            Integer previewIndex = getPreviewNameIndex(key);
            if (previewIndex != null) {
                // Preview file names will be sorted later
            } else {
                previewNames.add(path + value.trim());
            }
        }
    } catch (FormatException | IOException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

private void parseReferenceParameters(IniTable referenceParams) {
    if (referenceParams == null) return;
    
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void parseLaserInformation(IniList configFile) {
    int index = 0;
    IniTable laser = configFile.getTable("Laser " + index + " Parameters");
    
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
        laser = configFile.getTable("Laser " + index + " Parameters");
    }
}

private void parseChannelInformation(IniList configFile) {
    // Parse GUI channels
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
    
    // Parse illumination types
    index = 1;
    IniTable channel = configFile.getTable("Channel " + index + " Parameters");
    
    while (channel != null) {
        String illumination = channel.get("LightType");
        if (illumination != null) {
            illumination = illumination.toLowerCase();
            if (illumination.indexOf("fluorescence") != -1) {
                illumination = "Epifluorescence";
            } else if (illumination.indexOf("transmitted") != -1) {
                illumination = "Transmitted";
            } else {
                illumination = null;
            }
        }
        illuminations.add(illumination);
        index++;
        channel = configFile.getTable("Channel " + index + " Parameters");
    }
}

private void processPreviewImages(IniList configFile) throws FormatException, IOException {
    if (previewNames.isEmpty()) return;
    
    // Filter and process preview names
    final List<String> filteredPreviews = new ArrayList<>();
    for (String previewName : previewNames) {
        String processedName = replaceExtension(previewName, "pty", "tif");
        if (processedName.endsWith(".tif")) {
            filteredPreviews.add(processedName);
        }
    }
    previewNames = filteredPreviews;
    
    if (previewNames.isEmpty()) return;
    
    // Setup core metadata for previews
    core.clear();
    core.add(new CoreMetadata()); // Main series
    core.add(new CoreMetadata()); // Preview series
    
    CoreMetadata previewMetadata = core.get(1);
    IFDList ifds = null;
    
    for (String previewName : previewNames) {
        try (RandomAccessInputStream previewStream = getFile(previewName)) {
            TiffParser tp = new TiffParser(previewStream);
            ifds = tp.getMainIFDs();
        }
        previewMetadata.imageCount += ifds.size();
    }
    
    if (ifds != null && !ifds.isEmpty()) {
        previewMetadata.sizeX = (int) ifds.get(0).getImageWidth();
        previewMetadata.sizeY = (int) ifds.get(0).getImageLength();
        previewMetadata.sizeZ = 1;
        previewMetadata.sizeT = 1;
        previewMetadata.sizeC = previewMetadata.imageCount;
        previewMetadata.rgb = false;
        
        int bits = ifds.get(0).getBitsPerSample()[0];
        while ((bits % 8) != 0) bits++;
        bits /= 8;
        previewMetadata.pixelType = FormatTools.pixelTypeFromBytes(bits, false, false);
        previewMetadata.dimensionOrder = "XYCZT";
        previewMetadata.indexed = false;
    }
}

private void readImageDimensions(IniList configFile) throws FormatException, IOException {
    CoreMetadata mainMetadata = core.get(0);
    mainMetadata.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());
    
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, getFileBasePath());
    }
    
    // Process each image file
    processImageData(configFile);
}

private void processImageData(IniList configFile) throws FormatException, IOException {
    String tiffPath = null;
    mainMetadata.dimensionOrder = "XY";
    
    final Map<String, String> values = new HashMap<>();
    final List<String> baseKeys = new ArrayList<>();
    
    for (int i = 0, ii = 0; ii < getImageCount(); i++, ii++) {
        String file = filenames.get(i);
        while (file == null) file = filenames.get(++i);
        file = sanitizeFile(file, getFileBasePath());
        
        if (file.indexOf(File.separator) != -1) {
            tiffPath = file.substring(0, file.lastIndexOf(File.separator));
        } else {
            tiffPath = file;
        }
        
        Location ptyFile = new Location(file);
        if (!isOIB && !ptyFile.exists()) {
            handleMissingPtyFile(file, ptyFile, tiffPath, ii);
            continue;
        } else if (!isOIB) {
            file = ptyFile.getAbsolutePath();
        }
        
        IniList pty = getIniFile(file);
        processPtyFile(pty, ii, values, baseKeys);
    }
    
    // Process collected metadata values
    processMetadataValues(values, baseKeys);
    
    if (tiffs.size() != getImageCount()) {
        mainMetadata.imageCount = tiffs.size();
    }
    
    usedFiles = new ArrayList<>();
    if (tiffPath != null) {
        collectUsedFiles(tiffPath);
    }
}

private void handleMissingPtyFile(String file, Location ptyFile, String tiffPath, int index) 
        throws FormatException {
    LOGGER.warn("Could not find .pty file ({}); guessing at the corresponding TIFF file.", file);
    String tiff = replaceExtension(file, "pty", "tif");
    Location tiffFile = new Location(tiff);
    
    if (tiffFile.exists()) {
        tiffs.add(index, tiffFile.getAbsolutePath());
    } else {
        // Handle missing directory case
        if (!tiffFile.getParentFile().exists()) {
            String realOIFName = new Location(currentId).getName();
            String basePath = tiffFile.getParentFile().getParent();
            // Implementation would continue here...
        }
    }
}

private void processPtyFile(IniList pty, int imageIndex, Map<String, String> values, 
                           List<String> baseKeys) throws FormatException {
    IniTable fileInfo = pty.getTable("File Info");
    String fileName = sanitizeValue(fileInfo.get("DataName"));
    
    if (!isPreviewName(fileName)) {
        while (fileName.indexOf("GST") != -1) {
            fileName = removeGST(fileName);
        }
        
        String fullPath;
        if (isOIB) {
            fullPath = tiffPath + File.separator + fileName;
        } else {
            fullPath = new Location(tiffPath, fileName).getAbsolutePath();
        }
        
        fullPath = replaceExtension(fullPath, "pty", "tif");
        tiffs.add(imageIndex, fullPath);
    }
    
    // Process plane data
    PlaneData plane = new PlaneData();
    processPlaneData(pty, plane);
    planes.add(plane);
    
    // Process acquisition parameters
    processAcquisitionParameters(pty);
    
    // Collect metadata if needed
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        collectImageMetadata(pty, imageIndex, values, baseKeys);
    }
}

private void processPlaneData(IniList pty, PlaneData plane) {
    // Implementation for processing plane-specific data
}

private void processAcquisitionParameters(IniList pty) {
    IniTable acquisition = pty.getTable("Acquisition Parameters Common");
    if (acquisition != null) {
        magnification = acquisition.get("Magnification");
        lensNA = acquisition.get("ObjectiveLens NAValue");
        objectiveName = acquisition.get("ObjectiveLens Name");
        workingDistance = acquisition.get("ObjectiveLens WDValue");
        pinholeSize = acquisition.get("PinholeDiameter");
        
        String validBitCounts = acquisition.get("ValidBitCounts");
        if (validBitCounts != null) {
            core.get(0).bitsPerPixel = Integer.parseInt(validBitCounts);
        }
    }
}

private void collectImageMetadata(IniList pty, int imageIndex, Map<String, String> values,
                                  List<String> baseKeys) {
    for (IniTable table : pty) {
        for (String key : table.keySet()) {
            values.put("Image " + imageIndex + " : " + key, table.get(key));
            if (!baseKeys.contains(key)) {
                baseKeys.add(key);
            }
        }
    }
}

private void processMetadataValues(Map<String, String> values, List<String> baseKeys) {
    for (String key : baseKeys) {
        if (key.equals("DataName") || key.indexOf("FileName") >= 0) break;
        
        boolean equal = true;
        String first = values.get("Image 0 : " + key);
        
        for (int i = 1; i < getImageCount(); i++) {
            if (!first.equals(values.get("Image " + i + " : " + key))) {
                equal = false;
                break;
            }
        }
        
        if (equal) {
            addGlobalMeta(key, first);
        } else {
            for (int i = 0; i < getImageCount(); i++) {
                String k = "Image " + i + " : " + key;
                addGlobalMeta(k, values.get(k));
            }
        }
    }
}

private void collectUsedFiles(String tiffPath) throws FormatException {
    usedFiles.add(isOIB ? currentId : getConfigFileName());
    
    if (!isOIB) {
        Location dir = new Location(tiffPath);
        if (!dir.exists()) {
            throw new FormatException("Required directory " + tiffPath + " was not found.");
        }
        
        String[] list = dir.list(true);
        for (String item : list) {
            String path = new Location(tiffPath, item).getAbsolutePath();
            String check = path.toLowerCase();
            
            if (check.endsWith(".tif") || check.endsWith(".pty") || 
                check.endsWith(".roi") || check.endsWith(".lut") || 
                check.endsWith(".bmp")) {
                usedFiles.add(path);
            }
        }
    }
}

private void setupCoreMetadata() {
    CoreMetadata ms0 = core.get(0);
    
    // Calculate axis sizes
    int realChannels = 0;
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        if (size[i] == null) continue;
        
        int ss = Integer.parseInt(size[i]);
        if (pixelSize[i] == null) pixelSize[i] = 1.0;
        
        if ("X".equals(code[i])) {
            ms0.sizeX = ss;
        } else if ("Y".equals(code[i]) && ss > 1) {
            ms0.sizeY = ss;
        } else if ("Z".equals(code[i])) {
            if (ms0.sizeY == 0) {
                ms0.sizeY = ss;
            } else {
                ms0.sizeZ = ss;
                pixelSizeZ = Math.abs((pixelSize[i].doubleValue() / (ms0.sizeZ - 1)) / 1000);
            }
        } else if ("T".equals(code[i])) {
            if (ms0.sizeY == 0) {
                ms0.sizeY = ss;
            } else {
                ms0.sizeT = ss;
                pixelSizeT = Math.abs((pixelSize[i].doubleValue() / (ms0.sizeT - 1)) / 1000);
            }
        } else if (ss > 0) {
            if (ms0.sizeC == 0) {
                ms0.sizeC = ss;
            } else {
                ms0.sizeC *= ss;
            }
            if ("C".equals(code[i])) {
                realChannels = ss;
            }
        }
    }
    
    // Set default values for unset dimensions
    if (ms0.sizeZ == 0) ms0.sizeZ = 1;
    if (ms0.sizeC == 0) ms0.sizeC = 1;
    if (ms0.sizeT == 0) ms0.sizeT = 1;
    
    // Adjust image count and dimensions as needed
    adjustImageDimensions(ms0);
    
    ms0.pixelType = FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void adjustImageDimensions(CoreMetadata ms0) {
    if (ms0.imageCount == ms0.sizeC && ms0.sizeY == 1) {
        ms0.imageCount *= ms0.sizeZ * ms0.sizeT;
    } else if (ms0.imageCount == ms0.sizeC) {
        ms0.sizeZ = 1;
        ms0.sizeT = 1;
    }
    
    if (ms0.sizeZ * ms0.sizeT * ms0.sizeC != ms0.imageCount) {
        int diff = (ms0.sizeZ * ms0.sizeC * ms0.sizeT) - ms0.imageCount;
        if (diff == previewNames.size() || diff < 0) {
            diff /= ms0.sizeC;
            if (ms0.sizeT > 1 && ms0.sizeZ == 1) {
                ms0.sizeT -= diff;
            } else if (ms0.sizeZ > 1 && ms0.sizeT == 1) {
                ms0.sizeZ -= diff;
            }
        } else {
            ms0.imageCount += diff;
        }
    }
    
    // Ensure dimension order includes all necessary components
    ensureDimensionOrder(ms0);
}

private void ensureDimensionOrder(CoreMetadata ms0) {
    if (ms0.sizeC > 1 && ms0.sizeZ == 1 && ms0.sizeT == 1) {
        if (ms0.dimensionOrder.indexOf('C') == -1) {
            ms0.dimensionOrder += 'C';
        }
    }
    
    if (ms0.dimensionOrder.indexOf('Z') == -1) ms0.dimensionOrder += 'Z';
    if (ms0.dimensionOrder.indexOf('C') == -1) ms0.dimensionOrder += 'C';
    if (ms0.dimensionOrder.indexOf('T') == -1) ms0.dimensionOrder += 'T';
}

private void processThumbnail() {
    if (thumbId == null) return;
    
    try {
        RandomAccessInputStream thumb = getFile(thumbId);
        byte[] b = new byte[(int) thumb.length()];
        thumb.read(b);
        thumb.close();
        
        Location.mapFile("thumbnail.bmp", new ByteArrayHandle(b));
        thumbReader.setId("thumbnail.bmp");
        
        for (int i = 0; i < getSeriesCount(); i++) {
            core.get(i).thumbSizeX = thumbReader.getSizeX();
            core.get(i).thumbSizeY = thumbReader.getSizeY();
        }
        
        thumbReader.close();
        Location.mapFile("thumbnail.bmp", null);
    } catch (IOException | FormatException e) {
        LOGGER.debug("Could not read thumbnail", e);
    }
}

private void initializeLookupTables() {
    if (lutNames.isEmpty()) return;
    
    lut = new short[getSizeC()][3][65536];
    byte[] buffer = new byte[65536 * 4];
    int count = (int) Math.min(getSizeC(), lutNames.size());
    
    for (int c = 0; c < count; c++) {
        try {
            RandomAccessInputStream stream = getFile(lutNames.get(c));
            stream.seek(stream.length() - 65536 * 4);
            stream.read(buffer);
            stream.close();
            
            for (int q = 0; q < buffer.length; q += 4) {
                lut[c][0][q / 4] = (short) ((buffer[q + 2] & 0xff) * 257);
                lut[c][1][q / 4] = (short) ((buffer[q + 1] & 0xff) * 257);
                lut[c][2][q / 4] = (short) ((buffer[q] & 0xff) * 257);
            }
        } catch (IOException | FormatException e) {
            LOGGER.debug("Could not read LUT", e);
            lut = null;
            break;
        }
    }
}