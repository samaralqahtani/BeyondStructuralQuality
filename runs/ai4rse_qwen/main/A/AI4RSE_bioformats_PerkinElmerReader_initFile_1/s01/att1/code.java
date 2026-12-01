protected void initFile(String id) throws FormatException, IOException {
    if (shouldSkipInitialization(id)) return;

    LOGGER.info("Finding HTML companion file");
    
    id = findHtmlFileIfNeeded(id);
    super.initFile(id);

    initializeFileLists();
    
    Location workingDir = getWorkingDirectory(id);
    String workingDirPath = getWorkingDirectoryPath(workingDir);
    String[] fileList = getFileList(id, workingDir, workingDirPath);

    LOGGER.info("Searching for all metadata companion files");
    
    FileSearchResult searchResult = searchForCompanionFiles(fileList, id, workingDirPath);
    files = searchResult.pixelsFiles.toArray(new PixelsFile[0]);
    
    extCount = calculateExtensionCount();
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount();
    
    processMetadataFiles(searchResult, workingDirPath);
    
    List<Double> exposureTimes = new ArrayList<>();
    List<Double> zPositions = new ArrayList<>();
    List<Double> emWaves = new ArrayList<>();
    List<Double> exWaves = new ArrayList<>();
    
    parseMetadataValues(searchResult.htmFile, exposureTimes, zPositions, emWaves, exWaves);
    
    populateCoreMetadata(ms0);
    populateMetadataStore(exposureTimes, zPositions, emWaves, exWaves);
}

private boolean shouldSkipInitialization(String id) {
    return currentId != null && (id.equals(currentId) || isUsedFile(id));
}

private String findHtmlFileIfNeeded(String id) throws IOException {
    if (checkSuffix(id, HTM_SUFFIX)) {
        return id;
    }
    
    Location parent = new Location(id).getAbsoluteFile().getParentFile();
    String[] ls = parent.list();
    for (String file : ls) {
        if (checkSuffix(file, HTM_SUFFIX) && !file.startsWith(".")) {
            return new Location(parent.getAbsolutePath(), file).getAbsolutePath();
        }
    }
    return id;
}

private void initializeFileLists() {
    allFiles = new ArrayList<String>();
}

private Location getWorkingDirectory(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    return workingDir == null ? new Location(".") : workingDir;
}

private String getWorkingDirectoryPath(Location workingDir) {
    String workingDirPath = workingDir.getPath();
    return workingDirPath.equals("") ? "" : workingDirPath + File.separator;
}

private String[] getFileList(String id, Location workingDir, String workingDirPath) throws IOException {
    String[] ls = workingDir.list(true);
    if (!new Location(id).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    return ls;
}

private static class FileSearchResult {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
    final List<PixelsFile> pixelsFiles = new ArrayList<>();
}

private FileSearchResult searchForCompanionFiles(String[] fileList, String id, String workingDirPath) 
        throws IOException {
    FileSearchResult result = new FileSearchResult();
    
    String check = extractFileNameWithoutExtension(id);
    String prefix = null;
    
    Arrays.sort(fileList);
    
    for (int i = 0; i < fileList.length; i++) {
        String fileName = fileList[i];
        
        // Process file extension
        int dotIndex = fileName.lastIndexOf(".");
        while (dotIndex == -1 && i < fileList.length - 1) {
            i++;
            dotIndex = fileList[i].lastIndexOf(".");
        }
        
        String fileNameWithoutExt = dotIndex < 0 ? fileName : fileName.substring(0, dotIndex);
        
        if (matchesFilePattern(fileNameWithoutExt, check, prefix)) {
            prefix = fileName.substring(0, dotIndex);
            updateCompanionFileReferences(result, fileName);
            
            PixelsFile pixelFile = createPixelFile(fileName, workingDirPath, dotIndex);
            result.pixelsFiles.add(pixelFile);
        }
    }
    
    return result;
}

private String extractFileNameWithoutExtension(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private boolean matchesFilePattern(String fileNameWithoutExt, String check, String prefix) {
    return fileNameWithoutExt.startsWith(check) || 
           check.startsWith(fileNameWithoutExt) ||
           (prefix != null && fileNameWithoutExt.startsWith(prefix));
}

private void updateCompanionFileReferences(FileSearchResult result, String fileName) {
    if (result.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) result.cfgFile = fileName;
    if (result.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) result.anoFile = fileName;
    if (result.recFile == null && checkSuffix(fileName, REC_SUFFIX)) result.recFile = fileName;
    if (result.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) result.timFile = fileName;
    if (result.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) result.csvFile = fileName;
    if (result.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) result.zpoFile = fileName;
    if (result.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) result.htmFile = fileName;
}

private PixelsFile createPixelFile(String fileName, String workingDirPath, int dotIndex) 
        throws IOException {
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;
    
    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
        processTiffFile(f, fileName, dotIndex);
    } else {
        processNonTiffFile(f, fileName, dotIndex);
    }
    
    return f;
}

private void processTiffFile(PixelsFile f, String fileName, int dotIndex) {
    if (dotIndex - 4 >= 0 && dotIndex - 4 < fileName.length() && 
        fileName.charAt(dotIndex - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dotIndex - 3, dotIndex));
    } else {
        f.firstIndex = -1;
    }
    
    if (dotIndex - 9 >= 0 && dotIndex - 9 < fileName.length() && 
        fileName.charAt(dotIndex - 9) == '_') {
        f.extIndex = Integer.parseInt(fileName.substring(dotIndex - 8, dotIndex - 4));
    } else {
        f.firstIndex = -1;
        f.extIndex = 0;
    }
}

