protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    String htmlFile = findHtmlCompanionFile(id);
    
    super.initFile(htmlFile);

    allFiles = new ArrayList<String>();
    Location workingDir = getWorkingDirectory(htmlFile);
    String workingDirPath = getWorkingDirPath(workingDir);
    
    String[] fileList = getFileList(workingDir, htmlFile);
    String baseName = extractBaseName(htmlFile);

    LOGGER.info("Searching for all metadata companion files");
    
    MetadataFiles metadataFiles = locateMetadataFiles(fileList, baseName, workingDirPath);
    files = metadataFiles.pixelsFiles.toArray(new PixelsFile[0]);
    
    LOGGER.info("Finding image files");
    extCount = countUniqueExtensions(files);
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);
    
    collectAllFilePaths(files, allFiles);
    
    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    processMetadataFiles(metadataFiles, workingDirPath);
    
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();
    
    parseHtmlMetadata(metadataFiles.htmFile, exposureTimes, zPositions, emWaves, exWaves);
    
    parseDetailsForDimensions(ms0);
    
    LOGGER.info("Populating metadata");
    validateAndSetupPixelData(ms0);
    
    populateMetadataStore(store, exposureTimes, zPositions, emWaves, exWaves);
}

private String findHtmlCompanionFile(String id) throws FormatException {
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

private Location getWorkingDirectory(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    return workingDir;
}

private String getWorkingDirPath(Location workingDir) {
    String workingDirPath = workingDir.getPath();
    return workingDirPath.equals("") ? "" : workingDirPath + File.separator;
}

private String[] getFileList(Location workingDir, String id) throws IOException {
    if (new Location(id).exists()) {
        return workingDir.list(true);
    } else {
        return Location.getIdMap().keySet().toArray(new String[0]);
    }
}

private String extractBaseName(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private static class MetadataFiles {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
    final List<PixelsFile> pixelsFiles = new ArrayList<PixelsFile>();
}

private MetadataFiles locateMetadataFiles(String[] fileList, String baseName, String workingDirPath) {
    MetadataFiles metadataFiles = new MetadataFiles();
    String prefix = null;
    
    Arrays.sort(fileList);
    
    for (int i=0; i<fileList.length; i++) {
        int dotIndex = fileList[i].lastIndexOf(".");
        while (dotIndex == -1 && i < fileList.length - 1) {
            i++;
            dotIndex = fileList[i].lastIndexOf(".");
        }
        
        String fileNameWithoutExt = dotIndex < 0 ? fileList[i] : fileList[i].substring(0, dotIndex);
        
        if (fileNameWithoutExt.startsWith(baseName) || baseName.startsWith(fileNameWithoutExt) ||
            ((prefix != null) && (fileNameWithoutExt.startsWith(prefix)))) {
            
            prefix = fileList[i].substring(0, dotIndex);
            updateMetadataFileReferences(metadataFiles, fileList[i]);
            
            PixelsFile pixelFile = new PixelsFile();
            pixelFile.path = workingDirPath + fileList[i];
            
            processPixelFileIndexing(pixelFile, fileList[i], dotIndex, fileList.length);
            metadataFiles.pixelsFiles.add(pixelFile);
        }
    }
    
    return metadataFiles;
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

private void processPixelFileIndexing(PixelsFile pixelFile, String fileName, int dotIndex, int fileLength) {
    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
        processTiffFileIndexing(pixelFile, fileName, dotIndex);
    } else {
        processNonTiffFileIndexing(pixelFile, fileName, dotIndex);
    }
}

private void processTiffFileIndexing(PixelsFile pixelFile, String fileName, int dotIndex) {
    if (dotIndex - 4 >= 0 && dotIndex - 4 < fileName.length() && fileName.charAt(dotIndex - 4) == '_') {
        pixelFile.firstIndex = Integer.parseInt(fileName.substring(dotIndex - 3, dotIndex));
    } else {
        pixelFile.firstIndex = -1;
    }
    
    if (dotIndex - 9 >= 0 && dotIndex - 9 < fileName.length() && fileName.charAt(dotIndex - 9) == '_') {
        pixelFile.extIndex = Integer.parseInt(fileName.substring(dotIndex - 8, dotIndex - 4));
    } else {
        pixelFile.firstIndex = -1; // This seems like a bug in original code, keeping as-is
        pixelFile.extIndex = 0;
    }
}

private void processNonTiffFileIndexing(PixelsFile pixelFile, String fileName, int dotIndex) {
    try {
        if (dotIndex - 4 >= 0 && dotIndex - 4 < fileName.length() && fileName.charAt(dotIndex - 4) == '_') {
            pixelFile.firstIndex = Integer.parseInt(fileName.substring(dotIndex - 3, dotIndex));
        } else {
            pixelFile.firstIndex = -1;
        }
        
        String ext = dotIndex + 1 < fileName.length() ? fileName.substring(dotIndex + 1) : "";
        pixelFile.extIndex = Integer.parseInt(ext, 16);
        isTiff = false;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
    }
}

private int countUniqueExtensions(PixelsFile[] files) {
    List<Integer> foundExts = new ArrayList<Integer>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    return foundExts.size();
}

private int calculateImageCount(PixelsFile[] files, int extCount) {
    int imageCount = 0;
    for (PixelsFile f : files) {
        imageCount++;
        if (f.firstIndex < 0 && files.length > extCount) {
            imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return imageCount;
}

private void collectAllFilePaths(PixelsFile[] files, List<String> allFiles) {
    for (PixelsFile f : files) {
        allFiles.add(f.path);
    }
}

private void processMetadataFiles(MetadataFiles metadataFiles, String workingDirPath) {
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

private void parseHtmlMetadata(String htmFile, List<Double> exposureTimes, List<Double> zPositions, 
                               List<Double> emWaves, List<Double> exWaves) throws IOException {
    if (htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }
    
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    
    for (int j=0; j<tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }
    
    for (int j=0; j<tokens.length-1; j+=2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureToken(tokens[j], exposureTimes, emWaves, exWaves);
            j--; // Adjust index after processing
        }
        else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2, zPositions);
        }
        else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
}

private void processExposureToken(String token, List<Double> exposureTimes, 
                                 List<Double> emWaves, List<Double> exWaves) {
    addGlobalMeta("Camera Data " + token.charAt(13), token);
    
    int ndx = token.indexOf("Exposure") + 9;
    String exposure = token.substring(ndx, token.indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);
    
    if (token.indexOf("nm") != -1) {
        processWavelengthData(token, emWaves, exWaves);
    }
}

private void processWavelengthData(String token, List<Double> emWaves, List<Double> exWaves) {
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
    for (int q=startIndex; q<tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                zPositions.add(DataTools.parseDouble(tokens[q].trim()));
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

private void validateAndSetupPixelData(CoreMetadata ms0) throws FormatException, IOException {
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
    
    validateAndAdjustDimensions(ms0);
}

private void validateAndAdjustDimensions(CoreMetadata ms0) {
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

private void populateMetadataStore(MetadataStore store, List<Double> exposureTimes, 
                                  List<Double> zPositions, List<Double> emWaves, List<Double> exWaves) 
                                  throws FormatException {
    MetadataTools.populatePixels(store, this, true);
    
    // populate Image element
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, exposureTimes, zPositions, emWaves, exWaves);
    }
}

private void populateExtendedMetadata(MetadataStore store, List<Double> exposureTimes, 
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
    for (int i=0; i<getEffectiveSizeC(); i++) {
        populateChannelWavelengths(store, emWaves, exWaves, i);
    }
    
    // populate PlaneTiming and StagePosition
    populatePlaneData(store, exposureTimes, zPositions);
}

private void populateChannelWavelengths(MetadataStore store, List<Double> emWaves, List<Double> exWaves, int channelIndex) {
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

private void populatePlaneData(MetadataStore store, List<Double> exposureTimes, List<Double> zPositions) {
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