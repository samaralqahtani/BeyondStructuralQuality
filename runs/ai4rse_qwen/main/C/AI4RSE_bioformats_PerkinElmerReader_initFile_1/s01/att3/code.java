protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    id = findHtmlFile(id);
    super.initFile(id);
    
    initializeWorkingDirectory(id);
    findAllFiles();
    parseMetadataFiles();
    parseHtmlMetadata();
    parseDetailsForDimensions();
    populateCoreMetadata();
    populateMetadataStore();
}

private String findHtmlFile(String id) throws FormatException, IOException {
    if (checkSuffix(id, HTM_SUFFIX)) {
        return id;
    }
    
    LOGGER.info("Finding HTML companion file");
    Location parent = new Location(id).getAbsoluteFile().getParentFile();
    String[] ls = parent.list();
    for (String file : ls) {
        if (checkSuffix(file, HTM_SUFFIX) && !file.startsWith(".")) {
            return new Location(parent.getAbsolutePath(), file).getAbsolutePath();
        }
    }
    return id;
}

private void initializeWorkingDirectory(String id) throws IOException {
    allFiles = new ArrayList<String>();
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    
    String[] ls = workingDir.list(true);
    if (!new Location(id).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
        workingDirPath = "";
    }
    
    // Store working directory info as instance variables if needed elsewhere
}

private void findAllFiles() {
    LOGGER.info("Searching for all metadata companion files");
    
    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null;
    String htmFile = null;
    
    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();
    
    // locate appropriate files
    String[] fileNames = getSortedFileList();
    String checkPrefix = getFileCheckPrefix();
    String prefix = null;
    
    for (int i = 0; i < fileNames.length; i++) {
        String fileName = fileNames[i];
        int dot = fileName.lastIndexOf(".");
        String baseName = dot < 0 ? fileName : fileName.substring(0, dot);
        
        if (baseName.startsWith(checkPrefix) || checkPrefix.startsWith(baseName) ||
            ((prefix != null) && (baseName.startsWith(prefix)))) {
            
            prefix = fileName.substring(0, dot);
            updateFileTypeReferences(fileName, dot, 
                                    cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile);
            
            PixelsFile f = createPixelsFile(fileName, dot);
            if (f != null) {
                tempFiles.add(f);
            }
        }
    }
    
    files = tempFiles.toArray(new PixelsFile[tempFiles.size()]);
    calculateExtensionCount();
}

private String[] getSortedFileList() {
    Location tmpFile = new Location(currentId).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    
    String[] ls = workingDir.list(true);
    if (!new Location(currentId).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    
    Arrays.sort(ls);
    return ls;
}

private String getFileCheckPrefix() {
    int dot = currentId.lastIndexOf(".");
    String check = dot < 0 ? currentId : currentId.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private void updateFileTypeReferences(String fileName, int dot,
                                     String cfgFile, String anoFile, String recFile, 
                                     String timFile, String csvFile, String zpoFile, String htmFile) {
    if (cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) cfgFile = fileName;
    if (anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) anoFile = fileName;
    if (recFile == null && checkSuffix(fileName, REC_SUFFIX)) recFile = fileName;
    if (timFile == null && checkSuffix(fileName, TIM_SUFFIX)) timFile = fileName;
    if (csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) csvFile = fileName;
    if (zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) zpoFile = fileName;
    if (htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) htmFile = fileName;
}

private PixelsFile createPixelsFile(String fileName, int dot) {
    PixelsFile f = new PixelsFile();
    f.path = getWorkingDirectoryPath() + fileName;
    
    try {
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            setTiffFileIndices(f, fileName, dot);
        } else {
            setNonTiffFileIndices(f, fileName, dot);
        }
        return f;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return null;
    }
}

private void setTiffFileIndices(PixelsFile f, String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }
    
    if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
        f.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    } else {
        f.firstIndex = getAllFilesSize(); // Assuming this tracks count
        f.extIndex = 0;
    }
}

private void setNonTiffFileIndices(PixelsFile f, String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }
    
    String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    f.extIndex = Integer.parseInt(ext, 16);
    isTiff = false;
}

