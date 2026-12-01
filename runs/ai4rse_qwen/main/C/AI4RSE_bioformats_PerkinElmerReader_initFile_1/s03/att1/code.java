protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    String htmlFile = findHtmlCompanionFile(id);
    
    super.initFile(htmlFile);

    allFiles = new ArrayList<String>();
    Location workingDir = getWorkingDirectory(htmlFile);
    String workingDirPath = getWorkingDirectoryPath(workingDir);
    
    String[] fileList = getFileList(workingDir, htmlFile);
    Arrays.sort(fileList);

    LOGGER.info("Searching for all metadata companion files");
    
    MetadataFiles metadataFiles = locateMetadataFiles(fileList, htmlFile, workingDirPath);
    files = metadataFiles.pixelsFiles.toArray(new PixelsFile[metadataFiles.pixelsFiles.size()]);
    
    processImageFiles();
    
    parseRequiredMetadataFiles(metadataFiles, workingDirPath);
    
    HtmlMetadata htmlMetadata = parseHtmlMetadata(metadataFiles.htmFile);
    
    parseDetailsForDimensions();
    
    validateAndSetupCoreMetadata();
    
    populateMetadataStore(htmlMetadata);
}

private String findHtmlCompanionFile(String id) throws FormatException, IOException {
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

private String getWorkingDirectoryPath(Location workingDir) {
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

private static class MetadataFiles {
    String cfgFile = null;
    String anoFile = null;
    String recFile = null;
    String timFile = null;
    String csvFile = null;
    String zpoFile = null;
    String htmFile = null;
    List<PixelsFile> pixelsFiles = new ArrayList<PixelsFile>();
}

private MetadataFiles locateMetadataFiles(String[] fileList, String id, String workingDirPath) 
        throws FormatException, IOException {
    
    MetadataFiles metadataFiles = new MetadataFiles();
    
    String baseName = getBaseFileName(id);
    String prefix = null;

    for (int i = 0; i < fileList.length; i++) {
        String fileName = fileList[i];
        
        int dotIndex = fileName.lastIndexOf(".");
        while (dotIndex == -1 && i < fileList.length - 1) {
            i++;
            dotIndex = fileList[i].lastIndexOf(".");
        }
        
        String fileNameWithoutExtension = dotIndex < 0 ? fileName : fileName.substring(0, dotIndex);

        if (fileNameWithoutExtension.startsWith(baseName) || baseName.startsWith(fileNameWithoutExtension) ||
            (prefix != null && fileNameWithoutExtension.startsWith(prefix))) {
            
            prefix = fileName.substring(0, dotIndex);
            updateMetadataFileReferences(metadataFiles, fileName);
            
            PixelsFile pixelFile = createPixelFile(fileName, workingDirPath, dotIndex);
            if (pixelFile != null) {
                metadataFiles.pixelsFiles.add(pixelFile);
            }
        }
    }
    
    return metadataFiles;
}

private String getBaseFileName(String id) {
    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    return check.substring(check.lastIndexOf(File.separator) + 1);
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

private PixelsFile createPixelFile(String fileName, String workingDirPath, int dotIndex) 
        throws FormatException, IOException {
    
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;

    try {
        if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
            parseTiffFileIndices(f, fileName, dotIndex);
        } else {
            parseNonTiffFileIndices(f, fileName, dotIndex);
            isTiff = false;
        }
        return f;
    } catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
        return null;
    }
}

private void parseTiffFileIndices(PixelsFile f, String fileName, int dotIndex) {
    if (dotIndex - 4 >= 0 && dotIndex - 4 < fileName.length() && fileName.charAt(dotIndex - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dotIndex - 3, dotIndex));
    } else {
        f.firstIndex = -1;
    }

    if (dotIndex - 9 >= 0 && dotIndex - 9 < fileName.length() && fileName.charAt(dotIndex - 9) == '_') {
        f.extIndex = Integer.parseInt(fileName.substring(dotIndex - 8, dotIndex - 4));
    } else {
        f.firstIndex = -1; // Note: This seems like a bug in original code, setting firstIndex instead of extIndex
        f.extIndex = 0;
    }
}

private void parseNonTiffFileIndices(PixelsFile f, String fileName, int dotIndex) 
        throws NumberFormatException {
    
    if (dotIndex - 4 >= 0 && dotIndex - 4 < fileName.length() && fileName.charAt(dotIndex - 4) == '_') {
        f.firstIndex = Integer.parseInt(fileName.substring(dotIndex - 3, dotIndex));
    } else {
        f.firstIndex = -1;
    }

    String ext = dotIndex + 1 < fileName.length() ? fileName.substring(dotIndex + 1) : "";
    f.extIndex = Integer.parseInt(ext, 16);
}

