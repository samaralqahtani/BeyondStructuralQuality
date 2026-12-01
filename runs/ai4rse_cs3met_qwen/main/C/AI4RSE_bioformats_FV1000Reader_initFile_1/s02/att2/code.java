protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeReaderState();
    processMainMetadata(id);
    processPreviewImages();
    setupCoreMetadata();
    processTiffFiles();
    setupThumbnailsAndLUTs();
    populateMetadataStore(makeFilterMetadata());
}

private void initializeReaderState() {
    parser.setCommentDelimiter(null);
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
    previewNames = new ArrayList<>();
    filenames = new HashMap<>();
    roiFilenames = new HashMap<>();
    lutNames = new ArrayList<>();
}

private void processMainMetadata(String id) throws FormatException, IOException {
    isOIB = checkSuffix(id, OIB_SUFFIX);
    if (isOIB) {
        initPOIService();
    }
    
    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    String oifName = locateOifFile(id);
    String basePath = extractBasePath(oifName, mappedOIF);
    
    verifyOifFile(oifName);
    initializeMetadataArrays();
    parseIniMetadata(oifName, basePath);
}

private String locateOifFile(String id) throws FormatException, IOException {
    if (isOIB) {
        return mapOIBFiles();
    } else {
        if (!checkSuffix(id, OIF_SUFFIX)) {
            currentId = findOIFFile(id);
            initFile(currentId); // Recursive call - consider refactoring
        }
        return currentId;
    }
}

private String extractBasePath(String oifName, boolean mappedOIF) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void verifyOifFile(String oifName) {
    try {
        RandomAccessInputStream s = getFile(oifName);
        s.close();
    } catch (IOException e) {
        // File may have different case
    }
}

private void initializeMetadataArrays() {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
}

private void parseIniMetadata(String oifName, String basePath) throws FormatException, IOException {
    IniList iniList = getIniFile(oifName);
    IniTable saveInfo = iniList.getTable("ProfileSaveInfo");
    SortedMap<Integer, String> previewFileNames = new TreeMap<>();
    
    processSaveInfo(iniList, saveInfo, basePath, previewFileNames);
    processAxisParameters(iniList);
    processReferenceParameters(iniList);
    processLaserParameters(iniList);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processChannelMetadata(iniList);
        HashMap<String, String> iniMap = iniList.flattenIntoHashMap();
        metadata.putAll(iniMap);
    }
    
    previewNames.addAll(previewFileNames.values());
    if (filenames.isEmpty()) addPtyFiles();
}

private void processSaveInfo(IniList iniList, IniTable saveInfo, String basePath, 
                           SortedMap<Integer, String> previewFileNames) throws FormatException, IOException {
    for (String key : saveInfo.keySet()) {
        String value = sanitizeValue(saveInfo.get(key)).trim();
        processSaveInfoEntry(key, value, basePath, previewFileNames, iniList);
    }
}

private void processSaveInfoEntry(String key, String value, String basePath, 
                                SortedMap<Integer, String> previewFileNames, IniList iniList) 
                                throws FormatException, IOException {
    if (key.startsWith("IniFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
        filenames.put(Integer.parseInt(key.substring(11)), value);
    } else if (key.startsWith("RoiFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
        try {
            roiFilenames.put(Integer.parseInt(key.substring(11)), value);
        } catch (NumberFormatException e) {
            // Ignore invalid indices
        }
    } else if ("PtyFileNameS".equals(key)) {
        ptyStart = value;
    } else if ("PtyFileNameE".equals(key)) {
        ptyEnd = value;
    } else if ("PtyFileNameT2".equals(key)) {
        ptyPattern = value;
    } else if (key.indexOf("Thumb") != -1 && thumbId == null) {
        thumbId = value.trim();
    } else if (key.startsWith("LutFileName")) {
        lutNames.add(basePath + value);
    } else if (isPreviewName(value)) {
        processPreviewFileEntry(key, value, basePath, previewFileNames);
    }
}

private void processPreviewFileEntry(String key, String value, String basePath, 
                                   SortedMap<Integer, String> previewFileNames) {
    try {
        RandomAccessInputStream s = getFile(basePath + value.trim());
        if (s != null) {
            s.close();
            Integer previewIndex = getPreviewNameIndex(key);
            if (previewIndex != null) {
                previewFileNames.put(previewIndex, basePath + value.trim());
            } else {
                previewNames.add(basePath + value.trim());
            }
        }
    } catch (FormatException | IOException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

private void processAxisParameters(IniList iniList) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = iniList.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");
        pixelSize[i] = DataTools.parseDouble(commonParams.get("EndPosition")) - 
                      DataTools.parseDouble(commonParams.get("StartPosition"));
    }
}

private void processReferenceParameters(IniList iniList) {
    IniTable referenceParams = iniList.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String validBitCounts = referenceParams.get("ValidBitCounts");
    if (validBitCounts != null) {
        validBits = Integer.parseInt(validBitCounts);
    }
}

private void processLaserParameters(IniList iniList) {
    int index = 0;
    IniTable laser = iniList.getTable("Laser " + index + " Parameters");
    while (laser != null) {
        if ("1".equals(laser.get("Laser Enable"))) {
            wavelengths.add(DataTools.parseDouble(laser.get("LaserWavelength")));
        }
        
        creationDate = laser.get("ImageCaputreDate");
        if (creationDate == null) {
            creationDate = laser.get("ImageCaptureDate");
        }
        
        index++;
        laser = iniList.getTable("Laser " + index + " Parameters");
    }
}

private void processChannelMetadata(IniList iniList) {
    processGuiChannels(iniList);
    processLightChannels(iniList);
}

private void processGuiChannels(IniList iniList) {
    int index = 1;
    IniTable guiChannel = iniList.getTable("GUI Channel " + index + " Parameters");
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
        guiChannel = iniList.getTable("GUI Channel " + index + " Parameters");
    }
}

private void processLightChannels(IniList iniList) {
    int index = 1;
    IniTable channel = iniList.getTable("Channel " + index + " Parameters");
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
        channel = iniList.getTable("Channel " + index + " Parameters");
    }
}

