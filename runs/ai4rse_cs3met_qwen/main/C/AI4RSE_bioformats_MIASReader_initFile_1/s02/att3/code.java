protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);

    if (checkSuffix(id, "txt")) {
        handleTxtFileInitialization(id);
        return;
    }

    if (!isGroupFiles()) {
        handleSingleFileInitialization(id);
        return;
    }

    handleGroupedFileInitialization(id);
}

private void handleTxtFileInitialization(String id) throws FormatException, IOException {
    Location base = new Location(id).getAbsoluteFile();
    Location plate = resolvePlateLocation(base);

    String[] list = plate.list(true);
    Arrays.sort(list);
    
    for (String f : list) {
        if (f.startsWith("Well")) {
            Location well = new Location(plate, f);
            String[] wellList = well.list(true);
            Arrays.sort(wellList);
            
            for (String file : wellList) {
                String path = new Location(well, file).getAbsolutePath();
                if (isThisType(path) && checkSuffix(path, new String[]{"tif", "tiff"})) {
                    initFile(path);
                    return;
                }
            }
        }
    }

    throw new FormatException("Could not locate an appropriate TIFF file.");
}

private Location resolvePlateLocation(Location base) throws IOException {
    if (base.getParentFile().getName().equals("Batchresults")) {
        Location experiment = base.getParentFile().getParentFile();
        String[] plates = experiment.list(true);
        Arrays.sort(plates);
        return new Location(experiment, plates[0]);
    } else {
        Location plate = base.getParentFile();
        if (plate.getName().equals("results")) {
            plate = plate.getParentFile();
        }
        return plate;
    }
}

private void handleSingleFileInitialization(String id) throws FormatException, IOException {
    tiffs = new String[][]{{id}};
    readers = new MinimalTiffReader[1][1];
    readers[0][0] = new MinimalTiffReader();

    try (TiffReader r = new TiffReader()) {
        r.setMetadataStore(getMetadataStore());
        r.setId(tiffs[0][0]);
        core = new ArrayList<>(r.getCoreMetadataList());
        metadataStore = r.getMetadataStore();

        final Map<String, Object> globalMetadata = r.getGlobalMetadata();
        for (final Map.Entry<String, Object> entry : globalMetadata.entrySet()) {
            addGlobalMeta(entry.getKey(), entry.getValue());
        }
    }

    tileRows = 1;
    tileCols = 1;
}

private void handleGroupedFileInitialization(String id) throws FormatException, IOException {
    analysisFiles = new ArrayList<>();
    FileStructureContext context = buildFileStructureContext(id);
    
    List<String> wellDirectories = collectWellDirectories(context);
    int nWells = wellDirectories.size();
    
    if (nWells == 0) {
        throw new FormatException("No wells were found.");
    }

    initializeDataStructures(nWells);
    WellProcessingResult result = processAllWells(wellDirectories);
    
    populateCoreMetadata(result, nWells);
    processMetadataFiles(context, nWells);
    populateMetadataStore(context, nWells, result);
}

