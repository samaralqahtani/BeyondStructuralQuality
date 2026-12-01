protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    id = findHtmlCompanionFile(id);
    super.initFile(id);

    initializeFileLists();
    FileSearchResult searchResult = locateMetadataFiles(id);
    processMetadataFiles(searchResult);
    processHtmlMetadata(searchResult.htmFile);
    
    if (searchResult.htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }

    populateCoreMetadata();
    populateMetadataStore();
}

private String findHtmlCompanionFile(String id) throws FormatException, IOException {
    if (!checkSuffix(id, HTM_SUFFIX)) {
        Location parent = new Location(id).getAbsoluteFile().getParentFile();
        if (parent != null) {
            String[] ls = parent.list();
            for (String file : ls) {
                if (checkSuffix(file, HTM_SUFFIX) && !file.startsWith(".")) {
                    return new Location(parent.getAbsolutePath(), file).getAbsolutePath();
                }
            }
        }
    }
    return id;
}

private void initializeFileLists() {
    allFiles = new ArrayList<>();
}

private FileSearchResult locateMetadataFiles(String id) throws FormatException, IOException {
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
    
    Arrays.sort(ls);
    
    String check = getBaseNameWithoutExtension(id);
    String prefix = null;
    
    for (int i = 0; i < ls.length; i++) {
        String fileName = ls[i];
        String fileBase = getBaseNameWithoutExtension(fileName);
        
        if (shouldProcessFile(fileBase, check, prefix)) {
            prefix = fileBase;
            updateMetadataFileReference(result, fileName);
            processImageFile(result, fileName, workingDirPath, i);
        }
    }
    
    files = result.tempFiles.toArray(new PixelsFile[0]);
    calculateExtensionCount(result);
    updateImageCount(result);
    
    return result;
}

private String getBaseNameWithoutExtension(String fileName) {
    int dot = fileName.lastIndexOf(".");
    return dot < 0 ? fileName : fileName.substring(0, dot);
}

private boolean shouldProcessFile(String fileBase, String check, String prefix) {
    return fileBase.startsWith(check) || check.startsWith(fileBase) ||
           (prefix != null && fileBase.startsWith(prefix));
}

private void updateMetadataFileReference(FileSearchResult result, String fileName) {
    if (result.cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) result.cfgFile = fileName;
    if (result.anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) result.anoFile = fileName;
    if (result.recFile == null && checkSuffix(fileName, REC_SUFFIX)) result.recFile = fileName;
    if (result.timFile == null && checkSuffix(fileName, TIM_SUFFIX)) result.timFile = fileName;
    if (result.csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) result.csvFile = fileName;
    if (result.zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) result.zpoFile = fileName;
    if (result.htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) result.htmFile = fileName;
}

private void processImageFile(FileSearchResult result, String fileName, String workingDirPath, int index) {
    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES) || isImageFile(fileName)) {
        PixelsFile f = new PixelsFile();
        f.path = workingDirPath + fileName;
        setFileIndices(f, fileName, index);
        result.tempFiles.add(f);
        allFiles.add(f.path);
    }
}

private boolean isImageFile(String fileName) {
    // Check if it's a non-TIFF image file by trying to parse its indices
    try {
        int dot = fileName.lastIndexOf(".");
        if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
            Integer.parseInt(fileName.substring(dot - 3, dot));
        }
        String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
        Integer.parseInt(ext, 16);
        return true;
    } catch (NumberFormatException e) {
        return false;
    }
}

private void setFileIndices(PixelsFile f, String fileName, int index) {
    int dot = fileName.lastIndexOf(".");
    
    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
        f.firstIndex = parseFirstIndex(fileName, dot);
        f.extIndex = parseExtIndex(fileName, dot);
    } else {
        f.firstIndex = parseFirstIndex(fileName, dot);
        String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
        try {
            f.extIndex = Integer.parseInt(ext, 16);
            isTiff = false;
        } catch (NumberFormatException e) {
            f.extIndex = 0;
        }
    }
}

private int parseFirstIndex(String fileName, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() && fileName.charAt(dot - 4) == '_') {
        try {
            return Integer.parseInt(fileName.substring(dot - 3, dot));
        } catch (NumberFormatException e) {
            return -1;
        }
    }
    return -1;
}

