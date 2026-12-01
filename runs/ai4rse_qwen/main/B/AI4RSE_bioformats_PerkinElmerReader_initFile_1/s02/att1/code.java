protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    String htmlFile = findHtmlFile(id);
    
    super.initFile(htmlFile);

    allFiles = new ArrayList<String>();
    Location workingDir = new Location(htmlFile).getAbsoluteFile().getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    
    String[] fileList = getFileList(workingDir, htmlFile);

    LOGGER.info("Searching for all metadata companion files");
    FileMetadata fileMetadata = locateMetadataFiles(fileList, htmlFile, workingDirPath);
    
    files = fileMetadata.pixelsFiles.toArray(new PixelsFile[fileMetadata.pixelsFiles.size()]);
    extCount = countExtensions(files);

    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    processMetadataFiles(workingDirPath, fileMetadata, allFiles);

    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();

    if (fileMetadata.htmFile != null) {
        parseHtmlMetadata(fileMetadata.htmFile, exposureTimes, zPositions, emWaves, exWaves);
    } else {
        throw new FormatException("Valid header files not found.");
    }

    parseDetails(details, ms0);

    LOGGER.info("Populating metadata");
    validateAndSetImageProperties(ms0);

    populateMetadataStore(store -> populateMetadata(store, ms0, exposureTimes, zPositions, emWaves, exWaves));
}

private String findHtmlFile(String id) throws FormatException, IOException {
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

private String[] getFileList(Location workingDir, String htmlFile) throws IOException {
    String[] ls = workingDir.list(true);
    if (!new Location(htmlFile).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    Arrays.sort(ls);
    return ls;
}

private static class FileMetadata {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
    List<PixelsFile> pixelsFiles = new ArrayList<PixelsFile>();
    String prefix = null;
}

private FileMetadata locateMetadataFiles(String[] fileList, String htmlFile, String workingDirPath) {
    FileMetadata metadata = new FileMetadata();
    String baseName = extractBaseName(htmlFile);
    
    for (int i = 0; i < fileList.length; i++) {
        if (matchesBaseName(fileList[i], baseName, metadata.prefix)) {
            metadata.prefix = updatePrefix(fileList[i]);
            updateMetadataFileReferences(metadata, fileList[i]);
            
            PixelsFile pixelFile = createPixelFile(fileList[i], workingDirPath);
            if (pixelFile != null) {
                metadata.pixelsFiles.add(pixelFile);
            }
        }
    }
    
    return metadata;
}

private String extractBaseName(String fileName) {
    int dot = fileName.lastIndexOf(".");
    String check = dot < 0 ? fileName : fileName.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private boolean matchesBaseName(String fileName, String baseName, String prefix) {
    int dot = fileName.lastIndexOf(".");
    String nameWithoutExtension = dot < 0 ? fileName : fileName.substring(0, dot);
    return nameWithoutExtension.startsWith(baseName) || 
           baseName.startsWith(nameWithoutExtension) ||
           (prefix != null && nameWithoutExtension.startsWith(prefix));
}

private String updatePrefix(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot >= 0 ? fileName.substring(0, dot) : fileName;
}

private void updateMetadataFileReferences(FileMetadata metadata, String fileName) {
    if (metadata.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) metadata.cfgFile = fileName;
    if (metadata.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) metadata.anoFile = fileName;
    if (metadata.recFile == null && checkSuffix(fileName, REC_SUFFIX)) metadata.recFile = fileName;
    if (metadata.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) metadata.timFile = fileName;
    if (metadata.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) metadata.csvFile = fileName;
    if (metadata.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) metadata.zpoFile = fileName;
    if (metadata.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) metadata.htmFile = fileName;
}

private PixelsFile createPixelFile(String fileName, String workingDirPath) {
    try {
        PixelsFile f = new PixelsFile();
        f.path = workingDirPath + fileName;
        
        int dot = fileName.lastIndexOf(".");
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            setTiffIndices(f, fileName, dot);
        } else {
            setNonTiffIndices(f, fileName, dot);
            isTiff = false;
        }
        return f;
    } catch (NumberFormatException e) {
        LOGGER.debug("Failed to parse file extension", e);
        return null;
    }
}

private void setTiffIndices(PixelsFile f, String fileName, int dot) {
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

private void setNonTiffIndices(PixelsFile f, String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    } else {
        f.firstIndex = -1;
    }

    String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    f.extIndex = Integer.parseInt(ext, 16);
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

private int calculateImageCount(PixelsFile[] files, int extCount) {
    int imageCount = 0;
    for (PixelsFile f : files) {
        allFiles.add(f.path);
        imageCount++;
        if (f.firstIndex < 0 && files.length > extCount) {
            imageCount += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return imageCount;
}

private void processMetadataFiles(String workingDirPath, FileMetadata metadata, List<String> allFiles) {
    addUsedFile(workingDirPath, metadata.cfgFile);
    addUsedFile(workingDirPath, metadata.anoFile);
    addUsedFile(workingDirPath, metadata.recFile);
    addUsedFile(workingDirPath, metadata.timFile);
    if (metadata.timFile != null) metadata.timFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, metadata.csvFile);
    if (metadata.csvFile != null) metadata.csvFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, metadata.zpoFile);
    if (metadata.zpoFile != null) metadata.zpoFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, metadata.htmFile);
    if (metadata.htmFile != null) metadata.htmFile = allFiles.get(allFiles.size() - 1);

    if (metadata.timFile != null) parseTimFile(metadata.timFile);
    if (metadata.csvFile != null) parseCSVFile(metadata.csvFile);
    if (metadata.zpoFile != null && metadata.csvFile == null) parseZpoFile(metadata.zpoFile);
}

private void parseHtmlMetadata(String htmFile, List<Double> exposureTimes, List<Double> zPositions, 
                               List<Double> emWaves, List<Double> exWaves) throws IOException {
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }

    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureToken(tokens[j], exposureTimes, emWaves, exWaves);
            j--; // Adjust index due to decrement in original logic
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2, zPositions);
        } else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
}

private void processExposureToken(String token, List<Double> exposureTimes, List<Double> emWaves, List<Double> exWaves) {
    addGlobalMeta("Camera Data " + token.charAt(13), token);

    int ndx = token.indexOf("Exposure") + 9;
    String exposure = token.substring(ndx, token.indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (token.indexOf("nm") != -1) {
        processWavelengths(token, emWaves, exWaves);
    }
}

private void processWavelengths(String token, List<Double> emWaves, List<Double> exWaves) {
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
    for (int q = startIndex; q < tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            } catch (NumberFormatException e) {}
        }
    }
}

private void parseDetails(String details, CoreMetadata ms0) {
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

private void validateAndSetImageProperties(CoreMetadata ms0) throws FormatException, IOException {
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

private void populateMetadata(MetadataStore store, CoreMetadata ms0, List<Double> exposureTimes, 
                             List<Double> zPositions, List<Double> emWaves, List<Double> exWaves) {
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateDimensions(store, ms0);
        populateLogicalChannels(store, emWaves, exWaves);
        populatePlaneTimingAndStagePosition(store, exposureTimes, zPositions);
    }
}

private void populateDimensions(MetadataStore store, CoreMetadata ms0) {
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