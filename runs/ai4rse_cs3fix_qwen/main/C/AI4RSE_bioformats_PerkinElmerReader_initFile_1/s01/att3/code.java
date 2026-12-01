protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlFile(id);

    super.initFile(id);

    allFiles = new ArrayList<String>();
    Location workingDir = getWorkingDirectory(id);
    String workingDirPath = getWorkingDirPath(workingDir);
    String[] ls = getDirectoryListing(id, workingDir);

    LOGGER.info("Searching for all metadata companion files");
    
    FileSearchResult searchResult = searchMetadataFiles(ls, id, workingDirPath);
    files = searchResult.tempFiles.toArray(new PixelsFile[searchResult.tempFiles.size()]);
    
    extCount = countExtensions(files);

    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    processMetadataFiles(workingDirPath, searchResult, allFiles);

    MetadataValues metadata = parseHtmlMetadata(searchResult.htmFile);
    
    parseDetails(details, ms0);

    LOGGER.info("Populating metadata");
    validateAndSetupImageMetadata(ms0);

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    populateImageMetadata(store);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDetailedMetadata(store, metadata);
    }
}

private String findHtmlFile(String id) throws FormatException, IOException {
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
    if (workingDir == null) workingDir = new Location(".");
    return workingDir;
}

private String getWorkingDirPath(Location workingDir) {
    String workingDirPath = workingDir.getPath();
    return workingDirPath.equals("") ? "" : workingDirPath + File.separator;
}

