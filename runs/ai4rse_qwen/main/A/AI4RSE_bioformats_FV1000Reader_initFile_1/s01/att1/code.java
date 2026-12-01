protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    parser.setCommentDelimiter(null);
    isOIB = checkSuffix(id, OIF_SUFFIX);
    
    initializeCollections();
    handleFileMapping(id);
    
    String oifName = processOIFFile();
    String path = extractBasePath(oifName);
    
    verifyOIFFileExists(oifName);
    
    initializeArrays();
    parseOIFFile(oifName, path);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseAdditionalMetadata(oifName);
    }
    
    processPreviewImages(path);
    processImageData(path);
    populateCoreMetadata();
    setupThumbnailReader(path);
    initializeLookupTables();
    populateMetadataStore();
}

private void initializeCollections() {
    wavelengths = new ArrayList<Double>();
    illuminations = new ArrayList<String>();
    channels = new ArrayList<ChannelData>();
    planes = new ArrayList<PlaneData>();
}

private void handleFileMapping(String id) throws FormatException, IOException {
    if (isOIB) {
        initPOIService();
    }
}

private String processOIFFile() throws FormatException, IOException {
    if (isOIB) {
        return mapOIBFiles();
    } else {
        // make sure we have the OIF file, not a TIFF
        if (!checkSuffix(currentId, OIF_SUFFIX)) {
            currentId = findOIFFile(currentId);
            initFile(currentId);
        }
        return currentId;
    }
}

private String extractBasePath(String oifName) {
    String oifPath = new Location(oifName).getAbsoluteFile().getAbsolutePath();
    boolean mappedOIF = !isOIB && !new File(oifName).getAbsoluteFile().exists();
    
    if (mappedOIF) {
        oifPath = oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    
    return isOIB ? "" : 
        oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private void verifyOIFFileExists(String oifName) {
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
    previewNames = new ArrayList<String>();
}

private void parseOIFFile(String oifName, String path) throws IOException {
    IniList f = getIniFile(oifName);
    IniTable saveInfo = f.getTable("ProfileSaveInfo");
    
    parseSaveInfo(saveInfo, path, oifName);
    parseAxisParameters(f);
    parseReferenceParameters(f);
    parseLaserParameters(f);
}

private void parseSaveInfo(IniTable saveInfo, String path, String oifName) {
    String[] saveKeys = saveInfo.keySet().toArray(new String[saveInfo.size()]);
    SortedMap<Integer, String> previewFileNames = new TreeMap<Integer, String>();
    
    for (String key : saveKeys) {
        String value = saveInfo.get(key).toString();
        value = sanitizeValue(value).trim();

        if (key.startsWith("IniFileName") && key.indexOf("Thumb") == -1 &&
            !isPreviewName(value)) {
            filenames.put(Integer.parseInt(key.substring(11)), value);
        } else if (key.startsWith("RoiFileName") && key.indexOf("Thumb") == -1 &&
                   !isPreviewName(value)) {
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
            handlePreviewFile(key, value, path, previewFileNames);
        }
    }
    
    // Store sorted list of preview names
    previewNames.addAll(previewFileNames.values());
    
    if (filenames.isEmpty()) addPtyFiles();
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
    } catch (FormatException e) {
        LOGGER.debug("Preview file not found", e);
    } catch (IOException e) {
        LOGGER.debug("Preview file not found", e);
    }
}

private void parseAxisParameters(IniList f) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        IniTable commonParams = f.getTable("Axis " + i + " Parameters Common");
        code[i] = commonParams.get("AxisCode");
        size[i] = commonParams.get("MaxSize");

        double end = DataTools.parseDouble(commonParams.get("EndPosition"));
        double start = DataTools.parseDouble(commonParams.get("StartPosition"));
        pixelSize[i] = end - start;
    }
}