private void processPreviewImages() throws FormatException, IOException {
    if (previewNames.isEmpty()) return;
    
    filterPreviewNames();
    if (previewNames.isEmpty()) return;
    
    setupPreviewCoreMetadata();
}

private void filterPreviewNames() {
    List<String> filtered = new ArrayList<>();
    for (String name : previewNames) {
        String converted = replaceExtension(name, "pty", "tif");
        if (converted.endsWith(".tif")) {
            filtered.add(converted);
        }
    }
    previewNames = filtered;
}

private void setupPreviewCoreMetadata() throws FormatException, IOException {
    core.clear();
    core.add(new CoreMetadata());
    core.add(new CoreMetadata());
    
    IFDList ifds = null;
    CoreMetadata previewMeta = core.get(1);
    
    for (String previewName : previewNames) {
        try (RandomAccessInputStream previewStream = getFile(previewName)) {
            TiffParser tp = new TiffParser(previewStream);
            ifds = tp.getMainIFDs();
        }
        previewMeta.imageCount += ifds.size();
    }
    
    if (ifds != null && !ifds.isEmpty()) {
        previewMeta.sizeX = (int) ifds.get(0).getImageWidth();
        previewMeta.sizeY = (int) ifds.get(0).getImageLength();
        previewMeta.sizeZ = 1;
        previewMeta.sizeT = 1;
        previewMeta.sizeC = previewMeta.imageCount;
        previewMeta.rgb = false;
        int bits = ifds.get(0).getBitsPerSample()[0];
        while ((bits % 8) != 0) bits++;
        bits /= 8;
        previewMeta.pixelType = FormatTools.pixelTypeFromBytes(bits, false, false);
        previewMeta.dimensionOrder = "XYCZT";
        previewMeta.indexed = false;
    }
}

private void setupCoreMetadata() {
    CoreMetadata mainMeta = core.get(0);
    mainMeta.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());
    thumbReader = new BMPReader();
    
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, extractBasePath(currentId, false));
    }
}

private void processTiffFiles() throws FormatException, IOException {
    CoreMetadata mainMeta = core.get(0);
    mainMeta.dimensionOrder = "XY";
    
    Map<String, String> metadataValues = new HashMap<>();
    List<String> baseKeys = new ArrayList<>();
    String tiffPath = null;
    
    for (int i = 0, imageIndex = 0; imageIndex < getImageCount(); i++, imageIndex++) {
        String file = filenames.get(i);
        while (file == null) file = filenames.get(++i);
        file = sanitizeFile(file, extractBasePath(currentId, false));
        
        if (file.indexOf(File.separator) != -1) {
            tiffPath = file.substring(0, file.lastIndexOf(File.separator));
        } else {
            tiffPath = file;
        }
        
        processSingleTiffFile(file, tiffPath, imageIndex, mainMeta, metadataValues, baseKeys);
    }
    
    consolidateMetadata(metadataValues, baseKeys);
    
    if (tiffs.size() != getImageCount()) {
        mainMeta.imageCount = tiffs.size();
    }
    
    buildUsedFilesList(tiffPath);
}

