protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlCompanionFile(id);
    
    super.initFile(id);

    allFiles = new ArrayList<String>();
    Location workingDir = getWorkingDirectory(id);
    String workingDirPath = getWorkingDirPath(workingDir);
    String[] ls = getDirectoryListing(id, workingDir);

    LOGGER.info("Searching for all metadata companion files");
    
    FileDiscoveryResult discoveryResult = discoverFiles(ls, id, workingDirPath);
    files = discoveryResult.pixelsFiles;
    extCount = discoveryResult.extensionCount;

    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    processMetadataFiles(discoveryResult, workingDirPath);

    // Parse HTML file for metadata
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();

    if (discoveryResult.htmFile != null) {
        parseHtmlMetadata(discoveryResult.htmFile, exposureTimes, zPositions, emWaves, exWaves);
    } else {
        throw new FormatException("Valid header files not found.");
    }

    parseDetailsForDimensions(ms0);

    LOGGER.info("Populating metadata");
    validateAndSetupImageMetadata(ms0);

    populateMetadataStore(store, exposureTimes, zPositions, emWaves, exWaves);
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

private String getWorkingDirPath(Location workingDir) {
    String workingDirPath = workingDir.getPath();
    return !workingDirPath.equals("") ? workingDirPath + File.separator : "";
}

private String[] getDirectoryListing(String id, Location workingDir) {
    if (!new Location(id).exists()) {
        return Location.getIdMap().keySet().toArray(new String[0]);
    }
    return workingDir.list(true);
}

private static class FileDiscoveryResult {
    PixelsFile[] pixelsFiles;
    int extensionCount;
    String cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile;
}

private FileDiscoveryResult discoverFiles(String[] ls, String id, String workingDirPath) throws IOException {
    String cfgFile = null, anoFile = null, recFile = null, timFile = null, csvFile = null, zpoFile = null, htmFile = null;
    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();
    
    String check = extractFileNameWithoutExtension(id);
    String prefix = null;
    
    Arrays.sort(ls);
    
    for (int i = 0; i < ls.length; i++) {
        FileMatchResult matchResult = matchAndProcessFile(ls, i, check, prefix, workingDirPath);
        if (matchResult.processed) {
            prefix = matchResult.prefix;
            PixelsFile f = matchResult.pixelsFile;
            
            if (cfgFile == null && checkSuffix(ls[i], CFG_SUFFIX)) cfgFile = ls[i];
            if (anoFile == null && checkSuffix(ls[i], ANO_SUFFIX)) anoFile = ls[i];
            if (recFile == null && checkSuffix(ls[i], REC_SUFFIX)) recFile = ls[i];
            if (timFile == null && checkSuffix(ls[i], TIM_SUFFIX)) timFile = ls[i];
            if (csvFile == null && checkSuffix(ls[i], CSV_SUFFIX)) csvFile = ls[i];
            if (zpoFile == null && checkSuffix(ls[i], ZPO_SUFFIX)) zpoFile = ls[i];
            if (htmFile == null && checkSuffix(ls[i], HTM_SUFFIX)) htmFile = ls[i];
            
            tempFiles.add(f);
        }
    }
    
    FileDiscoveryResult result = new FileDiscoveryResult();
    result.pixelsFiles = tempFiles.toArray(new PixelsFile[tempFiles.size()]);
    result.extensionCount = countUniqueExtensions(result.pixelsFiles);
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

private static class FileMatchResult {
    boolean processed;
    String prefix;
    PixelsFile pixelsFile;
}

private FileMatchResult matchAndProcessFile(String[] ls, int i, String check, String prefix, String workingDirPath) {
    FileMatchResult result = new FileMatchResult();
    
    int d = ls[i].lastIndexOf(".");
    while (d == -1 && i < ls.length - 1) {
        i++;
        d = ls[i].lastIndexOf(".");
    }
    
    String s = d < 0 ? ls[i] : ls[i].substring(0, d);
    
    if (s.startsWith(check) || check.startsWith(s) || ((prefix != null) && (s.startsWith(prefix)))) {
        result.processed = true;
        result.prefix = ls[i].substring(0, d);
        result.pixelsFile = createPixelsFile(ls[i], d, workingDirPath, i);
    }
    
    return result;
}

private PixelsFile createPixelsFile(String fileName, int dot, String workingDirPath, int index) {
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;
    
    try {
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            setTiffIndices(f, fileName, dot, index);
        } else {
            setNonTiffIndices(f, fileName, dot, index);
        }
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
    }
    
    return f;
}

