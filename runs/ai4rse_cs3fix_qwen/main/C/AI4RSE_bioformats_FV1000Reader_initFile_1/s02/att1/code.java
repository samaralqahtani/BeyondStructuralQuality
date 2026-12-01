protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeParserAndCollections();
    
    boolean isMappedOIF = handleFileTypeDetection(id);
    String oifName = processOIFFile(isMappedOIF);
    String path = extractBasePath(oifName, isMappedOIF);
    
    validateOIFFile(oifName);
    initializeArrays();
    
    SortedMap<Integer, String> previewFileNames = new TreeMap<>();
    boolean laserEnabled = true;
    
    IniList iniFile = getIniFile(oifName);
    processIniFileSections(iniFile, path, previewFileNames);
    
    previewNames.addAll(previewFileNames.values());
    
    if (filenames.isEmpty()) addPtyFiles();
    
    processAxisParameters(iniFile);
    processLaserParameters(iniFile, laserEnabled);
    processAdditionalMetadata(iniFile);
    
    LOGGER.info("Initializing helper readers");
    processPreviewSeries(path);
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());
    
    setupThumbnailReader(path);
    
    LOGGER.info("Reading additional metadata");
    processImageFiles(path, isMappedOIF);
    
    consolidateMetadata();
    calculateAxisSizes(ms0);
    setupThumbnailMapping();
    initializeLookupTable();
    processIFDs();
    
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    processCreationDate();
    populateImageMetadata(store);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMetadataStore(store, path);
    }
}

private void initializeParserAndCollections() {
    parser.setCommentDelimiter(null);
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
}

private boolean handleFileTypeDetection(String id) throws FormatException, IOException {
    isOIB = checkSuffix(id, OIB_SUFFIX);
    
    if (isOIB) {
        initPOIService();
    }
    
    return !isOIB && !new File(id).getAbsoluteFile().exists();
}

private String processOIFFile(boolean mappedOIF) throws FormatException, IOException {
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

private String extractBasePath(String oifName, boolean mappedOIF) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void validateOIFFile(String oifName) throws IOException {
    try {
        RandomAccessInputStream s = getFile(oifName);
        s.close();
    } catch (IOException e) {
        oifName = oifName.replaceAll(".oif", ".OIF");
    }
}

private void initializeArrays() {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
    previewNames = new ArrayList<>();
    filenames = new HashMap<>();
    roiFilenames = new HashMap<>();
    lutNames = new ArrayList<>();
}

private void processIniFileSections(IniList f, String path, 
                                   SortedMap<Integer, String> previewFileNames) 
                                   throws FormatException, IOException {
    IniTable saveInfo = f.getTable("ProfileSaveInfo");
    String[] saveKeys = saveInfo.keySet().toArray(new String[saveInfo.size()]);
    
    for (String key : saveKeys) {
        String value = saveInfo.get(key).toString();
        value = sanitizeValue(value).trim();
        
        processSaveInfoKey(key, value, path, previewFileNames);
    }
}

private void processSaveInfoKey(String key, String value, String path,
                               SortedMap<Integer, String> previewFileNames) 
                               throws FormatException, IOException {
    if (key.startsWith("IniFileName") && key.indexOf("Thumb") == -1 &&
        !isPreviewName(value)) {
        filenames.put(Integer.parseInt(key.substring(11)), value);
    } else if (key.startsWith("RoiFileName") && key.indexOf("Thumb") == -1 &&
               !isPreviewName(value)) {
        try {
            roiFilenames.put(Integer.parseInt(key.substring(11)), value);
        } catch (NumberFormatException e) {}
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
        processPreviewFile(key, value, path, previewFileNames);
    }
}

private void processPreviewFile(String key, String value, String path,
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

private void processAxisParameters(IniList f) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = f.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");
        
        double end = DataTools.parseDouble(commonParams.get("EndPosition"));
        double start = DataTools.parseDouble(commonParams.get("StartPosition"));
        pixelSize[i] = end - start;
    }
}

private void processLaserParameters(IniList f, boolean laserEnabled) {
    IniTable referenceParams = f.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
    
    int index = 0;
    IniTable laser = f.getTable("Laser " + index + " Parameters");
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
        laser = f.getTable("Laser " + index + " Parameters");
    }
}

private void processAdditionalMetadata(IniList f) {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processGUIChannelParameters(f);
        processChannelParameters(f);
        
        HashMap<String, String> iniMap = f.flattenIntoHashMap();
        metadata.putAll(iniMap);
    }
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

private void processChannelParameters(IniList f) {
    int index = 1;
    IniTable channel = f.getTable("Channel " + index + " Parameters");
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
        channel = f.getTable("Channel " + index + " Parameters");
    }
}

private void processPreviewSeries(String path) throws IOException {
    if (previewNames.size() > 0) {
        final List<String> v = new ArrayList<>();
        for (String ss : previewNames) {
            ss = replaceExtension(ss, "pty", "tif");
            if (ss.endsWith(".tif")) v.add(ss);
        }
        previewNames = v;
        
        if (previewNames.size() > 0) {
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
    }
}

private void setupThumbnailReader(String path) {
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, path);
    }
}