private String getWorkingDirectoryPath() {
    Location tmpFile = new Location(currentId).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    return workingDirPath;
}

private int getAllFilesSize() {
    return allFiles != null ? allFiles.size() : 0;
}

private void calculateExtensionCount() {
    LOGGER.info("Finding image files");
    List<Integer> foundExts = new ArrayList<Integer>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    extCount = foundExts.size();
}

private void parseMetadataFiles() throws IOException {
    LOGGER.info("Parsing metadata values");
    String workingDirPath = getWorkingDirectoryPath();
    
    // Add used files
    addUsedFile(workingDirPath, getCfgFile());
    addUsedFile(workingDirPath, getAnoFile());
    addUsedFile(workingDirPath, getRecFile());
    addUsedFile(workingDirPath, getTimFile());
    addUsedFile(workingDirPath, getCsvFile());
    addUsedFile(workingDirPath, getZpoFile());
    addUsedFile(workingDirPath, getHtmFile());
    
    // Parse files
    String timFile = getTimFile();
    String csvFile = getCsvFile();
    String zpoFile = getZpoFile();
    
    if (timFile != null) parseTimFile(timFile);
    if (csvFile != null) parseCSVFile(csvFile);
    if (zpoFile != null && csvFile == null) parseZpoFile(zpoFile);
}

private String getCfgFile() {
    // Implementation would search for CFG file
    return findFileBySuffix(CFG_SUFFIX);
}

private String getAnoFile() {
    // Implementation would search for ANO file
    return findFileBySuffix(ANO_SUFFIX);
}

private String getRecFile() {
    // Implementation would search for REC file
    return findFileBySuffix(REC_SUFFIX);
}

private String getTimFile() {
    // Implementation would search for TIM file
    return findFileBySuffix(TIM_SUFFIX);
}

private String getCsvFile() {
    // Implementation would search for CSV file
    return findFileBySuffix(CSV_SUFFIX);
}

private String getZpoFile() {
    // Implementation would search for ZPO file
    return findFileBySuffix(ZPO_SUFFIX);
}

private String getHtmFile() {
    // Implementation would search for HTM file
    return findFileBySuffix(HTM_SUFFIX);
}

private String findFileBySuffix(String[] suffixes) {
    // Search logic for specific file type
    return null;
}

private void parseHtmlMetadata() throws FormatException, IOException {
    String htmFile = getHtmFile();
    if (htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }
    
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();
    
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    processHtmlTokens(tokens, exposureTimes, zPositions, emWaves, exWaves);
}

private void processHtmlTokens(String[] tokens, 
                              List<Double> exposureTimes, 
                              List<Double> zPositions, 
                              List<Double> emWaves, 
                              List<Double> exWaves) {
    // Clean tokens
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
    
    // Process token pairs
    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureToken(tokens[j], exposureTimes, emWaves, exWaves);
            j--; // Adjust index
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2, zPositions);
        } else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
}

private void processExposureToken(String token, 
                                 List<Double> exposureTimes, 
                                 List<Double> emWaves, 
                                 List<Double> exWaves) {
    addGlobalMeta("Camera Data " + token.charAt(13), token);
    
    int ndx = token.indexOf("Exposure") + 9;
    String exposure = token.substring(ndx, token.indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);
    
    if (token.indexOf("nm") != -1) {
        processWavelengths(token, emWaves, exWaves);
    }
}

private void processWavelengths(String token, 
                               List<Double> emWaves, 
                               List<Double> exWaves) {
    int nmIndex = token.indexOf("nm");
    int paren = token.lastIndexOf("(", nmIndex);
    int slash = token.lastIndexOf("/", nmIndex);
    if (slash == -1) slash = nmIndex;
    emWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    
    if (token.indexOf("nm", nmIndex + 3) != -1) {
        nmIndex = token.indexOf("nm", nmIndex + 3);
        paren = token.lastIndexOf(" ", nmIndex);
        slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex + 2;
        exWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    }
}

private void processZPositions(String[] tokens, int startIndex, List<Double> zPositions) {
    for (int q = startIndex; q < tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            } catch (NumberFormatException e) {}
        }
    }
}

