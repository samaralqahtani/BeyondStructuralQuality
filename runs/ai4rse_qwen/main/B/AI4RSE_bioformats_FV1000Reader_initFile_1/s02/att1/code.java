protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeBasicProperties(id);
    setupFileStructure(id);
    
    // Parse OIF file and extract metadata
    IniList f = getIniFile(getOifFileName(id));
    parseOifMetadata(f);
    
    // Process preview images
    processPreviewImages(f);
    
    // Read image dimensions and parameters
    readImageDimensions(f);
    
    // Read laser and channel information
    readLaserAndChannelInfo(f);
    
    // Read additional metadata
    readAdditionalMetadata(f);
    
    // Calculate final image dimensions
    calculateImageDimensions();
    
    // Setup thumbnail and lookup tables
    setupThumbnailAndLUT();
    
    // Populate metadata store
    populateMetadataStore(makeFilterMetadata(), getFileBasePath(id));
}

private void initializeBasicProperties(String id) throws FormatException, IOException {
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

private String getOifFileName(String id) throws FormatException, IOException {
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

private String getFileBasePath(String id) {
    String oifName = getOifFileName(id);
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void parseOifMetadata(IniList f) throws FormatException, IOException {
    IniTable saveInfo = f.getTable("ProfileSaveInfo");
    String path = getFileBasePath(currentId);
    SortedMap<Integer, String> previewFileNames = new TreeMap<Integer, String>();
    
    for (String key : saveInfo.keySet()) {
        String value = saveInfo.get(key).toString();
        value = sanitizeValue(value).trim();
        processSaveInfoKey(key, value, path, previewFileNames);
    }
    
    // Store sorted list of preview names
    previewNames.addAll(previewFileNames.values());
    
    if (filenames.isEmpty()) addPtyFiles();
}

private void processSaveInfoKey(String key, String value, String path, 
                               SortedMap<Integer, String> previewFileNames) throws FormatException, IOException {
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
    } catch (FormatException e) {
        LOGGER.debug("Preview file not found", e);
    } catch (IOException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

private void readImageDimensions(IniList f) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = f.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");
        
        double end = DataTools.parseDouble(commonParams.get("EndPosition"));
        double start = DataTools.parseDouble(commonParams.get("StartPosition"));
        pixelSize[i] = end - start;
    }
    
    IniTable referenceParams = f.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void readLaserAndChannelInfo(IniList f) {
    readLaserInfo(f);
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        readChannelInfo(f);
        readIlluminationInfo(f);
        HashMap<String, String> iniMap = f.flattenIntoHashMap();
        metadata.putAll(iniMap);
    }
}

private void readLaserInfo(IniList f) {
    int index = 0;
    IniTable laser = f.getTable("Laser " + index + " Parameters");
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
        laser = f.getTable("Laser " + index + " Parameters");
    }
}

private void readChannelInfo(IniList f) {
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

private void readIlluminationInfo(IniList f) {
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

private void processPreviewImages(IniList f) throws FormatException, IOException {
    if (previewNames.size() > 0) {
        filterPreviewNames();
        if (previewNames.size() > 0) {
            setupPreviewCoreMetadata();
        }
    }
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<String>(getImageCount());
    
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, getFileBasePath(currentId));
    }
}

private void filterPreviewNames() {
    final List<String> v = new ArrayList<String>();
    for (String ss : previewNames) {
        ss = replaceExtension(ss, "pty", "tif");
        if (ss.endsWith(".tif")) v.add(ss);
    }
    previewNames = v;
}

private void setupPreviewCoreMetadata() throws FormatException, IOException {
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

private void readAdditionalMetadata(IniList f) throws FormatException, IOException {
    LOGGER.info("Reading additional metadata");
    
    CoreMetadata ms0 = core.get(0);
    ms0.dimensionOrder = "XY";
    
    final Map<String, String> values = new HashMap<String, String>();
    final List<String> baseKeys = new ArrayList<String>();
    
    String tiffPath = null;
    
    for (int i = 0, ii = 0; ii < getImageCount(); i++, ii++) {
        tiffPath = processImageDataFile(i, ii, tiffPath, f, values, baseKeys);
    }
    
    processMetadataValues(values, baseKeys);
    
    if (tiffs.size() != getImageCount()) {
        ms0.imageCount = tiffs.size();
    }
    
    setupUsedFiles(tiffPath);
}

private String processImageDataFile(int i, int ii, String tiffPath, IniList f,
                                   Map<String, String> values, List<String> baseKeys) 
                                   throws FormatException, IOException {
    String file = filenames.get(i);
    while (file == null) file = filenames.get(++i);
    String path = getFileBasePath(currentId);
    file = sanitizeFile(file, path);
    
    if (file.indexOf(File.separator) != -1) {
        tiffPath = file.substring(0, file.lastIndexOf(File.separator));
    } else {
        tiffPath = file;
    }
    
    Location ptyFile = new Location(file);
    if (!isOIB && !ptyFile.exists()) {
        tiffPath = handleMissingPtyFile(file, tiffPath, ptyFile);
    } else if (!isOIB) {
        file = ptyFile.getAbsolutePath();
    }
    
    IniList pty = getIniFile(file);
    processPtyFileData(pty, ii, values, baseKeys);
    
    return tiffPath;
}

private String handleMissingPtyFile(String file, String tiffPath, Location ptyFile) {
    LOGGER.warn("Could not find .pty file ({}); guessing at the " +
        "corresponding TIFF file.", file);
    String tiff = replaceExtension(file, "pty", "tif");
    Location tiffFile = new Location(tiff);
    
    if (tiffFile.exists()) {
        tiffs.add(tiffs.size(), tiffFile.getAbsolutePath());
        return tiffPath;
    } else {
        if (!tiffFile.getParentFile().exists()) {
            String realOIFName = new Location(currentId).getName();
            String basePath = tiffFile.getParentFile().getParent();
            
            if (mappedOIF) {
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
    return tiffPath;
}

private void processPtyFileData(IniList pty, int ii, Map<String, String> values, 
                               List<String> baseKeys) throws FormatException, IOException {
    IniTable fileInfo = pty.getTable("File Info");
    String file = sanitizeValue(fileInfo.get("DataName"));
    
    if (!isPreviewName(file)) {
        file = processFileName(file);
        file = replaceExtension(file, "pty", "tif");
        tiffs.add(ii, file);
    }
    
    PlaneData plane = new PlaneData();
    processPlaneDimensions(pty, plane);
    planes.add(plane);
    
    IniTable acquisition = pty.getTable("Acquisition Parameters Common");
    if (acquisition != null) {
        processAcquisitionParameters(acquisition);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        collectMetadataValues(pty, ii, values, baseKeys);
    }
}

private String processFileName(String file) {
    while (file.indexOf("GST") != -1) {
        file = removeGST(file);
    }
    if (isOIB) {
        String tiffPath = getCurrentTiffPath();
        file = tiffPath + File.separator + file;
    } else {
        file = new Location(getCurrentTiffPath(), file).getAbsolutePath();
    }
    return file;
}

private void processPlaneDimensions(IniList pty, PlaneData plane) {
    CoreMetadata ms0 = core.get(0);
    
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = pty.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
        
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
                // divide by 1000, as the position is in milliseconds and DeltaT is in seconds
                plane.deltaT = Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
                break;
            case 7:
                processXYPositions(axis, plane);
                break;
        }
    }
    ms0.bitsPerPixel = validBits;
}

private void processXYPositions(IniTable axis, PlaneData plane) {
    try {
        String xPos = axis.get("AbsPositionValueX");
        if (xPos != null) {
            final Double number = Double.valueOf(xPos);
            plane.positionX = new Length(number, UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException e) { }
    
    try {
        String yPos = axis.get("AbsPositionValueY");
        if (yPos != null) {
            final Double number = Double.valueOf(yPos);
            plane.positionY = new Length(number, UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException e) { }
}

private void processAcquisitionParameters(IniTable acquisition) {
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

private void collectMetadataValues(IniList pty, int ii, Map<String, String> values, 
                                   List<String> baseKeys) {
    for (IniTable table : pty) {
        for (String key : table.keySet()) {
            values.put("Image " + ii + " : " + key, table.get(key));
            if (!baseKeys.contains(key)) baseKeys.add(key);
        }
    }
}

private void processMetadataValues(Map<String, String> values, List<String> baseKeys) {
    for (String key : baseKeys) {
        if (key.equals("DataName") || key.indexOf("FileName") >= 0) break;
        processMetadataKey(key, values);
    }
}

private void processMetadataKey(String key, Map<String, String> values) {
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

private void setupUsedFiles(String tiffPath) throws FormatException {
    usedFiles = new ArrayList<String>();
    
    if (tiffPath != null) {
        usedFiles.add(isOIB ? currentId : getOifFileName(currentId));
        if (!isOIB) {
            Location dir = new Location(tiffPath);
            if (!mappedOIF && !dir.exists()) {
                throw new FormatException(
                    "Required directory " + tiffPath + " was not found.");
            }
            String[] list = mappedOIF ?
                Location.getIdMap().keySet().toArray(new String[0]) : dir.list(true);
            for (int i = 0; i < list.length; i++) {
                processUsedFileEntry(list[i], tiffPath);
            }
        }
    }
}

private void processUsedFileEntry(String fileName, String tiffPath) {
    if (mappedOIF) {
        usedFiles.add(fileName);
    } else {
        String p = new Location(tiffPath, fileName).getAbsolutePath();
        String check = p.toLowerCase();
        if (!check.endsWith(".tif") && !check.endsWith(".pty") &&
            !check.endsWith(".roi") && !check.endsWith(".lut") &&
            !check.endsWith(".bmp")) {
            return;
        }
        usedFiles.add(p);
    }
}

private void calculateImageDimensions() {
    CoreMetadata ms0 = core.get(0);
    int realChannels = 0;
    
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        calculateDimension(i, realChannels, ms0);
    }
    
    // Set default values for unset dimensions
    if (getSizeZ() == 0) ms0.sizeZ = 1;
    if (getSizeC() == 0) ms0.sizeC = 1;
    if (getSizeT() == 0) ms0.sizeT = 1;
    
    adjustImageCount(ms0);
    finalizeDimensionOrder(ms0);
    
    ms0.pixelType = FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void calculateDimension(int i, int realChannels, CoreMetadata ms0) {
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
        if (code[i].equals("C")) realChannels = ss;
    }
}

private void adjustImageCount(CoreMetadata ms0) {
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

private void finalizeDimensionOrder(CoreMetadata ms0) {
    if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
        if (getDimensionOrder().indexOf('C') == -1) ms0.dimensionOrder += 'C';
    }
    
    if (getDimensionOrder().indexOf('Z') == -1) ms0.dimensionOrder += 'Z';
    if (getDimensionOrder().indexOf('C') == -1) ms0.dimensionOrder += 'C';
    if (getDimensionOrder().indexOf('T') == -1) ms0.dimensionOrder += 'T';
}

private void setupThumbnailAndLUT() throws FormatException, IOException {
    setupThumbnail();
    initializeLookupTable();
    initializeIfds();
}

private void setupThumbnail() {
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
    } catch (IOException e) {
        LOGGER.debug("Could not read thumbnail", e);
    } catch (FormatException e) {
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
            for (int q = 0; q < buffer.length; q += 4) {
                lut[c][0][q / 4] = (short) ((buffer[q + 2] & 0xff) * 257);
                lut[c][1][q / 4] = (short) ((buffer[q + 1] & 0xff) * 257);
                lut[c][2][q / 4] = (short) ((buffer[q] & 0xff) * 257);
            }
        } catch (IOException e) {
            exc = e;
        } catch (FormatException e) {
            exc = e;
        }
        if (exc != null) {
            LOGGER.debug("Could not read LUT", exc);
            lut = null;
            break;
        }
    }
}

private void initializeIfds() throws FormatException, IOException {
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
            RandomAccessInputStream plane =
                getFile(i == 0 ? tiffs.get(file) : previewNames.get(file));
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
}