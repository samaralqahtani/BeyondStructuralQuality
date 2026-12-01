protected void initFile(String id) throws FormatException, IOException {
    if (shouldSkipInitialization(id)) return;

    LOGGER.info("Finding HTML companion file");
    
    id = findHtmlFileIfNeeded(id);
    super.initFile(id);

    initializeAllFilesList();
    
    Location workingDir = getWorkingDirectory(id);
    String workingDirPath = getWorkingDirPath(workingDir);
    String[] fileList = getFileList(id, workingDir);
    
    LOGGER.info("Searching for all metadata companion files");
    
    MetadataFiles metadataFiles = findMetadataFiles(fileList, id, workingDirPath);
    
    files = metadataFiles.pixelsFiles.toArray(new PixelsFile[metadataFiles.pixelsFiles.size()]);
    
    LOGGER.info("Finding image files");
    extCount = calculateExtensionCount();
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount();
    
    tiff = new MinimalTiffReader();
    
    processMetadataFiles(workingDirPath, metadataFiles);
    
    List<MetadataData> metadata = parseMetadata(metadataFiles.htmFile);
    
    parseDetailsForDimensions();
    
    validateAndSetupCoreMetadata(ms0);
    
    populateMetadataStore(metadata);
}

private boolean shouldSkipInitialization(String id) {
    return currentId != null && (id.equals(currentId) || isUsedFile(id));
}

private String findHtmlFileIfNeeded(String id) throws IOException {
    if (!checkSuffix(id, HTM_SUFFIX)) {
        Location parent = new Location(id).getAbsoluteFile().getParentFile();
        String[] ls = parent.list();
        for (String file : ls) {
            if (checkSuffix(file, HTM_SUFFIX) && !file.startsWith(".")) {
                return new Location(parent.getAbsolutePath(), file).getAbsolutePath();
            }
        }
    }
    return id;
}

private void initializeAllFilesList() {
    allFiles = new ArrayList<String>();
}

private Location getWorkingDirectory(String id) throws IOException {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    return workingDir;
}

private String getWorkingDirPath(Location workingDir) {
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    return workingDirPath;
}

private String[] getFileList(String id, Location workingDir) throws IOException {
    String[] ls = workingDir.list(true);
    if (!new Location(id).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    Arrays.sort(ls);
    return ls;
}

private static class MetadataFiles {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
    final List<PixelsFile> pixelsFiles = new ArrayList<PixelsFile>();
}

private MetadataFiles findMetadataFiles(String[] fileList, String id, String workingDirPath) 
        throws IOException {
    MetadataFiles metadataFiles = new MetadataFiles();
    
    String check = extractFileNameWithoutExtension(id);
    String prefix = null;
    
    for (int i = 0; i < fileList.length; i++) {
        String fileName = fileList[i];
        
        if (matchesFilePattern(fileName, check, prefix)) {
            prefix = extractPrefix(fileName);
            
            updateMetadataFileReferences(metadataFiles, fileName);
            
            PixelsFile pixelFile = createPixelFile(fileName, workingDirPath, i);
            if (pixelFile != null) {
                metadataFiles.pixelsFiles.add(pixelFile);
            }
        }
    }
    
    return metadataFiles;
}

private String extractFileNameWithoutExtension(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private boolean matchesFilePattern(String fileName, String check, String prefix) {
    int dotIndex = fileName.lastIndexOf(".");
    String baseName = dotIndex < 0 ? fileName : fileName.substring(0, dotIndex);
    
    return baseName.startsWith(check) || check.startsWith(baseName) ||
           ((prefix != null) && (baseName.startsWith(prefix)));
}

private String extractPrefix(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot >= 0 ? fileName.substring(0, dot) : fileName;
}

private void updateMetadataFileReferences(MetadataFiles metadataFiles, String fileName) {
    if (metadataFiles.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) metadataFiles.cfgFile = fileName;
    if (metadataFiles.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) metadataFiles.anoFile = fileName;
    if (metadataFiles.recFile == null && checkSuffix(fileName, REC_SUFFIX)) metadataFiles.recFile = fileName;
    if (metadataFiles.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) metadataFiles.timFile = fileName;
    if (metadataFiles.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) metadataFiles.csvFile = fileName;
    if (metadataFiles.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) metadataFiles.zpoFile = fileName;
    if (metadataFiles.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) metadataFiles.htmFile = fileName;
}

private PixelsFile createPixelFile(String fileName, String workingDirPath, int index) 
        throws IOException {
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;
    
    try {
        int dot = fileName.lastIndexOf(".");
        
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            parseTiffFileInfo(f, fileName, dot, index);
        } else {
            parseNonTiffFileInfo(f, fileName, dot, index);
        }
        
        return f;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return null;
    }
}

private void parseTiffFileInfo(PixelsFile f, String fileName, int dot, int index) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }

    if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
        f.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    } else {
        f.firstIndex = index;
        f.extIndex = 0;
    }
}