private void setTiffIndices(PixelsFile f, String fileName, int dot, int index) {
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

private void setNonTiffIndices(PixelsFile f, String fileName, int dot, int index) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }
    
    String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    f.extIndex = Integer.parseInt(ext, 16);
    isTiff = false;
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
        allFiles.add(f.path);
        imageCount++;
        if (f.firstIndex < 0 && files.length > extCount) {
            imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return imageCount;
}

private void processMetadataFiles(FileDiscoveryResult discoveryResult, String workingDirPath) {
    addUsedFile(workingDirPath, discoveryResult.cfgFile);
    addUsedFile(workingDirPath, discoveryResult.anoFile);
    addUsedFile(workingDirPath, discoveryResult.recFile);
    addUsedFile(workingDirPath, discoveryResult.timFile);
    if (discoveryResult.timFile != null) discoveryResult.timFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, discoveryResult.csvFile);
    if (discoveryResult.csvFile != null) discoveryResult.csvFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, discoveryResult.zpoFile);
    if (discoveryResult.zpoFile != null) discoveryResult.zpoFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, discoveryResult.htmFile);
    if (discoveryResult.htmFile != null) discoveryResult.htmFile = allFiles.get(allFiles.size() - 1);

    if (discoveryResult.timFile != null) parseTimFile(discoveryResult.timFile);
    if (discoveryResult.csvFile != null) parseCSVFile(discoveryResult.csvFile);
    if (discoveryResult.zpoFile != null && discoveryResult.csvFile == null) parseZpoFile(discoveryResult.zpoFile);
}

private void parseHtmlMetadata(String htmFile, List<Double> exposureTimes, List<Double> zPositions, 
                              List<Double> emWaves, List<Double> exWaves) throws IOException {
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
    
    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureToken(tokens[j], exposureTimes, emWaves, exWaves);
            j--; // Adjust index due to processing logic
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2, zPositions);
        } else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
}

private void processExposureToken(String token, List<Double> exposureTimes, List<Double> emWaves, List<Double> exWaves) {
    addGlobalMeta("Camera Data " + token.charAt(13), token);
    
    int ndx = token.indexOf("Exposure") + 9;
    String exposure = token.substring(ndx, token.indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);
    
    if (token.indexOf("nm") != -1) {
        processWavelengthData(token, emWaves, exWaves);
    }
}

private void processWavelengthData(String token, List<Double> emWaves, List<Double> exWaves) {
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

private void parseDetailsForDimensions(CoreMetadata ms0) {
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
    
    validateAndSetDimensions(ms0);
}

private void validateAndSetDimensions(CoreMetadata ms0) {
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

private void populateMetadataStore(MetadataStore store, List<Double> exposureTimes, List<Double> zPositions,
                                  List<Double> emWaves, List<Double> exWaves) throws FormatException {
    MetadataTools.populatePixels(store, this, true);
    
    // populate Image element
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMinimumMetadata(store, emWaves, exWaves);
        populateExtendedMetadata(store, exposureTimes, zPositions);
    }
}

private void populateMinimumMetadata(MetadataStore store, List<Double> emWaves, List<Double> exWaves) {
    // populate Dimensions element
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);
    
    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, 0);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, 0);
    }
    
    // link Instrument and Image
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
    
    // populate LogicalChannel element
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

private void populateExtendedMetadata(MetadataStore store, List<Double> exposureTimes, List<Double> zPositions) {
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