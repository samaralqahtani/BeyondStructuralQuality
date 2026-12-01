protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    initializeBasicProperties(id);
    processFileMetadata(id);
    processPreviewSeries();
    processCoreMetadata();
    processAdditionalMetadata();
    processThumbnailAndLookupTables();
    populateMetadataStore(makeFilterMetadata(), 
        new Location(currentId).getAbsoluteFile().getAbsolutePath()
            .substring(0, new Location(currentId).getAbsoluteFile().getAbsolutePath().lastIndexOf(File.separator) + 1));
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
}

private void processFileMetadata(String id) throws FormatException, IOException {
    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    String oifName = getOifName(id);
    String path = getPathForMetadata(oifName, mappedOIF);
    
    validateOifFile(oifName);
    initializeMetadataArrays();
    processIniFileSections(oifName, path, mappedOIF);
}

private String getOifName(String id) throws FormatException, IOException {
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

private String getPathForMetadata(String oifName, boolean mappedOIF) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return isOIB ? "" : oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void validateOifFile(String oifName) {
    try {
        RandomAccessInputStream s = getFile(oifName);
        s.close();
    } catch (IOException e) {
        // Try alternative extension
    }
}

private void initializeMetadataArrays() {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
    previewNames = new ArrayList<>();
}

private void processIniFileSections(String oifName, String path, boolean mappedOIF) 
        throws FormatException, IOException {
    SortedMap<Integer, String> previewFileNames = new TreeMap<>();
    IniList f = getIniFile(oifName);
    IniTable saveInfo = f.getTable("ProfileSaveInfo");
    
    processSaveInfoSection(saveInfo, path, previewFileNames);
    processAxisParameters(f);
    processReferenceImageParameter(f);
    processLaserParameters(f);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processGuiChannelParameters(f);
        processChannelParameters(f);
        processIniToMetadataMap(f);
    }
    
    previewNames.addAll(previewFileNames.values());
    if (filenames.isEmpty()) addPtyFiles();
}

private void processSaveInfoSection(IniTable saveInfo, String path, 
        SortedMap<Integer, String> previewFileNames) throws FormatException, IOException {
    String[] saveKeys = saveInfo.keySet().toArray(new String[saveInfo.size()]);
    for (String key : saveKeys) {
        String value = saveInfo.get(key).toString();
        value = sanitizeValue(value).trim();
        processSaveInfoKey(key, value, path, previewFileNames);
    }
}