private String[] getDirectoryListing(String id, Location workingDir) throws IOException {
    String[] ls = workingDir.list(true);
    if (!new Location(id).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    Arrays.sort(ls);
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
    List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();
}

private FileSearchResult searchMetadataFiles(String[] ls, String id, String workingDirPath) throws FormatException, IOException {
    FileSearchResult result = new FileSearchResult();
    String check = getFileBaseName(id);
    String prefix = null;

    for (int i = 0; i < ls.length; i++) {
        i = ensureDotInFilename(ls, i);
        if (i >= ls.length) break;
        
        String baseName = getBaseName(ls[i]);
        if (shouldProcessFile(baseName, check, prefix)) {
            prefix = baseName;
            updateSearchResult(result, ls[i]);
            
            PixelsFile f = new PixelsFile();
            f.path = workingDirPath + ls[i];
            f = setupPixelsFile(f, ls[i], i);
            result.tempFiles.add(f);
        }
    }
    
    return result;
}

private String getFileBaseName(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private int ensureDotInFilename(String[] ls, int i) {
    int d = ls[i].lastIndexOf(".");
    while (d == -1 && i < ls.length - 1) {
        i++;
        d = ls[i].lastIndexOf(".");
    }
    return i;
}

private String getBaseName(String filename) {
    int d = filename.lastIndexOf(".");
    return d < 0 ? filename : filename.substring(0, d);
}

private boolean shouldProcessFile(String baseName, String check, String prefix) {
    return baseName.startsWith(check) || check.startsWith(baseName) ||
           ((prefix != null) && (baseName.startsWith(prefix)));
}

private void updateSearchResult(FileSearchResult result, String filename) {
    if (result.cfgFile == null && checkSuffix(filename, CFG_SUFFIX)) result.cfgFile = filename;
    if (result.anoFile == null && checkSuffix(filename, ANO_SUFFIX)) result.anoFile = filename;
    if (result.recFile == null && checkSuffix(filename, REC_SUFFIX)) result.recFile = filename;
    if (result.timFile == null && checkSuffix(filename, TIM_SUFFIX)) result.timFile = filename;
    if (result.csvFile == null && checkSuffix(filename, CSV_SUFFIX)) result.csvFile = filename;
    if (result.zpoFile == null && checkSuffix(filename, ZPO_SUFFIX)) result.zpoFile = filename;
    if (result.htmFile == null && checkSuffix(filename, HTM_SUFFIX)) result.htmFile = filename;
}

private PixelsFile setupPixelsFile(PixelsFile f, String filename, int index) throws FormatException {
    int dot = filename.lastIndexOf(".");
    
    if (checkSuffix(filename, TiffReader.TIFF_SUFFIXES)) {
        return setupTiffPixelsFile(f, filename, dot, index);
    } else {
        return setupNonTiffPixelsFile(f, filename, dot, index);
    }
}

private PixelsFile setupTiffPixelsFile(PixelsFile f, String filename, int dot, int index) {
    if (dot - 4 >= 0 && dot - 4 < filename.length() && filename.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(filename.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }

    if (dot - 9 >= 0 && dot - 9 < filename.length() && filename.charAt(dot - 9) == '_') {
        f.extIndex = Integer.parseInt(filename.substring(dot - 8, dot - 4));
    } else {
        f.firstIndex = index;
        f.extIndex = 0;
    }
    return f;
}

private PixelsFile setupNonTiffPixelsFile(PixelsFile f, String filename, int dot, int index) throws FormatException {
    try {
        if (dot - 4 >= 0 && dot - 4 < filename.length() && filename.charAt(dot - 4) == '_') {
            f.firstIndex = Integer.parseInt(filename.substring(dot - 3, dot));
        } else {
            f.firstIndex = -1;
        }

        String ext = dot + 1 < filename.length() ? filename.substring(dot + 1) : "";
        f.extIndex = Integer.parseInt(ext, 16);
        isTiff = false;
        return f;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return f;
    }
}

private int countExtensions(PixelsFile[] files) {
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

private void processMetadataFiles(String workingDirPath, FileSearchResult result, List<String> allFiles) {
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

    try {
        if (result.timFile != null) parseTimFile(result.timFile);
        if (result.csvFile != null) parseCSVFile(result.csvFile);
        if (result.zpoFile != null && result.csvFile == null) parseZpoFile(result.zpoFile);
    } catch (IOException e) {
        LOGGER.warn("Could not parse metadata files", e);
    }
}

private static class MetadataValues {
    List<Double> exposureTimes = new ArrayList<Double>();
    List<Double> zPositions = new ArrayList<Double>();
    List<Double> emWaves = new ArrayList<Double>();
    List<Double> exWaves = new ArrayList<Double>();
}

private MetadataValues parseHtmlMetadata(String htmFile) throws FormatException, IOException {
    MetadataValues metadata = new MetadataValues();
    
    if (htmFile != null) {
        String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
        cleanTokens(tokens);
        parseHtmlTokens(tokens, metadata);
    } else {
        throw new FormatException("Valid header files not found.");
    }
    
    return metadata;
}

private void cleanTokens(String[] tokens) {
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
}

private void parseHtmlTokens(String[] tokens, MetadataValues metadata) {
    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            parseExposureToken(tokens, j, metadata);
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

private void parseExposureToken(String[] tokens, int j, MetadataValues metadata) {
    addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
    String exposure = extractExposureValue(tokens[j]);
    metadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);
    parseWavelengths(tokens[j], metadata);
}

private String extractExposureValue(String token) {
    int ndx = token.indexOf("Exposure") + 9;
    String exposure = token.substring(ndx, token.indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    return exposure;
}

private void parseWavelengths(String token, MetadataValues metadata) {
    if (token.indexOf("nm") != -1) {
        int nmIndex = token.indexOf("nm");
        int paren = token.lastIndexOf("(", nmIndex);
        int slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex;
        metadata.emWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
        
        if (token.indexOf("nm", nmIndex + 3) != -1) {
            nmIndex = token.indexOf("nm", nmIndex + 3);
            int paren2 = token.lastIndexOf(" ", nmIndex);
            slash = token.lastIndexOf("/", nmIndex);
            if (slash == -1) slash = nmIndex + 2;
            metadata.exWaves.add(DataTools.parseDouble(token.substring(paren2 + 1, slash).trim()));
        }
    }
}

private void parseZPositions(String[] tokens, int startIndex, MetadataValues metadata) {
    for (int q = startIndex; q < tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                metadata.zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            } catch (NumberFormatException e) {}
        }
    }
}

private void parseDetails(String details, CoreMetadata ms0) {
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

    setupPixelType(ms0);
    validateDimensions(ms0);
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

private void validateDimensions(CoreMetadata ms0) {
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

private void populateImageMetadata(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateDetailedMetadata(MetadataStore store, MetadataValues metadata) {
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

    populateLogicalChannel(store, metadata);
    populatePlaneTimingAndStagePosition(store, metadata);
}

private void populateLogicalChannel(MetadataStore store, MetadataValues metadata) {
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

private void populatePlaneTimingAndStagePosition(MetadataStore store, MetadataValues metadata) {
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