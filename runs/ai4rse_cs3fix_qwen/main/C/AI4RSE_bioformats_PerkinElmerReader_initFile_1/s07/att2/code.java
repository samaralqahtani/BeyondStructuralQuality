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
    String workingDirPath;
    PixelsFile[] files;
    int extCount;
    String details;
}

private FileSearchResult searchForMetadataFiles(String id) throws FormatException, IOException {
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

    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null;
    String htmFile = null;

    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();

    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    check = check.substring(check.lastIndexOf(File.separator) + 1);

    String prefix = null;
    Arrays.sort(ls);

    for (int i=0; i<ls.length; i++) {
        int d = ls[i].lastIndexOf(".");
        while (d == -1 && i < ls.length - 1) {
            i++;
            d = ls[i].lastIndexOf(".");
        }
        String s = d < 0 ? ls[i] : ls[i].substring(0, d);

        if (s.startsWith(check) || check.startsWith(s) || ((prefix != null) && (s.startsWith(prefix)))) {
            prefix = ls[i].substring(0, d);
            if (cfgFile == null && checkSuffix(ls[i], CFG_SUFFIX)) cfgFile = ls[i];
            if (anoFile == null && checkSuffix(ls[i], ANO_SUFFIX)) anoFile = ls[i];
            if (recFile == null && checkSuffix(ls[i], REC_SUFFIX)) recFile = ls[i];
            if (timFile == null && checkSuffix(ls[i], TIM_SUFFIX)) timFile = ls[i];
            if (csvFile == null && checkSuffix(ls[i], CSV_SUFFIX)) csvFile = ls[i];
            if (zpoFile == null && checkSuffix(ls[i], ZPO_SUFFIX)) zpoFile = ls[i];
            if (htmFile == null && checkSuffix(ls[i], HTM_SUFFIX)) htmFile = ls[i];

            PixelsFile f = new PixelsFile();
            f.path = workingDirPath + ls[i];
            populatePixelsFileIndices(f, ls[i], tempFiles);
        }
    }

    FileSearchResult result = new FileSearchResult();
    result.cfgFile = cfgFile;
    result.anoFile = anoFile;
    result.recFile = recFile;
    result.timFile = timFile;
    result.csvFile = csvFile;
    result.zpoFile = zpoFile;
    result.htmFile = htmFile;
    result.workingDirPath = workingDirPath;
    result.files = tempFiles.toArray(new PixelsFile[tempFiles.size()]);
    result.extCount = countExtensions(result.files);
    result.details = this.details;
    
    this.files = result.files;
    this.extCount = result.extCount;
    
    return result;
}

private void populatePixelsFileIndices(PixelsFile f, String fileName, List<PixelsFile> tempFiles) {
    int dot = fileName.lastIndexOf(".");
    try {
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            parseTiffFileIndices(f, fileName, dot);
        } else {
            parseNonTiffFileIndices(f, fileName, dot);
        }
        tempFiles.add(f);
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
    }
}

private void parseTiffFileIndices(PixelsFile f, String fileName, int dot) {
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

private void parseNonTiffFileIndices(PixelsFile f, String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }

    String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    f.extIndex = Integer.parseInt(ext, 16);
    isTiff = false;
}

private int countExtensions(PixelsFile[] files) {
    List<Integer> foundExts = new ArrayList<Integer>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    return foundExts.size();
}

