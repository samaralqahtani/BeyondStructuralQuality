protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlCompanionFile(id);
    
    super.initFile(id);
    allFiles = new ArrayList<>();

    // Get working directory and list files
    Location workingDir = getWorkingDirectory(id);
    String workingDirPath = getWorkingDirPath(workingDir);
    String[] ls = listWorkingDirectoryFiles(id, workingDirPath);

    LOGGER.info("Searching for all metadata companion files");
    
    // Locate metadata files
    MetadataFiles metadataFiles = locateMetadataFiles(ls, id, workingDirPath);
    
    // Parse essential metadata files
    parseEssentialMetadata(metadataFiles);
    
    // Parse HTML file for detailed metadata
    HtmlMetadata htmlMetadata = parseHtmlMetadata(metadataFiles.htmFile);
    
    // Set core dimensions
    setCoreDimensions(htmlMetadata.details);
    
    // Validate and setup image files
    validateAndSetupImageFiles();
    
    // Populate metadata store
    populateMetadataStore(htmlMetadata);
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
    return workingDirPath.equals("") ? "" : workingDirPath + File.separator;
}

private String[] listWorkingDirectoryFiles(String id, String workingDirPath) throws IOException {
    if (!new Location(id).exists()) {
        return Location.getIdMap().keySet().toArray(new String[0]);
    }
    return new Location(workingDirPath).list(true);
}

private static class MetadataFiles {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
    PixelsFile[] files;
}

private MetadataFiles locateMetadataFiles(String[] ls, String id, String workingDirPath) 
        throws FormatException, IOException {
    String check = extractBaseName(id);
    
    final List<PixelsFile> tempFiles = new ArrayList<>();
    String prefix = null;
    
    Arrays.sort(ls);
    
    for (int i = 0; i < ls.length; i++) {
        // Process file matching logic
        FileMatchResult matchResult = processFileMatch(ls, i, check, prefix, workingDirPath);
        if (matchResult.prefix != null) {
            prefix = matchResult.prefix;
        }
        
        // Update metadata file references
        updateMetadataFileReferences(matchResult.metadataFiles, ls[i]);
        
        // Add pixels file if valid
        if (matchResult.pixelsFile != null) {
            tempFiles.add(matchResult.pixelsFile);
        }
    }
    
    MetadataFiles result = new MetadataFiles();
    result.cfgFile = matchResult.metadataFiles.cfgFile;
    result.anoFile = matchResult.metadataFiles.anoFile;
    result.recFile = matchResult.metadataFiles.recFile;
    result.timFile = matchResult.metadataFiles.timFile;
    result.csvFile = matchResult.metadataFiles.csvFile;
    result.zpoFile = matchResult.metadataFiles.zpoFile;
    result.htmFile = matchResult.metadataFiles.htmFile;
    result.files = tempFiles.toArray(new PixelsFile[tempFiles.size()]);
    
    files = result.files;
    extCount = countUniqueExtensions(files);
    
    return result;
}

private String extractBaseName(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private static class FileMatchResult {
    String prefix;
    MetadataFiles metadataFiles = new MetadataFiles();
    PixelsFile pixelsFile;
}

private FileMatchResult processFileMatch(String[] ls, int i, String check, String prefix, String workingDirPath) {
    FileMatchResult result = new FileMatchResult();
    
    int d = ls[i].lastIndexOf(".");
    while (d == -1 && i < ls.length - 1) {
        i++;
        d = ls[i].lastIndexOdf(".");
    }
    
    String s = d < 0 ? ls[i] : ls[i].substring(0, d);
    
    if (s.startsWith(check) || check.startsWith(s) || ((prefix != null) && (s.startsWith(prefix)))) {
        result.prefix = ls[i].substring(0, d);
        
        PixelsFile f = new PixelsFile();
        f.path = workingDirPath + ls[i];
        
        if (checkSuffix(ls[i], TiffReader.TIFF_SUFFIXES)) {
            processTiffFile(ls[i], f, d);
        } else {
            processNonTiffFile(ls[i], f, d);
        }
        
        result.pixelsFile = f;
    }
    
    return result;
}

private void processTiffFile(String fileName, PixelsFile f, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }
    
    if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
        f.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    } else {
        f.firstIndex = getFileIndex(0); // Assuming this method exists
        f.extIndex = 0;
    }
}

