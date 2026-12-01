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

    analysisFiles = new ArrayList<AnalysisFile>();
    
    // Parse basic file structure and find analysis files
    LocationFileInfo fileInfo = parseFileStructure(id);
    
    // Process well directories
    List<String> wellDirectories = processWellDirectories(fileInfo.plate);
    
    int nWells = wellDirectories.size();
    initializeReadersAndTiffs(nWells);
    
    // Process each well
    WellProcessingResult result = processWells(wellDirectories, nWells);
    
    // Populate core metadata
    populateCoreMetadata(result.zCount, result.cCount, result.tCount, result.order, nWells);
    
    // Handle metadata population
    populateMetadata(resultFile, nWells);
    
    // Populate MetadataStore
    populateMetadataStore(nWells, fileInfo.plateName, fileInfo.experiment);
}

private void handleTxtFileInitialization(String id) throws FormatException, IOException {
    Location base = new Location(id).getAbsoluteFile();
    Location plate = findPlateLocation(base);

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

private Location findPlateLocation(Location base) throws IOException {
    Location plate;
    if (base.getParentFile().getName().equals("Batchresults")) {
        Location experiment = base.getParentFile().getParentFile();
        String[] plates = experiment.list(true);
        Arrays.sort(plates);
        plate = new Location(experiment, plates[0]);
    } else {
        plate = base.getParentFile();
        if (plate.getName().equals("results")) plate = plate.getParentFile();
    }
    return plate;
}

private void handleSingleFileInitialization(String id) throws FormatException, IOException {
    tiffs = new String[][]{{id}};
    readers = new MinimalTiffReader[1][1];
    readers[0][0] = new MinimalTiffReader();

    TiffReader r = new TiffReader();
    r.setMetadataStore(getMetadataStore());
    r.setId(tiffs[0][0]);
    core = new ArrayList<CoreMetadata>(r.getCoreMetadataList());
    metadataStore = r.getMetadataStore();

    final Map<String, Object> globalMetadata = r.getGlobalMetadata();
    for (final Map.Entry<String, Object> entry : globalMetadata.entrySet()) {
        addGlobalMeta(entry.getKey(), entry.getValue());
    }

    r.close();

    tileRows = 1;
    tileCols = 1;
}

private LocationFileInfo parseFileStructure(String id) throws IOException {
    LocationFileInfo info = new LocationFileInfo();
    
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = baseFile.getParentFile().getParentFile();

    info.plateName = plate.getName();
    if (!(info.plateName.length() == 3 || (info.plateName.length() > 3 &&
            info.plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        info.plateName = plate.getName();
    }

    int plateNumber = Integer.parseInt(info.plateName.substring(0, 3));

    info.experiment = plate.getParentFile();
    String[] directories = info.experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        Location f = new Location(info.experiment, dir);
        if (dir.equals("Batchresults")) {
            processBatchResults(f, plateNumber);
        }
    }
    
    info.plate = plate;
    return info;
}

private void processBatchResults(Location batchResultsDir, int plateNumber) throws IOException {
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
            if (plateIndex == plateNumber) {
                AnalysisFile af = new AnalysisFile();
                af.filename = file.getAbsolutePath();
                af.plate = 0;
                analysisFiles.add(af);
            }
        }
    }
}

private List<String> processWellDirectories(Location plate) throws IOException {
    String[] list = plate.list(true);
    Arrays.sort(list);
    final List<String> wellDirectories = new ArrayList<String>();
    
    for (String dir : list) {
        Location f = new Location(plate, dir);
        if (f.getName().startsWith("Well") || f.getName().length() == 4) {
            processWellDirectory(f, wellDirectories);
        } else if (f.getName().equals("results")) {
            processResultsDirectory(f);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFile = f.getAbsolutePath();
        }
    }
    
    return wellDirectories;
}

