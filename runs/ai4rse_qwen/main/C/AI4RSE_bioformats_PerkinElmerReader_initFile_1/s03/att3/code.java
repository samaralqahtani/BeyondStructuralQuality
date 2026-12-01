protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    String htmlFileId = findHtmlCompanionFile(id);
    super.initFile(htmlFileId);
    
    initializeWorkingDirectoryAndFiles(htmlFileId);
    
    MetadataFiles metadataFiles = searchForMetadataFiles();
    processImageFiles(metadataFiles);
    
    tiff = new MinimalTiffReader();
    
    LOGGER.info("Parsing metadata values");
    parseRequiredMetadataFiles(metadataFiles);
    
    HtmlMetadata htmlMetadata = parseHtmlFile(metadataFiles.htmFile);
    if (htmlMetadata == null) {
        throw new FormatException("Valid header files not found.");
    }
    
    CoreMetadata ms0 = core.get(0);
    parseDetailsForDimensions(ms0);
    populateCoreMetadata(ms0);
    
    populateMetadataStore(htmlMetadata);
}

private String findHtmlCompanionFile(String id) throws FormatException, IOException {
    LOGGER.info("Finding HTML companion file");
    
    if (checkSuffix(id, HTM_SUFFIX)) {
        return id;
    }
    
    Location parent = new Location(id).getAbsoluteFile().getParentFile();
    String[] ls = parent.list();
    for (String file : ls) {
        if (checkSuffix(file, HTM_SUFFIX) && !file.startsWith(".")) {
            return new Location(parent.getAbsolutePath(), file).getAbsolutePath();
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
    
    Arrays.sort(ls);
}

private class MetadataFiles {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
}

private MetadataFiles searchForMetadataFiles() {
    LOGGER.info("Searching for all metadata companion files");
    
    MetadataFiles metadataFiles = new MetadataFiles();
    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();
    
    int dot = currentId.lastIndexOf(".");
    String check = dot < 0 ? currentId : currentId.substring(0, dot);
    check = check.substring(check.lastIndexOf(File.separator) + 1);
    
    String prefix = null;
    String[] ls = new File(currentId).getParentFile().list();
    Arrays.sort(ls);
    
    for (int i=0; i<ls.length; i++) {
        PixelsFile file = processFileEntry(ls[i], check, prefix, metadataFiles);
        if (file != null) {
            tempFiles.add(file);
        }
    }
    
    files = tempFiles.toArray(new PixelsFile[tempFiles.size()]);
    return metadataFiles;
}

private PixelsFile processFileEntry(String fileName, String check, String prefix, MetadataFiles metadataFiles) {
    int d = fileName.lastIndexOf(".");
    String s = d < 0 ? fileName : fileName.substring(0, d);
    
    if (s.startsWith(check) || check.startsWith(s) ||
        ((prefix != null) && (s.startsWith(prefix)))) {
        
        updateMetadataFiles(fileName, metadataFiles);
        
        PixelsFile f = new PixelsFile();
        f.path = new File(new File(currentId).getParent(), fileName).getPath();
        parseFileIndices(fileName, f);
        
        return f;
    }
    
    return null;
}

private void updateMetadataFiles(String fileName, MetadataFiles metadataFiles) {
    if (metadataFiles.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) metadataFiles.cfgFile = fileName;
    if (metadataFiles.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) metadataFiles.anoFile = fileName;
    if (metadataFiles.recFile == null && checkSuffix(fileName, REC_SUFFIX)) metadataFiles.recFile = fileName;
    if (metadataFiles.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) metadataFiles.timFile = fileName;
    if (metadataFiles.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) metadataFiles.csvFile = fileName;
    if (metadataFiles.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) metadataFiles.zpoFile = fileName;
    if (metadataFiles.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) metadataFiles.htmFile = fileName;
}

private void parseFileIndices(String fileName, PixelsFile f) {
    int dot = fileName.lastIndexOf(".");
    
    try {
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            parseTiffFileIndices(fileName, dot, f);
        } else {
            parseNonTiffFileIndices(fileName, dot, f);
        }
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        f.firstIndex = -1;
        f.extIndex = 0;
    }
}

private void parseTiffFileIndices(String fileName, int dot, PixelsFile f) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() &&
        fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }
    
    if (dot - 9 >= 0 && dot - 9 < fileName.length() &&
        fileName.charAt(dot - 9) == '_') {
        f.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    } else {
        f.firstIndex = files.length;
        f.extIndex = 0;
    }
}

private void parseNonTiffFileIndices(String fileName, int dot, PixelsFile f) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() &&
        fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }
    
    String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    f.extIndex = Integer.parseInt(ext, 16);
    isTiff = false;
}