private void parseDetailsForDimensions() {
    CoreMetadata ms0 = core.get(0);
    
    if (details != null) {
        String[] tokens = details.split("\\s");
        int n = 0;
        for (String token : tokens) {
            if (token.equals("Wavelengths")) ms0.sizeC = n;
            else if (token.equals("Frames")) ms0.sizeT = n;
            else if (token.equals("Slices")) ms0.sizeZ = n;
            try {
                n = Integer.parseInt(token);
            } catch (NumberFormatException e) { 
                n = 0; 
            }
        }
    }
}

private void populateCoreMetadata() throws FormatException, IOException {
    LOGGER.info("Populating metadata");
    
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
    
    CoreMetadata ms0 = core.get(0);
    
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
    
    setDimensionSizes(ms0);
    setCoreProperties(ms0);
}

private void setDimensionSizes(CoreMetadata ms0) {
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

private void setCoreProperties(CoreMetadata ms0) {
    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;
}

private void populateMetadataStore() throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    populateImageMetadata(store);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDetailedMetadata(store);
    }
}

private void populateImageMetadata(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateDetailedMetadata(MetadataStore store) {
    populateDimensions(store);
    populateInstrument(store);
    populateChannels(store);
    populatePlaneData(store);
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
}

private void populateInstrument(MetadataStore store) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateChannels(MetadataStore store) {
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        populateChannelWavelengths(store, i);
    }
}

private void populateChannelWavelengths(MetadataStore store, int channelIndex) {
    final List<Double> emWaves = new ArrayList<Double>(); // Would need to store these as instance variables
    final List<Double> exWaves = new ArrayList<Double>();
    
    if (channelIndex < emWaves.size()) {
        Length em = FormatTools.getEmissionWavelength(emWaves.get(channelIndex));
        if (em != null) {
            store.setChannelEmissionWavelength(em, 0, channelIndex);
        }
    }
    if (channelIndex < exWaves.size()) {
        Length ex = FormatTools.getExcitationWavelength(exWaves.get(channelIndex));
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, 0, channelIndex);
        }
    }
}

private void populatePlaneData(MetadataStore store) throws FormatException {
    long start = getStartTimeMillis();
    long end = getEndTimeMillis();
    double secondsPerPlane = (double) (end - start) / getImageCount() / 1000;
    
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    
    for (int i = 0; i < getImageCount(); i++) {
        populatePlaneTiming(store, i, secondsPerPlane, exposureTimes);
        populateStagePosition(store, i, zPositions);
    }
}

private long getStartTimeMillis() {
    if (startTime != null) {
        return DateTools.getTime(startTime, DATE_FORMAT);
    }
    return 0;
}

private long getEndTimeMillis() {
    if (finishTime != null) {
        return DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);
    }
    return 0;
}

private void populatePlaneTiming(MetadataStore store, int planeIndex, 
                                double secondsPerPlane, List<Double> exposureTimes) {
    int[] zct = getZCTCoords(planeIndex);
    store.setPlaneDeltaT(new Time(planeIndex * secondsPerPlane, UNITS.SECOND), 0, planeIndex);
    
    if (zct[1] < exposureTimes.size() && exposureTimes.get(zct[1]) != null) {
        store.setPlaneExposureTime(new Time(exposureTimes.get(zct[1]), UNITS.SECOND), 0, planeIndex);
    }
}

private void populateStagePosition(MetadataStore store, int planeIndex, List<Double> zPositions) {
    int[] zct = getZCTCoords(planeIndex);
    
    if (zct[0] < zPositions.size()) {
        final Double zPosition = zPositions.get(zct[0]);
        final Length xl = new Length(0d, UNITS.REFERENCEFRAME);
        final Length yl = new Length(0d, UNITS.REFERENCEFRAME);
        final Length zl = zPosition == null ? null : new Length(zPosition, UNITS.REFERENCEFRAME);
        
        store.setPlanePositionX(xl, 0, planeIndex);
        store.setPlanePositionY(yl, 0, planeIndex);
        store.setPlanePositionZ(zl, 0, planeIndex);
    }
}