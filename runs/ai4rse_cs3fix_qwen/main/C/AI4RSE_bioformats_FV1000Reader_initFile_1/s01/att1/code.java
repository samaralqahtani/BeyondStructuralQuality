protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeBasicProperties(id);
    processFileMapping(id);
    parseOIFMetadata();
    processPreviewImages();
    processImageDataFiles(id);
    calculateDimensions();
    setupThumbnailReader();
    initializeLookupTables();
    readIFDData();
    populateMetadataStore();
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
}

private void processFileMapping(String id) throws FormatException, IOException {
    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    
    if (isOIB) {
        mapOIBFiles();
    } else {
        if (!checkSuffix(id, OIF_SUFFIX)) {
            currentId = findOIFFile(id);
            initFile(currentId);
        }
    }
}

private void parseOIFMetadata() throws FormatException, IOException {
    // Initialize arrays
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
    
    IniList f = getIniFile(getCurrentOIFName());
    IniTable saveInfo = f.getTable("ProfileSaveInfo");
    
    if (saveInfo != null) {
        processSaveInfo(saveInfo);
    }
    
    processAxisParameters(f);
    processReferenceParameters(f);
    processLaserParameters(f);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processChannelParameters(f);
        processAdditionalMetadata(f);
    }
}

private String getCurrentOIFName() {
    return isOIB ? mapOIBFiles() : currentId;
}

private void processSaveInfo(IniTable saveInfo) {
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
        lutNames.add(getBasePath() + value);
    } else if (isPreviewName(value)) {
        processPreviewFile(value, key);
    }
}

private String getBasePath() {
    String oifPath = new Location(currentId).getAbsoluteFile().getAbsolutePath();
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void processPreviewFile(String value, String key) {
    try {
        RandomAccessInputStream s = getFile(getBasePath() + value.trim());
        if (s != null) {
            s.close();
            Integer previewIndex = getPreviewNameIndex(key);
            if (previewIndex != null) {
                // Handled elsewhere
            } else {
                previewNames.add(getBasePath() + value.trim());
            }
        }
    } catch (FormatException | IOException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

private void processAxisParameters(IniList f) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = f.getTable("Axis " + i + " Parameters Common");
        if (commonParams != null) {
            code[i] = commonParams.get("AxisCode");
            size[i] = commonParams.get("MaxSize");
            
            double end = DataTools.parseDouble(commonParams.get("EndPosition"));
            double start = DataTools.parseDouble(commonParams.get("StartPosition"));
            pixelSize[i] = end - start;
        }
    }
}

private void processReferenceParameters(IniTable f) {
    IniTable referenceParams = f.getTable("Reference Image Parameter");
    if (referenceParams != null) {
        imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
        pixelSizeX = referenceParams.get("WidthConvertValue");
        pixelSizeY = referenceParams.get("HeightConvertValue");
        String ripValidBitCounts = referenceParams.get("ValidBitCounts");
        if (ripValidBitCounts != null) {
            validBits = Integer.parseInt(ripValidBitCounts);
        }
    }
}

private void processLaserParameters(IniList f) {
    int index = 0;
    IniTable laser = f.getTable("Laser " + index + " Parameters");
    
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
        laser = f.getTable("Laser " + index + " Parameters");
    }
}

private void processChannelParameters(IniList f) {
    processGUIChannelParameters(f);
    processChannelIlluminationParameters(f);
}

private void processGUIChannelParameters(IniList f) {
    int index = 1;
    IniTable guiChannel = f.getTable("GUI Channel " + index + " Parameters");
    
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
        guiChannel = f.getTable("GUI Channel " + index + " Parameters");
    }
}

private void processChannelIlluminationParameters(IniList f) {
    int index = 1;
    IniTable channel = f.getTable("Channel " + index + " Parameters");
    
    while (channel != null) {
        String illumination = processIlluminationType(channel.get("LightType"));
        illuminations.add(illumination);
        index++;
        channel = f.getTable("Channel " + index + " Parameters");
    }
}

private String processIlluminationType(String illumination) {
    if (illumination != null) {
        illumination = illumination.toLowerCase();
        if (illumination.indexOf("fluorescence") != -1) {
            return "Epifluorescence";
        } else if (illumination.indexOf("transmitted") != -1) {
            return "Transmitted";
        }
    }
    return null;
}