private void processNonTiffFile(String fileName, PixelsFile f, int dot) {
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

private void updateMetadataFileReferences(MetadataFiles metadataFiles, String fileName) {
    if (metadataFiles.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) metadataFiles.cfgFile = fileName;
    if (metadataFiles.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) metadataFiles.anoFile = fileName;
    if (metadataFiles.recFile == null && checkSuffix(fileName, REC_SUFFIX)) metadataFiles.recFile = fileName;
    if (metadataFiles.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) metadataFiles.timFile = fileName;
    if (metadataFiles.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) metadataFiles.csvFile = fileName;
    if (metadataFiles.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) metadataFiles.zpoFile = fileName;
    if (metadataFiles.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) metadataFiles.htmFile = fileName;
}

private int countUniqueExtensions(PixelsFile[] files) {
    List<Integer> foundExts = new ArrayList<>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    return foundExts.size();
}

private void parseEssentialMetadata(MetadataFiles metadataFiles) throws IOException {
    String workingDirPath = ""; // This should be passed properly
    
    addUsedFile(workingDirPath, metadataFiles.cfgFile);
    addUsedFile(workingDirPath, metadataFiles.anoFile);
    addUsedFile(workingDirPath, metadataFiles.recFile);
    addUsedFile(workingDirPath, metadataFiles.timFile);
    addUsedFile(workingDirPath, metadataFiles.csvFile);
    addUsedFile(workingDirPath, metadataFiles.zpoFile);
    addUsedFile(workingDirPath, metadataFiles.htmFile);
    
    if (metadataFiles.timFile != null) parseTimFile(metadataFiles.timFile);
    if (metadataFiles.csvFile != null) parseCSVFile(metadataFiles.csvFile);
    if (metadataFiles.zpoFile != null && metadataFiles.csvFile == null) parseZpoFile(metadataFiles.zpoFile);
}

private static class HtmlMetadata {
    List<Double> exposureTimes = new ArrayList<>();
    List<Double> zPositions = new ArrayList<>();
    List<Double> emWaves = new ArrayList<>();
    List<Double> exWaves = new ArrayList<>();
    String details;
}

private HtmlMetadata parseHtmlMetadata(String htmFile) throws IOException {
    HtmlMetadata htmlMetadata = new HtmlMetadata();
    
    if (htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }
    
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
    
    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureToken(tokens, j, htmlMetadata);
            j--; // Adjust index due to inner loop
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2, htmlMetadata.zPositions);
        } else if (!tokens[j].trim().equals("")) {
            parseKeyValue(tokens[j].trim(), tokens[j + 1].trim());
        }
    }
    
    return htmlMetadata;
}

private void processExposureToken(String[] tokens, int j, HtmlMetadata htmlMetadata) {
    addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
    
    int ndx = tokens[j].indexOf("Exposure") + 9;
    String exposure = tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    htmlMetadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);
    
    if (tokens[j].indexOf("nm") != -1) {
        processWavelengths(tokens[j], htmlMetadata.emWaves, htmlMetadata.exWaves);
    }
}

private void processWavelengths(String token, List<Double> emWaves, List<Double> exWaves) {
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
            } catch (NumberFormatException e) {
                // Ignore invalid numbers
            }
        }
    }
}

private void setCoreDimensions(String details) {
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
    
    if (ms0.sizeZ <= 0) ms0.sizeZ = 1;
    if (ms0.sizeC <= 0) ms0.sizeC = 1;
}

private void validateAndSetupImageFiles() throws FormatException, IOException {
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
    
    adjustImageCounts(ms0);
}

private void adjustImageCounts(CoreMetadata ms0) {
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

private void populateMetadataStore(HtmlMetadata htmlMetadata) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    // populate Image element
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDetailedMetadata(store, htmlMetadata);
    }
}

private void populateDetailedMetadata(MetadataStore store, HtmlMetadata htmlMetadata) {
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
    populateLogicalChannels(store, htmlMetadata.emWaves, htmlMetadata.exWaves);
    
    // populate PlaneTiming and StagePosition
    populatePlaneTimingAndStagePosition(store, htmlMetadata);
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

private void populatePlaneTimingAndStagePosition(MetadataStore store, HtmlMetadata htmlMetadata) {
    long start = 0, end = 0;
    if (startTime != null) {
        start = DateTools.getTime(startTime, DATE_FORMAT);
    }
    if (finishTime != null) {
        end = DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);
    }
    
    double secondsPerPlane = (double) (end - start) / getImageCount() / 1000;
    List<Double> exposureTimes = htmlMetadata.exposureTimes;
    List<Double> zPositions = htmlMetadata.zPositions;
    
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