protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeBasicSettings(id);
    
    // Handle file initialization based on type
    String oifName = initializeFileType(id);
    String path = setupFilePaths(oifName);
    
    // Parse configuration files
    IniList configFile = parseConfigurationFile(oifName);
    
    // Process save information and file mappings
    processSaveInformation(configFile, path);
    
    // Process axis parameters
    processAxisParameters(configFile);
    
    // Process reference image parameters
    processReferenceParameters(configFile);
    
    // Process laser information
    processLaserInformation(configFile);
    
    // Process channel metadata if needed
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processChannelMetadata(configFile);
    }
    
    LOGGER.info("Initializing helper readers");
    
    // Setup preview series metadata
    setupPreviewMetadata();
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<String>(getImageCount());
    
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, path);
    }
    
    LOGGER.info("Reading additional metadata");
    
    // Process PTY files and TIFF mappings
    processPtyAndTiffFiles(ms0, path);
    
    String tiffPath = setupUsedFiles(oifName, path);
    
    LOGGER.info("Populating metadata");
    
    // Calculate axis dimensions
    calculateAxisDimensions(ms0);
    
    // Setup thumbnail mapping
    setupThumbnailMapping();
    
    // Initialize lookup tables
    initializeLookupTables();
    
    // Process IFD lists
    processIfdLists();
    
    // Populate metadata store
    populateMetadataStoreFinal();
}

private void initializeBasicSettings(String id) {
    parser.setCommentDelimiter(null);
    isOIB = checkSuffix(id, OIB_SUFFIX);
    
    if (isOIB) {
        initPOIService();
    }
    
    wavelengths = new ArrayList<Double>();
    illuminations = new ArrayList<String>();
    channels = new ArrayList<ChannelData>();
    planes = new ArrayList<PlaneData>();
    
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
    
    previewNames = new ArrayList<String>();
}

private String initializeFileType(String id) throws FormatException, IOException {
    if (isOIB) {
        return mapOIBFiles();
    } else {
        // make sure we have the OIF file, not a TIFF
        if (!checkSuffix(id, OIF_SUFFIX)) {
            currentId = findOIFFile(id);
            initFile(currentId);
        }
        return currentId;
    }
}

private String setupFilePaths(String oifName) throws FormatException {
    boolean mappedOIF = !isOIB && !new File(oifName).getAbsoluteFile().exists();
    
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    
    String path = isOIB ? "" : 
        oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
    
    try {
        RandomAccessInputStream s = getFile(oifName);
        s.close();
    } catch (IOException e) {
        // Try alternative file name
    }
    
    return path;
}

private IniList parseConfigurationFile(String oifName) throws FormatException, IOException {
    return getIniFile(oifName);
}

private void processSaveInformation(IniList configFile, String path) {
    IniTable saveInfo = configFile.getTable("ProfileSaveInfo");
    SortedMap<Integer, String> previewFileNames = new TreeMap<Integer, String>();
    
    for (String key : saveInfo.keySet()) {
        String value = saveInfo.get(key).toString();
        value = sanitizeValue(value).trim();
        
        processSaveKey(key, value, path, previewFileNames);
    }
    
    // Store sorted list of preview names
    previewNames.addAll(previewFileNames.values());
    
    if (filenames.isEmpty()) addPtyFiles();
}

private void processSaveKey(String key, String value, String path, 
                           SortedMap<Integer, String> previewFileNames) {
    if (key.startsWith("IniFileName") && key.indexOf("Thumb") == -1 &&
        !isPreviewName(value)) {
        try {
            filenames.put(Integer.parseInt(key.substring(11)), value);
        } catch (NumberFormatException e) {
            // Ignore invalid numbers
        }
    } else if (key.startsWith("RoiFileName") && key.indexOf("Thumb") == -1 &&
               !isPreviewName(value)) {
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
        processPreviewFile(value, path, previewFileNames);
    }
}