private void processSingleTiffFile(String file, String tiffPath, int imageIndex, 
                                 CoreMetadata mainMeta, Map<String, String> metadataValues, 
                                 List<String> baseKeys) throws FormatException, IOException {
    Location ptyFile = new Location(file);
    if (!isOIB && !ptyFile.exists()) {
        handleMissingPtyFile(file, tiffPath, imageIndex);
    } else if (!isOIB) {
        file = ptyFile.getAbsolutePath();
    }
    
    IniList ptyIni = getIniFile(file);
    IniTable fileInfo = ptyIni.getTable("File Info");
    file = sanitizeValue(fileInfo.get("DataName"));
    
    if (!isPreviewName(file)) {
        resolveActualTiffPath(file, tiffPath);
    }
    
    PlaneData plane = new PlaneData();
    processPlaneDimensions(ptyIni, plane, mainMeta);
    planes.add(plane);
    
    IniTable acquisition = ptyIni.getTable("Acquisition Parameters Common");
    if (acquisition != null) {
        updateAcquisitionMetadata(acquisition, mainMeta);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        collectImageMetadata(ptyIni, imageIndex, metadataValues, baseKeys);
    }
}

private void handleMissingPtyFile(String file, String tiffPath, int imageIndex) {
    LOGGER.warn("Could not find .pty file ({}); guessing at the corresponding TIFF file.", file);
    String tiffGuess = replaceExtension(file, "pty", "tif");
    Location tiffLocation = new Location(tiffGuess);
    if (tiffLocation.exists()) {
        tiffs.add(imageIndex, tiffLocation.getAbsolutePath());
    }
}

private void resolveActualTiffPath(String file, String tiffPath) {
    while (file.indexOf("GST") != -1) {
        file = removeGST(file);
    }
    if (isOIB) {
        file = tiffPath + File.separator + file;
    } else {
        file = new Location(tiffPath, file).getAbsolutePath();
    }
    file = replaceExtension(file, "pty", "tif");
    tiffs.add(tiffs.size(), file);
}

private void processPlaneDimensions(IniList ptyIni, PlaneData plane, CoreMetadata mainMeta) {
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = ptyIni.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        
        boolean significantAxis = Integer.parseInt(axis.get("Number")) > 1;
        processDimension(dim, axis, significantAxis, plane, mainMeta);
    }
    mainMeta.bitsPerPixel = validBits;
}

private void processDimension(int dim, IniTable axis, boolean significant, 
                            PlaneData plane, CoreMetadata mainMeta) {
    switch (dim) {
        case 2: // Channel
            if (significant && mainMeta.dimensionOrder.indexOf('C') == -1) {
                mainMeta.dimensionOrder += 'C';
            }
            break;
        case 3: // Z-axis
            if (significant && mainMeta.dimensionOrder.indexOf('Z') == -1) {
                mainMeta.dimensionOrder += 'Z';
            }
            try {
                Double zPos = Double.valueOf(axis.get("AbsPositionValue"));
                plane.positionZ = new Length(zPos, UNITS.REFERENCEFRAME);
            } catch (NumberFormatException e) {
                // Ignore invalid positions
            }
            break;
        case 4: // Time
            if (significant && mainMeta.dimensionOrder.indexOf('T') == -1) {
                mainMeta.dimensionOrder += 'T';
            }
            try {
                // Convert milliseconds to seconds
                plane.deltaT = Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
            } catch (NumberFormatException e) {
                // Ignore invalid times
            }
            break;
        case 7: // XY positions
            processXYPositions(axis, plane);
            break;
    }
}