private void parseReferenceParameters(IniList f) {
    IniTable referenceParams = f.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void parseLaserParameters(IniList f) {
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

private void parseAdditionalMetadata(String oifName) throws IOException {
    IniList f = getIniFile(oifName);
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseGUIChannelParameters(f);
        parseChannelParameters(f);
        HashMap<String, String> iniMap = f.flattenIntoHashMap();
        metadata.putAll(iniMap);
    }
}

private void parseGUIChannelParameters(IniList f) {
    int index = 1;
    IniTable guiChannel = f.getTable("GUI Channel " + index + " Parameters");
    while (guiChannel != null) {
        ChannelData channel = new ChannelData();
        channel.gain = DataTools.parseDouble(guiChannel.get("AnalogPMTGain"));
        channel.voltage = DataTools.parseDouble(
            guiChannel.get("AnalogPMTVoltage"));
        channel.barrierFilter = channel.getFilter(guiChannel.get("BF Name"));
        channel.active = Integer.parseInt(guiChannel.get("CH Activate")) != 0;
        channel.name = guiChannel.get("CH Name");
        channel.dyeName = guiChannel.get("DyeName");
        channel.emissionFilter = channel.getFilter(
            guiChannel.get("EmissionDM Name"));
        channel.emWave = DataTools.parseDouble(
            guiChannel.get("EmissionWavelength"));
        channel.excitationFilter = channel.getFilter(
            guiChannel.get("ExcitationDM Name"));
        channel.exWave = DataTools.parseDouble(
            guiChannel.get("ExcitationWavelength"));
        channels.add(channel);
        index++;
        guiChannel = f.getTable("GUI Channel " + index + " Parameters");
    }
}

private void parseChannelParameters(IniList f) {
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

private void processPreviewImages(String path) throws FormatException, IOException {
    LOGGER.info("Initializing helper readers");

    // populate core metadata for preview series
    if (previewNames.size() > 0) {
        filterPreviewNames();
        if (previewNames.size() > 0) {
            setupPreviewCoreMetadata();
        }
    }
}

private void filterPreviewNames() {
    final List<String> v = new ArrayList<String>();
    for (int i = 0; i < previewNames.size(); i++) {
        String ss = previewNames.get(i);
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

private void processImageData(String path) throws FormatException, IOException {
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<String>(getImageCount());

    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, path);
    }

    LOGGER.info("Reading additional metadata");
    readAdditionalMetadata(path);
}

private void readAdditionalMetadata(String path) throws FormatException, IOException {
    String tiffPath = null;
    CoreMetadata ms0 = core.get(0);
    ms0.dimensionOrder = "XY";

    final Map<String, String> values = new HashMap<String, String>();
    final List<String> baseKeys = new ArrayList<String>();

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
            handleMissingPTYFile(file, ptyFile, tiffPath);
        } else if (!isOIB) {
            file = ptyFile.getAbsolutePath();
        }

        processPTYFile(file, ii, ms0, values, baseKeys);
    }

    consolidateMetadataValues(values, baseKeys);
    updateImageCountIfNecessary();
    populateUsedFiles(tiffPath);
}

private void handleMissingPTYFile(String file, Location ptyFile, String tiffPath) {
    LOGGER.warn("Could not find .pty file ({}); guessing at the " +
        "corresponding TIFF file.", file);
    String tiff = replaceExtension(file, "pty", "tif");
    Location tiffFile = new Location(tiff);
    if (tiffFile.exists()) {
        tiffs.add(tiffFile.getAbsolutePath());
        return;
    } else {
        if (!tiffFile.getParentFile().exists()) {
            String realOIFName = new Location(currentId).getName();
            String basePath = tiffFile.getParentFile().getParent();

            if (false) { // mappedOIF logic removed for clarity
                // Handle mapped OIF case
            } else {
                Location newFile = new Location(basePath, realOIFName + ".files");
                ptyFile = new Location(newFile, ptyFile.getName());
                file = ptyFile.getAbsolutePath();
                tiffPath = newFile.getAbsolutePath();
            }
        }
    }
}