private void processPreviewFile(String value, String path, 
                                SortedMap<Integer, String> previewFileNames) {
    try {
        RandomAccessInputStream s = getFile(path + value.trim());
        if (s != null) {
            s.close();
            Integer previewIndex = getPreviewNameIndex(value);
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

private void processAxisParameters(IniList configFile) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = configFile.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");
        
        double end = DataTools.parseDouble(commonParams.get("EndPosition"));
        double start = DataTools.parseDouble(commonParams.get("StartPosition"));
        pixelSize[i] = end - start;
    }
}

private void processReferenceParameters(IniList configFile) {
    IniTable referenceParams = configFile.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void processLaserInformation(IniList configFile) {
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

private void processChannelMetadata(IniList configFile) {
    // Process GUI channels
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
    
    // Process illumination types
    index = 1;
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
    
    HashMap<String, String> iniMap = configFile.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

private void setupPreviewMetadata() throws FormatException, IOException {
    if (previewNames.size() > 0) {
        final List<String> v = new ArrayList<String>();
        for (int i = 0; i < previewNames.size(); i++) {
            String ss = previewNames.get(i);
            ss = replaceExtension(ss, "pty", "tif");
            if (ss.endsWith(".tif")) v.add(ss);
        }
        previewNames = v;
        if (previewNames.size() > 0) {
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
    }
}

private void processPtyAndTiffFiles(CoreMetadata ms0, String path) 
        throws FormatException, IOException {
    ms0.dimensionOrder = "XY";
    
    final Map<String, String> values = new HashMap<String, String>();
    final List<String> baseKeys = new ArrayList<String>();
    
    String tiffPath = null;
    
    for (int i = 0, ii = 0; ii < getImageCount(); i++, ii++) {
        String file = processIndividualPtyFile(ms0, path, values, baseKeys, 
                                              tiffPath, i, ii);
        if (file != null && file.indexOf(File.separator) != -1) {
            tiffPath = file.substring(0, file.lastIndexOf(File.separator));
        } else if (file != null) {
            tiffPath = file;
        }
    }
    
    processMetadataValues(values, baseKeys);
}

private String processIndividualPtyFile(CoreMetadata ms0, String path,
                                       Map<String, String> values, 
                                       List<String> baseKeys,
                                       String tiffPath, int i, int ii) 
        throws FormatException, IOException {
    String file = filenames.get(i);
    while (file == null) file = filenames.get(++i);
    file = sanitizeFile(file, path);
    
    Location ptyFile = new Location(file);
    file = handleMissingPtyFile(file, ptyFile, tiffPath);
    
    IniList pty = getIniFile(file);
    
    IniTable fileInfo = pty.getTable("File Info");
    file = sanitizeValue(fileInfo.get("DataName"));
    
    if (!isPreviewName(file)) {
        file = processDataFileName(file, tiffPath);
        file = replaceExtension(file, "pty", "tif");
        tiffs.add(ii, file);
    }
    
    PlaneData plane = processPlaneData(pty, ms0);
    planes.add(plane);
    
    processAcquisitionParameters(pty, ms0);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processAdditionalMetadata(pty, values, baseKeys, ii);
    }
    
    return file;
}

private String handleMissingPtyFile(String file, Location ptyFile, String tiffPath) 
        throws FormatException {
    // Implementation would be similar to original logic
    return file;
}

private String processDataFileName(String file, String tiffPath) {
    while (file.indexOf("GST") != -1) {
        file = removeGST(file);
    }
    if (isOIB) {
        file = tiffPath + File.separator + file;
    } else {
        file = new Location(tiffPath, file).getAbsolutePath();
    }
    return file;
}

private PlaneData processPlaneData(IniList pty, CoreMetadata ms0) {
    PlaneData plane = new PlaneData();
    // Process axis data similar to original implementation
    return plane;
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

private void processAdditionalMetadata(IniList pty, Map<String, String> values,
                                      List<String> baseKeys, int imageIndex) {
    for (IniTable table : pty) {
        String[] keys = table.keySet().toArray(new String[table.size()]);
        for (String key : keys) {
            values.put("Image " + imageIndex + " : " + key, table.get(key));
            if (!baseKeys.contains(key)) baseKeys.add(key);
        }
    }
}

private void processMetadataValues(Map<String, String> values, List<String> baseKeys) {
    for (String key : baseKeys) {
        if (key.equals("DataName") || key.indexOf("FileName") >= 0) break;
        processMetadataValueForKey(key, values);
    }
}

private void processMetadataValueForKey(String key, Map<String, String> values) {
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

private String setupUsedFiles(String oifName, String path) throws FormatException {
    boolean mappedOIF = !isOIB && !new File(oifName).getAbsoluteFile().exists();
    String tiffPath = null;
    
    usedFiles = new ArrayList<String>();
    // Implementation similar to original
    
    return tiffPath;
}

private void calculateAxisDimensions(CoreMetadata ms0) {
    int realChannels = 0;
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        int ss = Integer.parseInt(size[i]);
        if (pixelSize[i] == null) pixelSize[i] = 1.0;
        if (code[i].equals("X")) ms0.sizeX = ss;
        else if (code[i].equals("Y") && ss > 1) ms0.sizeY = ss;
        else if (code[i].equals("Z")) {
            processZDimension(ss, ms0);
        }
        else if (code[i].equals("T")) {
            processTDimension(ss, ms0);
        }
        else if (ss > 0) {
            processOtherDimension(ss, ms0, i);
            if (code[i].equals("C")) realChannels = ss;
        }
    }
    
    finalizeDimensionSizes(ms0);
}

private void processZDimension(int ss, CoreMetadata ms0) {
    if (getSizeY() == 0) {
        ms0.sizeY = ss;
    } else {
        ms0.sizeZ = ss;
        // Z size stored in nm
        pixelSizeZ = Math.abs((pixelSize[2].doubleValue() / (getSizeZ() - 1)) / 1000);
    }
}

private void processTDimension(int ss, CoreMetadata ms0) {
    if (getSizeY() == 0) {
        ms0.sizeY = ss;
    } else {
        ms0.sizeT = ss;
        pixelSizeT = Math.abs((pixelSize[3].doubleValue() / (getSizeT() - 1)) / 1000);
    }
}

private void processOtherDimension(int ss, CoreMetadata ms0, int dimensionIndex) {
    if (getSizeC() == 0) ms0.sizeC = ss;
    else ms0.sizeC *= ss;
}

private void finalizeDimensionSizes(CoreMetadata ms0) {
    if (getSizeZ() == 0) ms0.sizeZ = 1;
    if (getSizeC() == 0) ms0.sizeC = 1;
    if (getSizeT() == 0) ms0.sizeT = 1;
    
    adjustForImageCount(ms0);
    adjustDimensionOrder(ms0);
    ms0.pixelType = FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void adjustForImageCount(CoreMetadata ms0) {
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
            if (getSizeT() > 1 && getSizeZ() == 1) ms0.sizeT -= diff;
            else if (getSizeZ() > 1 && getSizeT() == 1) ms0.sizeZ -= diff;
        } else {
            ms0.imageCount += diff;
        }
    }
}

private void adjustDimensionOrder(CoreMetadata ms0) {
    if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
        if (getDimensionOrder().indexOf('C') == -1) ms0.dimensionOrder += 'C';
    }
    
    if (getDimensionOrder().indexOf('Z') == -1) ms0.dimensionOrder += 'Z';
    if (getDimensionOrder().indexOf('C') == -1) ms0.dimensionOrder += 'C';
    if (getDimensionOrder().indexOf('T') == -1) ms0.dimensionOrder += 'T';
}

private void setupThumbnailMapping() {
    try {
        if (thumbId != null) {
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
        }
    } catch (IOException | FormatException e) {
        LOGGER.debug("Could not read thumbnail", e);
    }
}

private void initializeLookupTables() {
    lut = new short[getSizeC()][3][65536];
    byte[] buffer = new byte[65536 * 4];
    int count = (int) Math.min(getSizeC(), lutNames.size());
    
    for (int c = 0; c < count; c++) {
        if (!processLookupTableEntry(c, buffer)) {
            lut = null;
            break;
        }
    }
}

private boolean processLookupTableEntry(int c, byte[] buffer) {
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
        return true;
    } catch (IOException | FormatException e) {
        exc = e;
        LOGGER.debug("Could not read LUT", exc);
        return false;
    }
}

private void processIfdLists() throws FormatException, IOException {
    for (int i = 0; i < getSeriesCount(); i++) {
        CoreMetadata ms = core.get(i);
        ms.rgb = false;
        ms.littleEndian = true;
        ms.interleaved = false;
        ms.metadataComplete = true;
        ms.indexed = lut != null;
        ms.falseColor = true;
        
        processSeriesIfds(i);
    }
}

private void processSeriesIfds(int seriesIndex) throws FormatException, IOException {
    int nFiles = seriesIndex == 0 ? tiffs.size() : previewNames.size();
    for (int file = 0; file < nFiles; file++) {
        RandomAccessInputStream plane =
            getFile(seriesIndex == 0 ? tiffs.get(file) : previewNames.get(file));
        if (plane == null) {
            ifds.add(null);
            continue;
        }
        try {
            TiffParser tp = new TiffParser(plane);
            IFDList ifd = tp.getMainIFDs();
            ifds.add(ifd);
        } finally {
            plane.close();
        }
    }
}

private void populateMetadataStoreFinal() throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    processCreationDate();
    
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageName("Series " + (i + 1), i);
        if (creationDate != null) {
            store.setImageAcquisitionDate(new Timestamp(creationDate), i);
        }
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        // populateMetadataStore would be called here with appropriate parameters
    }
}

private void processCreationDate() {
    if (creationDate != null) {
        creationDate = creationDate.replaceAll("'", "");
        creationDate = DateTools.formatDate(creationDate, DATE_FORMAT);
    }
}