private void processImageFiles(MetadataFiles metadataFiles) {
    LOGGER.info("Finding image files");
    
    List<Integer> foundExts = new ArrayList<Integer>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    extCount = foundExts.size();
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = 0;
    
    for (PixelsFile f : files) {
        allFiles.add(f.path);
        ms0.imageCount++;
        if (f.firstIndex < 0 && files.length > extCount) {
            ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
}

private void parseRequiredMetadataFiles(MetadataFiles metadataFiles) {
    String workingDirPath = new File(currentId).getParent();
    if (workingDirPath == null) workingDirPath = "";
    
    addUsedFile(workingDirPath, metadataFiles.cfgFile);
    addUsedFile(workingDirPath, metadataFiles.anoFile);
    addUsedFile(workingDirPath, metadataFiles.recFile);
    addUsedFile(workingDirPath, metadataFiles.timFile);
    addUsedFile(workingDirPath, metadataFiles.csvFile);
    addUsedFile(workingDirPath, metadataFiles.zpoFile);
    addUsedFile(workingDirPath, metadataFiles.htmFile);
    
    if (metadataFiles.timFile != null) {
        parseTimFile(allFiles.get(allFiles.size() - 1));
    }
    if (metadataFiles.csvFile != null) {
        parseCSVFile(allFiles.get(allFiles.size() - 1));
    }
    if (metadataFiles.zpoFile != null && metadataFiles.csvFile == null) {
        parseZpoFile(allFiles.get(allFiles.size() - 1));
    }
}

private class HtmlMetadata {
    List<Double> exposureTimes = new ArrayList<Double>();
    List<Double> zPositions = new ArrayList<Double>();
    List<Double> emWaves = new ArrayList<Double>();
    List<Double> exWaves = new ArrayList<Double>();
}

private HtmlMetadata parseHtmlFile(String htmFile) throws IOException {
    if (htmFile == null) {
        return null;
    }
    
    HtmlMetadata htmlMetadata = new HtmlMetadata();
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    
    for (int j=0; j<tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
    
    for (int j=0; j<tokens.length-1; j+=2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureToken(tokens, j, htmlMetadata);
            j--;
        }
        else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositionsTokens(tokens, j, htmlMetadata);
        }
        else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
    
    return htmlMetadata;
}

private void processExposureToken(String[] tokens, int j, HtmlMetadata htmlMetadata) {
    addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
    
    int ndx = tokens[j].indexOf("Exposure") + 9;
    String exposure =
        tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    htmlMetadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);
    
    if (tokens[j].indexOf("nm") != -1) {
        processWavelengthTokens(tokens, j, htmlMetadata);
    }
}

private void processWavelengthTokens(String[] tokens, int j, HtmlMetadata htmlMetadata) {
    int nmIndex = tokens[j].indexOf("nm");
    int paren = tokens[j].lastIndexOf("(", nmIndex);
    int slash = tokens[j].lastIndexOf("/", nmIndex);
    if (slash == -1) slash = nmIndex;
    htmlMetadata.emWaves.add(
        DataTools.parseDouble(tokens[j].substring(paren + 1, slash).trim()));
    if (tokens[j].indexOf("nm", nmIndex + 3) != -1) {
        nmIndex = tokens[j].indexOf("nm", nmIndex + 3);
        paren = tokens[j].lastIndexOf(" ", nmIndex);
        slash = tokens[j].lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex + 2;
        htmlMetadata.exWaves.add(
            DataTools.parseDouble(tokens[j].substring(paren + 1, slash).trim()));
    }
}

private void processZPositionsTokens(String[] tokens, int j, HtmlMetadata htmlMetadata) {
    for (int q=j + 2; q<tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                htmlMetadata.zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            }
            catch (NumberFormatException e) { }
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
            }
            catch (NumberFormatException e) { n = 0; }
        }
    }
}

private void populateCoreMetadata(CoreMetadata ms0) throws FormatException, IOException {
    LOGGER.info("Populating metadata");
    
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }
    
    if (isTiff) {
        tiff.setId(getFile(0));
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
    
    if (ms0.sizeZ <= 0) ms0.sizeZ = 1;
    if (ms0.sizeC <= 0) ms0.sizeC = 1;
    
    if (ms0.sizeT <= 0 || ms0.imageCount % (ms0.sizeZ * ms0.sizeC) == 0) {
        ms0.sizeT = ms0.imageCount / (ms0.sizeZ * ms0.sizeC);
    }
    else {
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
    
    populateImageMetadata(store);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDimensionsMetadata(store);
        populateLogicalChannelMetadata(store, htmlMetadata);
        populatePlaneMetadata(store, htmlMetadata);
    }
}

private void populateImageMetadata(MetadataStore store) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
}

private void populateDimensionsMetadata(MetadataStore store) {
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

private void populateLogicalChannelMetadata(MetadataStore store, HtmlMetadata htmlMetadata) {
    for (int i=0; i<getEffectiveSizeC(); i++) {
        if (i < htmlMetadata.emWaves.size()) {
            Length em = FormatTools.getEmissionWavelength(htmlMetadata.emWaves.get(i));
            if (em != null) {
                store.setChannelEmissionWavelength(em, 0, i);
            }
        }
        if (i < htmlMetadata.exWaves.size()) {
            Length ex = FormatTools.getExcitationWavelength(htmlMetadata.exWaves.get(i));
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, 0, i);
            }
        }
    }
}

private void populatePlaneMetadata(MetadataStore store, HtmlMetadata htmlMetadata) {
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
        if (zct[1] < htmlMetadata.exposureTimes.size() && htmlMetadata.exposureTimes.get(zct[1]) != null) {
            store.setPlaneExposureTime(new Time(htmlMetadata.exposureTimes.get(zct[1]), UNITS.SECOND), 0, i);
        }
        
        if (zct[0] < htmlMetadata.zPositions.size()) {
            final Double zPosition = htmlMetadata.zPositions.get(zct[0]);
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