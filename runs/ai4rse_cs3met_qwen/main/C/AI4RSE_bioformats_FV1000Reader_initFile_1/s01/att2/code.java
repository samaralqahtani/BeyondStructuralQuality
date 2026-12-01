protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);
    parser.setCommentDelimiter(null);
    isOIB = checkSuffix(id, OIB_SUFFIX);
    
    if (isOIB) {
        initPOIService();
    }

    boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
    initializeCollections();
    
    String oifName = setupOIFName(id, mappedOIF);
    String path = setupBasePath(oifName, mappedOIF);

    validateOIFFile(oifName);
    initializeArrays();
    
    SortedMap<Integer, String> previewFileNames = new TreeMap<>();
    boolean laserEnabled = true;

    IniList f = getIniFile(oifName);
    processSaveInfo(f, path, previewFileNames);
    
    if (filenames.isEmpty()) addPtyFiles();
    
    processAxisParameters(f);
    processReferenceParameters(f);
    processLaserParameters(f, laserEnabled);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processChannelParameters(f);
        processIlluminationParameters(f);
        HashMap<String, String> iniMap = f.flattenIntoHashMap();
        metadata.putAll(iniMap);
    }

    LOGGER.info("Initializing helper readers");
    processPreviewSeries(path);
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = filenames.size();
    tiffs = new ArrayList<>(getImageCount());

    thumbReader = new BMPReader();
    if (thumbId != null) {
        thumbId = replaceExtension(thumbId, "pty", "bmp");
        thumbId = sanitizeFile(thumbId, path);
    }

    LOGGER.info("Reading additional metadata");
    readAdditionalMetadata(path, mappedOIF, oifName);
    
    if (tiffs.size() != getImageCount()) {
        ms0.imageCount = tiffs.size();
    }

    usedFiles = new ArrayList<>();
    populateUsedFiles(path, mappedOIF, oifName);
    
    LOGGER.info("Populating metadata");
    calculateAxisSize(ms0);
    
    ms0.pixelType = FormatTools.pixelTypeFromBytes(imageDepth, false, false);
    setupThumbnailMapping();
    
    initializeLookupTable();
    initializeIFDs();
    
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    formatCreationDate();
    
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

private void initializeCollections() {
    wavelengths = new ArrayList<>();
    illuminations = new ArrayList<>();
    channels = new ArrayList<>();
    planes = new ArrayList<>();
}

