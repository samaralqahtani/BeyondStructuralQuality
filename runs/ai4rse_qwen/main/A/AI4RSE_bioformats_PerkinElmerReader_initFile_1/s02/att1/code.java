protected void initFile(String id) throws FormatException, IOException {
    if (shouldSkipInitialization(id)) return;

    LOGGER.info("Finding HTML companion file");
    
    id = findHtmlFileIfNeeded(id);
    super.initFile(id);

    initializeFileLists();
    
    Location workingDir = getWorkingDirectory(id);
    String workingDirPath = getWorkingDirectoryPath(workingDir);
    String[] fileList = getFileList(id, workingDir);

    LOGGER.info("Searching for all metadata companion files");
    
    FileSearchResult searchResult = searchForCompanionFiles(fileList, id, workingDirPath);
    files = searchResult.pixelsFiles.toArray(new PixelsFile[searchResult.pixelsFiles.size()]);
    
    extCount = countExtensions(files);
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);
    allFiles.addAll(searchResult.allFiles);

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    
    parseMetadataFiles(searchResult, workingDirPath);
    
    MetadataParseResult metadataResult = parseHtmlMetadata(searchResult.htmFile);
    
    parseDetailsForDimensions();
    
    LOGGER.info("Populating metadata");
    
    validateAndSetupImageMetadata(ms0);
    
    populateMetadataStore(ms0, metadataResult, workingDir);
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

private void initializeFileLists() {
    allFiles = new ArrayList<String>();
}

private Location getWorkingDirectory(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    return workingDir;
}

private String getWorkingDirectoryPath(Location workingDir) {
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    return workingDirPath;
}

