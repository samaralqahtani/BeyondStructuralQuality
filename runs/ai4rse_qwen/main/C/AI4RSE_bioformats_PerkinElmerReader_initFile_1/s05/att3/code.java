protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    id = findHtmlFileIfNeeded(id);
    super.initFile(id);
    
    initializeWorkingDirectoryAndFiles(id);
    
    LOGGER.info("Searching for all metadata companion files");
    MetadataFiles metadataFiles = findMetadataFiles();
    
    files = metadataFiles.pixelsFiles.toArray(new PixelsFile[metadataFiles.pixelsFiles.size()]);
    
    LOGGER.info("Finding image files");
    extCount = countUniqueExtensions();
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount();
    
    tiff = new MinimalTiffReader();
    
    LOGGER.info("Parsing metadata values");
    parseMetadataFiles(metadataFiles);
    
    // Parse HTML file for metadata
    HtmlParseResult htmlResult = parseHtmlFile(metadataFiles.htmFile);
    final List<Double> exposureTimes = htmlResult.exposureTimes;
    final List<Double> zPositions = htmlResult.zPositions;
    final List<Double> emWaves = htmlResult.emWaves;
    final List<Double> exWaves = htmlResult.exWaves;
    
    parseDetailsForDimensions();
    
    LOGGER.info("Populating metadata");
    validateAndSetupPixelData();
    
    setupCoreMetadata(ms0);
    
    // Populate metadata store
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    populateImageMetadata(store);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDetailedMetadata(store, exposureTimes, zPositions, emWaves, exWaves);
    }
}

private String findHtmlFileIfNeeded(String id) throws IOException {
    LOGGER.info("Finding HTML companion file");
    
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

private void initializeWorkingDirectoryAndFiles(String id) throws IOException {
    allFiles = new ArrayList<String>();
    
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
    
    // Store working directory path for later use
    this.workingDirPath = workingDirPath;
}

private MetadataFiles findMetadataFiles() throws IOException {
    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null;
    String htmFile = null;
    
    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();
    
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    check = check.substring(check.lastIndexOf(File.separator) + 1);
    
    String[] ls = workingDir.list(true);
    if (!new Location(id).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    
    String prefix = null;
    Arrays.sort(ls);
    
    for (int i=0; i<ls.length; i++) {
        // make sure that the file has a name similar to the name of the
        // specified file
        
        int d = ls[i].lastIndexOf(".");
        while (d == -1 && i < ls.length - 1) {
            i++;
            d = ls[i].lastIndexOf(".");
        }
        String s = d < 0 ? ls[i] : ls[i].substring(0, d);
        
        if (s.startsWith(check) || check.startsWith(s) ||
            ((prefix != null) && (s.startsWith(prefix))))
        {
            prefix = ls[i].substring(0, d);
            if (cfgFile == null && checkSuffix(ls[i], CFG_SUFFIX)) cfgFile = ls[i];
            if (anoFile == null && checkSuffix(ls[i], ANO_SUFFIX)) anoFile = ls[i];
            if (recFile == null && checkSuffix(ls[i], REC_SUFFIX)) recFile = ls[i];
            if (timFile == null && checkSuffix(ls[i], TIM_SUFFIX)) timFile = ls[i];
            if (csvFile == null && checkSuffix(ls[i], CSV_SUFFIX)) csvFile = ls[i];
            if (zpoFile == null && checkSuffix(ls[i], ZPO_SUFFIX)) zpoFile = ls[i];
            if (htmFile == null && checkSuffix(ls[i], HTM_SUFFIX)) htmFile = ls[i];
            
            PixelsFile f = createPixelsFile(ls[i], workingDirPath);
            if (f != null) {
                tempFiles.add(f);
            }
        }
    }
    
    return new MetadataFiles(cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile, tempFiles);
}

private PixelsFile createPixelsFile(String fileName, String workingDirPath) {
    try {
        PixelsFile f = new PixelsFile();
        f.path = workingDirPath + fileName;
        
        int dot = fileName.lastIndexOf(".");
        
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            parseTiffFileIndices(f, fileName, dot);
        } else {
            parseNonTiffFileIndices(f, fileName, dot);
        }
        
        return f;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return null;
    }
}

private void parseTiffFileIndices(PixelsFile f, String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() &&
        fileName.charAt(dot - 4) == '_')
    {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    }
    else {
        f.firstIndex = -1;
    }
    
    if (dot - 9 >= 0 && dot - 9 < fileName.length() &&
        fileName.charAt(dot - 9) == '_')
    {
        f.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    }
    else {
        f.extIndex = 0;
    }
}

private void parseNonTiffFileIndices(PixelsFile f, String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() &&
        fileName.charAt(dot - 4) == '_')
    {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    }
    else {
        f.firstIndex = -1;
    }
    
    String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    f.extIndex = Integer.parseInt(ext, 16);
    isTiff = false;
}