private void processAdditionalMetadata(IniList f) {
    HashMap<String, String> iniMap = f.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

private void processPreviewImages() throws FormatException, IOException {
    if (previewNames.size() > 0) {
        filterPreviewNames();
        if (previewNames.size() > 0) {
            setupPreviewCoreMetadata();
        }
    }
}

private void filterPreviewNames() {
    final List<String> filtered = new ArrayList<>();
    for (String previewName : previewNames) {
        String ss = replaceExtension(previewName, "pty", "tif");
        if (ss.endsWith(".tif")) {
            filtered.add(ss);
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

private void processImageDataFiles(String id) throws FormatException, IOException {
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());
    
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, getBasePath());
    }
    
    processIndividualFiles();
}

private void processIndividualFiles() throws FormatException, IOException {
    String tiffPath = null;
    ms0.dimensionOrder = "XY";
    final Map<String, String> values = new HashMap<>();
    final List<String> baseKeys = new ArrayList<>();
    
    for (int i = 0, ii = 0; ii < getImageCount(); i++, ii++) {
        String file = filenames.get(i);
        while (file == null) file = filenames.get(++i);
        file = sanitizeFile(file, getBasePath());
        
        if (file.indexOf(File.separator) != -1) {
            tiffPath = file.substring(0, file.lastIndexOf(File.separator));
        } else {
            tiffPath = file;
        }
        
        processSingleFile(file, tiffPath, ii, values, baseKeys);
    }
}

private void processSingleFile(String file, String tiffPath, int index, 
                              Map<String, String> values, List<String> baseKeys) 
                              throws FormatException, IOException {
    Location ptyFile = new Location(file);
    if (!isOIB && !ptyFile.exists()) {
        handleMissingPtyFile(file, tiffPath, index);
    } else if (!isOIB) {
        file = ptyFile.getAbsolutePath();
    }
    
    IniList pty = getIniFile(file);
    processPtyFileData(pty, tiffPath, index, values, baseKeys);
}

private void handleMissingPtyFile(String file, String tiffPath, int index) {
    LOGGER.warn("Could not find .pty file ({}); guessing at the corresponding TIFF file.", file);
    String tiff = replaceExtension(file, "pty", "tif");
    Location tiffFile = new Location(tiff);
    if (tiffFile.exists()) {
        tiffs.add(index, tiffFile.getAbsolutePath());
    }
}

private void processPtyFileData(IniList pty, String tiffPath, int index,
                               Map<String, String> values, List<String> baseKeys) 
                               throws FormatException, IOException {
    IniTable fileInfo = pty.getTable("File Info");
    String fileName = sanitizeValue(fileInfo.get("DataName"));
    
    if (!isPreviewName(fileName)) {
        String processedFile = processFileName(fileName, tiffPath);
        tiffs.add(index, processedFile);
    }
    
    PlaneData plane = new PlaneData();
    processAxisData(pty, plane);
    planes.add(plane);
    
    IniTable acquisition = pty.getTable("Acquisition Parameters Common");
    if (acquisition != null) {
        processAcquisitionParameters(acquisition);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        collectMetadataValues(pty, index, values, baseKeys);
    }
}

private String processFileName(String fileName, String tiffPath) {
    while (fileName.indexOf("GST") != -1) {
        fileName = removeGST(fileName);
    }
    
    String fullPath;
    if (isOIB) {
        fullPath = tiffPath + File.separator + fileName;
    } else {
        fullPath = new Location(tiffPath, fileName).getAbsolutePath();
    }
    
    return replaceExtension(fullPath, "pty", "tif");
}

private void processAxisData(IniList pty, PlaneData plane) {
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = pty.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        
        boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
        processDimensionData(dim, axis, addAxis, plane);
    }
}

private void processDimensionData(int dim, IniTable axis, boolean addAxis, PlaneData plane) {
    switch (dim) {
        case 2:
            if (addAxis && getDimensionOrder().indexOf('C') == -1) {
                ms0.dimensionOrder += 'C';
            }
            break;
        case 3:
            if (addAxis && getDimensionOrder().indexOf('Z') == -1) {
                ms0.dimensionOrder += 'Z';
            }
            final Double zNumber = Double.valueOf(axis.get("AbsPositionValue"));
            plane.positionZ = new Length(zNumber, UNITS.REFERENCEFRAME);
            break;
        case 4:
            if (addAxis && getDimensionOrder().indexOf('T') == -1) {
                ms0.dimensionOrder += 'T';
            }
            // divide by 1000, as the position is in milliseconds and DeltaT is in seconds
            plane.deltaT = Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
            break;
        case 7:
            processXYPositions(axis, plane);
            break;
    }
}