private void processWellDirectory(Location wellDir, List<String> wellDirectories) throws IOException {
    String[] wellList = wellDir.list(true);
    if (wellList != null) {
        Arrays.sort(wellList);
        boolean validWell = false;
        for (String potentialTIFF : wellList) {
            if (potentialTIFF.toLowerCase().endsWith(".tif") ||
                    new Location(wellDir, potentialTIFF).isDirectory()) {
                validWell = true;
                break;
            }
        }
        if (validWell) wellDirectories.add(wellDir.getAbsolutePath());
    }
}

private void processResultsDirectory(Location resultsDir) throws IOException {
    String[] resultsList = resultsDir.list(true);
    Arrays.sort(resultsList);
    for (String result : resultsList) {
        if (!result.endsWith(".sav") && !result.endsWith(".dsv") &&
                !result.endsWith(".dat")) {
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

private void initializeReadersAndTiffs(int nWells) {
    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    wellNumber = new int[nWells];
}

private WellProcessingResult processWells(List<String> wellDirectories, int nWells) 
        throws FormatException, IOException {
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];
    
    String[] wells = wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        WellProcessData data = processSingleWell(wells[j], j);
        zCount[j] = data.zCount;
        cCount[j] = data.cCount;
        tCount[j] = data.tCount;
        order[j] = data.order;
    }
    
    return new WellProcessingResult(zCount, cCount, tCount, order);
}

private WellProcessData processSingleWell(String wellPath, int wellIndex) 
        throws FormatException, IOException {
    Location well = new Location(wellPath);
    String wellName = well.getName().replaceAll("Well", "");
    wellNumber[wellIndex] = Integer.parseInt(wellName) - 1;

    String[] tiffFiles = findTiffFiles(well);
    
    if (ArrayUtils.isEmpty(tiffFiles)) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    FilePatternInfo patternInfo = analyzeFilePattern(tiffFiles[0], well);
    
    WellProcessData data = new WellProcessData();
    data.zCount = 0;
    data.cCount = 0;
    data.tCount = 0;
    data.order = "XY";
    
    processPatternBlocks(patternInfo.blocks, patternInfo.count, data);
    
    Arrays.sort(tiffFiles);
    tiffs[wellIndex] = tiffFiles;
    LOGGER.debug("Well {} has {} files.", wellIndex, tiffFiles.length);
    readers[wellIndex] = new MinimalTiffReader[tiffFiles.length];
    for (int k = 0; k < tiffFiles.length; k++) {
        readers[wellIndex][k] = new MinimalTiffReader();
    }
    
    return data;
}

private String[] findTiffFiles(Location well) throws IOException {
    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);
    final List<String> tmpFiles = new ArrayList<String>();
    
    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }

    if (tmpFiles.size() == 0) {
        // Check for channel directories
        return findTiffFilesInChannels(well, tiffFiles);
    }
    
    return tmpFiles.toArray(new String[0]);
}