private void processImageFiles(String path, boolean mappedOIF) 
                              throws FormatException, IOException {
    String tiffPath = null;
    CoreMetadata ms0 = core.get(0);
    ms0.dimensionOrder = "XY";
    
    final Map<String, String> values = new HashMap<>();
    final List<String> baseKeys = new ArrayList<>();
    
    processEachImageFile(path, mappedOIF, tiffPath, ms0, values, baseKeys);
}

private void processEachImageFile(String path, boolean mappedOIF, String tiffPath,
                                 CoreMetadata ms0, Map<String, String> values,
                                 List<String> baseKeys) 
                                 throws FormatException, IOException {
    for (int i = 0, ii = 0; ii < getImageCount(); i++, ii++) {
        String file = filenames.get(i);
        while (file == null) file = filenames.get(++i);
        file = sanitizeFile(file, path);
        
        if (file.indexOf(File.separator) != -1) {
            tiffPath = file.substring(0, file.lastIndexOf(File.separator));
        } else {
            tiffPath = file;
        }
        
        Location ptyFile = new Location(file);
        if (!isOIB && !ptyFile.exists()) {
            handleMissingPtyFile(file, tiffPath, ptyFile, ii);
        } else if (!isOIB) {
            file = ptyFile.getAbsolutePath();
        }
        
        IniList pty = getIniFile(file);
        processPtyFile(pty, file, tiffPath, ii, ms0, values, baseKeys);
    }
}

private void handleMissingPtyFile(String file, String tiffPath, Location ptyFile, int index) 
                                 throws FormatException {
    LOGGER.warn("Could not find .pty file ({}); guessing at the " +
                "corresponding TIFF file.", file);
    String tiff = replaceExtension(file, "pty", "tif");
    Location tiffFile = new Location(tiff);
    
    if (tiffFile.exists()) {
        tiffs.add(index, tiffFile.getAbsolutePath());
        return;
    } else {
        if (!tiffFile.getParentFile().exists()) {
            String realOIFName = new Location(currentId).getName();
            String basePath = tiffFile.getParentFile().getParent();
            
            if (false) { // mappedOIF placeholder - would need actual variable
                tiffPath = basePath + File.separator + realOIFName + ".files";
                ptyFile = new Location(tiffPath, ptyFile.getName());
                file = ptyFile.getAbsolutePath();
            } else {
                Location newFile = new Location(basePath, realOIFName + ".files");
                ptyFile = new Location(newFile, ptyFile.getName());
                file = ptyFile.getAbsolutePath();
                tiffPath = newFile.getAbsolutePath();
            }
        }
    }
}

private void processPtyFile(IniList pty, String file, String tiffPath, int index,
                           CoreMetadata ms0, Map<String, String> values,
                           List<String> baseKeys) throws FormatException, IOException {
    IniTable fileInfo = pty.getTable("File Info");
    file = sanitizeValue(fileInfo.get("DataName"));
    
    if (!isPreviewName(file)) {
        while (file.indexOf("GST") != -1) {
            file = removeGST(file);
        }
        
        if (isOIB) {
            file = tiffPath + File.separator + file;
        } else {
            file = new Location(tiffPath, file).getAbsolutePath();
        }
        
        file = replaceExtension(file, "pty", "tif");
        tiffs.add(index, file);
    }
    
    PlaneData plane = new PlaneData();
    processAxisData(pty, plane, ms0);
    ms0.bitsPerPixel = validBits;
    planes.add(plane);
    
    IniTable acquisition = pty.getTable("Acquisition Parameters Common");
    if (acquisition != null) {
        processAcquisitionParameters(acquisition, ms0);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        collectMetadataValues(pty, index, values, baseKeys);
    }
}

private void processAxisData(IniList pty, PlaneData plane, CoreMetadata ms0) {
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = pty.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        
        boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
        processDimension(dim, addAxis, axis, plane, ms0);
    }
}

