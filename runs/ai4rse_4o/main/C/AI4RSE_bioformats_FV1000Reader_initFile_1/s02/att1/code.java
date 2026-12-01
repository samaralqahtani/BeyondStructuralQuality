protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    parser.setCommentDelimiter(null);
    isOIB = checkSuffix(id, OIB_SUFFIX);

    if (isOIB) {
        initPOIService();
    }

    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    initializeCollections();

    String oifName = resolveOIFName(id, mappedOIF);
    String path = determineFilePath(oifName, mappedOIF);

    try {
        validateOIFFile(oifName);
    } catch (IOException e) {
        oifName = oifName.replaceAll(".oif", ".OIF");
    }

    parseOIFFile(oifName, path);
    processPreviewNames();
    initializeCoreMetadata();
    readAdditionalMetadata(path);
    calculateAxisSizes();
    setupThumbnailMapping();
    initializeLookupTable();
    populateMetadataStore(makeFilterMetadata(), path);
}

private void initializeCollections() {
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
    previewNames = new ArrayList<>();
    filenames = new HashMap<>();
    roiFilenames = new HashMap<>();
    lutNames = new ArrayList<>();
    tiffs = new ArrayList<>();
}

private String resolveOIFName(String id, boolean mappedOIF) throws FormatException, IOException {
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

private String determineFilePath(String oifName, boolean mappedOIF) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        return oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void validateOIFFile(String oifName) throws IOException {
    try (RandomAccessInputStream s = getFile(oifName)) {
        // Validation successful
    }
}

private void parseOIFFile(String oifName, String path) throws FormatException, IOException {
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
    for (String key : saveInfo.keySet()) {
        String value = sanitizeValue(saveInfo.get(key)).trim();
        handleProfileSaveKey(key, value, path);
    }
}

private void handleProfileSaveKey(String key, String value, String path) {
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
        if (thumbId == null) thumbId = value.trim();
    } else if (key.startsWith("LutFileName")) {
        lutNames.add(path + value);
    } else if (isPreviewName(value)) {
        addPreviewFile(path, value, key);
    }
}