private String[] findTiffFilesInChannels(Location well, String[] directories) throws IOException {
    final List<String> tmpFiles = new ArrayList<String>();
    int channelCount = 0;
    
    for (String dir : directories) {
        Location file = new Location(well, dir);
        if (dir.length() == 1 && file.isDirectory()) {
            channelCount++;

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

private FilePatternInfo analyzeFilePattern(String firstTiffPath, Location well) throws IOException {
    Location firstTiff = new Location(firstTiffPath);
    List<String> names = new ArrayList<String>();
    Location parentFile = firstTiff.getParentFile();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }

    FilePattern fp = new FilePattern(FilePattern.findPattern(
            firstTiff.getName(), null, names.toArray(new String[names.size()])));
            
    FilePatternInfo info = new FilePatternInfo();
    info.blocks = fp.getPrefixes();
    info.count = fp.getCount();
    return info;
}

private void processPatternBlocks(String[] blocks, int[] count, WellProcessData data) 
        throws FormatException {
    for (int block = blocks.length - 1; block >= 0; block--) {
        blocks[block] = blocks[block].toLowerCase();
        blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

        if (blocks[block].equals("z")) {
            data.zCount = count[block];
            data.order += 'Z';
        } else if (blocks[block].equals("t")) {
            data.tCount = count[block];
            data.order += 'T';
        } else if (blocks[block].equals("mode")) {
            data.cCount = count[block];
            data.order += 'C';
        } else if (blocks[block].equals("im")) {
            tileRows = count[block];
        } else if (blocks[block].equals("")) {
            tileCols = count[block];
        } else if (blocks[block].replaceAll("\\d", "").length() == 0) {
            processNumericBlock(block, count[block], data);
        } else {
            throw new FormatException("Unsupported block '" + blocks[block]);
        }
    }
}

private void processNumericBlock(int blockIndex, int countValue, WellProcessData data) {
    if (blockIndex == 3) {
        tileRows = countValue;
    } else if (blockIndex == 2) {
        tileCols = countValue;
    } else if (blockIndex == 0) {
        data.zCount = countValue;
        data.order += 'Z';
    } else if (blockIndex == 1) {
        data.tCount = countValue;
        data.order += 'T';
    }
}

private void populateCoreMetadata(int[] zCount, int[] cCount, int[] tCount, 
        String[] order, int nSeries) throws FormatException, IOException {
    LOGGER.info("Populating core metadata");

    bpp = new int[nSeries];

    if (readers.length == 0) {
        throw new FormatException("No wells were found.");
    }

    // Assume that all wells have the same width, height, and pixel type
    readers[0][0].setId(tiffs[0][0]);
    tileWidth = readers[0][0].getSizeX();
    tileHeight = readers[0][0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    for (int i = 0; i < nSeries; i++) {
        createCoreMetadataForSeries(i, zCount[i], cCount[i], tCount[i], order[i]);
    }
}

private void createCoreMetadataForSeries(int seriesIndex, int sizeZ, int sizeC, 
        int sizeT, String dimensionOrder) {
    CoreMetadata ms = new CoreMetadata();
    core.add(ms);

    ms.sizeZ = sizeZ;
    ms.sizeC = sizeC;
    ms.sizeT = sizeT;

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
    ms.dimensionOrder = dimensionOrder;

    if (ms.dimensionOrder.indexOf('Z') == -1) {
        ms.dimensionOrder += 'Z';
    }
    if (ms.dimensionOrder.indexOf('C') == -1) {
        ms.dimensionOrder += 'C';
    }
    if (ms.dimensionOrder.indexOf('T') == -1) {
        ms.dimensionOrder += 'T';
    }

    ms.imageCount = ms.sizeZ * ms.sizeT * sizeC;
    if (ms.imageCount == 0) {
        ms.imageCount = 1;
    }
    bpp[seriesIndex] = FormatTools.getBytesPerPixel(ms.pixelType);
}

private void populateMetadata(String resultFilePath, int nWells) throws IOException {
    LOGGER.info("Populating metadata hashtable");

    if (resultFilePath != null &&
            getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateAnalysisMetadata(resultFilePath, nWells);
    }
}

private void populateAnalysisMetadata(String resultFilePath, int nWells) throws IOException {
    String[] cols = null;
    final List<String> rows = new ArrayList<String>();

    boolean doKeyValue = true;
    int nStarLines = 0;

    String analysisResults = DataTools.readFile(resultFilePath);
    String[] lines = analysisResults.split("\n");

    for (String line : lines) {
        line = line.trim();
        if (line.length() == 0) continue;
        if (line.startsWith("******") && line.endsWith("******")) nStarLines++;

        if (doKeyValue) {
            String[] n = line.split("\t");
            if (n[0].endsWith(":")) n[0] = n[0].substring(0, n[0].length() - 1);
            if (n.length >= 2) addGlobalMeta(n[0], n[1]);
        } else {
            if (cols == null) cols = line.split("\t");
            else rows.add(line);
        }
        if (nStarLines == 2) doKeyValue = false;
    }

    for (String row : rows) {
        processMetadataRow(row, cols, nWells);
    }
}

private void processMetadataRow(String row, String[] cols, int nWells) {
    String[] d = row.split("\t");
    for (int col = 3; col < cols.length; col++) {
        addGlobalMeta("Plate " + d[0] + ", Well " + d[2] + " " + cols[col], d[col]);

        if (cols[col].equals("AreaCode")) {
            String wellID = d[col].replaceAll("\\D", "");
            wellColumns = Integer.parseInt(wellID);
        }
    }
}

private void populateMetadataStore(int nWells, String plateName, Location experiment) 
        throws FormatException {
    LOGGER.info("Populating MetadataStore");

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    // Determine plate dimensions
    determinePlateDimensions(nWells);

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

    populateWells(store, nWells);

    MetadataLevel level = getMetadataOptions().getMetadataLevel();

    if (level != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, nWells, plateName, experiment);
    }
}

private void determinePlateDimensions(int nWells) {
    // HACK: if we don't have the analysis file, we don't how many
    // rows/columns are in the plate
    //
    // assume that a 96 well plate is 8x12, and a 384 well plate is 16x24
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

private void populateWells(MetadataStore store, int nWells) {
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

private void populateExtendedMetadata(MetadataStore store, int nWells, 
        String plateName, Location experiment) throws FormatException {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    store.setExperimentDescription(experiment.getName(), 0);

    // populate SPW metadata
    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    parseTemplateFile(store);

    plateName = plateName.substring(plateName.indexOf('-') + 1);
    store.setPlateName(plateName, 0);
    store.setPlateExternalIdentifier(plateName, 0);

    for (int well = 0; well < nWells; well++) {
        // populate Image/Pixels metadata
        store.setImageExperimentRef(experimentID, well);

        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    populateROIMetadata(store);
}

private void populateROIMetadata(MetadataStore store) throws FormatException, IOException {
    roiFiles = new ArrayList<AnalysisFile>();
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        if (name.endsWith("AllModesOverlay.tif")) {
            roiFiles.add(af);
        } else if (name.endsWith("overlay.tif")) {
            roiFiles.add(af);
        }
    }

    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.NO_OVERLAYS) {
        populateImageLevelROIs(store);
    }
}

private void populateImageLevelROIs(MetadataStore store) throws FormatException, IOException {
    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;
    
    for (AnalysisFile af : analysisFiles) {
        nextROI = processAnalysisFileForROI(af, store, colors, nextROI);
    }
}

private int processAnalysisFileForROI(AnalysisFile af, MetadataStore store, 
        Color[] colors, int nextROI) throws FormatException, IOException {
    String file = af.filename;
    String name = new Location(file).getName();
    if (!name.startsWith("Well")) return nextROI;

    int[] position = getPositionFromFile(file);
    int well = position[0];

    if (name.endsWith("detail.txt")) {
        return processDetailFile(file, well, nextROI, position, store);
    } else if (name.endsWith("AllModesOverlay.tif")) {
        return processAllModesOverlay(file, well, nextROI, position, store, colors);
    } else if (name.endsWith("overlay.tif")) {
        return parseMasks(store, well, nextROI, file);
    }
    
    return nextROI;
}

private int processDetailFile(String file, int well, int nextROI, 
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
        populateROI(columnNames, lines[j].split("\t"), well,
                nextROI++, position[1], position[2], store);
    }
    
    return nextROI;
}

private int processAllModesOverlay(String file, int well, int nextROI, 
        int[] position, MetadataStore store, Color[] colors) throws IOException {
    // original color for each channel is stored in
    // results/Well<nnnn>_mode<n>_z<nnn>_t<nnn>_AllModesOverlay.tif
    if (colors[position[3]] != null) return nextROI;
    
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    } catch (IOException e) {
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
private static class LocationFileInfo {
    Location plate;
    String plateName;
    Location experiment;
}

private static class WellProcessingResult {
    int[] zCount;
    int[] cCount;
    int[] tCount;
    String[] order;
    
    WellProcessingResult(int[] zCount, int[] cCount, int[] tCount, String[] order) {
        this.zCount = zCount;
        this.cCount = cCount;
        this.tCount = tCount;
        this.order = order;
    }
}

private static class WellProcessData {
    int zCount;
    int cCount;
    int tCount;
    String order;
}

private static class FilePatternInfo {
    String[] blocks;
    int[] count;
}