private void processNonTiffFile(PixelsFile f, String fileName, int dotIndex) {
    try {
        if (dotIndex - 4 >= 0 && dotIndex - 4 < fileName.length() && 
            fileName.charAt(dotIndex - 4) == '_') {
            f.firstIndex = Integer.parseInt(fileName.substring(dotIndex - 3, dotIndex));
        } else {
            f.firstIndex = -1;
        }
        
        String ext = dotIndex + 1 < fileName.length() ? fileName.substring(dotIndex + 1) : "";
        f.extIndex = Integer.parseInt(ext, 16);
        isTiff = false;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
    }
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

private void processMetadataFiles(FileSearchResult result, String workingDirPath) {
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

private void parseMetadataValues(String htmFile, List<Double> exposureTimes, 
                                 List<Double> zPositions, List<Double> emWaves, 
                                 List<Double> exWaves) throws IOException {
    if (htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }
    
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    cleanTokens(tokens);
    
    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            parseExposureData(tokens, j, exposureTimes, emWaves, exWaves);
            j--; // Adjust index after processing
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            parseZPositions(tokens, j + 2, zPositions);
        } else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
}

private void cleanTokens(String[] tokens) {
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
}

private void parseExposureData(String[] tokens, int index, List<Double> exposureTimes,
                               List<Double> emWaves, List<Double> exWaves) {
    addGlobalMeta("Camera Data " + tokens[index].charAt(13), tokens[index]);
    
    int ndx = tokens[index].indexOf("Exposure") + 9;
    String exposure = tokens[index].substring(ndx, tokens[index].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);
    
    if (tokens[index].indexOf("nm") != -1) {
        parseWavelengthData(tokens[index], emWaves, exWaves);
    }
}

private void parseWavelengthData(String token, List<Double> emWaves, List<Double> exWaves) {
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

private void parseZPositions(String[] tokens, int startIndex, List<Double> zPositions) {
    for (int q = startIndex; q < tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            } catch (NumberFormatException e) {
                // Ignore invalid numbers
            }
        }
    }
}

private void populateCoreMetadata(CoreMetadata ms0) throws FormatException, IOException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
    
    setPixelType(ms0);
    adjustDimensions(ms0);
    setCoreProperties(ms0);
}

private void setPixelType(CoreMetadata ms0) throws IOException {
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

private void adjustDimensions(CoreMetadata ms0) {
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

private void populateMetadataStore(List<Double> exposureTimes, List<Double> zPositions,
                                   List<Double> emWaves, List<Double> exWaves) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    populateImageMetadata(store);
    populateDetailedMetadata(store, exposureTimes, zPositions, emWaves, exWaves);
}

private void populateImageMetadata(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateDetailedMetadata(MetadataStore store, List<Double> exposureTimes,
                                      List<Double> zPositions, List<Double> emWaves,
                                      List<Double> exWaves) {
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalSizes(store);
        populateInstrumentAndImageLink(store);
        populateLogicalChannels(store, emWaves, exWaves);
        populatePlaneTimingAndStagePositions(store, exposureTimes, zPositions);
    }
}

private void populatePhysicalSizes(MetadataStore store) {
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);
    
    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, 0);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, 0);
    }
}

private void populateInstrumentAndImageLink(MetadataStore store) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateLogicalChannels(MetadataStore store, List<Double> emWaves, List<Double> exWaves) {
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

private void populatePlaneTimingAndStagePositions(MetadataStore store, 
                                                 List<Double> exposureTimes, 
                                                 List<Double> zPositions) {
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