private int countUniqueExtensions() {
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

private void parseMetadataFiles(MetadataFiles metadataFiles) throws IOException {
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

private HtmlParseResult parseHtmlFile(String htmFile) throws IOException {
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();
    
    if (htmFile != null) {
        String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
        
        for (int j=0; j<tokens.length; j++) {
            if (tokens[j].indexOf('<') != -1) tokens[j] = "";
        }
        
        for (int j=0; j<tokens.length-1; j+=2) {
            if (tokens[j].indexOf("Exposure") != -1) {
                addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
                
                int ndx = tokens[j].indexOf("Exposure") + 9;
                String exposure =
                    tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
                if (exposure.endsWith(",")) {
                    exposure = exposure.substring(0, exposure.length() - 1);
                }
                exposureTimes.add(Double.parseDouble(exposure) / 1000);
                
                if (tokens[j].indexOf("nm") != -1) {
                    int nmIndex = tokens[j].indexOf("nm");
                    int paren = tokens[j].lastIndexOf("(", nmIndex);
                    int slash = tokens[j].lastIndexOf("/", nmIndex);
                    if (slash == -1) slash = nmIndex;
                    emWaves.add(
                        DataTools.parseDouble(tokens[j].substring(paren + 1, slash).trim()));
                    if (tokens[j].indexOf("nm", nmIndex + 3) != -1) {
                        nmIndex = tokens[j].indexOf("nm", nmIndex + 3);
                        paren = tokens[j].lastIndexOf(" ", nmIndex);
                        slash = tokens[j].lastIndexOf("/", nmIndex);
                        if (slash == -1) slash = nmIndex + 2;
                        exWaves.add(
                            DataTools.parseDouble(tokens[j].substring(paren + 1, slash).trim()));
                    }
                }
                
                j--;
            }
            else if (tokens[j + 1].trim().equals("Slice Z positions")) {
                for (int q=j + 2; q<tokens.length; q++) {
                    if (!tokens[q].trim().equals("")) {
                        try {
                            zPositions.add(DataTools.parseDouble(tokens[q].trim()));
                        }
                        catch (NumberFormatException e) { }
                    }
                }
            }
            else if (!tokens[j].trim().equals("")) {
                tokens[j] = tokens[j].trim();
                tokens[j + 1] = tokens[j + 1].trim();
                parseKeyValue(tokens[j], tokens[j + 1]);
            }
        }
    }
    else {
        throw new FormatException("Valid header files not found.");
    }
    
    return new HtmlParseResult(exposureTimes, zPositions, emWaves, exWaves);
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
            }
            catch (NumberFormatException e) { n = 0; }
        }
    }
}

private void validateAndSetupPixelData() throws FormatException, IOException {
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
    
    if (isTiff) {
        tiff.setId(getFile(0));
    }
}

private void setupCoreMetadata(CoreMetadata ms0) throws IOException {
    if (isTiff) {
        ms0.pixelType = tiff.getPixelType();
    }
    else {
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
    }
    else {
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

private void populateImageMetadata(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateDetailedMetadata(MetadataStore store, 
                                     List<Double> exposureTimes, 
                                     List<Double> zPositions,
                                     List<Double> emWaves,
                                     List<Double> exWaves) {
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
    for (int i=0; i<getEffectiveSizeC(); i++) {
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
    
    // populate PlaneTiming and StagePosition
    populatePlaneMetadata(store, exposureTimes, zPositions);
}

private void populatePlaneMetadata(MetadataStore store, 
                                 List<Double> exposureTimes, 
                                 List<Double> zPositions) {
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

// Helper classes to reduce method parameter count and improve readability
private static class MetadataFiles {
    final String cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile;
    final List<PixelsFile> pixelsFiles;
    
    MetadataFiles(String cfgFile, String anoFile, String recFile, String timFile, 
                  String csvFile, String zpoFile, String htmFile, List<PixelsFile> pixelsFiles) {
        this.cfgFile = cfgFile;
        this.anoFile = anoFile;
        this.recFile = recFile;
        this.timFile = timFile;
        this.csvFile = csvFile;
        this.zpoFile = zpoFile;
        this.htmFile = htmFile;
        this.pixelsFiles = pixelsFiles;
    }
}

private static class HtmlParseResult {
    final List<Double> exposureTimes;
    final List<Double> zPositions;
    final List<Double> emWaves;
    final List<Double> exWaves;
    
    HtmlParseResult(List<Double> exposureTimes, List<Double> zPositions, 
                   List<Double> emWaves, List<Double> exWaves) {
        this.exposureTimes = exposureTimes;
        this.zPositions = zPositions;
        this.emWaves = emWaves;
        this.exWaves = exWaves;
    }
}