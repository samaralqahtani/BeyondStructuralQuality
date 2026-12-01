protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlCompanionFile(id);

    super.initFile(id);

    allFiles = new ArrayList<String>();
    FileSearchContext context = new FileSearchContext(id);
    FileSearchResult searchResult = searchForMetadataFiles(context);
    
    // Parse essential metadata files
    EssentialMetadataResult essentialResult = parseEssentialMetadataFiles(searchResult);
    
    // Parse HTML metadata
    HtmlMetadataResult htmlResult = parseHtmlMetadata(searchResult.htmFile);
    
    // Process image dimensions
    processImageDimensions(htmlResult.details);
    
    LOGGER.info("Populating metadata");
    validateAndSetupImageMetadata(searchResult.files, essentialResult);
    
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

private static class FileSearchContext {
    final String id;
    String workingDirPath;
    String[] fileList;
    
    FileSearchContext(String id) throws IOException {
        this.id = id;
        initializeWorkingDirectory();
    }
    
    private void initializeWorkingDirectory() throws IOException {
        Location tmpFile = new Location(id).getAbsoluteFile();
        Location workingDir = tmpFile.getParentFile();
        if (workingDir == null) workingDir = new Location(".");
        workingDirPath = workingDir.getPath();
        if (!workingDirPath.equals("")) workingDirPath += File.separator;
        fileList = workingDir.list(true);
        if (!new Location(id).exists()) {
            fileList = Location.getIdMap().keySet().toArray(new String[0]);
            workingDirPath = "";
        }
    }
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
}

private FileSearchResult searchForMetadataFiles(FileSearchContext context) throws IOException {
    LOGGER.info("Searching for all metadata companion files");

    FileSearchResult result = new FileSearchResult();
    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();

    int dot = context.id.lastIndexOf(".");
    String check = dot < 0 ? context.id : context.id.substring(0, dot);
    check = check.substring(check.lastIndexOf(File.separator) + 1);
    String prefix = null;

    Arrays.sort(context.fileList);

    for (int i = 0; i < context.fileList.length; i++) {
        PixelsFile file = processFileEntry(context.fileList, i, check, prefix, context.workingDirPath, result);
        if (file != null) {
            tempFiles.add(file);
            int d = context.fileList[i].lastIndexOf(".");
            String s = d < 0 ? context.fileList[i] : context.fileList[i].substring(0, d);
            prefix = s;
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
        d = ls[i].lastIndexOf(".");
    }
    if (i >= ls.length) return null;
    
    String s = d < 0 ? ls[i] : ls[i].substring(0, d);

    if (s.startsWith(check) || check.startsWith(s) || ((prefix != null) && (s.startsWith(prefix)))) {
        updateResultFiles(ls[i], result);
        
        PixelsFile f = new PixelsFile();
        f.path = workingDirPath + ls[i];
        f.firstIndex = parseFirstIndex(ls[i], d);
        
        if (checkSuffix(ls[i], TiffReader.TIFF_SUFFIXES)) {
            f.extIndex = parseExtIndexForTiff(ls[i], d);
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

private int parseExtIndexForTiff(String fileName, int dot) {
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

private static class EssentialMetadataResult {
    String timFile;
    String csvFile;
    String zpoFile;
    String htmFile;
}

private EssentialMetadataResult parseEssentialMetadataFiles(FileSearchResult searchResult) throws IOException {
    EssentialMetadataResult result = new EssentialMetadataResult();
    
    addUsedFile("", searchResult.cfgFile);
    addUsedFile("", searchResult.anoFile);
    addUsedFile("", searchResult.recFile);
    addUsedFile("", searchResult.timFile);
    if (searchResult.timFile != null) result.timFile = allFiles.get(allFiles.size() - 1);
    addUsedFile("", searchResult.csvFile);
    if (searchResult.csvFile != null) result.csvFile = allFiles.get(allFiles.size() - 1);
    addUsedFile("", searchResult.zpoFile);
    if (searchResult.zpoFile != null) result.zpoFile = allFiles.get(allFiles.size() - 1);
    addUsedFile("", searchResult.htmFile);
    if (searchResult.htmFile != null) result.htmFile = allFiles.get(allFiles.size() - 1);

    if (result.timFile != null) parseTimFile(result.timFile);
    if (result.csvFile != null) parseCSVFile(result.csvFile);
    if (result.zpoFile != null && result.csvFile == null) parseZpoFile(result.zpoFile);
    
    return result;
}

private static class HtmlMetadataResult {
    List<Double> exposureTimes = new ArrayList<Double>();
    List<Double> zPositions = new ArrayList<Double>();
    List<Double> emWaves = new ArrayList<Double>();
    List<Double> exWaves = new ArrayList<Double>();
    String details;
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
    if (index + 1 >= tokens.length) return;
    
    if (tokens[index].indexOf("Exposure") != -1) {
        parseExposureData(tokens, index, result);
    } else if (tokens[index + 1].trim().equals("Slice Z positions")) {
        parseZPositions(tokens, index + 2, result.zPositions);
    } else if (!tokens[index].trim().equals("")) {
        parseKeyValue(tokens[index].trim(), tokens[index + 1].trim());
    }
}

private void parseExposureData(String[] tokens, int index, HtmlMetadataResult result) {
    addGlobalMeta("Camera Data " + (tokens[index].length() > 13 ? tokens[index].charAt(13) : ' '), tokens[index]);
    
    int ndx = tokens[index].indexOf("Exposure") + 9;
    int spaceIndex = tokens[index].indexOf(" ", ndx);
    if (spaceIndex == -1) spaceIndex = tokens[index].length();
    String exposure = tokens[index].substring(ndx, spaceIndex).trim();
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
    if (nmIndex != -1) {
        int paren = token.lastIndexOf("(", nmIndex);
        int slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex;
        if (paren != -1) {
            Double value = DataTools.parseDouble(token.substring(paren + 1, slash).trim());
            if (value != null) {
                result.emWaves.add(value);
            }
        }
        
        int nextNmIndex = token.indexOf("nm", nmIndex + 3);
        if (nextNmIndex != -1) {
            int nextParen = token.lastIndexOf(" ", nextNmIndex);
            int nextSlash = token.lastIndexOf("/", nextNmIndex);
            if (nextSlash == -1) nextSlash = nextNmIndex + 2;
            if (nextParen != -1) {
                Double value = DataTools.parseDouble(token.substring(nextParen + 1, nextSlash).trim());
                if (value != null) {
                    result.exWaves.add(value);
                }
            }
        }
    }
}

private void parseZPositions(String[] tokens, int startIndex, List<Double> zPositions) {
    for (int q = startIndex; q < tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            Double value = DataTools.parseDouble(tokens[q].trim());
            if (value != null) {
                zPositions.add(value);
            }
        }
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

private void validateAndSetupImageMetadata(PixelsFile[] files, EssentialMetadataResult essentialResult) throws FormatException, IOException {
    CoreMetadata ms0 = core.get(0);
    
    // Count images and update allFiles
    ms0.imageCount = 0;
    for (PixelsFile f : files) {
        allFiles.add(f.path);
        ms0.imageCount++;
        if (f.firstIndex < 0 && files.length > extCount) {
            ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }

    if (isTiff) {
        tiff = new MinimalTiffReader();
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
    if (secondsPerPlane < 0) secondsPerPlane = 0;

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