private void parseEssentialMetadataFiles(FileSearchResult searchResult) throws FormatException, IOException {
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = 0;
    
    for (PixelsFile f : files) {
        allFiles.add(f.path);
        ms0.imageCount++;
        if (f.firstIndex < 0 && files.length > extCount) {
            ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    addUsedFile(searchResult.workingDirPath, searchResult.cfgFile);
    addUsedFile(searchResult.workingDirPath, searchResult.anoFile);
    addUsedFile(searchResult.workingDirPath, searchResult.recFile);
    addUsedFile(searchResult.workingDirPath, searchResult.timFile);
    
    if (searchResult.timFile != null) {
        searchResult.timFile = allFiles.get(allFiles.size() - 1);
        parseTimFile(searchResult.timFile);
    }
    
    addUsedFile(searchResult.workingDirPath, searchResult.csvFile);
    if (searchResult.csvFile != null) {
        searchResult.csvFile = allFiles.get(allFiles.size() - 1);
        try {
            parseCSVFile(searchResult.csvFile);
        } catch (IOException e) {
            LOGGER.warn("Could not parse CSV file", e);
        }
    }
    
    addUsedFile(searchResult.workingDirPath, searchResult.zpoFile);
    if (searchResult.zpoFile != null && searchResult.csvFile == null) {
        searchResult.zpoFile = allFiles.get(allFiles.size() - 1);
        try {
            parseZpoFile(searchResult.zpoFile);
        } catch (IOException e) {
            LOGGER.warn("Could not parse ZPO file", e);
        }
    }
    
    addUsedFile(searchResult.workingDirPath, searchResult.htmFile);
    if (searchResult.htmFile != null) {
        searchResult.htmFile = allFiles.get(allFiles.size() - 1);
    }
}

private static class HtmlMetadataResult {
    List<Double> exposureTimes = new ArrayList<Double>();
    List<Double> zPositions = new ArrayList<Double>();
    List<Double> emWaves = new ArrayList<Double>();
    List<Double> exWaves = new ArrayList<Double>();
}

private HtmlMetadataResult parseHtmlMetadata(String htmFile) throws IOException {
    HtmlMetadataResult result = new HtmlMetadataResult();
    
    if (htmFile == null) {
        throw new RuntimeException(new FormatException("Valid header files not found."));
    }

    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    for (int j=0; j<tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }

    for (int j=0; j<tokens.length-1; j+=2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            parseExposureData(tokens, j, result);
            j--; // Adjust index after processing
        }
        else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            parseZPositions(tokens, j + 2, result.zPositions);
        }
        else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
    
    return result;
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
        parseWavelengthData(tokens[index], result);
    }
}

private void parseWavelengthData(String token, HtmlMetadataResult result) {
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
    for (int q=startIndex; q<tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            }
            catch (NumberFormatException e) { }
        }
    }
}

private void processImageDimensions(String details) {
    if (details != null) {
        String[] tokens = details.split("\\s");
        int n = 0;
        CoreMetadata ms0 = core.get(0);
        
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

private void validateAndSetupImageMetadata() throws FormatException, IOException {
    CoreMetadata ms0 = core.get(0);
    
    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }

    if (isTiff) {
        tiff.setId(getFile(0));
        ms0.pixelType = tiff.getPixelType();
    }
    else {
        int bpp = 0;
        RandomAccessInputStream tmp = null;
        try {
            tmp = new RandomAccessInputStream(getFile(0));
            bpp = (int) (tmp.length() - 6) / (getSizeX() * getSizeY());
        } finally {
            if (tmp != null) {
                tmp.close();
            }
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
        populateMinimumMetadataLevel(store, htmlResult);
    }
}

private void populateMinimumMetadataLevel(MetadataStore store, HtmlMetadataResult htmlResult) {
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
        if (i < htmlResult.emWaves.size()) {
            Length em = FormatTools.getEmissionWavelength(htmlResult.emWaves.get(i));
            if (em != null) {
                store.setChannelEmissionWavelength(em, 0, i);
            }
        }
        if (i < htmlResult.exWaves.size()) {
            Length ex = FormatTools.getExcitationWavelength(htmlResult.exWaves.get(i));
            if (ex != null) {
                store.setChannelExcitationWavelength(ex, 0, i);
            }
        }
    }

    populatePlaneTimingAndStagePosition(store, htmlResult);
}

private void populatePlaneTimingAndStagePosition(MetadataStore store, HtmlMetadataResult htmlResult) {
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
        if (zct[1] < htmlResult.exposureTimes.size() && htmlResult.exposureTimes.get(zct[1]) != null) {
            store.setPlaneExposureTime(new Time(htmlResult.exposureTimes.get(zct[1]), UNITS.SECOND), 0, i);
        }

        if (zct[0] < htmlResult.zPositions.size()) {
            final Double zPosition = htmlResult.zPositions.get(zct[0]);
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