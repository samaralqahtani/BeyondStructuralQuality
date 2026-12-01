protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);

    if (checkSuffix(id, "txt")) {
        handleTextFileInitialization(id);
        return;
    }

    if (!isGroupFiles()) {
        handleSingleFileInitialization(id);
        return;
    }

    // Initialize analysis files list
    analysisFiles = new ArrayList<>();

    // Find the top level experiment directory
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = getPlateDirectory(baseFile);
    int plateNumber = getPlateNumber(plate);

    // Process experiment directories
    Location experiment = plate.getParentFile();
    processExperimentDirectories(experiment, plateNumber);

    // Get well directories
    List<String> wellDirectories = getWellDirectories(plate);
    int nWells = wellDirectories.size();

    LOGGER.debug("Found {} wells.", nWells);

    // Initialize arrays
    initializeArrays(nWells);

    String[] wells = wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);

    // Process each well
    processWells(wells, nWells);

    // Populate core metadata
    populateCoreMetadata(nWells);

    // Populate metadata hashtable
    populateMetadataHashtable();

    // Populate MetadataStore
    populateMetadataStore(nWells, experiment, plate);
}

private void handleTextFileInitialization(String id) throws FormatException, IOException {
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

private Location findPlateLocation(Location base) {
    Location plate;
    if (base.getParentFile().getName().equals("Batchresults")) {
        Location experiment = base.getParentFile().getParentFile();
        String[] plates = experiment.list(true);
        Arrays.sort(plates);
        plate = new Location(experiment, plates[0]);
    } else {
        plate = base.getParentFile();
        if (plate.getName().equals("results")) {
            plate = plate.getParentFile();
        }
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
    core = new ArrayList<>(r.getCoreMetadataList());
    metadataStore = r.getMetadataStore();

    final Map<String, Object> globalMetadata = r.getGlobalMetadata();
    for (final Map.Entry<String, Object> entry : globalMetadata.entrySet()) {
        addGlobalMeta(entry.getKey(), entry.getValue());
    }

    r.close();
    tileRows = 1;
    tileCols = 1;
}

private Location getPlateDirectory(Location baseFile) {
    Location plate = baseFile.getParentFile().getParentFile();
    String plateName = plate.getName();
    
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
        plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
    }
    
    return plate;
}

private int getPlateNumber(Location plate) {
    String plateName = plate.getName();
    return Integer.parseInt(plateName.substring(0, 3));
}

private void processExperimentDirectories(Location experiment, int plateNumber) throws IOException {
    String[] directories = experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        Location f = new Location(experiment, dir);
        if (dir.equals("Batchresults")) {
            processBatchResults(f, plateNumber);
        }
    }
}

private void processBatchResults(Location batchDir, int plateNumber) throws IOException {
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
            if (plateIndex == plateNumber) {
                AnalysisFile af = new AnalysisFile();
                af.filename = file.getAbsolutePath();
                af.plate = 0;
                analysisFiles.add(af);
            }
        }
    }
}

private List<String> getWellDirectories(Location plate) throws IOException {
    List<String> wellDirectories = new ArrayList<>();
    String[] list = plate.list(true);
    Arrays.sort(list);
    
    for (String dir : list) {
        Location f = new Location(plate, dir);
        if (f.getName().startsWith("Well") || f.getName().length() == 4) {
            if (isValidWellDirectory(f)) {
                wellDirectories.add(f.getAbsolutePath());
            }
        } else if (f.getName().equals("results")) {
            processResultsDirectory(f, analysisFiles);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFile = f.getAbsolutePath();
        }
    }
    
    return wellDirectories;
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

private void processResultsDirectory(Location resultsDir, List<AnalysisFile> analysisFiles) throws IOException {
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

private void initializeArrays(int nWells) {
    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    wellNumber = new int[nWells];
}

private void processWells(String[] wells, int nWells) throws FormatException, IOException {
    for (int j = 0; j < nWells; j++) {
        Location well = new Location(wells[j]);
        String wellName = well.getName().replaceAll("Well", "");
        wellNumber[j] = Integer.parseInt(wellName) - 1;

        List<String> tmpFiles = getTiffFilesInWell(well);
        
        if (tmpFiles.isEmpty()) {
            tmpFiles = getTiffFilesFromChannelDirectories(well);
        }

        if (tmpFiles.isEmpty()) {
            throw new FormatException("Empty dataset - No tiff files were found.");
        }

        String[] tiffFiles = tmpFiles.toArray(new String[0]);
        Arrays.sort(tiffFiles);
        tiffs[j] = tiffFiles;
        
        LOGGER.debug("Well {} has {} files.", j, tiffFiles.length);
        readers[j] = new MinimalTiffReader[tiffFiles.length];
        for (int k = 0; k < tiffFiles.length; k++) {
            readers[j][k] = new MinimalTiffReader();
        }
    }
}

private List<String> getTiffFilesInWell(Location well) throws IOException {
    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);
    List<String> tmpFiles = new ArrayList<>();
    
    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }
    
    return tmpFiles;
}