private String[] getFileList(String id, Location workingDir) throws IOException {
    String[] ls = workingDir.list(true);
    if (!new Location(id).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    return ls;
}

private FileSearchResult searchForCompanionFiles(String[] ls, String id, String workingDirPath) {
    FileSearchResult result = new FileSearchResult();
    
    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null;
    String htmFile = null;

    String check = extractFileNameWithoutExtension(id);
    String prefix = null;

    Arrays.sort(ls);

    for (int i = 0; i < ls.length; i++) {
        FileInfo fileInfo = processFileInfo(ls, i, check, prefix);
        if (fileInfo.shouldProcess) {
            prefix = fileInfo.prefix;
            
            // Update file references
            CompanionFileRefs refs = updateCompanionFileRefs(
                ls[i], cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile);
            cfgFile = refs.cfgFile;
            anoFile = refs.anoFile;
            recFile = refs.recFile;
            timFile = refs.timFile;
            csvFile = refs.csvFile;
            zpoFile = refs.zpoFile;
            htmFile = refs.htmFile;

            PixelsFile pixelFile = createPixelsFile(ls[i], workingDirPath, fileInfo.dot);
            if (pixelFile != null) {
                result.pixelsFiles.add(pixelFile);
            }
        }
    }
    
    result.cfgFile = cfgFile;
    result.anoFile = anoFile;
    result.recFile = recFile;
    result.timFile = timFile;
    result.csvFile = csvFile;
    result.zpoFile = zpoFile;
    result.htmFile = htmFile;
    
    return result;
}

private String extractFileNameWithoutExtension(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private FileInfo processFileInfo(String[] ls, int i, String check, String prefix) {
    FileInfo info = new FileInfo();
    
    int d = ls[i].lastIndexOf(".");
    while (d == -1 && i < ls.length - 1) {
        i++;
        d = ls[i].lastIndexOf(".");
    }
    
    String s = d < 0 ? ls[i] : ls[i].substring(0, d);
    info.dot = d;
    info.shouldProcess = s.startsWith(check) || check.startsWith(s) || 
                         ((prefix != null) && (s.startsWith(prefix)));
    info.prefix = ls[i].substring(0, d);
    
    return info;
}

private CompanionFileRefs updateCompanionFileRefs(String fileName, String cfgFile, 
        String anoFile, String recFile, String timFile, String csvFile, String zpoFile, String htmFile) {
    
    CompanionFileRefs refs = new CompanionFileRefs();
    refs.cfgFile = cfgFile != null ? cfgFile : (checkSuffix(fileName, CFG_SUFFIX) ? fileName : null);
    refs.anoFile = anoFile != null ? anoFile : (checkSuffix(fileName, ANO_SUFFIX) ? fileName : null);
    refs.recFile = recFile != null ? recFile : (checkSuffix(fileName, REC_SUFFIX) ? fileName : null);
    refs.timFile = timFile != null ? timFile : (checkSuffix(fileName, TIM_SUFFIX) ? fileName : null);
    refs.csvFile = csvFile != null ? csvFile : (checkSuffix(fileName, CSV_SUFFIX) ? fileName : null);
    refs.zpoFile = zpoFile != null ? zpoFile : (checkSuffix(fileName, ZPO_SUFFIX) ? fileName : null);
    refs.htmFile = htmFile != null ? htmFile : (checkSuffix(fileName, HTM_SUFFIX) ? fileName : null);
    
    return refs;
}

private PixelsFile createPixelsFile(String fileName, String workingDirPath, int dot) {
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;

    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
        return createTiffPixelsFile(f, fileName, dot);
    } else {
        return createOtherPixelsFile(f, fileName, dot);
    }
}

private PixelsFile createTiffPixelsFile(PixelsFile f, String fileName, int dot) {
    try {
        if (dot - 4 >= 0 && dot - 4 < fileName.length() &&
            fileName.charAt(dot - 4) == '_') {
            f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
        } else {
            f.firstIndex = -1;
        }

        if (dot - 9 >= 0 && dot - 9 < fileName.length() &&
            fileName.charAt(dot - 9) == '_') {
            f.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
        } else {
            f.firstIndex = -1; // This was using 'i' which is not available here
            f.extIndex = 0;
        }
        return f;
    } catch (NumberFormatException e) {
        LOGGER.debug("Failed to parse TIFF file indices", e);
        return null;
    }
}

private PixelsFile createOtherPixelsFile(PixelsFile f, String fileName, int dot) {
    try {
        if (dot - 4 >= 0 && dot - 4 < fileName.length() &&
            fileName.charAt(dot - 4) == '_') {
            f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
        } else {
            f.firstIndex = -1;
        }

        String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
        f.extIndex = Integer.parseInt(ext, 16);
        isTiff = false;
        return f;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return null;
    }
}

private int countExtensions(PixelsFile[] files) {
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
    int imageCount = 0;
    for (PixelsFile f : files) {
        imageCount++;
        if (f.firstIndex < 0 && files.length > extCount) {
            imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return imageCount;
}

private void parseMetadataFiles(FileSearchResult searchResult, String workingDirPath) {
    addUsedFile(workingDirPath, searchResult.cfgFile);
    addUsedFile(workingDirPath, searchResult.anoFile);
    addUsedFile(workingDirPath, searchResult.recFile);
    addUsedFile(workingDirPath, searchResult.timFile);
    if (searchResult.timFile != null) searchResult.timFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, searchResult.csvFile);
    if (searchResult.csvFile != null) searchResult.csvFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, searchResult.zpoFile);
    if (searchResult.zpoFile != null) searchResult.zpoFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, searchResult.htmFile);
    if (searchResult.htmFile != null) searchResult.htmFile = allFiles.get(allFiles.size() - 1);

    if (searchResult.timFile != null) parseTimFile(searchResult.timFile);
    if (searchResult.csvFile != null) parseCSVFile(searchResult.csvFile);
    if (searchResult.zpoFile != null && searchResult.csvFile == null) parseZpoFile(searchResult.zpoFile);
}

private MetadataParseResult parseHtmlMetadata(String htmFile) throws IOException, FormatException {
    MetadataParseResult result = new MetadataParseResult();
    
    if (htmFile != null) {
        String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);

        for (int j = 0; j < tokens.length; j++) {
            if (tokens[j].indexOf('<') != -1) tokens[j] = "";
        }

        for (int j = 0; j < tokens.length - 1; j += 2) {
            if (tokens[j].indexOf("Exposure") != -1) {
                processExposureToken(tokens, j, result);
                j--; // Adjust index due to continue processing
            } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
                processZPositions(tokens, j + 2, result.zPositions);
            } else if (!tokens[j].trim().equals("")) {
                tokens[j] = tokens[j].trim();
                tokens[j + 1] = tokens[j + 1].trim();
                parseKeyValue(tokens[j], tokens[j + 1]);
            }
        }
    } else {
        throw new FormatException("Valid header files not found.");
    }
    
    return result;
}

