protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeBasicSettings(id);
    
    // Parse OIF/OIB file structure
    String oifName = setupFileStructure(id);
    String path = extractBasePath(oifName, id);
    
    // Parse configuration data
    IniList configFile = getIniFile(oifName);
    parseConfiguration(configFile, path);
    
    // Process preview images
    processPreviewImages();
    
    // Setup core metadata
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());
    
    // Process individual image files
    processImageData(configFile, path, ms0);
    
    // Setup thumbnail reader
    setupThumbnailReader(path);
    
    // Initialize lookup tables
    initializeLookupTables();
    
    // Finalize metadata
    finalizeMetadata(ms0);
    
    // Populate metadata store
    populateMetadataStore(makeFilterMetadata(), path);
}

private void initializeBasicSettings(String id) throws FormatException, IOException {
    parser.setCommentDelimiter(null);
    isOIB = checkSuffix(id, OIB_SUFFIX);
    
    if (isOIB) {
        initPOIService();
    }
    
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
}

private String setupFileStructure(String id) throws FormatException, IOException {
    String oifName;
    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    
    if (isOIB) {
        oifName = mapOIBFiles();
    } else {
        if (!checkSuffix(id, OIF_SUFFIX)) {
            currentId = findOIFFile(id);
            initFile(currentId);
        }
        oifName = currentId;
    }
    
    return validateOifFile(oifName, mappedOIF);
}

private String validateOifFile(String oifName, boolean mappedOIF) {
    try {
        RandomAccessInputStream s = getFile(oifName);
        s.close();
    } catch (IOException e) {
        oifName = oifName.replaceAll(".oif", ".OIF");
    }
    return oifName;
}

private String extractBasePath(String oifName, String id) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void parseConfiguration(IniList configFile, String path) throws FormatException, IOException {
    initializeParsingStructures();
    parseSaveInfo(configFile, path);
    parseAxisParameters(configFile);
    parseReferenceParameters(configFile);
    parseLaserParameters(configFile);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseChannelParameters(configFile);
        HashMap<String, String> iniMap = configFile.flattenIntoHashMap();
        metadata.putAll(iniMap);
    }
}

private void initializeParsingStructures() {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
    previewNames = new ArrayList<>();
    filenames = new HashMap<>();
    roiFilenames = new HashMap<>();
    lutNames = new ArrayList<>();
    ptyStart = null;
    ptyEnd = null;
    ptyPattern = null;
    thumbId = null;
}

private void parseSaveInfo(IniList configFile, String path) throws FormatException, IOException {
    IniTable saveInfo = configFile.getTable("ProfileSaveInfo");
    SortedMap<Integer, String> previewFileNames = new TreeMap<>();
    
    for (String key : saveInfo.keySet()) {
        String value = saveInfo.get(key).toString();
        value = sanitizeValue(value).trim();
        
        processSaveInfoEntry(key, value, path, previewFileNames);
    }
    
    previewNames.addAll(previewFileNames.values());
    
    if (filenames.isEmpty()) {
        addPtyFiles();
    }
}

private void processSaveInfoEntry(String key, String value, String path, 
                                 SortedMap<Integer, String> previewFileNames) throws FormatException, IOException {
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
    } else if (key.indexOf("Thumb") != -1) {
        if (thumbId == null) thumbId = value.trim();
    } else if (key.startsWith("LutFileName")) {
        lutNames.add(path + value);
    } else if (isPreviewName(value)) {
        handlePreviewFile(key, value, path, previewFileNames);
    }
}

