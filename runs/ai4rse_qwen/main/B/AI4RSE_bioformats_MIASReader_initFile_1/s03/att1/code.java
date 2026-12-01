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

    initializeGroupedFiles(id);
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

private Location findPlateLocation(Location base) throws FormatException, IOException {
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

private void initializeGroupedFiles(String id) throws FormatException, IOException {
    analysisFiles = new ArrayList<AnalysisFile>();
    LOGGER.info("Building list of TIFF files");

    Location baseFile = new Location(id).getAbsoluteFile();
    LocationInfo locationInfo = buildLocationInfo(baseFile);
    
    processDirectories(locationInfo);
    processWellDirectories(locationInfo);
    
    int nWells = locationInfo.wellDirectories.size();
    LOGGER.debug("Found {} wells.", nWells);

    initializeReadersAndTiffs(locationInfo, nWells);
    populateCoreMetadata(nWells);
    
    if (resultFile != null && 
        getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMetadataFromResultFile();
    }
    
    populateMetadataStore(nWells, locationInfo);
}

private LocationInfo buildLocationInfo(Location baseFile) {
    Location plate = baseFile.getParentFile().getParentFile();
    String plateName = plate.getName();
    
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
        plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        plateName = plate.getName();
    }

    int plateNumber = Integer.parseInt(plateName.substring(0, 3));
    Location experiment = plate.getParentFile();
    
    return new LocationInfo(plate, plateName, plateNumber, experiment);
}

private void processDirectories(LocationInfo locationInfo) throws IOException {
    String[] directories = locationInfo.experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        Location f = new Location(locationInfo.experiment, dir);
        if (dir.equals("Batchresults")) {
            processBatchResultsDirectory(f, locationInfo);
        }
    }
}

private void processBatchResultsDirectory(Location batchDir, LocationInfo locationInfo) throws IOException {
    String[] results = batchDir.list(true);
    Arrays.sort(results);
    
    for (String result : results) {
        Location file = new Location(batchDir, result);
        if (result.startsWith("NEO_Results")) {
            resultFile = file.getAbsolutePath();
            AnalysisFile af = new AnalysisFile();
            af.filename = resultFile;
            analysisFiles.add(af);
        } else if (result.startsWith("NEO_PlateOutput_")) {
            int plateIndex = Integer.parseInt(result.substring(16, 19));
            if (plateIndex == locationInfo.plateNumber) {
                AnalysisFile af = new AnalysisFile();
                af.filename = file.getAbsolutePath();
                af.plate = 0;
                analysisFiles.add(af);
            }
        }
    }
}

private void processWellDirectories(LocationInfo locationInfo) throws IOException {
    String[] list = locationInfo.plate.list(true);
    Arrays.sort(list);
    
    for (String dir : list) {
        Location f = new Location(locationInfo.plate, dir);
        if (f.getName().startsWith("Well") || f.getName().length() == 4) {
            if (isValidWellDirectory(f)) {
                locationInfo.wellDirectories.add(f.getAbsolutePath());
            }
        } else if (f.getName().equals("results")) {
            processResultsDirectory(f, locationInfo);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFile = f.getAbsolutePath();
        }
    }
}

private boolean isValidWellDirectory(Location wellDir) throws IOException {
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

private void processResultsDirectory(Location resultsDir, LocationInfo locationInfo) throws IOException {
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

private void initializeReadersAndTiffs(LocationInfo locationInfo, int nWells) throws FormatException, IOException {
    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];
    wellNumber = new int[nWells];

    String[] wells = locationInfo.wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        processWell(j, wells[j], zCount, cCount, tCount, order, locationInfo);
    }
}

private void processWell(int j, String wellPath, int[] zCount, int[] cCount, int[] tCount, 
                        String[] order, LocationInfo locationInfo) throws FormatException, IOException {
    Location well = new Location(wellPath);
    String wellName = well.getName().replaceAll("Well", "");
    wellNumber[j] = Integer.parseInt(wellName) - 1;

    String[] tiffFiles = findTiffFilesInWell(well);
    
    if (tiffFiles.length == 0) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    Location firstTiff = new Location(tiffFiles[0]);
    List<String> names = getFileNames(firstTiff.getParentFile());

    FilePattern fp = new FilePattern(FilePattern.findPattern(
        firstTiff.getName(), null, names.toArray(new String[names.size()])));
    
    WellPatternInfo patternInfo = analyzeFilePattern(fp, zCount, cCount, tCount, j);
    order[j] = patternInfo.order;

    Arrays.sort(tiffFiles);
    tiffs[j] = tiffFiles;
    LOGGER.debug("Well {} has {} files.", j, tiffFiles.length);
    
    readers[j] = new MinimalTiffReader[tiffFiles.length];
    for (int k = 0; k < tiffFiles.length; k++) {
        readers[j][k] = new MinimalTiffReader();
    }
}