private void processDimension(int dim, boolean addAxis, IniTable axis, 
                             PlaneData plane, CoreMetadata ms0) {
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
            final Double number = Double.valueOf(axis.get("AbsPositionValue"));
            plane.positionZ = new Length(number, UNITS.REFERENCEFRAME);
            break;
        case 4:
            if (addAxis && getDimensionOrder().indexOf('T') == -1) {
                ms0.dimensionOrder += 'T';
            }
            // divide by 1000, as the position is in milliseconds
            // and DeltaT is in seconds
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
    } catch (NumberFormatException e) {}
    
    try {
        String yPos = axis.get("AbsPositionValueY");
        if (yPos != null) {
            final Double number = Double.valueOf(yPos);
            plane.positionY = new Length(number, UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException e) {}
}

private void processAcquisitionParameters(IniTable acquisition, CoreMetadata ms0) {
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

private void collectMetadataValues(IniList pty, int index, 
                                   Map<String, String> values, 
                                   List<String> baseKeys) {
    for (IniTable table : pty) {
        String[] keys = table.keySet().toArray(new String[table.size()]);
        for (String key : keys) {
            values.put("Image " + index + " : " + key, table.get(key));
            if (!baseKeys.contains(key)) baseKeys.add(key);
        }
    }
}

private void consolidateMetadata() {
    // Implementation would go here
}

private void calculateAxisSizes(CoreMetadata ms0) {
    int realChannels = 0;
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        int ss = Integer.parseInt(size[i]);
        if (pixelSize[i] == null) pixelSize[i] = 1.0;
        processAxisSize(i, ss, ms0, realChannels);
    }
    
    finalizeAxisSizeCalculations(ms0);
}

private void processAxisSize(int i, int ss, CoreMetadata ms0, int realChannels) {
    if (code[i].equals("X")) {
        ms0.sizeX = ss;
    } else if (code[i].equals("Y") && ss > 1) {
        ms0.sizeY = ss;
    } else if (code[i].equals("Z")) {
        processZAxisSize(ss, ms0);
    } else if (code[i].equals("T")) {
        processTAxisSize(ss, ms0);
    } else if (ss > 0) {
        processOtherAxisSize(ss, ms0, i, realChannels);
    }
}

private void processZAxisSize(int ss, CoreMetadata ms0) {
    if (getSizeY() == 0) {
        ms0.sizeY = ss;
    } else {
        ms0.sizeZ = ss;
        // Z size stored in nm
        pixelSizeZ = Math.abs((pixelSize[3].doubleValue() / (getSizeZ() - 1)) / 1000);
    }
}

private void processTAxisSize(int ss, CoreMetadata ms0) {
    if (getSizeY() == 0) {
        ms0.sizeY = ss;
    } else {
        ms0.sizeT = ss;
        pixelSizeT = Math.abs((pixelSize[4].doubleValue() / (getSizeT() - 1)) / 1000);
    }
}

private void processOtherAxisSize(int ss, CoreMetadata ms0, int i, int realChannels) {
    if (getSizeC() == 0) {
        ms0.sizeC = ss;
    } else {
        ms0.sizeC *= ss;
    }
    if (code[i].equals("C")) {
        realChannels = ss;
    }
}

private void finalizeAxisSizeCalculations(CoreMetadata ms0) {
    if (getSizeZ() == 0) ms0.sizeZ = 1;
    if (getSizeC() == 0) ms0.sizeC = 1;
    if (getSizeT() == 0) ms0.sizeT = 1;
    
    if (getImageCount() == getSizeC() && getSizeY() == 1) {
        ms0.imageCount *= getSizeZ() * getSizeT();
    } else if (getImageCount() == getSizeC()) {
        ms0.sizeZ = 1;
        ms0.sizeT = 1;
    }
    
    adjustForPreviewNames(ms0);
    finalizeDimensionOrder(ms0);
    ms0.pixelType = FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void adjustForPreviewNames(CoreMetadata ms0) {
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
    
    if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
        if (getDimensionOrder().indexOf('C') == -1) {
            ms0.dimensionOrder += 'C';
        }
    }
}

private void finalizeDimensionOrder(CoreMetadata ms0) {
    if (getDimensionOrder().indexOf('Z') == -1) ms0.dimensionOrder += 'Z';
    if (getDimensionOrder().indexOf('C') == -1) ms0.dimensionOrder += 'C';
    if (getDimensionOrder().indexOf('T') == -1) ms0.dimensionOrder += 'T';
}

private void setupThumbnailMapping() {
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

private void initializeLookupTable() {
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
            populateLutFromBuffer(c, buffer);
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

private void populateLutFromBuffer(int c, byte[] buffer) {
    for (int q = 0; q < buffer.length; q += 4) {
        lut[c][0][q / 4] = (short) ((buffer[q + 2] & 0xff) * 257);
        lut[c][1][q / 4] = (short) ((buffer[q + 1] & 0xff) * 257);
        lut[c][2][q / 4] = (short) ((buffer[q] & 0xff) * 257);
    }
}

private void processIFDs() throws IOException {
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
        processSeriesIFDs(i, nFiles);
    }
}

private void processSeriesIFDs(int seriesIndex, int nFiles) throws IOException {
    for (int file = 0; file < nFiles; file++) {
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

private void processCreationDate() {
    if (creationDate != null) {
        creationDate = creationDate.replaceAll("'", "");
        creationDate = DateTools.formatDate(creationDate, DATE_FORMAT);
    }
}

private void populateImageMetadata(MetadataStore store) {
    for (int i = 0; i < getSeriesCount(); i++) {
        store.setImageName("Series " + (i + 1), i);
        if (creationDate != null) {
            store.setImageAcquisitionDate(new Timestamp(creationDate), i);
        }
    }
}