private FileStructureContext buildFileStructureContext(String id) throws IOException {
    FileStructureContext context = new FileStructureContext();
    
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = baseFile.getParentFile().getParentFile();

    context.plateName = plate.getName();
    if (!(context.plateName.length() == 3 || 
          (context.plateName.length() > 3 && 
           context.plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        context.plateName = plate.getName();
    }

    context.plateNumber = Integer.parseInt(context.plateName.substring(0, 3));
    context.experiment = plate.getParentFile();
    context.plate = plate;
    
    processBatchResultsDirectory(context);
    
    return context;
}

private void processBatchResultsDirectory(FileStructureContext context) throws IOException {
    Location batchResultsDir = new Location(context.experiment, "Batchresults");
    if (batchResultsDir.exists()) {
        String[] results = batchResultsDir.list(true);
        Arrays.sort(results);
        
        for (String result : results) {
            Location file = new Location(batchResultsDir, result);
            if (result.startsWith("NEO_Results")) {
                resultFile = file.getAbsolutePath();
                AnalysisFile af = new AnalysisFile();
                af.filename = resultFile;
                analysisFiles.add(af);
            } else if (result.startsWith("NEO_PlateOutput_")) {
                int plateIndex = Integer.parseInt(result.substring(16, 19));
                if (plateIndex == context.plateNumber) {
                    AnalysisFile af = new AnalysisFile();
                    af.filename = file.getAbsolutePath();
                    af.plate = 0;
                    analysisFiles.add(af);
                }
            }
        }
    }
}

private List<String> collectWellDirectories(FileStructureContext context) throws IOException {
    String[] list = context.plate.list(true);
    Arrays.sort(list);
    List<String> wellDirectories = new ArrayList<>();
    
    for (String dir : list) {
        Location f = new Location(context.plate, dir);
        if (isValidWellDirectory(f)) {
            if (hasValidWellContent(f)) {
                wellDirectories.add(f.getAbsolutePath());
            }
        } else if ("results".equals(f.getName())) {
            processResultsSubdirectory(f);
        } else if ("Nugenesistemplate.txt".equals(f.getName())) {
            templateFile = f.getAbsolutePath();
        }
    }
    
    return wellDirectories;
}

private boolean isValidWellDirectory(Location dir) {
    return dir.getName().startsWith("Well") || dir.getName().length() == 4;
}

private boolean hasValidWellContent(Location wellDir) throws IOException {
    String[] wellList = wellDir.list(true);
    if (wellList != null) {
        Arrays.sort(wellList);
        for (String potentialTIFF : wellList) {
            if (potentialTIFF.toLowerCase().endsWith(".tif") ||
                new Location(wellDir, potentialTIFF).isDirectory()) {
                return true;
            }
        }
    }
    return false;
}

private void processResultsSubdirectory(Location resultsDir) throws IOException {
    String[] resultsList = resultsDir.list(true);
    Arrays.sort(resultsList);
    
    for (String result : resultsList) {
        if (!result.endsWith(".sav") && !result.endsWith(".dsv") && !result.endsWith(".dat")) {
            Location r = new Location(resultsDir, result);
            AnalysisFile af = new AnalysisFile();
            af.filename = r.getAbsolutePath();
            af.plate = 0;
            if (result.toLowerCase().startsWith("well")) {
                af.well = Integer.parseInt(result.substring(4, 8)) - 1;
            }
            analysisFiles.add(af);
        }
    }
}

private void initializeDataStructures(int nWells) {
    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    wellNumber = new int[nWells];
}

private WellProcessingResult processAllWells(List<String> wellDirectories) 
        throws FormatException, IOException {
    int nWells = wellDirectories.size();
    WellProcessingResult result = new WellProcessingResult(nWells);
    
    String[] wells = wellDirectories.toArray(new String[0]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        processSingleWell(wells[j], j, result);
    }
    
    return result;
}

private void processSingleWell(String wellPath, int index, WellProcessingResult result) 
        throws FormatException, IOException {
    Location well = new Location(wellPath);
    String wellName = well.getName().replaceAll("Well", "");
    wellNumber[index] = Integer.parseInt(wellName) - 1;

    String[] tiffFiles = collectTiffFiles(well);
    
    if (ArrayUtils.isEmpty(tiffFiles)) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    FilePatternAnalysis patternAnalysis = analyzeFilePattern(tiffFiles[0], well);
    updateWellMetadata(patternAnalysis, result, index);
    
    Arrays.sort(tiffFiles);
    tiffs[index] = tiffFiles;
    LOGGER.debug("Well {} has {} files.", index, tiffFiles.length);
    
    readers[index] = new MinimalTiffReader[tiffFiles.length];
    for (int k = 0; k < tiffFiles.length; k++) {
        readers[index][k] = new MinimalTiffReader();
    }
}

private String[] collectTiffFiles(Location well) throws IOException {
    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);
    List<String> tmpFiles = new ArrayList<>();
    
    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }

    if (tmpFiles.isEmpty()) {
        return collectTiffFilesFromChannels(well, tiffFiles);
    }
    
    return tmpFiles.toArray(new String[0]);
}