private String[] findTiffFilesInWell(Location well) throws IOException {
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
        for (String dir : tiffFiles) {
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
    }
    
    return tmpFiles.toArray(new String[0]);
}

private List<String> getFileNames(Location parentFile) throws IOException {
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    List<String> names = new ArrayList<String>();
    
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }
    return names;
}

private WellPatternInfo analyzeFilePattern(FilePattern fp, int[] zCount, int[] cCount, 
                                          int[] tCount, int wellIndex) {
    String[] blocks = fp.getPrefixes();
    String order = "XY";
    int[] count = fp.getCount();

    for (int block = blocks.length - 1; block >= 0; block--) {
        blocks[block] = blocks[block].toLowerCase();
        blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

        switch (blocks[block]) {
            case "z":
                zCount[wellIndex] = count[block];
                order += 'Z';
                break;
            case "t":
                tCount[wellIndex] = count[block];
                order += 'T';
                break;
            case "mode":
                cCount[wellIndex] = count[block];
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
                    processNumericBlock(block, count[block], zCount, tCount, wellIndex, order);
                } else {
                    throw new RuntimeException("Unsupported block '" + blocks[block] + "'");
                }
        }
    }
    
    return new WellPatternInfo(order);
}

private void processNumericBlock(int block, int count, int[] zCount, int[] tCount, 
                                int wellIndex, String order) {
    if (block == 3) {
        tileRows = count;
    } else if (block == 2) {
        tileCols = count;
    } else if (block == 0) {
        zCount[wellIndex] = count;
        order += 'Z';
    } else if (block == 1) {
        tCount[wellIndex] = count;
        order += 'T';
    }
}

private void populateCoreMetadata(int nWells) throws FormatException, IOException {
    LOGGER.info("Populating core metadata");

    int nSeries = tiffs.length;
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
        populateSeriesMetadata(i, nWells);
    }
}

private void populateSeriesMetadata(int seriesIndex, int nWells) {
    CoreMetadata ms = new CoreMetadata();
    core.add(ms);

    // Set basic dimensions
    ms.sizeX = tileWidth * tileCols;
    ms.sizeY = tileHeight * tileRows;
    
    // Inherit properties from first reader
    ms.pixelType = readers[0][0].getPixelType();
    ms.rgb = readers[0][0].isRGB();
    ms.littleEndian = readers[0][0].isLittleEndian();
    ms.interleaved = readers[0][0].isInterleaved();
    ms.indexed = readers[0][0].isIndexed();
    ms.falseColor = readers[0][0].isFalseColor();
    
    completeMetadataPopulation(ms, seriesIndex, nWells);
}

private void completeMetadataPopulation(CoreMetadata ms, int seriesIndex, int nWells) {
    if (ms.sizeZ == 0) ms.sizeZ = 1;
    if (ms.sizeC == 0) ms.sizeC = 1;
    if (ms.sizeT == 0) ms.sizeT = 1;

    ms.imageCount = ms.sizeZ * ms.sizeT * ms.sizeC;
    if (ms.imageCount == 0) {
        ms.imageCount = 1;
    }
    
    ensureCompleteDimensionOrder(ms);
    bpp[seriesIndex] = FormatTools.getBytesPerPixel(ms.pixelType);
}

private void ensureCompleteDimensionOrder(CoreMetadata ms) {
    if (ms.dimensionOrder.indexOf('Z') == -1) {
        ms.dimensionOrder += 'Z';
    }
    if (ms.dimensionOrder.indexOf('C') == -1) {
        ms.dimensionOrder += 'C';
    }
    if (ms.dimensionOrder.indexOf('T') == -1) {
        ms.dimensionOrder += 'T';
    }
}

private void populateMetadataFromResultFile() throws IOException {
    String[] cols = null;
    final List<String> rows = new ArrayList<String>();
    boolean doKeyValue = true;
    int nStarLines = 0;

    String analysisResults = DataTools.readFile(resultFile);
    String[] lines = analysisResults.split("\n");

    processResultFileLines(lines, cols, rows, doKeyValue, nStarLines);
}

