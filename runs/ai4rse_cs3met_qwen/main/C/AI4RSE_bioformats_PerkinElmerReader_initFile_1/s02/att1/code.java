protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    id = findHtmlCompanionFile(id);
    super.initFile(id);

    allFiles = new ArrayList<>();
    Location workingDir = getWorkingDirectory(id);
    String workingDirPath = getWorkingDirPath(workingDir);
    
    String[] fileList = getFileList(id, workingDir);
    
    LOGGER.info("Searching for all metadata companion files");
    
    FileSearchResult searchResult = locateMetadataFiles(fileList, id, workingDirPath);
    files = searchResult.pixelsFiles.toArray(new PixelsFile[0]);
    
    extCount = countUniqueExtensions();
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount();
    
    processMetadataFiles(workingDirPath, searchResult);
    
    parseMetadataValues(searchResult.htmFile);
    
    populateCoreMetadata(ms0);
    populateMetadataStore(store);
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
    return workingDir == null ? new Location(".") : workingDir;
}

private String getWorkingDirPath(Location workingDir) {
    String workingDirPath = workingDir.getPath();
    return workingDirPath.equals("") ? "" : workingDirPath + File.separator;
}

private String[] getFileList(String id, Location workingDir) {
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
    List<PixelsFile> pixelsFiles = new ArrayList<>();
    String prefix = null;
}

private FileSearchResult locateMetadataFiles(String[] ls, String id, String workingDirPath) throws IOException {
    FileSearchResult result = new FileSearchResult();
    
    String check = getFileBaseName(id);
    
    for (int i = 0; i < ls.length; i++) {
        String fileName = ls[i];
        String fileBase = getFileBaseName(fileName);
        
        if (shouldProcessFile(fileBase, check, result.prefix)) {
            result.prefix = getFileBaseName(fileName);
            
            updateMetadataFileReferences(result, fileName);
            
            PixelsFile pixelFile = createPixelsFile(workingDirPath + fileName, fileName, i);
            if (pixelFile != null) {
                result.pixelsFiles.add(pixelFile);
            }
        }
    }
    
    return result;
}

private String getFileBaseName(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot < 0 ? fileName : fileName.substring(0, dot);
}

private boolean shouldProcessFile(String fileBase, String check, String prefix) {
    return fileBase.startsWith(check) || check.startsWith(fileBase) ||
           (prefix != null && fileBase.startsWith(prefix));
}

private void updateMetadataFileReferences(FileSearchResult result, String fileName) {
    if (result.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) result.cfgFile = fileName;
    if (result.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) result.anoFile = fileName;
    if (result.recFile == null && checkSuffix(fileName, REC_SUFFIX)) result.recFile = fileName;
    if (result.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) result.timFile = fileName;
    if (result.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) result.csvFile = fileName;
    if (result.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) result.zpoFile = fileName;
    if (result.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) result.htmFile = fileName;
}

private PixelsFile createPixelsFile(String filePath, String fileName, int index) {
    PixelsFile f = new PixelsFile();
    f.path = filePath;
    
    try {
        setFileIndices(f, fileName, index);
        return f;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return null;
    }
}

private void setFileIndices(PixelsFile f, String fileName, int index) {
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

private int countUniqueExtensions() {
    List<Integer> foundExts = new ArrayList<>();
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

private void processMetadataFiles(String workingDirPath, FileSearchResult result) {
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

private void parseMetadataValues(String htmFile) throws FormatException {
    if (htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }
    
    MetadataParser parser = new MetadataParser();
    parser.parseHtmlFile(htmFile);
    
    if (details != null) {
        parser.parseDetails(details);
    }
}

private class MetadataParser {
    final List<Double> exposureTimes = new ArrayList<>();
    final List<Double> zPositions = new ArrayList<>();
    final List<Double> emWaves = new ArrayList<>();
    final List<Double> exWaves = new ArrayList<>();
    
    void parseHtmlFile(String htmFile) throws IOException {
        String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
        
        for (int j = 0; j < tokens.length; j++) {
            if (tokens[j].indexOf('<') != -1) tokens[j] = "";
        }
        
        for (int j = 0; j < tokens.length - 1; j += 2) {
            processTokenPair(tokens, j);
        }
    }
    
    private void processTokenPair(String[] tokens, int j) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureData(tokens, j);
            j--; // Adjust loop counter
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2);
        } else if (!tokens[j].trim().equals("")) {
            parseKeyValue(tokens[j].trim(), tokens[j + 1].trim());
        }
    }
    
    private void processExposureData(String[] tokens, int j) {
        addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
        extractExposureTime(tokens[j]);
        extractWavelengths(tokens[j]);
    }
    
    private void extractExposureTime(String token) {
        int ndx = token.indexOf("Exposure") + 9;
        String exposure = token.substring(ndx, token.indexOf(" ", ndx)).trim();
        if (exposure.endsWith(",")) {
            exposure = exposure.substring(0, exposure.length() - 1);
        }
        exposureTimes.add(Double.parseDouble(exposure) / 1000);
    }
    
    private void extractWavelengths(String token) {
        if (token.indexOf("nm") != -1) {
            extractEmissionWavelength(token);
            extractExcitationWavelength(token);
        }
    }
    
    private void extractEmissionWavelength(String token) {
        int nmIndex = token.indexOf("nm");
        int paren = token.lastIndexOf("(", nmIndex);
        int slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex;
        emWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    }
    
    private void extractExcitationWavelength(String token) {
        int nmIndex = token.indexOf("nm", token.indexOf("nm") + 3);
        if (nmIndex != -1) {
            int paren = token.lastIndexOf(" ", nmIndex);
            int slash = token.lastIndexOf("/", nmIndex);
            if (slash == -1) slash = nmIndex + 2;
            exWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
        }
    }
    
    private void processZPositions(String[] tokens, int startIndex) {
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
    
    void parseDetails(String details) {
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

private void populateCoreMetadata(CoreMetadata ms0) throws FormatException, IOException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
    
    setPixelType(ms0);
    adjustDimensions(ms0);
    setMetadataProperties(ms0);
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

private void setMetadataProperties(CoreMetadata ms0) {
    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;
}

private void populateMetadataStore(MetadataStore store) throws FormatException {
    MetadataTools.populatePixels(store, this, true);
    
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalDimensions(store);
        populateInstrumentData(store);
        populateChannelData(store);
        populatePlaneData(store);
    }
}

private void populatePhysicalDimensions(MetadataStore store) {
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

private void populateChannelData(MetadataStore store) {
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

private void populatePlaneData(MetadataStore store) {
    long start = startTime != null ? DateTools.getTime(startTime, DATE_FORMAT) : 0;
    long end = finishTime != null ? DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT) : 0;
    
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
            final Length zl = zPosition != null ? new Length(zPosition, UNITS.REFERENCEFRAME) : null;
            
            store.setPlanePositionX(xl, 0, i);
            store.setPlanePositionY(yl, 0, i);
            store.setPlanePositionZ(zl, 0, i);
        }
    }
}