private String[] collectTiffFilesFromChannels(Location well, String[] directories) throws IOException {
    List<String> tmpFiles = new ArrayList<>();
    
    for (String dir : directories) {
        Location file = new Location(well, dir);
        if (dir.length() == 1 && file.isDirectory()) {
            String[] tiffs = file.list(true);
            Arrays.sort(tiffs);
            
            for (String tiff : tiffs) {
                String name = tiff.toLowerCase();
                if (name.endsWith(".tif") || name.endsWith(".tiff")) {
                    tmpFiles.add(new Location(file, tiff).getAbsolutePath());
                }
            }
        }
    }
    
    return tmpFiles.toArray(new String[0]);
}

private FilePatternAnalysis analyzeFilePattern(String firstTiffPath, Location well) throws IOException {
    Location firstTiff = new Location(firstTiffPath);
    List<String> names = new ArrayList<>();
    Location parentFile = firstTiff.getParentFile();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }

    FilePattern fp = new FilePattern(FilePattern.findPattern(
            firstTiff.getName(), null, names.toArray(new String[0])));
            
    FilePatternAnalysis analysis = new FilePatternAnalysis();
    analysis.blocks = fp.getPrefixes();
    analysis.count = fp.getCount();
    return analysis;
}

private void updateWellMetadata(FilePatternAnalysis patternAnalysis, WellProcessingResult result, int wellIndex) 
        throws FormatException {
    String order = "XY";
    int zCount = 0;
    int cCount = 0;
    int tCount = 0;
    
    String[] blocks = patternAnalysis.blocks;
    int[] count = patternAnalysis.count;
    
    for (int block = blocks.length - 1; block >= 0; block--) {
        blocks[block] = blocks[block].toLowerCase();
        blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

        switch (blocks[block]) {
            case "z":
                zCount = count[block];
                order += 'Z';
                break;
            case "t":
                tCount = count[block];
                order += 'T';
                break;
            case "mode":
                cCount = count[block];
                order += 'C';
                break;
            case "im":
                tileRows = count[block];
                break;
            case "":
                tileCols = count[block];
                break;
            default:
                if (blocks[block].replaceAll("\\d", "").length() == 0) {
                    processNumericBlock(block, count[block]);
                } else {
                    throw new FormatException("Unsupported block '" + blocks[block] + "'");
                }
        }
    }
    
    result.zCount[wellIndex] = zCount;
    result.cCount[wellIndex] = cCount;
    result.tCount[wellIndex] = tCount;
    result.order[wellIndex] = order;
}

private void processNumericBlock(int blockIndex, int countValue) {
    if (blockIndex == 3) {
        tileRows = countValue;
    } else if (blockIndex == 2) {
        tileCols = countValue;
    }
}

