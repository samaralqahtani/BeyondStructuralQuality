protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlCompanionFile(id);
    
    super.initFile(id);

    allFiles = new ArrayList<String>();
    Location workingDir = getWorkingDirectory(id);
    String workingDirPath = getWorkingDirectoryPath(workingDir);
    String[] ls = getDirectoryListing(id, workingDir);

    LOGGER.info("Searching for all metadata companion files");
    
    FileSearchResult searchResult = locateMetadataFiles(ls, id, workingDirPath);
    files = searchResult.tempFiles.toArray(new PixelsFile[searchResult.tempFiles.size()]);
    
    extCount = calculateExtensionCount(files);
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);
    
    collectAllFilePaths(files, allFiles);
    
    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    processMetadataFiles(searchResult, workingDirPath);
    
    MetadataParseResult metadataResult = parseMetadataContent(searchResult.htmFile, ms0);
    
    LOGGER.info("Populating metadata");
    validateAndSetupImageMetadata(ms0);
    
    MetadataStore store = makeFilterMetadata();
    populateMetadataStore(store, ms0, metadataResult);
}

private String findHtmlCompanionFile(String id) throws FormatException, IOException {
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

private Location getWorkingDirectory(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    return workingDir != null ? workingDir : new Location(".");
}

private String getWorkingDirectoryPath(Location workingDir) {
    String workingDirPath = workingDir.getPath();
    return !workingDirPath.equals("") ? workingDirPath + File.separator : "";
}

private String[] getDirectoryListing(String id, Location workingDir) throws IOException {
    if (!new Location(id).exists()) {
        return Location.getIdMap().keySet().toArray(new String[0]);
    }
    return workingDir.list(true);
}

private static class FileSearchResult {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
    List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();
    String prefix = null;
}

private static class MetadataParseResult {
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();
}

private FileSearchResult locateMetadataFiles(String[] ls, String id, String workingDirPath) throws IOException {
    FileSearchResult result = new FileSearchResult();
    
    String check = extractBaseName(id);
    
    Arrays.sort(ls);
    
    for (int i = 0; i < ls.length; i++) {
        String fileName = ls[i];
        
        if (shouldProcessFile(fileName, check, result.prefix)) {
            result.prefix = extractPrefix(fileName);
            
            updateMetadataFileReferences(result, fileName);
            
            PixelsFile f = createPixelsFile(workingDirPath, fileName, i);
            if (f != null) {
                result.tempFiles.add(f);
            }
        }
    }
    
    return result;
}

private String extractBaseName(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private boolean shouldProcessFile(String fileName, String check, String prefix) {
    int dot = fileName.lastIndexOf(".");
    String baseName = dot < 0 ? fileName : fileName.substring(0, dot);
    
    return baseName.startsWith(check) || check.startsWith(baseName) ||
           ((prefix != null) && (baseName.startsWith(prefix)));
}

private String extractPrefix(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot >= 0 ? fileName.substring(0, dot) : fileName;
}

private void updateMetadataFileReferences(FileSearchResult result, String fileName) {
    if (result.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) result.cfgFile = fileName;
    if (result.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) result.anoFile = fileName;
    if (result.recFile == null && checkSuffix(fileName, REC_SUFFIX)) result.recFile = fileName;
    if (result.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) result.timFile = fileName;
    if (result.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) result.csvFile = fileName;
    if (result.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) result.zpoFile = fileName;
    if (result.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) result.htmFile = fileName;
}

private PixelsFile createPixelsFile(String workingDirPath, String fileName, int index) throws IOException {
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;
    
    try {
        int dot = fileName.lastIndexOf(".");
        f.firstIndex = parseFirstIndex(fileName, dot);
        f.extIndex = parseExtIndex(fileName, dot, index);
        return f;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return null;
    }
}

private int parseFirstIndex(String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        return Integer.parseInt(fileName.substring(dot - 3, dot));
    }
    return -1;
}

private int parseExtIndex(String fileName, int dot, int index) throws IOException {
    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
        if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
            return Integer.parseInt(fileName.substring(dot - 8, dot - 4));
        } else {
            return 0;
        }
    } else {
        String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
        return Integer.parseInt(ext, 16);
    }
}

private int calculateExtensionCount(PixelsFile[] files) {
    LOGGER.info("Finding image files");
    List<Integer> foundExts = new ArrayList<Integer>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    return foundExts.size();
}