private void parseNonTiffFileInfo(PixelsFile f, String fileName, int dot, int index) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }

    String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    f.extIndex = Integer.parseInt(ext, 16);
    isTiff = false;
}

private int calculateExtensionCount() {
    List<Integer> foundExts = new ArrayList<Integer>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    return foundExts.size();
}

private int calculateImageCount() {
    int count = 0;
    for (PixelsFile f : files) {
        allFiles.add(f.path);
        count++;
        if (f.firstIndex < 0 && files.length > extCount) {
            count += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return count;
}

private void processMetadataFiles(String workingDirPath, MetadataFiles metadataFiles) {
    addUsedFile(workingDirPath, metadataFiles.cfgFile);
    addUsedFile(workingDirPath, metadataFiles.anoFile);
    addUsedFile(workingDirPath, metadataFiles.recFile);
    addUsedFile(workingDirPath, metadataFiles.timFile);
    if (metadataFiles.timFile != null) metadataFiles.timFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, metadataFiles.csvFile);
    if (metadataFiles.csvFile != null) metadataFiles.csvFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, metadataFiles.zpoFile);
    if (metadataFiles.zpoFile != null) metadataFiles.zpoFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, metadataFiles.htmFile);
    if (metadataFiles.htmFile != null) metadataFiles.htmFile = allFiles.get(allFiles.size() - 1);

    if (metadataFiles.timFile != null) parseTimFile(metadataFiles.timFile);
    if (metadataFiles.csvFile != null) parseCSVFile(metadataFiles.csvFile);
    if (metadataFiles.zpoFile != null && metadataFiles.csvFile == null) parseZpoFile(metadataFiles.zpoFile);
}

private static class MetadataData {
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();
}

private MetadataData parseMetadata(String htmFile) throws IOException, FormatException {
    MetadataData metadata = new MetadataData();
    
    if (htmFile != null) {
        String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
        parseHtmlTokens(tokens, metadata);
    } else {
        throw new FormatException("Valid header files not found.");
    }
    
    return metadata;
}

private void parseHtmlTokens(String[] tokens, MetadataData metadata) {
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }

    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            parseExposureData(tokens, j, metadata);
            j--;
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            parseZPositions(tokens, j + 2, metadata);
        } else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
}

private void parseExposureData(String[] tokens, int index, MetadataData metadata) {
    addGlobalMeta("Camera Data " + tokens[index].charAt(13), tokens[index]);

    int ndx = tokens[index].indexOf("Exposure") + 9;
    String exposure = tokens[index].substring(ndx, tokens[index].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    metadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (tokens[index].indexOf("nm") != -1) {
        parseWavelengthData(tokens[index], metadata);
    }
}

private void parseWavelengthData(String token, MetadataData metadata) {
    int nmIndex = token.indexOf("nm");
    int paren = token.lastIndexOf("(", nmIndex);
    int slash = token.lastIndexOf("/", nmIndex);
    if (slash == -1) slash = nmIndex;
    metadata.emWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    
    if (token.indexOf("nm", nmIndex + 3) != -1) {
        nmIndex = token.indexOf("nm", nmIndex + 3);
        paren = token.lastIndexOf(" ", nmIndex);
        slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex + 2;
        metadata.exWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    }
}

private void parseZPositions(String[] tokens, int startIndex, MetadataData metadata) {
    for (int q = startIndex; q < tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                metadata.zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            } catch (NumberFormatException e) {}
        }
    }
}