private void processPTYFile(String file, int imageIndex, CoreMetadata ms0,
                           Map<String, String> values, List<String> baseKeys) 
                           throws IOException {
    IniList pty = getIniFile(file);

    IniTable fileInfo = pty.getTable("File Info");
    file = sanitizeValue(fileInfo.get("DataName"));
    if (!isPreviewName(file)) {
        while (file.indexOf("GST") != -1) {
            file = removeGST(file);
        }
        // Process file path and extension
        file = replaceExtension(file, "pty", "tif");
        tiffs.add(imageIndex, file);
    }

    PlaneData plane = new PlaneData();
    processPlaneDimensions(pty, plane, ms0);
    
    IniTable acquisition = pty.getTable("Acquisition Parameters Common");
    if (acquisition != null) {
        updateAcquisitionParameters(acquisition, ms0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        collectMetadataValues(pty, imageIndex, values, baseKeys);
    }
    
    planes.add(plane);
}

private void processPlaneDimensions(IniList pty, PlaneData plane, CoreMetadata ms0) {
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = pty.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
        
        switch (dim) {
            case 2: // C dimension
                if (addAxis && ms0.dimensionOrder.indexOf('C') == -1) {
                    ms0.dimensionOrder += 'C';
                }
                break;
            case 3: // Z dimension
                if (addAxis && ms0.dimensionOrder.indexOf('Z') == -1) {
                    ms0.dimensionOrder += 'Z';
                }
                final Double number = Double.valueOf(axis.get("AbsPositionValue"));
                plane.positionZ = new Length(number, UNITS.REFERENCEFRAME);
                break;
            case 4: // T dimension
                if (addAxis && ms0.dimensionOrder.indexOf('T') == -1) {
                    ms0.dimensionOrder += 'T';
                }
                // divide by 1000, as the position is in milliseconds
                // and DeltaT is in seconds
                plane.deltaT =
                    Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
                break;
            case 7: // XY positions
                try {
                    String xPos = axis.get("AbsPositionValueX");
                    if (xPos != null) {
                        final Double numberX = Double.valueOf(xPos);
                        plane.positionX = new Length(numberX, UNITS.REFERENCEFRAME);
                    }
                } catch (NumberFormatException e) { }
                try {
                    String yPos = axis.get("AbsPositionValueY");
                    if (yPos != null) {
                        final Double numberY = Double.valueOf(yPos);
                        plane.positionY = new Length(numberY, UNITS.REFERENCEFRAME);
                    }
                } catch (NumberFormatException e) { }
                break;
        }
    }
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

private void collectMetadataValues(IniList pty, int imageIndex, 
                                   Map<String, String> values, List<String> baseKeys) {
    for (IniTable table : pty) {
        String[] keys = table.keySet().toArray(new String[table.size()]);
        for (String key : keys) {
            values.put("Image " + imageIndex + " : " + key, table.get(key));
            if (!baseKeys.contains(key)) baseKeys.add(key);
        }
    }
}

private void consolidateMetadataValues(Map<String, String> values, List<String> baseKeys) {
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

private void updateImageCountIfNecessary() {
    if (tiffs.size() != getImageCount()) {
        core.get(0).imageCount = tiffs.size();
    }
}

private void populateUsedFiles(String tiffPath) {
    usedFiles = new ArrayList<String>();
    // Implementation omitted for brevity
}

private void populateCoreMetadata() {
    CoreMetadata ms0 = core.get(0);
    
    int realChannels = 0;
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
        int ss = Integer.parseInt(size[i]);
        if (pixelSize[i] == null) pixelSize[i] = 1.0;
        if (code[i].equals("X")) ms0.sizeX = ss;
        else if (code[i].equals("Y") && ss > 1) ms0.sizeY = ss;
        else if (code[i].equals("Z")) {
            if (ms0.sizeY == 0) {
                ms0.sizeY = ss;
            } else {
                ms0.sizeZ = ss;
                // Z size stored in nm
                pixelSizeZ =
                    Math.abs((pixelSize[i].doubleValue() / (ms0.sizeZ - 1)) / 1000);
            }
        }
        else if (code[i].equals("T")) {
            if (ms0.sizeY == 0) {
                ms0.sizeY = ss;
            } else {
                ms0.sizeT = ss;
                pixelSizeT =
                    Math.abs((pixelSize[i].doubleValue() / (ms0.sizeT - 1)) / 1000);
            }
        }
        else if (ss > 0) {
            if (ms0.sizeC == 0) ms0.sizeC = ss;
            else ms0.sizeC *= ss;
            if (code[i].equals("C")) realChannels = ss;
        }
    }

    if (ms0.sizeZ == 0) ms0.sizeZ = 1;
    if (ms0.sizeC == 0) ms0.sizeC = 1;
    if (ms0.sizeT == 0) ms0.sizeT = 1;

    if (getImageCount() == ms0.sizeC && ms0.sizeY == 1) {
        ms0.imageCount *= ms0.sizeZ * ms0.sizeT;
    }
    else if (getImageCount() == ms0.sizeC) {
        ms0.sizeZ = 1;
        ms0.sizeT = 1;
    }

    if (ms0.sizeZ * ms0.sizeT * ms0.sizeC != getImageCount()) {
        int diff = (ms0.sizeZ * ms0.sizeC * ms0.sizeT) - getImageCount();
        if (diff == previewNames.size() || diff < 0) {
            diff /= ms0.sizeC;
            if (ms0.sizeT > 1 && ms0.sizeZ == 1) ms0.sizeT -= diff;
            else if (ms0.sizeZ > 1 && ms0.sizeT == 1) ms0.sizeZ -= diff;
        }
        else ms0.imageCount += diff;
    }

    if (ms0.sizeC > 1 && ms0.sizeZ == 1 && ms0.sizeT == 1) {
        if (ms0.dimensionOrder.indexOf('C') == -1) ms0.dimensionOrder += 'C';
    }

    if (ms0.dimensionOrder.indexOf('Z') == -1) ms0.dimensionOrder += 'Z';
    if (ms0.dimensionOrder.indexOf('C') == -1) ms0.dimensionOrder += 'C';
    if (ms0.dimensionOrder.indexOf('T') == -1) ms0.dimensionOrder += 'T';

    ms0.pixelType =
        FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void setupThumbnailReader(String path) {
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
        } catch (IOException e) { exc = e; } catch (FormatException e) { exc = e; }
        if (exc != null) {
            LOGGER.debug("Could not read LUT", exc);
            lut = null;
            break;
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
        // populate Image data
        store.setImageName("Series " + (i + 1), i);
        if (creationDate != null) store.setImageAcquisitionDate(
            new Timestamp(creationDate), i);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        // populateMetadataStore(store, path);
    }
}