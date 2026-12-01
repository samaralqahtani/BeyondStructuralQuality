protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    id = findHtmlFile(id);

    super.initFile(id);

    allFiles = new ArrayList<String>();
    FileSearchResult searchResult = searchMetadataFiles(id);
    
    files = searchResult.tempFiles.toArray(new PixelsFile[searchResult.tempFiles.size()]);
    extCount = searchResult.extensionCount;

    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount();

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    parseMetadataFiles(searchResult, ms0);

    // Parse HTML file for metadata
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();

    if (searchResult.htmFile != null) {
        parseHtmlMetadata(searchResult.htmFile, exposureTimes, zPositions, emWaves, exWaves);
    } else {
        throw new FormatException("Valid header files not found.");
    }

    parseDetailsForDimensions(ms0);

    LOGGER.info("Populating metadata");
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }

    populateImageMetadata(ms0);
    populateMetadataStore(exposureTimes, zPositions, emWaves, exWaves);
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

private static class FileSearchResult {
    List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();
    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null, htmFile = null;
    int extensionCount;
}

private FileSearchResult searchMetadataFiles(String id) throws IOException {
    FileSearchResult result = new FileSearchResult();
    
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

    String check = extractFileNameWithoutExtension(id);
    String prefix = null;

    Arrays.sort(ls);

    for (int i = 0; i < ls.length; i++) {
        i = skipToNextValidFile(ls, i);
        if (i >= ls.length) break;
        
        String fileNameWithoutExt = getFileNameWithoutExtension(ls[i]);
        
        if (shouldProcessFile(fileNameWithoutExt, check, prefix)) {
            prefix = fileNameWithoutExt;
            updateFoundFiles(result, ls[i]);
            
            PixelsFile f = new PixelsFile();
            f.path = workingDirPath + ls[i];
            
            populatePixelsFileInfo(f, ls[i]);
            result.tempFiles.add(f);
        }
    }
    
    result.extensionCount = countUniqueExtensions(result.tempFiles);
    return result;
}

private String extractFileNameWithoutExtension(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private int skipToNextValidFile(String[] ls, int i) {
    int d = ls[i].lastIndexOf(".");
    while (d == -1 && i < ls.length - 1) {
        i++;
        d = ls[i].lastIndexOf(".");
    }
    return i;
}

private String getFileNameWithoutExtension(String fileName) {
    int d = fileName.lastIndexOf(".");
    return d < 0 ? fileName : fileName.substring(0, d);
}

private boolean shouldProcessFile(String fileNameWithoutExt, String check, String prefix) {
    return fileNameWithoutExt.startsWith(check) || check.startsWith(fileNameWithoutExt) ||
           ((prefix != null) && (fileNameWithoutExt.startsWith(prefix)));
}

private void updateFoundFiles(FileSearchResult result, String fileName) {
    if (result.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) result.cfgFile = fileName;
    if (result.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) result.anoFile = fileName;
    if (result.recFile == null && checkSuffix(fileName, REC_SUFFIX)) result.recFile = fileName;
    if (result.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) result.timFile = fileName;
    if (result.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) result.csvFile = fileName;
    if (result.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) result.zpoFile = fileName;
    if (result.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) result.htmFile = fileName;
}

private void populatePixelsFileInfo(PixelsFile f, String fileName) {
    int dot = fileName.lastIndexOf(".");
    
    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
        populateTiffFileInfo(f, fileName, dot);
    } else {
        populateNonTiffFileInfo(f, fileName, dot);
    }
}

private void populateTiffFileInfo(PixelsFile f, String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }

    if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
        f.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    } else {
        f.firstIndex = -1;
        f.extIndex = 0;
    }
}

private void populateNonTiffFileInfo(PixelsFile f, String fileName, int dot) {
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

private int countUniqueExtensions(List<PixelsFile> files) {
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

private void parseMetadataFiles(FileSearchResult searchResult, CoreMetadata ms0) throws IOException {
    String workingDirPath = extractWorkingDirectoryPath();
    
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

private String extractWorkingDirectoryPath() {
    Location workingDir = new Location(currentId).getAbsoluteFile().getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    return workingDirPath;
}

private void parseHtmlMetadata(String htmFile, List<Double> exposureTimes, List<Double> zPositions, 
                              List<Double> emWaves, List<Double> exWaves) throws IOException {
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);

    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }

    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            parseExposureData(tokens, j, exposureTimes, emWaves, exWaves);
            j--; // Adjust for decrement in loop
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            parseZPositions(tokens, j + 2, zPositions);
        } else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
}

private void parseExposureData(String[] tokens, int j, List<Double> exposureTimes, 
                              List<Double> emWaves, List<Double> exWaves) {
    addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);

    int ndx = tokens[j].indexOf("Exposure") + 9;
    String exposure = tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (tokens[j].indexOf("nm") != -1) {
        parseWaveLengths(tokens[j], emWaves, exWaves);
    }
}

private void parseWaveLengths(String token, List<Double> emWaves, List<Double> exWaves) {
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

private void populateImageMetadata(CoreMetadata ms0) throws FormatException, IOException {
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

private void populateMetadataStore(List<Double> exposureTimes, List<Double> zPositions, 
                                   List<Double> emWaves, List<Double> exWaves) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    // populate Image element
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDetailedMetadata(store, exposureTimes, zPositions, emWaves, exWaves);
    }
}

private void populateDetailedMetadata(MetadataStore store, List<Double> exposureTimes, 
                                    List<Double> zPositions, List<Double> emWaves, List<Double> exWaves) {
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

    populatePlaneTimingAndStagePosition(store, exposureTimes, zPositions);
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