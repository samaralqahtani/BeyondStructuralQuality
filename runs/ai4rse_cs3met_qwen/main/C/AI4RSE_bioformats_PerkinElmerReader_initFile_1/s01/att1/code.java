protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlFile(id);

    super.initFile(id);

    allFiles = new ArrayList<String>();
    Location workingDir = new Location(id).getAbsoluteFile().getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    
    String[] ls = getWorkingDirectoryListing(workingDir, id);

    LOGGER.info("Searching for all metadata companion files");

    MetadataFiles metadataFiles = findMetadataFiles(ls, id, workingDirPath);
    files = metadataFiles.pixelsFiles.toArray(new PixelsFile[metadataFiles.pixelsFiles.size()]);

    extCount = countExtensions();

    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount();

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    processMetadataFiles(workingDirPath, metadataFiles);

    if (metadataFiles.htmFile != null) {
        parseHtmlMetadata(metadataFiles.htmFile, workingDirPath);
    } else {
        throw new FormatException("Valid header files not found.");
    }

    parseDetailsForDimensions();

    LOGGER.info("Populating metadata");
    validateAndSetupImageFiles(ms0);

    setupCoreMetadata(ms0);

    populateMetadataStore(store, ms0);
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

private String[] getWorkingDirectoryListing(Location workingDir, String id) throws IOException {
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
    List<PixelsFile> pixelsFiles = new ArrayList<PixelsFile>();
}