private void handlePreviewFile(String key, String value, String path, 
                              SortedMap<Integer, String> previewFileNames) {
    try {
        RandomAccessInputStream s = getFile(path + value.trim());
        if (s != null) {
            s.close();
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

private void parseAxisParameters(IniList configFile) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = configFile.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");
        
        double end = DataTools.parseDouble(commonParams.get("EndPosition"));
        double start = DataTools.parseDouble(commonParams.get("StartPosition"));
        pixelSize[i] = end - start;
    }
}

private void parseReferenceParameters(IniList configFile) {
    IniTable referenceParams = configFile.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void parseLaserParameters(IniList configFile) {
    int index = 0;
    IniTable laser = configFile.getTable("Laser " + index + " Parameters");
    
    while (laser != null) {
        boolean laserEnabled = laser.get("Laser Enable").equals("1");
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

private void parseChannelParameters(IniList configFile) {
    parseGuiChannelParameters(configFile);
    parseLightTypeParameters(configFile);
}

private void parseGuiChannelParameters(IniList configFile) {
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

private void parseLightTypeParameters(IniList configFile) {
    int index = 1;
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

private void processPreviewImages() throws FormatException, IOException {
    LOGGER.info("Initializing helper readers");
    
    if (previewNames.isEmpty()) {
        return;
    }
    
    filterPreviewNames();
    
    if (previewNames.isEmpty()) {
        return;
    }
    
    setupPreviewCoreMetadata();
}

private void filterPreviewNames() {
    final List<String> filtered = new ArrayList<>();
    for (String previewName : previewNames) {
        String name = replaceExtension(previewName, "pty", "tif");
        if (name.endsWith(".tif")) {
            filtered.add(name);
        }
    }
    previewNames = filtered;
}

private void setupPreviewCoreMetadata() throws FormatException, IOException {
    core.clear();
    core.add(new CoreMetadata());
    core.add(new CoreMetadata());
    
    CoreMetadata ms1 = core.get(1);
    IFDList ifds = null;
    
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

private void processImageData(IniList configFile, String path, CoreMetadata ms0) 
        throws FormatException, IOException {
    LOGGER.info("Reading additional metadata");
    
    ms0.dimensionOrder = "XY";
    String tiffPath = null;
    
    final Map<String, String> values = new HashMap<>();
    final List<String> baseKeys = new ArrayList<>();
    
    processIndividualImages(configFile, path, ms0, tiffPath, values, baseKeys);
    consolidateMetadataValues(values, baseKeys);
    
    if (tiffs.size() != getImageCount()) {
        ms0.imageCount = tiffs.size();
    }
    
    buildUsedFilesList(tiffPath);
}

private void processIndividualImages(IniList configFile, String path, CoreMetadata ms0, 
                                    String tiffPath, Map<String, String> values, 
                                    List<String> baseKeys) throws FormatException, IOException {
    for (int i = 0, ii = 0; ii < getImageCount(); i++, ii++) {
        String file = filenames.get(i);
        while (file == null) {
            file = filenames.get(++i);
        }
        file = sanitizeFile(file, path);
        
        tiffPath = extractTiffPath(file, tiffPath);
        file = resolveFilePath(file, tiffPath);
        
        IniList pty = getIniFile(file);
        processPtyFile(pty, file, tiffPath, path, ii, ms0, values, baseKeys);
    }
}

private String extractTiffPath(String file, String tiffPath) {
    if (file.indexOf(File.separator) != -1) {
        return file.substring(0, file.lastIndexOf(File.separator));
    }
    return file;
}

private String resolveFilePath(String file, String tiffPath) throws FormatException {
    Location ptyFile = new Location(file);
    if (!isOIB && !ptyFile.exists()) {
        return handleMissingPtyFile(file, tiffPath);
    } else if (!isOIB) {
        return ptyFile.getAbsolutePath();
    }
    return file;
}

private String handleMissingPtyFile(String file, String tiffPath) {
    LOGGER.warn("Could not find .pty file ({}); guessing at the corresponding TIFF file.", file);
    String tiff = replaceExtension(file, "pty", "tif");
    Location tiffFile = new Location(tiff);
    
    if (tiffFile.exists()) {
        tiffs.add(tiffs.size(), tiffFile.getAbsolutePath());
        return file;
    }
    
    return file;
}

private void processPtyFile(IniList pty, String file, String tiffPath, String path, 
                           int imageIndex, CoreMetadata ms0, Map<String, String> values, 
                           List<String> baseKeys) throws FormatException {
    IniTable fileInfo = pty.getTable("File Info");
    file = sanitizeValue(fileInfo.get("DataName"));
    
    if (!isPreviewName(file)) {
        file = processFileName(file, tiffPath, path);
        file = replaceExtension(file, "pty", "tif");
        tiffs.add(imageIndex, file);
    }
    
    PlaneData plane = processPlaneData(pty, ms0);
    planes.add(plane);
    
    processAcquisitionParameters(pty, ms0);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        collectMetadataValues(pty, imageIndex, values, baseKeys);
    }
}

private String processFileName(String file, String tiffPath, String path) {
    while (file.indexOf("GST") != -1) {
        file = removeGST(file);
    }
    
    if (isOIB) {
        return tiffPath + File.separator + file;
    }
    
    return new Location(tiffPath, file).getAbsolutePath();
}

private PlaneData processPlaneData(IniList pty, CoreMetadata ms0) {
    PlaneData plane = new PlaneData();
    
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = pty.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        
        boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
        updateDimensionOrder(dim, addAxis, ms0, axis, plane);
    }
    
    ms0.bitsPerPixel = validBits;
    return plane;
}

private void updateDimensionOrder(int dim, boolean addAxis, CoreMetadata ms0, 
                                 IniTable axis, PlaneData plane) {
    switch (dim) {
        case 2: // Channel
            if (addAxis && ms0.dimensionOrder.indexOf('C') == -1) {
                ms0.dimensionOrder += 'C';
            }
            break;
        case 3: // Z-axis
            if (addAxis && ms0.dimensionOrder.indexOf('Z') == -1) {
                ms0.dimensionOrder += 'Z';
            }
            try {
                final Double number = Double.valueOf(axis.get("AbsPositionValue"));
                plane.positionZ = new Length(number, UNITS.REFERENCEFRAME);
            } catch (NumberFormatException e) {
                // Ignore invalid numbers
            }
            break;
        case 4: // Time
            if (addAxis && ms0.dimensionOrder.indexOf('T') == -1) {
                ms0.dimensionOrder += 'T';
            }
            // Divide by 1000, as the position is in milliseconds and DeltaT is in seconds
            plane.deltaT = Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
            break;
        case 7: // Position
            processPositionData(axis, plane);
            break;
    }
}

private void processPositionData(IniTable axis, PlaneData plane) {
    try {
        String xPos = axis.get("AbsPositionValueX");
        if (xPos != null) {
            final Double number = Double.valueOf(xPos);
            plane.positionX = new Length(number, UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException e) {
        // Ignore invalid numbers
    }
    
    try {
        String yPos = axis.get("AbsPositionValueY");
        if (yPos != null) {
            final Double number = Double.valueOf(yPos);
            plane.positionY = new Length(number, UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException e) {
        // Ignore invalid numbers
    }
}

private void processAcquisitionParameters(IniList pty, CoreMetadata ms0) {
    IniTable acquisition = pty.getTable("Acquisition Parameters Common");
    if (acquisition != null) {
        magnification = acquisition.get("Magnification");
        lensNA = acquisition.get("ObjectiveLens NAValue");
        objectiveName = acquisition.get("ObjectiveLens Name");
        workingDistance = acquisition.get("ObjectiveLens WDValue");
        pinholeSize = acquisition.get("PinholeDiameter");
        
        String validBitCounts = acquisition.get("ValidBitCounts");
        if (validBitCounts != null) {
            ms0.bitsPerPixel = Integer.parseInt(validBitCounts);
        }
    }
}

private void collectMetadataValues(IniList pty, int imageIndex, 
                                  Map<String, String> values, List<String> baseKeys) {
    for (IniTable table : pty) {
        for (String key : table.keySet()) {
            values.put("Image " + imageIndex + " : " + key, table.get(key));
            if (!baseKeys.contains(key)) {
                baseKeys.add(key);
            }
        }
    }
}

private void consolidateMetadataValues(Map<String, String> values, List<String> baseKeys) {
    for (String key : baseKeys) {
        if (key.equals("DataName") || key.indexOf("FileName") >= 0) {
            break;
        }
        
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

private void buildUsedFilesList(String tiffPath) throws FormatException {
    usedFiles = new ArrayList<>();
    
    if (tiffPath != null) {
        usedFiles.add(isOIB ? currentId : currentId); // Assuming currentId holds the main file
        
        if (!isOIB) {
            Location dir = new Location(tiffPath);
            boolean mappedOIF = false; // This would need to be passed in or computed
            
            if (!mappedOIF && !dir.exists()) {
                throw new FormatException("Required directory " + tiffPath + " was not found.");
            }
            
            String[] list = mappedOIF ? 
                Location.getIdMap().keySet().toArray(new String[0]) : dir.list(true);
                
            for (String item : list) {
                if (mappedOIF) {
                    usedFiles.add(item);
                } else {
                    String p = new Location(tiffPath, item).getAbsolutePath();
                    String check = p.toLowerCase();
                    if (isValidFileType(check)) {
                        usedFiles.add(p);
                    }
                }
            }
        }
    }
}

private boolean isValidFileType(String fileName) {
    return fileName.endsWith(".tif") || fileName.endsWith(".pty") || 
           fileName.endsWith(".roi") || fileName.endsWith(".lut") || 
           fileName.endsWith(".bmp");
}

private void setupThumbnailReader(String path) throws FormatException {
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, path);
    }
}

private void initializeLookupTables() throws FormatException, IOException {
    if (thumbId != null) {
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
}

private void finalizeMetadata(CoreMetadata ms0) {
    LOGGER.info("Populating metadata");
    
    calculateAxisSize(ms0);
    
    ms0.pixelType = FormatTools.pixelTypeFromBytes(imageDepth, false, false);
    
    // Initialize lookup table
    initializeLookupTableData();
    
    // Setup IFD lists
    setupIfdLists();
    
    // Format creation date
    if (creationDate != null) {
        creationDate = creationDate.replaceAll("'", "");
        creationDate = DateTools.formatDate(creationDate, DATE_FORMAT);
    }
    
    // Set image names and dates
    MetadataStore store = makeFilterMetadata();
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageName("Series " + (i + 1), i);
        if (creationDate != null) {
            store.setImageAcquisitionDate(new Timestamp(creationDate), i);
        }
    }
}

private void calculateAxisSize(CoreMetadata ms0) {
    int realChannels = 0;
    
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        int ss = Integer.parseInt(size[i]);
        if (pixelSize[i] == null) pixelSize[i] = 1.0;
        
        if (code[i].equals("X")) {
            ms0.sizeX = ss;
        } else if (code[i].equals("Y") && ss > 1) {
            ms0.sizeY = ss;
        } else if (code[i].equals("Z")) {
            if (getSizeY() == 0) {
                ms0.sizeY = ss;
            } else {
                ms0.sizeZ = ss;
                // Z size stored in nm
                pixelSizeZ = Math.abs((pixelSize[i].doubleValue() / (getSizeZ() - 1)) / 1000);
            }
        } else if (code[i].equals("T")) {
            if (getSizeY() == 0) {
                ms0.sizeY = ss;
            } else {
                ms0.sizeT = ss;
                pixelSizeT = Math.abs((pixelSize[i].doubleValue() / (getSizeT() - 1)) / 1000);
            }
        } else if (ss > 0) {
            if (getSizeC() == 0) {
                ms0.sizeC = ss;
            } else {
                ms0.sizeC *= ss;
            }
            if (code[i].equals("C")) {
                realChannels = ss;
            }
        }
    }
    
    // Set defaults for missing dimensions
    if (getSizeZ() == 0) ms0.sizeZ = 1;
    if (getSizeC() == 0) ms0.sizeC = 1;
    if (getSizeT() == 0) ms0.sizeT = 1;
    
    // Adjust image counts
    adjustImageCounts(ms0, realChannels);
    
    // Ensure dimension order is complete
    ensureCompleteDimensionOrder(ms0);
}

private void adjustImageCounts(CoreMetadata ms0, int realChannels) {
    if (getImageCount() == getSizeC() && getSizeY() == 1) {
        ms0.imageCount *= getSizeZ() * getSizeT();
    } else if (getImageCount() == getSizeC()) {
        ms0.sizeZ = 1;
        ms0.sizeT = 1;
    }
    
    if (getSizeZ() * getSizeT() * getSizeC() != getImageCount()) {
        int diff = (getSizeZ() * getSizeC() * getSizeT()) - getImageCount();
        if (diff == previewNames.size() || diff < 0) {
            diff /= getSizeC();
            if (getSizeT() > 1 && getSizeZ() == 1) {
                ms0.sizeT -= diff;
            } else if (getSizeZ() > 1 && getSizeT() == 1) {
                ms0.sizeZ -= diff;
            }
        } else {
            ms0.imageCount += diff;
        }
    }
}

private void ensureCompleteDimensionOrder(CoreMetadata ms0) {
    if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
        if (ms0.dimensionOrder.indexOf('C') == -1) ms0.dimensionOrder += 'C';
    }
    
    if (ms0.dimensionOrder.indexOf('Z') == -1) ms0.dimensionOrder += 'Z';
    if (ms0.dimensionOrder.indexOf('C') == -1) ms0.dimensionOrder += 'C';
    if (ms0.dimensionOrder.indexOf('T') == -1) ms0.dimensionOrder += 'T';
}

private void initializeLookupTableData() {
    lut = new short[getSizeC()][3][65536];
    byte[] buffer = new byte[65536 * 4];
    int count = (int) Math.min(getSizeC(), lutNames.size());
    
    for (int c = 0; c < count; c++) {
        Exception exc = null;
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
            exc = e;
        }
        
        if (exc != null) {
            LOGGER.debug("Could not read LUT", exc);
            lut = null;
            break;
        }
    }
}

private void setupIfdLists() {
    ifds = new ArrayList<>();
    
    for (int i = 0; i < getSeriesCount(); i++) {
        CoreMetadata ms = core.get(i);
        ms.rgb = false;
        ms.littleEndian = true;
        ms.interleaved = false;
        ms.metadataComplete = true;
        ms.indexed = lut != null;
        ms.falseColor = true;
        
        int nFiles = i == 0 ? tiffs.size() : previewNames.size();
        for (int file = 0; file < nFiles; file++) {
            RandomAccessInputStream plane = getFile(i == 0 ? tiffs.get(file) : previewNames.get(file));
            if (plane == null) {
                ifds.add(null);
                continue;
            }
            
            try {
                TiffParser tp = new TiffParser(plane);
                IFDList ifd = tp.getMainIFDs();
                ifds.add(ifd);
            } finally {
                try {
                    plane.close();
                } catch (IOException e) {
                    // Ignore close errors
                }
            }
        }
    }
}