private void addPreviewFile(String path, String value, String key) {
    try (RandomAccessInputStream s = getFile(path + value.trim())) {
        Integer previewIndex = getPreviewNameIndex(key);
        if (previewIndex != null) {
            previewFileNames.put(previewIndex, path + value.trim());
        } else {
            previewNames.add(path + value.trim());
        }
    } catch (IOException | FormatException e) {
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
        if ("1".equals(laser.get("Laser Enable"))) {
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
    parseGUIChannels(iniFile);
    parseChannels(iniFile);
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

private void parseChannels(IniList iniFile) {
    int index = 1;
    IniTable channel = iniFile.getTable("Channel " + index + " Parameters");
    while (channel != null) {
        String illumination = channel.get("LightType");
        if (illumination != null) {
            illumination = normalizeIllumination(illumination);
        }
        illuminations.add(illumination);
        index++;
        channel = iniFile.getTable("Channel " + index + " Parameters");
    }
}

private String normalizeIllumination(String illumination) {
    illumination = illumination.toLowerCase();
    if (illumination.contains("fluorescence")) {
        return "Epifluorescence";
    } else if (illumination.contains("transmitted")) {
        return "Transmitted";
    }
    return null;
}

private void parseAdditionalMetadata(IniList iniFile) {
    HashMap<String, String> iniMap = iniFile.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

private void processPreviewNames() {
    if (!previewNames.isEmpty()) {
        List<String> validPreviews = new ArrayList<>();
        for (String preview : previewNames) {
            String updatedPreview = replaceExtension(preview, "pty", "tif");
            if (updatedPreview.endsWith(".tif")) {
                validPreviews.add(updatedPreview);
            }
        }
        previewNames = validPreviews;
    }
}

private void initializeCoreMetadata() {
    if (!previewNames.isEmpty()) {
        core.clear();
        core.add(new CoreMetadata());
        core.add(new CoreMetadata());
        populatePreviewMetadata();
    }
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
}

private void populatePreviewMetadata() {
    CoreMetadata ms1 = core.get(1);
    IFDList ifds = null;
    for (String previewName : previewNames) {
        try (RandomAccessInputStream preview = getFile(previewName)) {
            TiffParser tp = new TiffParser(preview);
            ifds = tp.getMainIFDs();
        } catch (IOException | FormatException e) {
            LOGGER.debug("Error reading preview metadata", e);
        }
        ms1.imageCount += ifds.size();
    }
    if (ifds != null) {
        ms1.sizeX = (int) ifds.get(0).getImageWidth();
        ms1.sizeY = (int) ifds.get(0).getImageLength();
        ms1.sizeZ = 1;
        ms1.sizeT = 1;
        ms1.sizeC = ms1.imageCount;
        ms1.rgb = false;
        ms1.pixelType = FormatTools.pixelTypeFromBytes(ifds.get(0).getBitsPerSample()[0], false, false);
        ms1.dimensionOrder = "XYCZT";
        ms1.indexed = false;
    }
}

private void readAdditionalMetadata(String path) throws FormatException, IOException {
    LOGGER.info("Reading additional metadata");
    for (int i = 0; i < getImageCount(); i++) {
        String file = filenames.get(i);
        while (file == null) {
            file = filenames.get(++i);
        }
        file = sanitizeFile(file, path);
        processTIFFFile(file, path, i);
    }
}

private void processTIFFFile(String file, String path, int index) throws FormatException, IOException {
    Location ptyFile = new Location(file);
    if (!isOIB && !ptyFile.exists()) {
        LOGGER.warn("Could not find .pty file ({}); guessing at the corresponding TIFF file.", file);
        String tiff = replaceExtension(file, "pty", "tif");
        Location tiffFile = new Location(tiff);
        if (tiffFile.exists()) {
            tiffs.add(index, tiffFile.getAbsolutePath());
            return;
        }
    }
    IniList pty = getIniFile(file);
    parseTIFFFileMetadata(pty, path, index);
}

private void parseTIFFFileMetadata(IniList pty, String path, int index) {
    IniTable fileInfo = pty.getTable("File Info");
    String file = sanitizeValue(fileInfo.get("DataName"));
    if (!isPreviewName(file)) {
        while (file.contains("GST")) {
            file = removeGST(file);
        }
        if (isOIB) {
            file = path + File.separator + file;
        } else {
            file = new Location(path, file).getAbsolutePath();
        }
        file = replaceExtension(file, "pty", "tif");
        tiffs.add(index, file);
    }
    parsePlaneData(pty);
}

private void parsePlaneData(IniList pty) {
    PlaneData plane = new PlaneData();
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = pty.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        parseAxisData(axis, dim, plane);
    }
    planes.add(plane);
}

private void parseAxisData(IniTable axis, int dim, PlaneData plane) {
    boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
    if (dim == 2 && addAxis && getDimensionOrder().indexOf('C') == -1) {
        core.get(0).dimensionOrder += 'C';
    } else if (dim == 3) {
        parseZAxisData(axis, plane, addAxis);
    } else if (dim == 4) {
        parseTAxisData(axis, plane, addAxis);
    } else if (dim == 7) {
        parseXYAxisData(axis, plane);
    }
}

private void parseZAxisData(IniTable axis, PlaneData plane, boolean addAxis) {
    if (addAxis && getDimensionOrder().indexOf('Z') == -1) {
        core.get(0).dimensionOrder += 'Z';
    }
    plane.positionZ = new Length(Double.valueOf(axis.get("AbsPositionValue")), UNITS.REFERENCEFRAME);
}

private void parseTAxisData(IniTable axis, PlaneData plane, boolean addAxis) {
    if (addAxis && getDimensionOrder().indexOf('T') == -1) {
        core.get(0).dimensionOrder += 'T';
    }
    plane.deltaT = Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
}

private void parseXYAxisData(IniTable axis, PlaneData plane) {
    try {
        String xPos = axis.get("AbsPositionValueX");
        if (xPos != null) {
            plane.positionX = new Length(Double.valueOf(xPos), UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException ignored) {
    }
    try {
        String yPos = axis.get("AbsPositionValueY");
        if (yPos != null) {
            plane.positionY = new Length(Double.valueOf(yPos), UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException ignored) {
    }
}

private void calculateAxisSizes() {
    CoreMetadata ms0 = core.get(0);
    int realChannels = 0;
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        int ss = Integer.parseInt(size[i]);
        if (pixelSize[i] == null) pixelSize[i] = 1.0;
        calculateAxisSize(ms0, i, ss, realChannels);
    }
    finalizeAxisSizes(ms0, realChannels);
}

private void calculateAxisSize(CoreMetadata ms0, int i, int ss, int realChannels) {
    if (code[i].equals("X")) {
        ms0.sizeX = ss;
    } else if (code[i].equals("Y") && ss > 1) {
        ms0.sizeY = ss;
    } else if (code[i].equals("Z")) {
        calculateZAxisSize(ms0, i, ss);
    } else if (code[i].equals("T")) {
        calculateTAxisSize(ms0, i, ss);
    } else if (ss > 0) {
        calculateCAxisSize(ms0, i, ss, realChannels);
    }
}

private void calculateZAxisSize(CoreMetadata ms0, int i, int ss) {
    if (getSizeY() == 0) {
        ms0.sizeY = ss;
    } else {
        ms0.sizeZ = ss;
        pixelSizeZ = Math.abs((pixelSize[i] / (getSizeZ() - 1)) / 1000);
    }
}

private void calculateTAxisSize(CoreMetadata ms0, int i, int ss) {
    if (getSizeY() == 0) {
        ms0.sizeY = ss;
    } else {
        ms0.sizeT = ss;
        pixelSizeT = Math.abs((pixelSize[i] / (getSizeT() - 1)) / 1000);
    }
}

private void calculateCAxisSize(CoreMetadata ms0, int i, int ss, int realChannels) {
    if (getSizeC() == 0) {
        ms0.sizeC = ss;
    } else {
        ms0.sizeC *= ss;
    }
    if (code[i].equals("C")) {
        realChannels = ss;
    }
}

private void finalizeAxisSizes(CoreMetadata ms0, int realChannels) {
    if (getSizeZ() == 0) ms0.sizeZ = 1;
    if (getSizeC() == 0) ms0.sizeC = 1;
    if (getSizeT() == 0) ms0.sizeT = 1;

    if (getImageCount() == getSizeC() && getSizeY() == 1) {
        ms0.imageCount *= getSizeZ() * getSizeT();
    } else if (getImageCount() == getSizeC()) {
        ms0.sizeZ = 1;
        ms0.sizeT = 1;
    }

    adjustImageCount(ms0, realChannels);
    ensureDimensionOrder(ms0);
}

private void adjustImageCount(CoreMetadata ms0, int realChannels) {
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

private void ensureDimensionOrder(CoreMetadata ms0) {
    if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
        if (getDimensionOrder().indexOf('C') == -1) ms0.dimensionOrder += 'C';
    }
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
    int count = Math.min(getSizeC(), lutNames.size());
    for (int c = 0; c < count; c++) {
        try {
            RandomAccessInputStream stream = getFile(lutNames.get(c));
            stream.seek(stream.length() - 65536 * 4);
            stream.read(buffer);
            stream.close();
            populateLUT(buffer, c);
        } catch (IOException | FormatException e) {
            LOGGER.debug("Could not read LUT", e);
            lut = null;
            break;
        }
    }
}

private void populateLUT(byte[] buffer, int c) {
    for (int q = 0; q < buffer.length; q += 4) {
        lut[c][0][q / 4] = (short) ((buffer[q + 2] & 0xff) * 257);
        lut[c][1][q / 4] = (short) ((buffer[q + 1] & 0xff) * 257);
        lut[c][2][q / 4] = (short) ((buffer[q] & 0xff) * 257);
    }
}

private void populateMetadataStore(MetadataStore store, String path) throws FormatException, IOException {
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
        populateMetadataStore(store, path);
    }
}