private void processSaveInfoKey(String key, String value, String path, 
        SortedMap<Integer, String> previewFileNames) throws FormatException, IOException {
    if (key.startsWith("IniFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
        filenames.put(Integer.parseInt(key.substring(11)), value);
    } else if (key.startsWith("RoiFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
        try {
            roiFilenames.put(Integer.parseInt(key.substring(11)), value);
        } catch (NumberFormatException e) {  }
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

private void processReferenceImageParameter(IniList f) {
    IniTable referenceParams = f.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void processLaserParameters(IniList f) {
    int index = 0;
    IniTable laser = f.getTable("Laser " + index + " Parameters");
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
        laser = f.getTable("Laser " + index + " Parameters");
    }
}

private void processGuiChannelParameters(IniList f) {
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

private void processIniToMetadataMap(IniList f) {
    HashMap<String, String> iniMap = f.flattenIntoHashMap();
    metadata.putAll(iniMap);
}

private void processPreviewSeries() throws FormatException, IOException {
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
        if (ss.endsWith(".tif")) filtered.add(ss);
    }
    previewNames = filtered;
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

private void processCoreMetadata() {
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());
}

private void processAdditionalMetadata() throws FormatException, IOException {
    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, getPathForCurrentId());
    }
    
    processTiffFiles();
}

private String getPathForCurrentId() {
    return new Location(currentId).getAbsoluteFile().getAbsolutePath()
        .substring(0, new Location(currentId).getAbsoluteFile().getAbsolutePath().lastIndexOf(File.separator) + 1);
}

private void processTiffFiles() throws FormatException, IOException {
    String tiffPath = null;
    CoreMetadata ms0 = core.get(0);
    ms0.dimensionOrder = "XY";
    
    final Map<String, String> values = new HashMap<>();
    final List<String> baseKeys = new ArrayList<>();
    
    for (int i = 0, ii = 0; ii < getImageCount(); i++, ii++) {
        String file = filenames.get(i);
        while (file == null) file = filenames.get(++i);
        file = sanitizeFile(file, getPathForCurrentId());
        
        if (file.indexOf(File.separator) != -1) {
            tiffPath = file.substring(0, file.lastIndexOf(File.separator));
        } else {
            tiffPath = file;
        }
        
        processIndividualTiffFile(file, tiffPath, ii, ms0, values, baseKeys);
    }
    
    processMetadataValues(values, baseKeys);
    
    if (tiffs.size() != getImageCount()) {
        ms0.imageCount = tiffs.size();
    }
    
    usedFiles = new ArrayList<>();
    if (tiffPath != null) {
        populateUsedFiles(tiffPath);
    }
}

private void processIndividualTiffFile(String file, String tiffPath, int index, CoreMetadata ms0,
        Map<String, String> values, List<String> baseKeys) throws FormatException, IOException {
    Location ptyFile = new Location(file);
    if (!isOIB && !ptyFile.exists()) {
        handleMissingPtyFile(file, tiffPath, index);
    } else if (!isOIB) {
        file = ptyFile.getAbsolutePath();
    }
    
    IniList pty = getIniFile(file);
    IniTable fileInfo = pty.getTable("File Info");
    file = sanitizeValue(fileInfo.get("DataName"));
    
    if (!isPreviewName(file)) {
        processTiffFileName(file, tiffPath);
    }
    
    PlaneData plane = new PlaneData();
    processPlaneAxes(pty, plane, ms0);
    planes.add(plane);
    
    IniTable acquisition = pty.getTable("Acquisition Parameters Common");
    if (acquisition != null) {
        updateAcquisitionParameters(acquisition, ms0);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        collectMetadataValues(pty, index, values, baseKeys);
    }
}

private void handleMissingPtyFile(String file, String tiffPath, int index) {
    LOGGER.warn("Could not find .pty file ({}); guessing at the corresponding TIFF file.", file);
    String tiff = replaceExtension(file, "pty", "tif");
    Location tiffFile = new Location(tiff);
    if (tiffFile.exists()) {
        tiffs.add(index, tiffFile.getAbsolutePath());
    }
}

private void processTiffFileName(String file, String tiffPath) {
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

private void processPlaneAxes(IniList pty, PlaneData plane, CoreMetadata ms0) {
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = pty.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
        
        switch (dim) {
            case 2:
                if (addAxis && ms0.dimensionOrder.indexOf('C') == -1) {
                    ms0.dimensionOrder += 'C';
                }
                break;
            case 3:
                if (addAxis && ms0.dimensionOrder.indexOf('Z') == -1) {
                    ms0.dimensionOrder += 'Z';
                }
                final Double number = Double.valueOf(axis.get("AbsPositionValue"));
                plane.positionZ = new Length(number, UNITS.REFERENCEFRAME);
                break;
            case 4:
                if (addAxis && ms0.dimensionOrder.indexOf('T') == -1) {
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
    } catch (NumberFormatException e) {  }
    
    try {
        String yPos = axis.get("AbsPositionValueY");
        if (yPos != null) {
            final Double number = Double.valueOf(yPos);
            plane.positionY = new Length(number, UNITS.REFERENCEFRAME);
        }
    } catch (NumberFormatException e) {  }
}

private void updateAcquisitionParameters(IniTable acquisition, CoreMetadata ms0) {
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

private void collectMetadataValues(IniList pty, int index, Map<String, String> values, List<String> baseKeys) {
    for (IniTable table : pty) {
        String[] keys = table.keySet().toArray(new String[table.size()]);
        for (String key : keys) {
            values.put("Image " + index + " : " + key, table.get(key));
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

private void populateUsedFiles(String tiffPath) throws FormatException {
    usedFiles.add(isOIB ? currentId : new Location(currentId).getAbsolutePath());
    if (!isOIB) {
        Location dir = new Location(tiffPath);
        String[] list = dir.list(true);
        if (list != null) {
            for (String item : list) {
                String p = new Location(tiffPath, item).getAbsolutePath();
                String check = p.toLowerCase();
                if (!check.endsWith(".tif") && !check.endsWith(".pty") &&
                    !check.endsWith(".roi") && !check.endsWith(".lut") &&
                    !check.endsWith(".bmp")) {
                    continue;
                }
                usedFiles.add(p);
            }
        }
    }
}

private void processThumbnailAndLookupTables() throws FormatException, IOException {
    processThumbnail();
    initializeLookupTables();
    processIfds();
}

private void processThumbnail() {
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

private void processIfds() throws FormatException, IOException {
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
                plane.close();
            }
        }
    }
}