private void processExposureToken(String[] tokens, int j, MetadataParseResult result) {
    addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);

    int ndx = tokens[j].indexOf("Exposure") + 9;
    String exposure = tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    result.exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (tokens[j].indexOf("nm") != -1) {
        processWavelengths(tokens, j, result);
    }
}

private void processWavelengths(String[] tokens, int j, MetadataParseResult result) {
    int nmIndex = tokens[j].indexOf("nm");
    int paren = tokens[j].lastIndexOf("(", nmIndex);
    int slash = tokens[j].lastIndexOf("/", nmIndex);
    if (slash == -1) slash = nmIndex;
    result.emWaves.add(DataTools.parseDouble(tokens[j].substring(paren + 1, slash).trim()));
    
    if (tokens[j].indexOf("nm", nmIndex + 3) != -1) {
        nmIndex = tokens[j].indexOf("nm", nmIndex + 3);
        paren = tokens[j].lastIndexOf(" ", nmIndex);
        slash = tokens[j].lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex + 2;
        result.exWaves.add(DataTools.parseDouble(tokens[j].substring(paren + 1, slash).trim()));
    }
}

private void processZPositions(String[] tokens, int startIndex, List<Double> zPositions) {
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

private void parseDetailsForDimensions() {
    if (details != null) {
        String[] tokens = details.split("\\s");
        int n = 0;
        for (String token : tokens) {
            if (token.equals("Wavelengths")) core.get(0).sizeC = n;
            else if (token.equals("Frames")) core.get(0).sizeT = n;
            else if (token.equals("Slices")) core.get(0).sizeZ = n;
            try {
                n = Integer.parseInt(token);
            } catch (NumberFormatException e) {
                n = 0;
            }
        }
    }
}

private void validateAndSetupImageMetadata(CoreMetadata ms0) throws FormatException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }

    setupPixelType(ms0);
    normalizeDimensions(ms0);
    setupCoreMetadata(ms0);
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

private void setupCoreMetadata(CoreMetadata ms0) {
    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;
}

private void populateMetadataStore(CoreMetadata ms0, MetadataParseResult metadataResult, 
                                  Location workingDir) throws IOException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, metadataResult, workingDir);
    }
}

private void populateExtendedMetadata(MetadataStore store, MetadataParseResult metadataResult,
                                     Location workingDir) throws IOException {
    populatePhysicalSizes(store);
    populateInstrument(store);
    populateChannels(store, metadataResult);
    populatePlaneData(store, metadataResult, workingDir);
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

private void populateInstrument(MetadataStore store) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateChannels(MetadataStore store, MetadataParseResult metadataResult) {
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        if (i < metadataResult.emWaves.size()) {
            Length em = FormatTools.getEmissionWavelength(metadataResult.emWaves.get(i));
            if (em != null) {
                store.setChannelEmissionWavelength(em, 0, i);
            }
        }
        if (i < metadataResult.exWaves.size()) {
            Length ex = FormatTools.getExcitationWavelength(metadataResult.exWaves.get(i));
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, 0, i);
            }
        }
    }
}

private void populatePlaneData(MetadataStore store, MetadataParseResult metadataResult, 
                              Location workingDir) throws IOException {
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
        
        if (zct[1] < metadataResult.exposureTimes.size() && 
            metadataResult.exposureTimes.get(zct[1]) != null) {
            store.setPlaneExposureTime(new Time(metadataResult.exposureTimes.get(zct[1]), UNITS.SECOND), 0, i);
        }

        if (zct[0] < metadataResult.zPositions.size()) {
            final Double zPosition = metadataResult.zPositions.get(zct[0]);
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

// Helper classes to reduce parameter passing
private static class FileSearchResult {
    List<PixelsFile> pixelsFiles = new ArrayList<>();
    List<String> allFiles = new ArrayList<>();
    String cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile;
}

private static class MetadataParseResult {
    final List<Double> exposureTimes = new ArrayList<>();
    final List<Double> zPositions = new ArrayList<>();
    final List<Double> emWaves = new ArrayList<>();
    final List<Double> exWaves = new ArrayList<>();
}

private static class FileInfo {
    int dot;
    boolean shouldProcess;
    String prefix;
}

private static class CompanionFileRefs {
    String cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile;
}