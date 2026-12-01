protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    String htmlFile = findHtmlFile(id);
    super.initFile(htmlFile);

    initializeFileLists();
    String workingDirPath = getWorkingDirectoryPath(htmlFile);
    String[] fileList = getFileList(workingDirPath);

    LOGGER.info("Searching for all metadata companion files");
    FileMetadata fileMetadata = locateMetadataFiles(fileList, htmlFile, workingDirPath);
    files = fileMetadata.pixelsFiles.toArray(new PixelsFile[0]);

    LOGGER.info("Finding image files");
    extCount = countUniqueExtensions(files);

    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = calculateImageCount(files, extCount);

    populateAllFiles(files);

    tiff = new MinimalTiffReader();

    LOGGER.info("Parsing metadata values");
    parseMetadataFiles(workingDirPath, fileMetadata);

    LOGGER.info("Parsing HTML metadata");
    HtmlMetadata htmlMetadata = parseHtmlMetadata(fileMetadata.htmFile);

    LOGGER.info("Populating metadata from details");
    parseDetailsMetadata(htmlMetadata);

    validateAndSetImageDimensions(ms0);

    populateMetadataStore(store, htmlMetadata);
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

private void initializeFileLists() {
    allFiles = new ArrayList<>();
}

private String getWorkingDirectoryPath(String id) {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    return workingDirPath.equals("") ? "" : workingDirPath + File.separator;
}

private String[] getFileList(String workingDirPath) throws IOException {
    String[] ls = new Location(workingDirPath).list(true);
    if (!new Location(workingDirPath).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
    }
    Arrays.sort(ls);
    return ls;
}

private FileMetadata locateMetadataFiles(String[] ls, String id, String workingDirPath) {
    FileMetadata metadata = new FileMetadata();
    final List<PixelsFile> tempFiles = new ArrayList<>();

    String check = extractFileNameWithoutExtension(id);
    String prefix = null;

    for (int i = 0; i < ls.length; i++) {
        String fileName = ls[i];
        if (!matchesFileNamePattern(fileName, check, prefix)) continue;

        prefix = extractPrefix(fileName);
        updateMetadataFileReferences(metadata, fileName);
        
        PixelsFile f = new PixelsFile();
        f.path = workingDirPath + fileName;
        f.firstIndex = extractFirstIndex(fileName);
        
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            f.extIndex = extractTiffExtIndex(fileName, i);
            tempFiles.add(f);
        } else {
            if (processNonTiffFile(fileName, f, tempFiles)) {
                f.extIndex = extractNonTiffExtIndex(fileName);
                isTiff = false;
                tempFiles.add(f);
            }
        }
    }

    metadata.pixelsFiles = tempFiles;
    return metadata;
}

private String extractFileNameWithoutExtension(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
}

private boolean matchesFileNamePattern(String fileName, String check, String prefix) {
    int dot = fileName.lastIndexOf(".");
    String baseName = dot < 0 ? fileName : fileName.substring(0, dot);
    return baseName.startsWith(check) || check.startsWith(baseName) ||
           ((prefix != null) && (baseName.startsWith(prefix)));
}

private String extractPrefix(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot > 0 ? fileName.substring(0, dot) : fileName;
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

private int extractFirstIndex(String fileName) {
    int dot = fileName.lastIndexOf(".");
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        return Integer.parseInt(fileName.substring(dot - 3, dot));
    }
    return -1;
}

private int extractTiffExtIndex(String fileName, int defaultIndex) {
    int dot = fileName.lastIndexOf(".");
    if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
        return Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    } else {
        return 0;
    }
}

private boolean processNonTiffFile(String fileName, PixelsFile f, List<PixelsFile> tempFiles) {
    try {
        f.firstIndex = extractFirstIndex(fileName);
        tempFiles.add(f);
        return true;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return false;
    }
}

private int extractNonTiffExtIndex(String fileName) {
    int dot = fileName.lastIndexOf(".");
    String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
    return Integer.parseInt(ext, 16);
}

private int countUniqueExtensions(PixelsFile[] files) {
    List<Integer> foundExts = new ArrayList<>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    return foundExts.size();
}