private String setupOIFName(String id, boolean mappedOIF) throws FormatException, IOException {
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

private String setupBasePath(String oifName, boolean mappedOIF) {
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
}

private void processSaveInfo(IniList f, String path, SortedMap<Integer, String> previewFileNames) {
    IniTable saveInfo = f.getTable("ProfileSaveInfo");
    String[] saveKeys = saveInfo.keySet().toArray(new String[saveInfo.size()]);
    
    for (String key : saveKeys) {
        String value = saveInfo.get(key).toString();
        value = sanitizeValue(value).trim();

        if (key.startsWith("IniFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
            filenames.put(Integer.parseInt(key.substring(11)), value);
        } else if (key.startsWith("RoiFileName") && key.indexOf("Thumb") == -1 && !isPreviewName(value)) {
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
            processPreviewFile(path, previewFileNames, key, value);
        }
    }
    
    previewNames.addAll(previewFileNames.values());
}

private void processPreviewFile(String path, SortedMap<Integer, String> previewFileNames, String key, String value) {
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

private void processReferenceParameters(IniList f) {
    IniTable referenceParams = f.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(referenceParams.get("ImageDepth"));
    pixelSizeX = referenceParams.get("WidthConvertValue");
    pixelSizeY = referenceParams.get("HeightConvertValue");
    String ripValidBitCounts = referenceParams.get("ValidBitCounts");
    if (ripValidBitCounts != null) {
        validBits = Integer.parseInt(ripValidBitCounts);
    }
}

private void processLaserParameters(IniList f, boolean laserEnabled) {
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

private void processChannelParameters(IniList f) {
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

private void processIlluminationParameters(IniList f) {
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

private void processPreviewSeries(String path) throws FormatException, IOException {
    if (previewNames.size() > 0) {
        final List<String> v = new ArrayList<>();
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

private void readAdditionalMetadata(String path, boolean mappedOIF, String oifName) throws FormatException, IOException {
    String tiffPath = null;
    CoreMetadata ms0 = core.get(0);
    ms0.dimensionOrder = "XY";

    final Map<String, String> values = new HashMap<>();
    final List<String> baseKeys = new ArrayList<>();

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
            handleMissingPTYFile(file, tiffPath, mappedOIF, oifName, ptyFile, ii);
        } else if (!isOIB) {
            file = ptyFile.getAbsolutePath();
        }

        IniList pty = getIniFile(file);
        processPTYFileInfo(pty, tiffPath, file, ii, ms0, values, baseKeys);
    }

    processMetadataValues(values, baseKeys);
}

private void handleMissingPTYFile(String file, String tiffPath, boolean mappedOIF, String oifName, 
                                 Location ptyFile, int imageIndex) throws FormatException {
    LOGGER.warn("Could not find .pty file ({}); guessing at the corresponding TIFF file.", file);
    String tiff = replaceExtension(file, "pty", "tif");
    Location tiffFile = new Location(tiff);
    
    if (tiffFile.exists()) {
        tiffs.add(imageIndex, tiffFile.getAbsolutePath());
        return;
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
}

private void processPTYFileInfo(IniList pty, String tiffPath, String file, int imageIndex, 
                               CoreMetadata ms0, Map<String, String> values, List<String> baseKeys) 
                               throws FormatException, IOException {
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
        tiffs.add(imageIndex, file);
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
        collectMetadataValues(pty, imageIndex, values, baseKeys);
    }
}

private void processAxisData(IniList pty, PlaneData plane, CoreMetadata ms0) {
    for (int dim = 0; dim < NUM_DIMENSIONS; dim++) {
        IniTable axis = pty.getTable("Axis " + dim + " Parameters");
        if (axis == null) break;
        boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
        
        if (dim == 2) {
            if (addAxis && getDimensionOrder().indexOf('C') == -1) {
                ms0.dimensionOrder += 'C';
            }
        } else if (dim == 3) {
            if (addAxis && getDimensionOrder().indexOf('Z') == -1) {
                ms0.dimensionOrder += 'Z';
            }
            final Double number = Double.valueOf(axis.get("AbsPositionValue"));
            plane.positionZ = new Length(number, UNITS.REFERENCEFRAME);
        } else if (dim == 4) {
            if (addAxis && getDimensionOrder().indexOf('T') == -1) {
                ms0.dimensionOrder += 'T';
            }
            // divide by 1000, as the position is in milliseconds and DeltaT is in seconds
            plane.deltaT = Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
        } else if (dim == 7) {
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
    }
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

private void collectMetadataValues(IniList pty, int imageIndex, Map<String, String> values, List<String> baseKeys) {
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

private void populateUsedFiles(String path, boolean mappedOIF, String oifName) throws FormatException {
    if (path != null) {
        usedFiles.add(isOIB ? currentId : oifName);
        if (!isOIB) {
            Location dir = new Location(path);
            if (!mappedOIF && !dir.exists()) {
                throw new FormatException("Required directory " + path + " was not found.");
            }
            String[] list = mappedOIF ?
                Location.getIdMap().keySet().toArray(new String[0]) : dir.list(true);
                
            for (int i = 0; i < list.length; i++) {
                if (mappedOIF) {
                    usedFiles.add(list[i]);
                } else {
                    String p = new Location(path, list[i]).getAbsolutePath();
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
            if (code[i].equals("C")) realChannels = ss;
        }
    }

    if (getSizeZ() == 0) ms0.sizeZ = 1;
    if (getSizeC() == 0) ms0.sizeC = 1;
    if (getSizeT() == 0) ms0.sizeT = 1;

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

private void initializeIFDs() throws FormatException, IOException {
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

private void formatCreationDate() {
    if (creationDate != null) {
        creationDate = creationDate.replaceAll("'", "");
        creationDate = DateTools.formatDate(creationDate, DATE_FORMAT);
    }
}