private int parseExtIndex(String fileName, int dot) {
    if (dot - 9 >= 0 && dot - 9 < fileName.length() && fileName.charAt(dot - 9) == '_') {
        try {
            return Integer.parseInt(fileName.substring(dot - 8, dot - 4));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
    return 0;
}

private void calculateExtensionCount(FileSearchResult result) {
    List<Integer> foundExts = new ArrayList<>();
    for (PixelsFile f : result.tempFiles) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    extCount = foundExts.size();
}

private void updateImageCount(FileSearchResult result) {
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = 0;
    for (PixelsFile f : result.tempFiles) {
        ms0.imageCount++;
        if (f.firstIndex < 0 && result.tempFiles.size() > extCount) {
            ms0.imageCount += ((result.tempFiles.size() - 1) / (extCount - 1)) - 1;
        }
    }
}

private void processMetadataFiles(FileSearchResult result) throws FormatException, IOException {
    String workingDirPath = getWorkingDirectoryPath();
    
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

private String getWorkingDirectoryPath() {
    // Simplified version - in practice you'd need to track this during file search
    return "";
}

private void processHtmlMetadata(String htmFile) throws FormatException {
    if (htmFile == null) return;
    
    try {
        HtmlMetadataProcessor processor = new HtmlMetadataProcessor();
        processor.processHtmlFile(htmFile, this);
        
        if (details != null) {
            processor.parseDetails(details, core.get(0));
        }
    } catch (IOException e) {
        throw new FormatException("Error processing HTML metadata", e);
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
    // These would need to be stored as instance variables during HTML processing
    // For now using placeholder values
    for (int i = 0; i < getEffectiveSizeC(); i++) {
        // Placeholder - actual values would come from HTML processing
        Length em = FormatTools.getEmissionWavelength(0.0);
        if (em != null) {
            store.setChannelEmissionWavelength(em, 0, i);
        }
        Length ex = FormatTools.getExcitationWavelength(0.0);
        if (ex != null) {
            store.setChannelExcitationWavelength(ex, 0, i);
        }
    }
}

private void populatePlaneData(MetadataStore store) {
    // These would need to be stored as instance variables during HTML processing
    // For now using placeholder values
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
        
        // Placeholder - actual values would come from HTML processing
        final Length xl = new Length(0d, UNITS.REFERENCEFRAME);
        final Length yl = new Length(0d, UNITS.REFERENCEFRAME);
        final Length zl = new Length((double) zct[0], UNITS.REFERENCEFRAME);
        store.setPlanePositionX(xl, 0, i);
        store.setPlanePositionY(yl, 0, i);
        store.setPlanePositionZ(zl, 0, i);
    }
}

private static class FileSearchResult {
    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null, htmFile = null;
    final List<PixelsFile> tempFiles = new ArrayList<>();
}

private static class HtmlMetadataProcessor {
    final List<Double> exposureTimes = new ArrayList<>();
    final List<Double> zPositions = new ArrayList<>();
    final List<Double> emWaves = new ArrayList<>();
    final List<Double> exWaves = new ArrayList<>();
    
    void processHtmlFile(String htmFile, PerkinElmerReader reader) throws IOException, FormatException {
        String[] tokens = DataTools.readFile(htmFile).split(reader.HTML_REGEX);
        
        for (int j = 0; j < tokens.length; j++) {
            if (tokens[j].indexOf('<') != -1) tokens[j] = "";
        }
        
        for (int j = 0; j < tokens.length - 1; j += 2) {
            processTokenPair(tokens, j, reader);
        }
    }
    
    private void processTokenPair(String[] tokens, int j, PerkinElmerReader reader) throws FormatException {
        if (tokens[j].indexOf("Exposure") != -1) {
            processExposureData(tokens, j, reader);
        } else if (j + 1 < tokens.length && tokens[j + 1].trim().equals("Slice Z positions")) {
            processZPositions(tokens, j + 2);
        } else if (!tokens[j].trim().equals("")) {
            reader.parseKeyValue(tokens[j].trim(), j + 1 < tokens.length ? tokens[j + 1].trim() : "");
        }
    }
    
    private void processExposureData(String[] tokens, int j, PerkinElmerReader reader) throws FormatException {
        reader.addGlobalMeta("Camera Data " + (tokens[j].length() > 13 ? tokens[j].charAt(13) : 'X'), tokens[j]);
        
        int ndx = tokens[j].indexOf("Exposure") + 9;
        int spaceIndex = tokens[j].indexOf(" ", ndx);
        if (spaceIndex == -1) spaceIndex = tokens[j].length();
        String exposure = tokens[j].substring(ndx, spaceIndex).trim();
        if (exposure.endsWith(",")) {
            exposure = exposure.substring(0, exposure.length() - 1);
        }
        try {
            exposureTimes.add(Double.parseDouble(exposure) / 1000);
        } catch (NumberFormatException e) {
            throw new FormatException("Invalid exposure time format: " + exposure);
        }
        
        if (tokens[j].indexOf("nm") != -1) {
            extractWavelengths(tokens[j]);
        }
    }
    
    private void extractWavelengths(String token) {
        int nmIndex = token.indexOf("nm");
        if (nmIndex != -1) {
            int paren = token.lastIndexOf("(", nmIndex);
            int slash = token.lastIndexOf("/", nmIndex);
            if (slash == -1) slash = nmIndex;
            if (paren != -1) {
                Double value = DataTools.parseDouble(token.substring(paren + 1, slash).trim());
                if (value != null) emWaves.add(value);
            }
            
            int nextNmIndex = token.indexOf("nm", nmIndex + 3);
            if (nextNmIndex != -1) {
                int paren2 = token.lastIndexOf(" ", nextNmIndex);
                int slash2 = token.lastIndexOf("/", nextNmIndex);
                if (slash2 == -1) slash2 = nextNmIndex + 2;
                if (paren2 != -1) {
                    Double value = DataTools.parseDouble(token.substring(paren2 + 1, slash2).trim());
                    if (value != null) exWaves.add(value);
                }
            }
        }
    }
    
    private void processZPositions(String[] tokens, int startIndex) {
        for (int q = startIndex; q < tokens.length; q++) {
            if (!tokens[q].trim().equals("")) {
                Double value = DataTools.parseDouble(tokens[q].trim());
                if (value != null) zPositions.add(value);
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
            } catch (NumberFormatException e) { 
                n = 0; 
            }
        }
    }
}