private void parseDetailsForDimensions() {
    if (details != null) {
        String[] tokens = details.split("\\s");
        int n = 0;
        CoreMetadata ms0 = core.get(0);
        
        for (String token : tokens) {
            if (token.equals("Wavelengths")) ms0.sizeC = n;
            else if (token.equals("Frames")) ms0.sizeT = n;
            else if (token.equals("Slices")) ms0.sizeZ = n;
            try {
                n = Integer.parseInt(token);
            } catch (NumberFormatException e) { n = 0; }
        }
    }
}

private void validateAndSetupCoreMetadata(CoreMetadata ms0) throws FormatException, IOException {
    LOGGER.info("Populating metadata");

    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }

    setupPixelType(ms0);
    normalizeDimensions(ms0);
    setCoreMetadataProperties(ms0);
}

private void setupPixelType(CoreMetadata ms0) throws IOException {
    if (isTiff) {
        tiff.setId(getFile(0));
        ms0.pixelType = tiff.getPixelType();
    } else {
        int bpp = 0;
        try (RandomAccessInputStream tmp = new RandomAccessInputStream(getFile(0))) {
            bpp = (int) (tmp.length() - 6) / (getSizeX() * getSizeY());
        }
        if (bpp % 3 == 0) bpp /= 3;
        ms0.pixelType = FormatTools.pixelTypeFromBytes(bpp, false, false);
    }
}

private void normalizeDimensions(CoreMetadata ms0) {
    if (getSizeZ() <= 0) ms0.sizeZ = 1;
    if (getSizeC() <= 0) ms0.sizeC = 1;

    if (getSizeT() <= 0 || getImageCount() % (getSizeZ() * getSizeC()) == 0) {
        ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
    } else {
        ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
        if (getImageCount() > files.length) {
            ms0.imageCount = files.length;
            ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
        }
    }

    if (getImageCount() != getSizeZ() * getSizeC() * getSizeT()) {
        ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
    }

    if (!isTiff && extCount > getSizeT()) {
        extCount = getSizeT() * getSizeC();
    }
}

private void setCoreMetadataProperties(CoreMetadata ms0) {
    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;
}

private void populateMetadataStore(MetadataData metadata) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    populateImageElement(store);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDimensions(store);
        populateLogicalChannel(store, metadata);
        populatePlaneTimingAndStagePosition(store, metadata);
    }
}

private void populateImageElement(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateDimensions(MetadataStore store) {
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, 0);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, 0);
    }

    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateLogicalChannel(MetadataStore store, MetadataData metadata) {
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        if (i < metadata.emWaves.size()) {
            Length em = FormatTools.getEmissionWavelength(metadata.emWaves.get(i));
            if (em != null) {
                store.setChannelEmissionWavelength(em, 0, i);
            }
        }
        if (i < metadata.exWaves.size()) {
            Length ex = FormatTools.getExcitationWavelength(metadata.exWaves.get(i));
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, 0, i);
            }
        }
    }
}

private void populatePlaneTimingAndStagePosition(MetadataStore store, MetadataData metadata) {
    long start = 0, end = 0;
    if (startTime != null) {
        start = DateTools.getTime(startTime, DATE_FORMAT);
    }
    if (finishTime != null) {
        end = DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);
    }

    double secondsPerPlane = (double) (end - start) / getImageCount() / 1000;

    for (int i = 0; i < getImageCount(); i++) {
        int[] zct = getZCTCoords(i);
        store.setPlaneDeltaT(new Time(i * secondsPerPlane, UNITS.SECOND), 0, i);
        if (zct[1] < metadata.exposureTimes.size() && metadata.exposureTimes.get(zct[1]) != null) {
            store.setPlaneExposureTime(new Time(metadata.exposureTimes.get(zct[1]), UNITS.SECOND), 0, i);
        }

        if (zct[0] < metadata.zPositions.size()) {
            final Double zPosition = metadata.zPositions.get(zct[0]);
            final Length xl = new Length(0d, UNITS.REFERENCEFRAME);
            final Length yl = new Length(0d, UNITS.REFERENCEFRAME);
            final Length zl;
            if (zPosition == null) {
                zl = null;
            } else {
                zl = new Length(zPosition, UNITS.REFERENCEFRAME);
            }
            store.setPlanePositionX(xl, 0, i);
            store.setPlanePositionY(yl, 0, i);
            store.setPlanePositionZ(zl, 0, i);
        }
    }
}