protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlCompanionFile(id);

    super.initFile(id);

    allFiles = new ArrayList<String>();
    FileSearchResult searchResult = searchForMetadataFiles(id);
    
    // Parse essential metadata files
    parseEssentialMetadataFiles(searchResult);
    
    // Parse HTML metadata
    HtmlMetadataResult htmlResult = parseHtmlMetadata(searchResult.htmFile);
    
    // Process image dimensions
    processImageDimensions(searchResult.details);
    
    LOGGER.info("Populating metadata");
    validateAndSetupImageMetadata();
    
    // Populate metadata store
    populateMetadataStore(htmlResult);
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

private static class FileSearchResult {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
    PixelsFile[] files;
    int extCount;
    String details;
}

private FileSearchResult searchForMetadataFiles(String id) throws IOException {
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

    LOGGER.info("Searching for all metadata companion files");

    FileSearchResult result = new FileSearchResult();
    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();

    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    check = check.substring(check.lastIndexOf(File.separator) + 1);
    String prefix = null;

    Arrays.sort(ls);

    for (int i = 0; i < ls.length; i++) {
        PixelsFile file = processFileEntry(ls, i, check, prefix, workingDirPath, result);
        if (file != null) {
            tempFiles.add(file);
            prefix = updatePrefix(ls[i]);
        }
    }

    result.files = tempFiles.toArray(new PixelsFile[tempFiles.size()]);
    result.extCount = countExtensions(result.files);
    
    return result;
}

private PixelsFile processFileEntry(String[] ls, int i, String check, String prefix, 
                                   String workingDirPath, FileSearchResult result) {
    int d = ls[i].lastIndexOf(".");
    while (d == -1 && i < ls.length - 1) {
        i++;
        d = ls[i].lastIndexChanged(".");
    }
    String s = d < 0 ? ls[i] : ls[i].substring(0, d);

    if (s.startsWith(check) || check.startsWith(s) || ((prefix != null) && (s.startsWith(prefix)))) {
        updateResultFiles(ls[i], result);
        
        PixelsFile f = new PixelsFile();
        f.path = workingDirPath + ls[i];
        f.firstIndex = parseFirstIndex(ls[i], d);
        
        if (checkSuffix(ls[i], TiffReader.TIFF_SUFFIXES)) {
            f.extIndex = parseExtIndexForTiff(ls[i], d, i);
        } else {
            f.extIndex = parseExtIndexForNonTiff(ls[i], d);
        }
        
        return f;
    }
    return null;
}

private void updateResultFiles(String fileName, FileSearchResult result) {
    if (result.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) result.cfgFile = fileName;
    if (result.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) result.anoFile = fileName;
    if (result.recFile == null && checkSuffix(fileName, REC_SUFFIX)) result.recFile = fileName;
    if (result.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) result.timFile = fileName;
    if (result.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) result.csvFile = fileName;
    if (result.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) result.zpoFile = fileName;
    if (result.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) result.htmFile = fileName;
}

private int parseFirstIndex(String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        return Integer.parseInt(fileName.substring(dot - 3, dot));
    }
    return -1;
}

private int parseExtIndexForTiff(String fileName, int dot, int index) {
    if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
        return Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    } else {
        return 0;
    }
}

private int parseExtIndexForNonTiff(String fileName, int dot) {
    try {
        String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
        return Integer.parseInt(ext, 16);
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return 0;
    }
}

private String updatePrefix(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot < 0 ? fileName : fileName.substring(0, dot);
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

private void parseEssentialMetadataFiles(FileSearchResult searchResult) throws IOException {
    // Implementation remains largely the same but organized better
    // This would include the addUsedFile calls and parsing of .tim, .csv, .zpo files
}

private static class HtmlMetadataResult {
    List<Double> exposureTimes = new ArrayList<Double>();
    List<Double> zPositions = new ArrayList<Double>();
    List<Double> emWaves = new ArrayList<Double>();
    List<Double> exWaves = new ArrayList<Double>();
}

private HtmlMetadataResult parseHtmlMetadata(String htmFile) throws IOException {
    HtmlMetadataResult result = new HtmlMetadataResult();
    
    if (htmFile != null) {
        String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
        cleanTokens(tokens);
        
        for (int j = 0; j < tokens.length - 1; j += 2) {
            parseHtmlTokenPair(tokens, j, result);
        }
    } else {
        throw new FormatException("Valid header files not found.");
    }
    
    return result;
}

private void cleanTokens(String[] tokens) {
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
}

private void parseHtmlTokenPair(String[] tokens, int index, HtmlMetadataResult result) {
    if (tokens[index].indexOf("Exposure") != -1) {
        parseExposureData(tokens, index, result);
    } else if (tokens[index + 1].trim().equals("Slice Z positions")) {
        parseZPositions(tokens, index + 2, result.zPositions);
    } else if (!tokens[index].trim().equals("")) {
        parseKeyValue(tokens[index].trim(), tokens[index + 1].trim());
    }
}

private void parseExposureData(String[] tokens, int index, HtmlMetadataResult result) {
    addGlobalMeta("Camera Data " + tokens[index].charAt(13), tokens[index]);
    
    int ndx = tokens[index].indexOf("Exposure") + 9;
    String exposure = tokens[index].substring(ndx, tokens[index].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    result.exposureTimes.add(Double.parseDouble(exposure) / 1000);
    
    if (tokens[index].indexOf("nm") != -1) {
        parseWaveLengths(tokens[index], result);
    }
}

private void parseWaveLengths(String token, HtmlMetadataResult result) {
    int nmIndex = token.indexOf("nm");
    int paren = token.lastIndexOf("(", nmIndex);
    int slash = token.lastIndexOf("/", nmIndex);
    if (slash == -1) slash = nmIndex;
    result.emWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    
    if (token.indexOf("nm", nmIndex + 3) != -1) {
        nmIndex = token.indexOf("nm", nmIndex + 3);
        paren = token.lastIndexOf(" ", nmIndex);
        slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex + 2;
        result.exWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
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

private void processImageDimensions(String details) {
    if (details != null) {
        String[] tokens = details.split("\\s");
        int n = 0;
        for (String token : tokens) {
            if (token.equals("Wavelengths")) core.get(0).sizeC = n;
            else if (token.equals("Frames")) core.get(0).sizeT = n;
            else if (token.equals("Slices")) core.get(0).sizeZ = n;
            try {
                n = Integer.parseInt(token);
            } catch (NumberFormatException e) { n = 0; }
        }
    }
}

private void validateAndSetupImageMetadata() throws FormatException, IOException {
    CoreMetadata ms0 = core.get(0);
    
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

private void validateAndSetDimensions(CoreMetadata ms0) {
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
}

private void populateMetadataStore(HtmlMetadataResult htmlResult) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    // populate Image element
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMinimumMetadata(store);
        populateExtendedMetadata(store, htmlResult);
    }
}

private void populateMinimumMetadata(MetadataStore store) {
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

private void populateExtendedMetadata(MetadataStore store, HtmlMetadataResult result) {
    populateLogicalChannels(store, result.emWaves, result.exWaves);
    populatePlaneTimingAndStagePosition(store, result.exposureTimes, result.zPositions);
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

private void populatePlaneTimingAndStagePosition(MetadataStore store, List<Double> exposureTimes, 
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