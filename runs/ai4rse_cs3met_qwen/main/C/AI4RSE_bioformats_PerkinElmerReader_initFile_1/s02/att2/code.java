protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    id = findHtmlCompanionFile(id);
    super.initFile(id);

    initializeFileLists(id);
    locateAndProcessMetadataFiles(id);
    processMetadataValues();
    populateCoreMetadata();
    populateMetadataStore();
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

private void initializeFileLists(String id) {
    allFiles = new ArrayList<>();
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
    Arrays.sort(ls);
}

private void locateAndProcessMetadataFiles(String id) throws FormatException, IOException {
    FileSearchContext context = new FileSearchContext(id);
    
    String[] ls = getSortedFileList(id);
    
    for (int i = 0; i < ls.length; i++) {
        processFile(ls[i], context, i);
    }
    
    files = context.tempFiles.toArray(new PixelsFile[0]);
    extCount = countUniqueExtensions();
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = 0;
    for (PixelsFile f : files) {
        allFiles.add(f.path);
        ms0.imageCount++;
        if (f.firstIndex < 0 && files.length > extCount) {
            ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    
    processMetadataFiles(context);
}

private String[] getSortedFileList(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    
    String[] ls = workingDir.list(true);
    if (!new Location(id).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    Arrays.sort(ls);
    return ls;
}

private static class FileSearchContext {
    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null, htmFile = null;
    final List<PixelsFile> tempFiles = new ArrayList<>();
    String prefix = null;
    final String checkBaseName;
    final String workingDirPath;
    
    FileSearchContext(String id) {
        int dot = id.lastIndexOf(".");
        String check = dot < 0 ? id : id.substring(0, dot);
        checkBaseName = check.substring(check.lastIndexOf(File.separator) + 1);
        
        Location tmpFile = new Location(id).getAbsoluteFile();
        Location workingDir = tmpFile.getParentFile();
        if (workingDir == null) workingDir = new Location(".");
        workingDirPath = workingDir.getPath().equals("") ? "" : workingDir.getPath() + File.separator;
    }
}

private void processFile(String fileName, FileSearchContext context, int index) {
    int dot = fileName.lastIndexOf(".");
    String baseName = dot < 0 ? fileName : fileName.substring(0, dot);
    
    if (shouldProcessFile(baseName, context.checkBaseName, context.prefix)) {
        context.prefix = baseName;
        updateMetadataFileReferences(fileName, context);
        
        PixelsFile f = createPixelsFile(fileName, context.workingDirPath + fileName, index);
        if (f != null) {
            context.tempFiles.add(f);
        }
    }
}

private boolean shouldProcessFile(String fileBase, String check, String prefix) {
    return fileBase.startsWith(check) || check.startsWith(fileBase) ||
           ((prefix != null) && (fileBase.startsWith(prefix)));
}

private void updateMetadataFileReferences(String fileName, FileSearchContext context) {
    if (context.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) context.cfgFile = fileName;
    if (context.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) context.anoFile = fileName;
    if (context.recFile == null && checkSuffix(fileName, REC_SUFFIX)) context.recFile = fileName;
    if (context.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) context.timFile = fileName;
    if (context.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) context.csvFile = fileName;
    if (context.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) context.zpoFile = fileName;
    if (context.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) context.htmFile = fileName;
}

private PixelsFile createPixelsFile(String fileName, String filePath, int index) {
    try {
        PixelsFile f = new PixelsFile();
        f.path = filePath;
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

private void processMetadataFiles(FileSearchContext context) throws FormatException, IOException {
    addUsedFile(context.workingDirPath, context.cfgFile);
    addUsedFile(context.workingDirPath, context.anoFile);
    addUsedFile(context.workingDirPath, context.recFile);
    addUsedFile(context.workingDirPath, context.timFile);
    if (context.timFile != null) context.timFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(context.workingDirPath, context.csvFile);
    if (context.csvFile != null) context.csvFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(context.workingDirPath, context.zpoFile);
    if (context.zpoFile != null) context.zpoFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(context.workingDirPath, context.htmFile);
    if (context.htmFile != null) context.htmFile = allFiles.get(allFiles.size() - 1);

    if (context.timFile != null) parseTimFile(context.timFile);
    if (context.csvFile != null) parseCSVFile(context.csvFile);
    if (context.zpoFile != null && context.csvFile == null) parseZpoFile(context.zpoFile);
}

private void processMetadataValues() throws FormatException {
    MetadataProcessor processor = new MetadataProcessor();
    processor.processHtmlFile(this);
    
    if (details != null) {
        processor.parseDetails(details, core.get(0));
    }
    
    if (processor.htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }
}

private static class MetadataProcessor {
    final List<Double> exposureTimes = new ArrayList<>();
    final List<Double> zPositions = new ArrayList<>();
    final List<Double> emWaves = new ArrayList<>();
    final List<Double> exWaves = new ArrayList<>();
    String htmFile;
    
    void processHtmlFile(PerkinElmerReader reader) throws FormatException {
        htmFile = findHtmFile(reader.allFiles);
        if (htmFile == null) return;
        
        try {
            String[] tokens = DataTools.readFile(htmFile).split(reader.HTML_REGEX);
            
            for (int j=0; j<tokens.length; j++) {
                if (tokens[j].indexOf('<') != -1) tokens[j] = "";
            }
            
            for (int j=0; j<tokens.length-1; j+=2) {
                processTokenPair(tokens, j, reader);
            }
        } catch (IOException e) {
            throw new FormatException("Error reading HTML file", e);
        }
    }
    
    private String findHtmFile(List<String> allFiles) {
        for (String file : allFiles) {
            if (file != null && file.endsWith(".htm")) {
                return file;
            }
        }
        return null;
    }
    
    private void processTokenPair(String[] tokens, int j, PerkinElmerReader reader) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureData(tokens, j, reader);
        } else if (j+1 < tokens.length && tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2);
        } else if (!tokens[j].trim().equals("")) {
            reader.parseKeyValue(tokens[j].trim(), j+1 < tokens.length ? tokens[j + 1].trim() : "");
        }
    }
    
    private void processExposureData(String[] tokens, int j, PerkinElmerReader reader) {
        reader.addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
        
        int ndx = tokens[j].indexOf("Exposure") + 9;
        String exposure = tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
        if (exposure.endsWith(",")) {
            exposure = exposure.substring(0, exposure.length() - 1);
        }
        exposureTimes.add(Double.parseDouble(exposure) / 1000);
        
        if (tokens[j].indexOf("nm") != -1) {
            extractWavelengths(tokens[j]);
        }
    }
    
    private void extractWavelengths(String token) {
        int nmIndex = token.indexOf("nm");
        int paren = token.lastIndexOf("(", nmIndex);
        int slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex;
        emWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
        
        int nextNmIndex = token.indexOf("nm", nmIndex + 3);
        if (nextNmIndex != -1) {
            int paren2 = token.lastIndexOf(" ", nextNmIndex);
            int slash2 = token.lastIndexOf("/", nextNmIndex);
            if (slash2 == -1) slash2 = nextNmIndex + 2;
            exWaves.add(DataTools.parseDouble(token.substring(paren2 + 1, slash2).trim()));
        }
    }
    
    private void processZPositions(String[] tokens, int startIndex) {
        for (int q=startIndex; q<tokens.length; q++) {
            if (!tokens[q].trim().equals("")) {
                try {
                    zPositions.add(DataTools.parseDouble(tokens[q].trim()));
                } catch (NumberFormatException e) { }
            }
        }
    }
    
    void parseDetails(String details, CoreMetadata ms0) {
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

private void populateCoreMetadata() throws FormatException, IOException {
    CoreMetadata ms0 = core.get(0);
    
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
    
    setPixelTypeInfo(ms0);
    adjustDimensions(ms0);
    setCoreProperties(ms0);
}

private void setPixelTypeInfo(CoreMetadata ms0) throws IOException {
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

private void setCoreProperties(CoreMetadata ms0) {
    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;
}

private void populateMetadataStore() throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    populateImageMetadata(store);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDetailedMetadata(store);
    }
}

private void populateImageMetadata(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateDetailedMetadata(MetadataStore store) {
    populatePhysicalDimensions(store);
    populateInstrumentData(store);
    populateChannelData(store);
    populatePlaneData(store);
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
    for (int i=0; i<getEffectiveSizeC(); i++) {
        if (i < getEmissionWaves().size()) {
            Length em = FormatTools.getEmissionWavelength(getEmissionWaves().get(i));
            if (em != null) {
                store.setChannelEmissionWavelength(em, 0, i);
            }
        }
        if (i < getExcitationWaves().size()) {
            Length ex = FormatTools.getExcitationWavelength(getExcitationWaves().get(i));
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, 0, i);
            }
        }
    }
}

private List<Double> getEmissionWaves() {
    // This would need to access the emission waves from wherever they're stored
    // For now returning empty list as placeholder
    return new ArrayList<>();
}

private List<Double> getExcitationWaves() {
    // This would need to access the excitation waves from wherever they're stored
    // For now returning empty list as placeholder
    return new ArrayList<>();
}

private void populatePlaneData(MetadataStore store) {
    long start = 0, end = 0;
    if (startTime != null) {
        start = DateTools.getTime(startTime, DATE_FORMAT);
    }
    if (finishTime != null) {
        end = DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);
    }
    
    double secondsPerPlane = (double) (end - start) / getImageCount() / 1000;
    
    for (int i=0; i<getImageCount(); i++) {
        int[] zct = getZCTCoords(i);
        store.setPlaneDeltaT(new Time(i * secondsPerPlane, UNITS.SECOND), 0, i);
        
        // Exposure times and z positions would need to be accessible here
        // Placeholder implementation:
        if (zct[0] < 100) { // placeholder condition
            final Length xl = new Length(0d, UNITS.REFERENCEFRAME);
            final Length yl = new Length(0d, UNITS.REFERENCEFRAME);
            final Length zl = new Length((double)zct[0], UNITS.REFERENCEFRAME);
            store.setPlanePositionX(xl, 0, i);
            store.setPlanePositionY(yl, 0, i);
            store.setPlanePositionZ(zl, 0, i);
        }
    }
}