private void populateCoreMetadata(WellProcessingResult wellResult, int nSeries) 
        throws FormatException, IOException {
    LOGGER.info("Populating core metadata");

    bpp = new int[nSeries];

    if (readers.length == 0) {
        throw new FormatException("No wells were found.");
    }

    readers[0][0].setId(tiffs[0][0]);
    tileWidth = readers[0][0].getSizeX();
    tileHeight = readers[0][0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    for (int i = 0; i < nSeries; i++) {
        populateCoreMetadataEntry(i, wellResult);
    }
}

private void populateCoreMetadataEntry(int seriesIndex, WellProcessingResult wellResult) {
    CoreMetadata ms = new CoreMetadata();
    core.add(ms);

    ms.sizeZ = wellResult.zCount[seriesIndex];
    ms.sizeC = wellResult.cCount[seriesIndex];
    ms.sizeT = wellResult.tCount[seriesIndex];

    if (ms.sizeZ == 0) ms.sizeZ = 1;
    if (ms.sizeC == 0) ms.sizeC = 1;
    if (ms.sizeT == 0) ms.sizeT = 1;

    ms.sizeX = tileWidth * tileCols;
    ms.sizeY = tileHeight * tileRows;
    ms.pixelType = readers[0][0].getPixelType();
    ms.sizeC *= readers[0][0].getSizeC();
    ms.rgb = readers[0][0].isRGB();
    ms.littleEndian = readers[0][0].isLittleEndian();
    ms.interleaved = readers[0][0].isInterleaved();
    ms.indexed = readers[0][0].isIndexed();
    ms.falseColor = readers[0][0].isFalseColor();
    ms.dimensionOrder = wellResult.order[seriesIndex];

    if (ms.dimensionOrder.indexOf('Z') == -1) {
        ms.dimensionOrder += 'Z';
    }
    if (ms.dimensionOrder.indexOf('C') == -1) {
        ms.dimensionOrder += 'C';
    }
    if (ms.dimensionOrder.indexOf('T') == -1) {
        ms.dimensionOrder += 'T';
    }

    ms.imageCount = ms.sizeZ * ms.sizeT * wellResult.cCount[seriesIndex];
    if (ms.imageCount == 0) {
        ms.imageCount = 1;
    }
    bpp[seriesIndex] = FormatTools.getBytesPerPixel(ms.pixelType);
}

private void processMetadataFiles(FileStructureContext context, int nWells) throws IOException {
    LOGGER.info("Populating metadata hashtable");

    if (resultFile != null && 
        getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processAnalysisResultsFile(nWells);
    }
}

private void processAnalysisResultsFile(int nWells) throws IOException {
    String[] cols = null;
    List<String> rows = new ArrayList<>();

    boolean doKeyValue = true;
    int nStarLines = 0;

    String analysisResults = DataTools.readFile(resultFile);
    String[] lines = analysisResults.split("\n");

    for (String line : lines) {
        line = line.trim();
        if (line.length() == 0) continue;
        if (line.startsWith("******") && line.endsWith("******")) nStarLines++;

        if (doKeyValue) {
            String[] parts = line.split("\t");
            if (parts[0].endsWith(":")) {
                parts[0] = parts[0].substring(0, parts[0].length() - 1);
            }
            if (parts.length >= 2) {
                addGlobalMeta(parts[0], parts[1]);
            }
        } else {
            if (cols == null) {
                cols = line.split("\t");
            } else {
                rows.add(line);
            }
        }
        if (nStarLines == 2) doKeyValue = false;
    }

    for (String row : rows) {
        processMetadataRow(row, cols, nWells);
    }
}

private void processMetadataRow(String row, String[] cols, int nWells) {
    String[] data = row.split("\t");
    for (int col = 3; col < cols.length; col++) {
        addGlobalMeta("Plate " + data[0] + ", Well " + data[2] + " " + cols[col], data[col]);

        if (cols[col].equals("AreaCode")) {
            String wellID = data[col].replaceAll("\\D", "");
            wellColumns = Integer.parseInt(wellID);
        }
    }
}

private void populateMetadataStore(FileStructureContext context, int nWells, WellProcessingResult result) 
        throws FormatException, IOException {
    LOGGER.info("Populating MetadataStore");

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    determinePlateConfiguration(nWells);

    store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

    String plateAcqId = MetadataTools.createLSID("PlateAcquisition", 0, 0);
    store.setPlateAcquisitionID(plateAcqId, 0, 0);
    store.setPlateAcquisitionMaximumFieldCount(new PositiveInteger(1), 0, 0);
    
    if (nWells >= wellColumns) {
        store.setPlateRows(new PositiveInteger(nWells / wellColumns), 0);
    } else {
        store.setPlateRows(new PositiveInteger(1), 0);
    }
    store.setPlateColumns(new PositiveInteger(wellColumns), 0);

    populateWellMetadata(store, nWells);

    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, context, nWells);
    }
}

private void determinePlateConfiguration(int nWells) {
    if (wellColumns == 0) {
        if (nWells == 96) {
            wellColumns = 12;
        } else if (nWells == 384) {
            wellColumns = 24;
        } else {
            LOGGER.warn("Could not determine the plate dimensions.");
            wellColumns = 24;
        }
    }
}

