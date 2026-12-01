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
    
    FileSearchResult searchResult = searchForMetadataFiles(ls, id, workingDirPath);
    files = searchResult.files;

    extCount = countUniqueExtensions(files);
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);

    collectAllFiles(files, allFiles);

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    processMetadataFiles(searchResult, workingDirPath);

    List<MetadataTokens> parsedData = parseHtmlMetadata(searchResult.htmFile);
    
    parseDetailsForDimensions(details, ms0);

    LOGGER.info("Populating metadata");
    validateAndSetupImageMetadata(ms0);

    populateMetadataStore(store, parsedData, ms0);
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

private FileSearchResult searchForMetadataFiles(String[] ls, String id, String workingDirPath) {
    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null;
    String htmFile = null;
    String prefix = extractPrefix(id);
    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();

    Arrays.sort(ls);

    for (int i = 0; i < ls.length; i++) {
        FileMatchResult match = checkFileMatch(ls, i, id, prefix);
        if (match.matches) {
            prefix = match.prefix;
            
            // Update file references
            cfgFile = updateFileReference(cfgFile, ls[i], CFG_SUFFIX);
            anoFile = updateFileReference(anoFile, ls[i], ANO_SUFFIX);
            recFile = updateFileReference(recFile, ls[i], REC_SUFFIX);
            timFile = updateFileReference(timFile, ls[i], TIM_SUFFIX);
            csvFile = updateFileReference(csvFile, ls[i], CSV_SUFFIX);
            zpoFile = updateFileReference(zpoFile, ls[i], ZPO_SUFFIX);
            htmFile = updateFileReference(htmFile, ls[i], HTM_SUFFIX);

            PixelsFile f = createPixelsFile(ls[i], workingDirPath, i);
            tempFiles.add(f);
        }
    }

    FileSearchResult result = new FileSearchResult();
    result.files = tempFiles.toArray(new PixelsFile[tempFiles.size()]);
    result.cfgFile = cfgFile;
    result.anoFile = anoFile;
    result.recFile = recFile;
    result.timFile = timFile;
    result.csvFile = csvFile;
    result.zpoFile = zpoFile;
    result.htmFile = htmFile;
    return result;
}

private String extractPrefix(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private FileMatchResult checkFileMatch(String[] ls, int i, String id, String prefix) {
    int d = ls[i].lastIndexOf(".");
    while (d == -1 && i < ls.length - 1) {
        i++;
        d = ls[i].lastIndexOf(".");
    }
    
    String s = d < 0 ? ls[i] : ls[i].substring(0, d);
    String check = extractPrefix(id);
    
    boolean matches = s.startsWith(check) || check.startsWith(s) || 
                     ((prefix != null) && (s.startsWith(prefix)));
                     
    FileMatchResult result = new FileMatchResult();
    result.matches = matches;
    result.prefix = d >= 0 ? ls[i].substring(0, d) : null;
    return result;
}

private String updateFileReference(String currentFile, String newFile, String[] suffixes) {
    if (currentFile == null && checkSuffix(newFile, suffixes)) {
        return newFile;
    }
    return currentFile;
}

private PixelsFile createPixelsFile(String fileName, String workingDirPath, int index) {
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;
    
    int dot = fileName.lastIndexOf(".");
    
    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
        parseTiffFileIndices(f, fileName, dot, index);
    } else {
        parseNonTiffFileIndices(f, fileName, dot, index);
    }
    
    return f;
}

private void parseTiffFileIndices(PixelsFile f, String fileName, int dot, int index) {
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

private void parseNonTiffFileIndices(PixelsFile f, String fileName, int dot, int index) {
    try {
        if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
            f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
        } else {
            f.firstIndex = -1;
        }

        String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
        f.extIndex = Integer.parseInt(ext, 16);
        isTiff = false;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
    }
}

private int countUniqueExtensions(PixelsFile[] files) {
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

private void collectAllFiles(PixelsFile[] files, List<String> allFiles) {
    for (PixelsFile f : files) {
        allFiles.add(f.path);
    }
}

private void processMetadataFiles(FileSearchResult searchResult, String workingDirPath) {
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

private List<MetadataTokens> parseHtmlMetadata(String htmFile) throws IOException {
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();

    if (htmFile != null) {
        String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
        
        for (int j = 0; j < tokens.length; j++) {
            if (tokens[j].indexOf('<') != -1) tokens[j] = "";
        }

        for (int j = 0; j < tokens.length - 1; j += 2) {
            if (tokens[j].indexOf("Exposure") != -1) {
                addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
                processExposureToken(tokens[j], exposureTimes, emWaves, exWaves);
                j--;
            } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
                processZPositions(tokens, j + 2, zPositions);
            } else if (!tokens[j].trim().equals("")) {
                tokens[j] = tokens[j].trim();
                tokens[j + 1] = tokens[j + 1].trim();
                parseKeyValue(tokens[j], tokens[j + 1]);
            }
        }
    } else {
        throw new FormatException("Valid header files not found.");
    }
    
    MetadataTokens metadata = new MetadataTokens();
    metadata.exposureTimes = exposureTimes;
    metadata.zPositions = zPositions;
    metadata.emWaves = emWaves;
    metadata.exWaves = exWaves;
    return Arrays.asList(metadata);
}

private void processExposureToken(String token, List<Double> exposureTimes, 
                                 List<Double> emWaves, List<Double> exWaves) {
    int ndx = token.indexOf("Exposure") + 9;
    String exposure = token.substring(ndx, token.indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (token.indexOf("nm") != -1) {
        processWaveLengths(token, emWaves, exWaves);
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

private void populateMetadataStore(MetadataStore store, List<MetadataTokens> parsedData, 
                                  CoreMetadata ms0) throws FormatException {
    MetadataTools.populatePixels(store, this, true);

    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalSizes(store, ms0);
        populateInstrumentData(store);
        populateChannelData(store, parsedData);
        populatePlaneData(store, parsedData);
    }
}

private void populatePhysicalSizes(MetadataStore store, CoreMetadata ms0) {
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, 0);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, 0);
    }
}

private void populateInstrumentData(MetadataStore store) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateChannelData(MetadataStore store, List<MetadataTokens> parsedData) {
    MetadataTokens data = parsedData.get(0);
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        if (i < data.emWaves.size()) {
            Length em = FormatTools.getEmissionWavelength(data.emWaves.get(i));
            if (em != null) {
                store.setChannelEmissionWavelength(em, 0, i);
            }
        }
        if (i < data.exWaves.size()) {
            Length ex = FormatTools.getExcitationWavelength(data.exWaves.get(i));
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, 0, i);
            }
        }
    }
}

private void populatePlaneData(MetadataStore store, List<MetadataTokens> parsedData) throws FormatException {
    MetadataTokens data = parsedData.get(0);
    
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
        if (zct[1] < data.exposureTimes.size() && data.exposureTimes.get(zct[1]) != null) {
            store.setPlaneExposureTime(new Time(data.exposureTimes.get(zct[1]), UNITS.SECOND), 0, i);
        }

        if (zct[0] < data.zPositions.size()) {
            final Double zPosition = data.zPositions.get(zct[0]);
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

// Helper classes for cleaner organization
private static class FileSearchResult {
    PixelsFile[] files;
    String cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile;
}

private static class FileMatchResult {
    boolean matches;
    String prefix;
}

private static class MetadataTokens {
    List<Double> exposureTimes = new ArrayList<Double>();
    List<Double> zPositions = new ArrayList<Double>();
    List<Double> emWaves = new ArrayList<Double>();
    List<Double> exWaves = new ArrayList<Double>();
}