private void processResultFileLines(String[] lines, String[] cols, List<String> rows, 
                                   boolean doKeyValue, int nStarLines) {
    for (String line : lines) {
        line = line.trim();
        if (line.length() == 0) continue;
        if (line.startsWith("******") && line.endsWith("******")) nStarLines++;

        if (doKeyValue) {
            processKeyValueLine(line);
        } else {
            if (cols == null) {
                cols = line.split("\t");
            } else {
                rows.add(line);
            }
        }
        
        if (nStarLines == 2) doKeyValue = false;
    }

    processResultDataRows(rows, cols);
}

private void processKeyValueLine(String line) {
    String[] n = line.split("\t");
    if (n[0].endsWith(":")) {
        n[0] = n[0].substring(0, n[0].length() - 1);
    }
    if (n.length >= 2) {
        addGlobalMeta(n[0], n[1]);
    }
}

private void processResultDataRows(List<String> rows, String[] cols) {
    for (String row : rows) {
        String[] d = row.split("\t");
        for (int col = 3; col < cols.length; col++) {
            addGlobalMeta("Plate " + d[0] + ", Well " + d[2] + " " + cols[col], d[col]);
            if (cols[col].equals("AreaCode")) {
                String wellID = d[col].replaceAll("\\D", "");
                wellColumns = Integer.parseInt(wellID);
            }
        }
    }
}

private void populateMetadataStore(int nWells, LocationInfo locationInfo) throws FormatException, IOException {
    LOGGER.info("Populating MetadataStore");
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    determinePlateDimensions(nWells);
    populatePlateMetadata(store, nWells);
    populateWellMetadata(store, nWells);
    
    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, locationInfo, level);
    }
}

private void determinePlateDimensions(int nWells) {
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

private void populatePlateMetadata(MetadataStore store, int nWells) {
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

private void populateExtendedMetadata(MetadataStore store, LocationInfo locationInfo, 
                                     MetadataLevel level) throws FormatException, IOException {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    store.setExperimentDescription(locationInfo.experiment.getName(), 0);

    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    parseTemplateFile(store);

    String plateName = locationInfo.plateName.substring(locationInfo.plateName.indexOf('-') + 1);
    store.setPlateName(plateName, 0);
    store.setPlateExternalIdentifier(plateName, 0);

    for (int well = 0; well < getSeriesCount(); well++) {
        store.setImageExperimentRef(experimentID, well);
        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    populateROIMetadata(store, level);
}

private void populateROIMetadata(MetadataStore store, MetadataLevel level) throws FormatException, IOException {
    if (level == MetadataLevel.NO_OVERLAYS) return;
    
    roiFiles = new ArrayList<AnalysisFile>();
    collectROIFiles();
    
    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;
    
    for (AnalysisFile af : analysisFiles) {
        nextROI = processAnalysisFile(af, store, colors, nextROI);
    }
}

private void collectROIFiles() {
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        if (name.endsWith("AllModesOverlay.tif") || name.endsWith("overlay.tif")) {
            roiFiles.add(af);
        }
    }
}

private int processAnalysisFile(AnalysisFile af, MetadataStore store, Color[] colors, 
                               int nextROI) throws FormatException, IOException {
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

private int processDetailFile(String file, int well, int nextROI, int[] position, 
                             MetadataStore store) throws IOException {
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
        populateROI(columnNames, lines[j].split("\t"), well, nextROI++, 
                   position[1], position[2], store);
    }
    
    return nextROI;
}

private int processAllModesOverlay(String file, int well, int nextROI, int[] position, 
                                  MetadataStore store, Color[] colors) throws IOException {
    if (colors[position[3]] != null) return nextROI;
    
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    } catch (IOException e) {
        // Ignore exception
    }
    
    if (colors[position[3]] == null) return nextROI;

    for (int s = 0; s < getSeriesCount(); s++) {
        store.setChannelColor(colors[position[3]], s, position[3]);
    }
    
    if (position[3] == 0) {
        return parseMasks(store, well, nextROI, file);
    }
    
    return nextROI;
}

// Helper classes to encapsulate related data
private static class LocationInfo {
    final Location plate;
    final String plateName;
    final int plateNumber;
    final Location experiment;
    final List<String> wellDirectories = new ArrayList<String>();

    LocationInfo(Location plate, String plateName, int plateNumber, Location experiment) {
        this.plate = plate;
        this.plateName = plateName;
        this.plateNumber = plateNumber;
        this.experiment = experiment;
    }
}

private static class WellPatternInfo {
    final String order;

    WellPatternInfo(String order) {
        this.order = order;
    }
}