private void processXYPositions(IniTable axis, PlaneData plane) {
    try {
        String xPos = axis.get("AbsPositionValueX");
        if (xPos != null) {
            Double xValue = Double.valueOf(xPos);
            plane.positionX = new Length(xValue, UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException e) {
        // Ignore invalid positions
    }
    
    try {
        String yPos = axis.get("AbsPositionValueY");
        if (yPos != null) {
            Double yValue = Double.valueOf(yPos);
            plane.positionY = new Length(yValue, UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException e) {
        // Ignore invalid positions
    }
}

private void updateAcquisitionMetadata(IniTable acquisition, CoreMetadata mainMeta) {
    magnification = acquisition.get("Magnification");
    lensNA = acquisition.get("ObjectiveLens NAValue");
    objectiveName = acquisition.get("ObjectiveLens Name");
    workingDistance = acquisition.get("ObjectiveLens WDValue");
    pinholeSize = acquisition.get("PinholeDiameter");
    
    String validBitCounts = acquisition.get("ValidBitCounts");
    if (validBitCounts != null) {
        mainMeta.bitsPerPixel = Integer.parseInt(validBitCounts);
    }
}

private void collectImageMetadata(IniList ptyIni, int imageIndex, 
                                 Map<String, String> metadataValues, List<String> baseKeys) {
    for (IniTable table : ptyIni) {
        for (String key : table.keySet()) {
            metadataValues.put("Image " + imageIndex + " : " + key, table.get(key));
            if (!baseKeys.contains(key)) {
                baseKeys.add(key);
            }
        }
    }
}

private void consolidateMetadata(Map<String, String> metadataValues, List<String> baseKeys) {
    for (String key : baseKeys) {
        if ("DataName".equals(key) || key.indexOf("FileName") >= 0) continue;
        
        String firstValue = metadataValues.get("Image 0 : " + key);
        boolean allEqual = true;
        
        for (int i = 1; i < getImageCount(); i++) {
            if (!firstValue.equals(metadataValues.get("Image " + i + " : " + key))) {
                allEqual = false;
                break;
            }
        }
        
        if (allEqual) {
            addGlobalMeta(key, firstValue);
        } else {
            for (int i = 0; i < getImageCount(); i++) {
                String fullKey = "Image " + i + " : " + key;
                addGlobalMeta(fullKey, metadataValues.get(fullKey));
            }
        }
    }
}

private void buildUsedFilesList(String tiffPath) throws FormatException {
    usedFiles = new ArrayList<>();
    
    if (tiffPath != null) {
        usedFiles.add(isOIB ? currentId : new Location(currentId).getAbsolutePath());
        if (!isOIB) {
            Location dir = new Location(tiffPath);
            String[] fileList = dir.list(true);
            if (fileList != null) {
                for (String fileName : fileList) {
                    String fullPath = new Location(tiffPath, fileName).getAbsolutePath();
                    String lowerName = fullPath.toLowerCase();
                    if (lowerName.endsWith(".tif") || lowerName.endsWith(".pty") || 
                        lowerName.endsWith(".roi") || lowerName.endsWith(".lut") || 
                        lowerName.endsWith(".bmp")) {
                        usedFiles.add(fullPath);
                    }
                }
            }
        }
    }
}

private void setupThumbnailsAndLUTs() throws FormatException, IOException {
    setupThumbnailReader();
    initializeLookupTables();
    initializeIfdLists();
}

private void setupThumbnailReader() {
    if (thumbId == null) return;
    
    try {
        RandomAccessInputStream thumbStream = getFile(thumbId);
        byte[] thumbnailData = new byte[(int) thumbStream.length()];
        thumbStream.read(thumbnailData);
        thumbStream.close();
        
        Location.mapFile("thumbnail.bmp", new ByteArrayHandle(thumbnailData));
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
    lut = new short[getSizeC()][3][65536];
    byte[] buffer = new byte[65536 * 4];
    int count = (int) Math.min(getSizeC(), lutNames.size());
    
    for (int channel = 0; channel < count; channel++) {
        try {
            RandomAccessInputStream stream = getFile(lutNames.get(channel));
            stream.seek(stream.length() - 65536 * 4);
            stream.read(buffer);
            stream.close();
            
            for (int i = 0; i < buffer.length; i += 4) {
                int index = i / 4;
                lut[channel][0][index] = (short) ((buffer[i + 2] & 0xff) * 257);
                lut[channel][1][index] = (short) ((buffer[i + 1] & 0xff) * 257);
                lut[channel][2][index] = (short) ((buffer[i] & 0xff) * 257);
            }
        } catch (IOException | FormatException e) {
            LOGGER.debug("Could not read LUT", e);
            lut = null;
            break;
        }
    }
}

private void initializeIfdLists() throws FormatException, IOException {
    ifds = new ArrayList<>();
    
    for (int series = 0; series < getSeriesCount(); series++) {
        CoreMetadata meta = core.get(series);
        meta.rgb = false;
        meta.littleEndian = true;
        meta.interleaved = false;
        meta.metadataComplete = true;
        meta.indexed = lut != null;
        meta.falseColor = true;
        
        int fileCount = series == 0 ? tiffs.size() : previewNames.size();
        for (int fileIndex = 0; fileIndex < fileCount; fileIndex++) {
            String fileName = series == 0 ? tiffs.get(fileIndex) : previewNames.get(fileIndex);
            RandomAccessInputStream planeStream = getFile(fileName);
            
            if (planeStream == null) {
                ifds.add(null);
                continue;
            }
            
            try {
                TiffParser tp = new TiffParser(planeStream);
                IFDList ifdList = tp.getMainIFDs();
                ifds.add(ifdList);
            } finally {
                planeStream.close();
            }
        }
    }
}

private void populateMetadataStore(MetadataStore store) throws FormatException {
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
        String basePath = extractBasePath(currentId, false);
        populateMetadataStore(store, basePath);
    }
}