private void processImageFiles() {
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

private void parseRequiredMetadataFiles(MetadataFiles metadataFiles, String workingDirPath) 
        throws IOException {
    
    LOGGER.info("Parsing metadata values");
    
    addUsedFile(workingDirPath, metadataFiles.cfgFile);
    addUsedFile(workingDirPath, metadataFiles.anoFile);
    addUsedFile(workingDirPath, metadataFiles.recFile);
    addUsedFile(workingDirPath, metadataFiles.timFile);
    
    if (metadataFiles.timFile != null) {
        String timFilePath = allFiles.get(allFiles.size() - 1);
        addUsedFile(workingDirPath, metadataFiles.csvFile);
        
        if (metadataFiles.csvFile != null) {
            String csvFilePath = allFiles.get(allFiles.size() - 1);
            addUsedFile(workingDirPath, metadataFiles.zpoFile);
            
            if (metadataFiles.zpoFile != null) {
                String zpoFilePath = allFiles.get(allFiles.size() - 1);
                addUsedFile(workingDirPath, metadataFiles.htmFile);
                
                if (metadataFiles.htmFile != null) {
                    String htmFilePath = allFiles.get(allFiles.size() - 1);
                    parseTimFile(timFilePath);
                    parseCSVFile(csvFilePath);
                    if (metadataFiles.zpoFile != null && metadataFiles.csvFile == null) {
                        parseZpoFile(zpoFilePath);
                    }
                }
            }
        }
    }
}

private static class HtmlMetadata {
    List<Double> exposureTimes = new ArrayList<Double>();
    List<Double> zPositions = new ArrayList<Double>();
    List<Double> emWaves = new ArrayList<Double>();
    List<Double> exWaves = new ArrayList<Double>();
}

private HtmlMetadata parseHtmlMetadata(String htmFile) throws IOException {
    if (htmFile == null) {
        throw new FormatException("Valid header files not found.");
    }
    
    HtmlMetadata htmlMetadata = new HtmlMetadata();
    String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);

    for (int j = 0; j < tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
    }

    for (int j = 0; j < tokens.length - 1; j += 2) {
        if (tokens[j].indexOf("Exposure") != -1) {
            parseExposureData(tokens, j, htmlMetadata);
            j--; // Adjust index due to inner loop
        } else if (tokens[j + 1].trim().equals("Slice Z positions")) {
            parseZPositions(tokens, j + 2, htmlMetadata);
        } else if (!tokens[j].trim().equals("")) {
            tokens[j] = tokens[j].trim();
            tokens[j + 1] = tokens[j + 1].trim();
            parseKeyValue(tokens[j], tokens[j + 1]);
        }
    }
    
    return htmlMetadata;
}

private void parseExposureData(String[] tokens, int index, HtmlMetadata htmlMetadata) {
    addGlobalMeta("Camera Data " + tokens[index].charAt(13), tokens[index]);

    int ndx = tokens[index].indexOf("Exposure") + 9;
    String exposure = tokens[index].substring(ndx, tokens[index].indexOf(" ", ndx)).trim();
    if (exposure.endsWith(",")) {
        exposure = exposure.substring(0, exposure.length() - 1);
    }
    htmlMetadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);

    if (tokens[index].indexOf("nm") != -1) {
        parseWaveLengths(tokens[index], htmlMetadata);
    }
}

private void parseWaveLengths(String token, HtmlMetadata htmlMetadata) {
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

private void parseZPositions(String[] tokens, int startIndex, HtmlMetadata htmlMetadata) {
    for (int q = startIndex; q < tokens.length; q++) {
        if (!tokens[q].trim().equals("")) {
            try {
                htmlMetadata.zPositions.add(DataTools.parseDouble(tokens[q].trim()));
            } catch (NumberFormatException e) {
                // Ignore invalid numbers
            }
        }
    }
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
            } catch (NumberFormatException e) {
                n = 0;
            }
        }
    }
}

private void validateAndSetupCoreMetadata() throws FormatException, IOException {
    LOGGER.info("Populating metadata");

    if (files.length == 0) {
        throw new FormatException("TIFF files not found.");
    }

    CoreMetadata ms0 = core.get(0);
    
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

    validateDimensionSizes(ms0);
    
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

private void validateDimensionSizes(CoreMetadata ms0) {
    if (ms0.sizeZ <= 0) ms0.sizeZ = 1;
    if (ms0.sizeC <= 0) ms0.sizeC = 1;

    if (ms0.sizeT <= 0 || ms0.imageCount % (ms0.sizeZ * ms0.sizeC) == 0) {
        ms0.sizeT = ms0.imageCount / (ms0.sizeZ * ms0.sizeC);
    } else {
        ms0.imageCount = ms0.sizeZ * ms0.sizeC * ms0.sizeT;
        if (ms0.imageCount > files.length) {
            ms0.imageCount = files.length;
            ms0.sizeT = ms0.imageCount / (ms0.sizeZ * ms0.sizeC);
        }
    }
}

private void populateMetadataStore(HtmlMetadata htmlMetadata) {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populatePhysicalDimensions(store);
        populateInstrumentAndImageLink(store);
        populateLogicalChannel(store, htmlMetadata);
        populatePlaneTimingAndStagePosition(store, htmlMetadata);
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

private void populateInstrumentAndImageLink(MetadataStore store) {
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}

private void populateLogicalChannel(MetadataStore store, HtmlMetadata htmlMetadata) {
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

private void populatePlaneTimingAndStagePosition(MetadataStore store, HtmlMetadata htmlMetadata) {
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