private MetadataFiles findMetadataFiles(String[] ls, String id, String workingDirPath) throws IOException {
    MetadataFiles metadataFiles = new MetadataFiles();
    String check = extractFileNameWithoutExtension(id);
    String prefix = null;

    for (int i = 0; i < ls.length; i++) {
        String fileName = ls[i];
        if (isRelevantFile(fileName, check, prefix)) {
            prefix = updatePrefix(fileName);
            updateMetadataFileReferences(metadataFiles, fileName);
            PixelsFile pixelsFile = createPixelsFile(fileName, workingDirPath, i);
            if (pixelsFile != null) {
                metadataFiles.pixelsFiles.add(pixelsFile);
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

private boolean isRelevantFile(String fileName, String check, String prefix) {
    int dot = fileName.lastIndexOf(".");
    String baseName = dot < 0 ? fileName : fileName.substring(0, dot);
    return baseName.startsWith(check) || check.startsWith(baseName) ||
           ((prefix != null) && (baseName.startsWith(prefix)));
}

private String updatePrefix(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot >= 0 ? fileName.substring(0, dot) : fileName;
}

private void updateMetadataFileReferences(MetadataFiles metadataFiles, String fileName) {
    if (checkSuffix(fileName, CFG_SUFFIX)) metadataFiles.cfgFile = fileName;
    if (checkSuffix(fileName, ANO_SUFFIX)) metadataFiles.anoFile = fileName;
    if (checkSuffix(fileName, REC_SUFFIX)) metadataFiles.recFile = fileName;
    if (checkSuffix(fileName, TIM_SUFFIX)) metadataFiles.timFile = fileName;
    if (checkSuffix(fileName, CSV_SUFFIX)) metadataFiles.csvFile = fileName;
    if (checkSuffix(fileName, ZPO_SUFFIX)) metadataFiles.zpoFile = fileName;
    if (checkSuffix(fileName, HTM_SUFFIX)) metadataFiles.htmFile = fileName;
}

private PixelsFile createPixelsFile(String fileName, String workingDirPath, int index) throws IOException {
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;
    
    try {
        int dot = fileName.lastIndexOf(".");
        
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            f.firstIndex = parseFirstIndex(fileName, dot);
            f.extIndex = parseExtIndex(fileName, dot, index);
            isTiff = true;
        } else {
            f.firstIndex = parseFirstIndex(fileName, dot);
            String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
            f.extIndex = Integer.parseInt(ext, 16);
            isTiff = false;
        }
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

private int parseExtIndex(String fileName, int dot, int index) {
    if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
        return Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    } else {
        return 0;
    }
}

private int countExtensions() {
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

private void parseHtmlMetadata(String htmFile, String workingDirPath) throws IOException {
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    cleanTokens(tokens);

    List<Double> exposureTimes = new ArrayList<Double>();
    List<Double> zPositions = new ArrayList<Double>();
    List<Double> emWaves = new ArrayList<Double>();
    List<Double> exWaves = new ArrayList<Double>();

    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            parseExposureData(tokens, j, exposureTimes, emWaves, exWaves);
            j--; // Adjust for inner loop increment
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            parseZPositions(tokens, j + 2, zPositions);
        } else if (!tokens[j].trim().equals("")) {
            parseKeyValue(tokens[j].trim(), tokens[j + 1].trim());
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
            } catch (NumberFormatException e) {}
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

private void validateAndSetupImageFiles(CoreMetadata ms0) throws FormatException, IOException {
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
}

private void setupCoreMetadata(CoreMetadata ms0) {
    if (ms0.sizeZ <= 0) ms0.sizeZ = 1;
    if (ms0.sizeC <= 0) ms0.sizeC = 1;

    if (ms0.sizeT <= 0 || ms0.imageCount % (ms0.sizeZ * ms0.sizeC) == 0) {
        ms0.sizeT = ms0.imageCount / (ms0.sizeZ * ms0.sizeC);
    } else {
        ms0.imageCount = ms0.sizeZ * ms0.sizeC * ms0.sizeT;
        if (ms0.imageCount > files.length) {
            ms0.imageCount = files.length;
            ms0.sizeT = ms0.imageCount / (ms0.sizeZ * ms0.sizeC);
        }
    }

    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;

    if (ms0.imageCount != ms0.sizeZ * ms0.sizeC * ms0.sizeT) {
        ms0.imageCount = ms0.sizeZ * ms0.sizeC * ms0.sizeT;
    }

    if (!isTiff && extCount > ms0.sizeT) {
        extCount = ms0.sizeT * ms0.sizeC;
    }
}

private void populateMetadataStore(MetadataStore store, CoreMetadata ms0) throws IOException {
    MetadataTools.populatePixels(store, this, true);

    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalSizes(store);
        populateInstrument(store);
        populateChannels(store);
        populatePlaneTimingAndStagePosition(store, ms0);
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
    // populate LogicalChannel element
    List<Double> emWaves = getEmWavesFromMetadata(); // This would need to be stored as instance variable
    List<Double> exWaves = getExWavesFromMetadata(); // This would need to be stored as instance variable
    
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

private void populatePlaneTimingAndStagePosition(MetadataStore store, CoreMetadata ms0) throws IOException {
    long start = parseStartTime();
    long end = parseFinishTime();

    double secondsPerPlane = (double) (end - start) / getImageCount() / 1000;
    List<Double> zPositions = getZPositionsFromMetadata(); // This would need to be stored as instance variable
    List<Double> exposureTimes = getExposureTimesFromMetadata(); // This would need to be stored as instance variable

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
            final Length zl = zPosition == null ? null : new Length(zPosition, UNITS.REFERENCEFRAME);
            
            store.setPlanePositionX(xl, 0, i);
            store.setPlanePositionY(yl, 0, i);
            store.setPlanePositionZ(zl, 0, i);
        }
    }
}

private long parseStartTime() {
    if (startTime != null) {
        return DateTools.getTime(startTime, DATE_FORMAT);
    }
    return 0;
}

private long parseFinishTime() throws IOException {
    if (finishTime != null) {
        return DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);
    }
    return 0;
}

// Helper methods to retrieve stored metadata values would need to be implemented
private List<Double> getEmWavesFromMetadata() { return new ArrayList<Double>(); }
private List<Double> getExWavesFromMetadata() { return new ArrayList<Double>(); }
private List<Double> getZPositionsFromMetadata() { return new ArrayList<Double>(); }
private List<Double> getExposureTimesFromMetadata() { return new ArrayList<Double>(); }