private int calculateImageCount(PixelsFile[] files, int extCount) {
    int count = 0;
    for (PixelsFile f : files) {
        count++;
        if (f.firstIndex < 0 && files.length > extCount) {
            count += ((files.length - 1) / (extCount - 1)) - 1;
        }
    }
    return count;
}

private void populateAllFiles(PixelsFile[] files) {
    for (PixelsFile f : files) {
        allFiles.add(f.path);
    }
}

private void parseMetadataFiles(String workingDirPath, FileMetadata metadata) throws IOException {
    addUsedFile(workingDirPath, metadata.cfgFile);
    addUsedFile(workingDirPath, metadata.anoFile);
    addUsedFile(workingDirPath, metadata.recFile);
    addUsedFile(workingDirPath, metadata.timFile);
    addUsedFile(workingDirPath, metadata.csvFile);
    addUsedFile(workingDirPath, metadata.zpoFile);
    addUsedFile(workingDirPath, metadata.htmFile);

    if (metadata.timFile != null) parseTimFile(metadata.timFile);
    if (metadata.csvFile != null) parseCSVFile(metadata.csvFile);
    if (metadata.zpoFile != null && metadata.csvFile == null) parseZpoFile(metadata.zpoFile);
}

private HtmlMetadata parseHtmlMetadata(String htmFile) throws IOException {
    HtmlMetadata htmlMetadata = new HtmlMetadata();
    
    if (htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }

    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }

    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureToken(tokens, j, htmlMetadata);
            j--; // Adjust index due to processing
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2, htmlMetadata);
        } else if (!tokens[j].trim().equals("")) {
            parseKeyValue(tokens[j].trim(), tokens[j + 1].trim());
        }
    }
    
    return htmlMetadata;
}

private void processExposureToken(String[] tokens, int j, HtmlMetadata htmlMetadata) {
    addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);
    int ndx = tokens[j].indexOf("Exposure") + 9;
    String exposure = tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    htmlMetadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (tokens[j].indexOf("nm") != -1) {
        extractWavelengths(tokens[j], htmlMetadata);
    }
}

private void extractWavelengths(String token, HtmlMetadata htmlMetadata) {
    int nmIndex = token.indexOf("nm");
    int paren = token.lastIndexOf("(", nmIndex);
    int slash = token.lastIndexOf("/", nmIndex);
    if (slash == -1) slash = nmIndex;
    htmlMetadata.emWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    
    if (token.indexOf("nm", nmIndex + 3) != -1) {
        nmIndex = token.indexOf("nm", nmIndex + 3);
        paren = token.lastIndexOf(" ", nmIndex);
        slash = token.lastIndexOf("/", nmIndex);
        if (slash == -1) slash = nmIndex + 2;
        htmlMetadata.exWaves.add(DataTools.parseDouble(token.substring(paren + 1, slash).trim()));
    }
}

private void processZPositions(String[] tokens, int startIndex, HtmlMetadata htmlMetadata) {
    for (int q = startIndex; q < tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                htmlMetadata.zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            } catch (NumberFormatException e) {}
        }
    }
}

private void parseDetailsMetadata(HtmlMetadata htmlMetadata) {
    if (details != null) {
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

private void validateAndSetImageDimensions(CoreMetadata ms0) throws FormatException {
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

private void populateMetadataStore(MetadataStore store, HtmlMetadata htmlMetadata) {
    MetadataTools.populatePixels(store, this, true);

    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalSizes(store);
        populateInstrumentData(store);
        populateChannelData(store, htmlMetadata);
        populatePlaneData(store, htmlMetadata);
    }
}

private void populatePhysicalSizes(MetadataStore store) {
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

private void populateChannelData(MetadataStore store, HtmlMetadata htmlMetadata) {
    for (int i = 0; i < getEffectiveSizeC(); i++) {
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

private void populatePlaneData(MetadataStore store, HtmlMetadata htmlMetadata) {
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

// Helper classes to reduce method complexity
private static class FileMetadata {
    String cfgFile, anoFile, recFile, timFile, csvFile, zpoFile, htmFile;
    List<PixelsFile> pixelsFiles = new ArrayList<>();
}

private static class HtmlMetadata {
    final List<Double> exposureTimes = new ArrayList<>();
    final List<Double> zPositions = new ArrayList<>();
    final List<Double> emWaves = new ArrayList<>();
    final List<Double> exWaves = new ArrayList<>();
}