private List<String> getTiffFilesFromChannelDirectories(Location well) throws IOException {
    String[] dirs = well.list(true);
    Arrays.sort(dirs);
    List<String> tmpFiles = new ArrayList<>();
    
    for (String dir : dirs) {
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
    
    return tmpFiles;
}

private void populateCoreMetadata(int nWells) throws FormatException, IOException {
    LOGGER.info("Populating core metadata");

    int nSeries = tiffs.length;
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
        CoreMetadata ms = new CoreMetadata();
        core.add(ms);
        ms.sizeX = tileWidth * tileCols;
        ms.sizeY = tileHeight * tileRows;
        ms.pixelType = readers[0][0].getPixelType();
        ms.rgb = readers[0][0].isRGB();
        ms.littleEndian = readers[0][0].isLittleEndian();
        ms.interleaved = readers[0][0].isInterleaved();
        ms.indexed = readers[0][0].isIndexed();
        ms.falseColor = readers[0][0].isFalseColor();
        
        // Set default values
        ms.sizeZ = 1;
        ms.sizeC = 1;
        ms.sizeT = 1;
        ms.imageCount = 1;
        ms.dimensionOrder = "XYZCT";
        
        bpp[i] = FormatTools.getBytesPerPixel(ms.pixelType);
    }
}

private void populateMetadataHashtable() throws IOException {
    LOGGER.info("Populating metadata hashtable");

    if (resultFile != null &&
        getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processResultFile();
    }
}

private void processResultFile() throws IOException {
    String analysisResults = DataTools.readFile(resultFile);
    String[] lines = analysisResults.split("\n");

    String[] cols = null;
    final List<String> rows = new ArrayList<>();
    boolean doKeyValue = true;
    int nStarLines = 0;

    for (String line : lines) {
        line = line.trim();
        if (line.length() == 0) continue;
        if (line.startsWith("******") && line.endsWith("******")) nStarLines++;

        if (doKeyValue) {
            processKeyValueLine(line);
        } else {
            if (cols == null) cols = line.split("\t");
            else rows.add(line);
        }
        if (nStarLines == 2) doKeyValue = false;
    }

    processDataRow(cols, rows);
}

private void processKeyValueLine(String line) {
    String[] n = line.split("\t");
    if (n[0].endsWith(":")) n[0] = n[0].substring(0, n[0].length() - 1);
    if (n.length >= 2) addGlobalMeta(n[0], n[1]);
}

private void processDataRow(String[] cols, List<String> rows) {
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

private void populateMetadataStore(int nWells, Location experiment, Location plate) throws FormatException, IOException {
    LOGGER.info("Populating MetadataStore");

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    // Determine plate dimensions
    determinePlateDimensions(nWells);

    // Set basic plate information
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

    // Set well information
    setWellInformation(store, nWells);

    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.MINIMUM) {
        populateDetailedMetadata(store, experiment, plate, level);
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

private void setWellInformation(MetadataStore store, int nWells) throws FormatException {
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

private void populateDetailedMetadata(MetadataStore store, Location experiment, Location plate, MetadataLevel level) throws FormatException, IOException {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    store.setExperimentDescription(experiment.getName(), 0);

    // populate SPW metadata
    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    String plateName = plate.getName();
    plateName = plateName.substring(plateName.indexOf('-') + 1);
    store.setPlateName(plateName, 0);
    store.setPlateExternalIdentifier(plateName, 0);

    int nWells = tiffs.length;
    for (int well = 0; well < nWells; well++) {
        store.setImageExperimentRef(experimentID, well);
        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    if (level != MetadataLevel.NO_OVERLAYS) {
        populateROIMetadata(store, level);
    }
}

private void populateROIMetadata(MetadataStore store, MetadataLevel level) throws FormatException, IOException {
    setupROIFiles();
    
    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;
    
    for (AnalysisFile af : analysisFiles) {
        nextROI = processAnalysisFileForROI(af, store, colors, nextROI);
    }
}

private void setupROIFiles() {
    roiFiles = new ArrayList<>();
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        if (name.endsWith("AllModesOverlay.tif") || name.endsWith("overlay.tif")) {
            roiFiles.add(af);
        }
    }
}

private int processAnalysisFileForROI(AnalysisFile af, MetadataStore store, Color[] colors, int nextROI) throws FormatException, IOException {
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

private int processDetailFile(String file, int well, int nextROI, int[] position, MetadataStore store) throws IOException {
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

private int processAllModesOverlay(String file, int well, int nextROI, int[] position, MetadataStore store, Color[] colors) throws FormatException, IOException {
    if (colors[position[3]] != null) return nextROI;
    
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    } catch (IOException e) {
        // Ignore exception and continue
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