private void populateWellMetadata(MetadataStore store, int nWells) {
    for (int well = 0; well < nWells; well++) {
        int wellIndex = wellNumber[well];
        int row = wellIndex / wellColumns;
        int wellCol = (wellIndex % wellColumns) + 1;
        String wellRow = FormatTools.getWellRowName(row);

        store.setWellID(MetadataTools.createLSID("Well", 0, well), 0, well);
        store.setWellRow(new NonNegativeInteger(row), 0, well);
        store.setWellColumn(new NonNegativeInteger(wellCol - 1), 0, well);

        String imageID = MetadataTools.createLSID("Image", well);
        String wellSampleID = MetadataTools.createLSID("WellSample", 0, well, 0);
        store.setWellSampleID(wellSampleID, 0, well, 0);
        store.setWellSampleIndex(new NonNegativeInteger(well), 0, well, 0);

        store.setImageID(imageID, well);
        store.setImageName("Well " + wellRow + wellCol, well);
        store.setWellSampleImageRef(imageID, 0, well, 0);

        store.setPlateAcquisitionWellSampleRef(wellSampleID, 0, 0, well);
    }
}

private void populateExtendedMetadata(MetadataStore store, FileStructureContext context, int nWells) 
        throws FormatException, IOException {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    store.setExperimentDescription(context.experiment.getName(), 0);

    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    parseTemplateFile(store);

    String plateName = context.plateName.substring(context.plateName.indexOf('-') + 1);
    store.setPlateName(plateName, 0);
    store.setPlateExternalIdentifier(plateName, 0);

    for (int well = 0; well < nWells; well++) {
        store.setImageExperimentRef(experimentID, well);

        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    populateRegionOfInterestMetadata(store, nWells);
}

private void populateRegionOfInterestMetadata(MetadataStore store, int nWells) 
        throws FormatException, IOException {
    roiFiles = new ArrayList<>();
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        if (name.endsWith("AllModesOverlay.tif") || name.endsWith("overlay.tif")) {
            roiFiles.add(af);
        }
    }

    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.NO_OVERLAYS) {
        populateImageLevelRegionsOfInterest(store);
    }
}

private void populateImageLevelRegionsOfInterest(MetadataStore store) throws FormatException, IOException {
    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;
    
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        int[] position = getPositionFromFile(file);
        int well = position[0];

        if (name.endsWith("detail.txt")) {
            nextROI = processDetailFileForROI(file, well, nextROI, position, store);
        } else if (name.endsWith("AllModesOverlay.tif")) {
            nextROI = processAllModesOverlayForROI(file, well, nextROI, position, store, colors);
        } else if (name.endsWith("overlay.tif")) {
            nextROI = parseMasks(store, well, nextROI, file);
        }
    }
}

private int processDetailFileForROI(String file, int well, int nextROI, 
                                   int[] position, MetadataStore store) throws IOException {
    String data = DataTools.readFile(file);
    String[] lines = data.split("\n");
    int start = 0;
    
    while (start < lines.length && !lines[start].startsWith("Label")) {
        start++;
    }
    
    if (start >= lines.length) return nextROI;

    String[] columns = lines[start].split("\t");
    List<String> columnNames = Arrays.asList(columns);

    for (int j = start + 1; j < lines.length; j++) {
        populateROI(columnNames, lines[j].split("\t"), well, nextROI++, position[1], position[2], store);
    }
    
    return nextROI;
}

private int processAllModesOverlayForROI(String file, int well, int nextROI, 
                                        int[] position, MetadataStore store, Color[] colors) 
                                        throws IOException {
    if (colors[position[3]] != null) return nextROI;
    
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    } catch (IOException e) {
        // Ignore and continue
    }
    
    if (colors[position[3]] == null) return nextROI;

    for (int s = 0; s < getSeriesCount(); s++) {
        store.setChannelColor(colors[position[3]], s, position[3]);
    }
    
    if (position[3] == 0) {
        return nextROI + parseMasks(store, well, nextROI, file);
    }
    
    return nextROI;
}

// Helper classes for organizing data
private static class FileStructureContext {
    Location plate;
    String plateName;
    int plateNumber;
    Location experiment;
}

private static class WellProcessingResult {
    int[] zCount;
    int[] cCount;
    int[] tCount;
    String[] order;
    
    WellProcessingResult(int size) {
        zCount = new int[size];
        cCount = new int[size];
        tCount = new int[size];
        order = new String[size];
    }
}

private static class FilePatternAnalysis {
    String[] blocks;
    int[] count;
}