private void processXYPositions(IniTable axis, PlaneData plane) {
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

private void processAcquisitionParameters(IniTable acquisition) {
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

private void calculateDimensions() {
    int realChannels = 0;
    
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        if (size[i] != null) {
            int ss = Integer.parseInt(size[i]);
            if (pixelSize[i] == null) pixelSize[i] = 1.0;
            updateDimensionSize(i, ss);
        }
    }
    
    normalizeDimensions();
    adjustForDiscrepancies();
    finalizeDimensionOrder();
    
    ms0.pixelType = FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void updateDimensionSize(int dimension, int size) {
    switch (code[dimension]) {
        case "X":
            ms0.sizeX = size;
            break;
        case "Y":
            if (size > 1) ms0.sizeY = size;
            break;
        case "Z":
            if (getSizeY() == 0) {
                ms0.sizeY = size;
            } else {
                ms0.sizeZ = size;
                // Z size stored in nm
                pixelSizeZ = Math.abs((pixelSize[dimension].doubleValue() / (getSizeZ() - 1)) / 1000);
            }
            break;
        case "T":
            if (getSizeY() == 0) {
                ms0.sizeY = size;
            } else {
                ms0.sizeT = size;
                pixelSizeT = Math.abs((pixelSize[dimension].doubleValue() / (getSizeT() - 1)) / 1000);
            }
            break;
        default:
            updateChannelDimension(size);
            break;
    }
}

private void updateChannelDimension(int size) {
    if (size > 0) {
        if (getSizeC() == 0) {
            ms0.sizeC = size;
        } else {
            ms0.sizeC *= size;
        }
    }
}

private void normalizeDimensions() {
    if (getSizeZ() == 0) ms0.sizeZ = 1;
    if (getSizeC() == 0) ms0.sizeC = 1;
    if (getSizeT() == 0) ms0.sizeT = 1;

    if (getImageCount() == getSizeC() && getSizeY() == 1) {
        ms0.imageCount *= getSizeZ() * getSizeT();
    } else if (getImageCount() == getSizeC()) {
        ms0.sizeZ = 1;
        ms0.sizeT = 1;
    }
}

private void adjustForDiscrepancies() {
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

private void finalizeDimensionOrder() {
    if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
        if (getDimensionOrder().indexOf('C') == -1) {
            ms0.dimensionOrder += 'C';
        }
    }

    if (getDimensionOrder().indexOf('Z') == -1) ms0.dimensionOrder += 'Z';
    if (getDimensionOrder().indexOf('C') == -1) ms0.dimensionOrder += 'C';
    if (getDimensionOrder().indexOf('T') == -1) ms0.dimensionOrder += 'T';
}

private void setupThumbnailReader() {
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

private void initializeLookupTables() {
    lut = new short[getSizeC()][3][65536];
    byte[] buffer = new byte[65536 * 4];
    int count = (int) Math.min(getSizeC(), lutNames.size());
    
    for (int c = 0; c < count; c++) {
        if (!readLookupTable(c, buffer)) {
            lut = null;
            break;
        }
    }
}

private boolean readLookupTable(int channel, byte[] buffer) {
    try {
        RandomAccessInputStream stream = getFile(lutNames.get(channel));
        stream.seek(stream.length() - 65536 * 4);
        stream.read(buffer);
        stream.close();
        
        for (int q = 0; q < buffer.length; q += 4) {
            lut[channel][0][q / 4] = (short) ((buffer[q + 2] & 0xff) * 257);
            lut[channel][1][q / 4] = (short) ((buffer[q + 1] & 0xff) * 257);
            lut[channel][2][q / 4] = (short) ((buffer[q] & 0xff) * 257);
        }
        return true;
    } catch (IOException | FormatException e) {
        LOGGER.debug("Could not read LUT", e);
        return false;
    }
}

private void readIFDData() throws FormatException, IOException {
    for (int i = 0; i < getSeriesCount(); i++) {
        CoreMetadata ms = core.get(i);
        ms.rgb = false;
        ms.littleEndian = true;
        ms.interleaved = false;
        ms.metadataComplete = true;
        ms.indexed = lut != null;
        ms.falseColor = true;
        
        int nFiles = i == 0 ? tiffs.size() : previewNames.size();
        readSeriesIFDs(i, nFiles);
    }
}

private void readSeriesIFDs(int seriesIndex, int fileCount) throws FormatException, IOException {
    for (int file = 0; file < fileCount; file++) {
        RandomAccessInputStream plane = getFile(
            seriesIndex == 0 ? tiffs.get(file) : previewNames.get(file));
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

private void populateMetadataStore() throws FormatException {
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
        populateMetadataStore(store, getBasePath());
    }
}