private int calculateImageCount(PixelsFile[] files, int extCount) {
    int count = 0;
    for (PixelsFile f : files) {
        count++;
        if (f.firstIndex < 0 && files.length > extCount) {
            count += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return count;
}

private void collectAllFilePaths(PixelsFile[] files, List<String> allFiles) {
    for (PixelsFile f : files) {
        allFiles.add(f.path);
    }
}

private void processMetadataFiles(FileSearchResult result, String workingDirPath) throws IOException {
    addUsedFile(workingDirPath, result.cfgFile);
    addUsedFile(workingDirPath, result.anoFile);
    addUsedFile(workingDirPath, result.recFile);
    addUsedFile(workingDirPath, result.timFile);
    if (result.timFile != null) result.timFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, result.csvFile);
    if (result.csvFile != null) result.csvFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, result.zpoFile);
    if (result.zpoFile != null) result.zpoFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, result.htmFile);
    if (result.htmFile != null) result.htmFile = allFiles.get(allFiles.size() - 1);

    if (result.timFile != null) parseTimFile(result.timFile);
    if (result.csvFile != null) parseCSVFile(result.csvFile);
    if (result.zpoFile != null && result.csvFile == null) parseZpoFile(result.zpoFile);
}

private MetadataParseResult parseMetadataContent(String htmFile, CoreMetadata ms0) throws FormatException, IOException {
    MetadataParseResult metadataResult = new MetadataParseResult();

    if (htmFile != null) {
        String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
        cleanTokens(tokens);
        
        for (int j = 0; j < tokens.length - 1; j += 2) {
            if (tokens[j].contains("Exposure")) {
                processExposureToken(tokens, j, metadataResult.exposureTimes, metadataResult.emWaves, metadataResult.exWaves);
                j--; // Adjust for loop increment
            } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
                processZPositions(tokens, j + 2, metadataResult.zPositions);
            } else if (!tokens[j].trim().isEmpty()) {
                parseKeyValue(tokens[j].trim(), tokens[j + 1].trim());
            }
        }
    } else {
        throw new FormatException("Valid header files not found.");
    }

    parseDetailsForDimensions(details, ms0);
    return metadataResult;
}

private void cleanTokens(String[] tokens) {
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
}

private void processExposureToken(String[] tokens, int j, List<Double> exposureTimes, 
                                 List<Double> emWaves, List<Double> exWaves) {
    addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
    
    int ndx = tokens[j].indexOf("Exposure") + 9;
    String exposure = tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);
    
    if (tokens[j].indexOf("nm") != -1) {
        processWaveLengths(tokens[j], emWaves, exWaves);
    }
}

private void processWaveLengths(String token, List<Double> emWaves, List<Double> exWaves) {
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

private void parseDetailsForDimensions(String details, CoreMetadata ms0) {
    if (details != null) {
        String[] tokens = details.split("\\s");
        int n = 0;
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

private void validateAndSetupImageMetadata(CoreMetadata ms0) throws FormatException, IOException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }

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

    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;

    if (getImageCount() != getSizeZ() * getSizeC() * getSizeT()) {
        ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
    }

    if (!isTiff && extCount > getSizeT()) {
        extCount = getSizeT() * getSizeC();
    }
}

private void populateMetadataStore(MetadataStore store, CoreMetadata ms0, MetadataParseResult metadataResult) throws FormatException {
    MetadataTools.populatePixels(store, this, true);

    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalDimensions(store);
        populateInstrumentData(store);
        populateChannelData(store, metadataResult.emWaves, metadataResult.exWaves);
        populatePlaneTimingAndStagePosition(store, metadataResult.exposureTimes, metadataResult.zPositions);
    }
}

private void populatePhysicalDimensions(MetadataStore store) throws FormatException {
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, 0);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, 0);
    }
}

private void populateInstrumentData(MetadataStore store) throws FormatException {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateChannelData(MetadataStore store, List<Double> emWaves, List<Double> exWaves) throws FormatException {
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        if (i < emWaves.size()) {
            Length em = FormatTools.getEmissionWavelength(emWaves.get(i));
            if (em != null) {
                store.setChannelEmissionWavelength(em, 0, i);
            }
        }
        if (i < exWaves.size()) {
            Length ex = FormatTools.getExcitationWavelength(exWaves.get(i));
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, 0, i);
            }
        }
    }
}

private void populatePlaneTimingAndStagePosition(MetadataStore store, List<Double> exposureTimes, List<Double> zPositions) throws FormatException {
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
        
        if (zct[1] < exposureTimes.size() && exposureTimes.get(zct[1]) != null) {
            store.setPlaneExposureTime(new Time(exposureTimes.get(zct[1]), UNITS.SECOND), 0, i);
        }

        if (zct[0] < zPositions.size()) {
            final Double zPosition = zPositions.get(zct[0]);
            final Length xl = new Length(0d, UNITS.REFERENCEFRAME);
            final Length yl = new Length(0d, UNITS.REFERENCEFRAME);
            final Length zl = zPosition != null ? new Length(zPosition, UNITS.REFERENCEFRAME) : null;
            
            store.setPlanePositionX(xl, 0, i);
            store.setPlanePositionY(yl, 0, i);
            store.setPlanePositionZ(zl, 0, i);
        }
    }
}