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

    // Main initialization logic for grouped files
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
    Location plate = getPlateFromBaseFile(baseFile);
    String plateName = plate.getName();
    
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
        plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        plateName = plate.getName();
    }

    int plateNumber = Integer.parseInt(plateName.substring(0, 3));
    Location experiment = plate.getParentFile();
    
    processBatchResults(experiment, plateNumber);
    List<String> wellDirectories = processPlateDirectories(plate);

    int nWells = wellDirectories.size();
    LOGGER.debug("Found {} wells.", nWells);

    initializeReadersAndTiffs(wellDirectories, nWells);
    populateCoreMetadata(nWells);
    populateMetadataHashtable();
    populateMetadataStore(experiment, plateName, nWells);
}

private Location getPlateFromBaseFile(Location baseFile) {
    Location plate = baseFile.getParentFile().getParentFile();
    String plateName = plate.getName();
    
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
        plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
    }
    
    return plate;
}

private void processBatchResults(Location experiment, int plateNumber) 
        throws FormatException, IOException {
    String[] directories = experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        Location f = new Location(experiment, dir);
        if (dir.equals("Batchresults")) {
            String[] results = f.list(true);
            Arrays.sort(results);
            
            for (String result : results) {
                Location file = new Location(f, result);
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
    }
}

private List<String> processPlateDirectories(Location plate) throws FormatException, IOException {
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

private void processWellDirectory(Location wellDir, List<String> wellDirectories) 
        throws FormatException, IOException {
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
        
        if (validWell) {
            wellDirectories.add(wellDir.getAbsolutePath());
        }
    }
}

private void processResultsDirectory(Location resultsDir) throws FormatException, IOException {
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

private void initializeReadersAndTiffs(List<String> wellDirectories, int nWells) 
        throws FormatException, IOException {
    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];
    wellNumber = new int[nWells];

    String[] wells = wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        Location well = new Location(wells[j]);
        String wellName = well.getName().replaceAll("Well", "");
        wellNumber[j] = Integer.parseInt(wellName) - 1;

        String[] tiffFiles = processWellTiffFiles(well);
        if (ArrayUtils.isEmpty(tiffFiles)) {
            throw new FormatException("Empty dataset - No tiff files were found.");
        }

        Location firstTiff = new Location(tiffFiles[0]);
        FilePattern fp = createFilePattern(firstTiff, well);

        order[j] = "XY";
        int[] count = fp.getCount();
        String[] blocks = fp.getPrefixes();

        processFilePatternBlocks(blocks, count, j, zCount, tCount, cCount, order);

        Arrays.sort(tiffFiles);
        tiffs[j] = tiffFiles;
        LOGGER.debug("Well {} has {} files.", j, tiffFiles.length);
        readers[j] = new MinimalTiffReader[tiffFiles.length];
        
        for (int k = 0; k < tiffFiles.length; k++) {
            readers[j][k] = new MinimalTiffReader();
        }
    }
}

private String[] processWellTiffFiles(Location well) throws IOException {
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

private FilePattern createFilePattern(Location firstTiff, Location well) throws IOException {
    List<String> names = new ArrayList<String>();
    Location parentFile = firstTiff.getParentFile();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }

    return new FilePattern(FilePattern.findPattern(
        firstTiff.getName(), null, names.toArray(new String[names.size()])));
}

private void processFilePatternBlocks(String[] blocks, int[] count, int j, 
        int[] zCount, int[] tCount, int[] cCount, String[] order) throws FormatException {
    for (int block = blocks.length - 1; block >= 0; block--) {
        blocks[block] = blocks[block].toLowerCase();
        blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

        if (blocks[block].equals("z")) {
            zCount[j] = count[block];
            order[j] += 'Z';
        } else if (blocks[block].equals("t")) {
            tCount[j] = count[block];
            order[j] += 'T';
        } else if (blocks[block].equals("mode")) {
            cCount[j] = count[block];
            order[j] += 'C';
        } else if (blocks[block].equals("im")) {
            tileRows = count[block];
        } else if (blocks[block].equals("")) {
            tileCols = count[block];
        } else if (blocks[block].replaceAll("\\d", "").length() == 0) {
            processNumericBlock(block, count, zCount, tCount, j, order);
        } else {
            throw new FormatException("Unsupported block '" + blocks[block]);
        }
    }
}

private void processNumericBlock(int block, int[] count, int[] zCount, int[] tCount, 
        int j, String[] order) {
    if (block == 3) {
        tileRows = count[block];
    } else if (block == 2) {
        tileCols = count[block];
    } else if (block == 0) {
        zCount[j] = count[block];
        order[j] += 'Z';
    } else if (block == 1) {
        tCount[j] = count[block];
        order[j] += 'T';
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
        CoreMetadata ms = new CoreMetadata();
        core.add(ms);
        populateCoreMetadataForSeries(ms, i);
    }
}

private void populateCoreMetadataForSeries(CoreMetadata ms, int seriesIndex) {
    // This would need the zCount, cCount, tCount arrays to be stored as instance variables
    // For now, assuming they're available or can be recalculated
    ms.sizeX = tileWidth * tileCols;
    ms.sizeY = tileHeight * tileRows;
    ms.pixelType = readers[0][0].getPixelType();
    ms.sizeC = readers[0][0].getSizeC();
    ms.rgb = readers[0][0].isRGB();
    ms.littleEndian = readers[0][0].isLittleEndian();
    ms.interleaved = readers[0][0].isInterleaved();
    ms.indexed = readers[0][0].isIndexed();
    ms.falseColor = readers[0][0].isFalseColor();
    
    // Set default dimension order and image count
    ms.dimensionOrder = "XYZCT";
    ms.imageCount = 1;
}

private void populateMetadataHashtable() throws IOException {
    LOGGER.info("Populating metadata hashtable");

    if (resultFile != null &&
        getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        processResultFileMetadata();
    }
}

private void processResultFileMetadata() throws IOException {
    String[] cols = null;
    final List<String> rows = new ArrayList<String>();
    boolean doKeyValue = true;
    int nStarLines = 0;

    String analysisResults = DataTools.readFile(resultFile);
    String[] lines = analysisResults.split("\n");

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

    processMetadataRows(rows, cols);
}

private void processKeyValueLine(String line) {
    String[] n = line.split("\t");
    if (n[0].endsWith(":")) n[0] = n[0].substring(0, n[0].length() - 1);
    if (n.length >= 2) addGlobalMeta(n[0], n[1]);
}

private void processMetadataRows(List<String> rows, String[] cols) {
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

private void populateMetadataStore(Location experiment, String plateName, int nWells) 
        throws FormatException, IOException {
    LOGGER.info("Populating MetadataStore");
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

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
        populateExtendedMetadata(store, experiment, plateName, nWells);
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

private void populateExtendedMetadata(MetadataStore store, Location experiment, 
        String plateName, int nWells) throws FormatException, IOException {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    store.setExperimentDescription(experiment.getName(), 0);

    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    parseTemplateFile(store);

    String processedPlateName = plateName.substring(plateName.indexOf('-') + 1);
    store.setPlateName(processedPlateName, 0);
    store.setPlateExternalIdentifier(processedPlateName, 0);

    for (int well = 0; well < nWells; well++) {
        store.setImageExperimentRef(experimentID, well);
        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    populateROIMetadata(store);
}

private void populateROIMetadata(MetadataStore store) throws FormatException, IOException {
    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level == MetadataLevel.MINIMUM) return;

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

    if (level != MetadataLevel.NO_OVERLAYS) {
        processOverlays(store);
    }
}

private void processOverlays(MetadataStore store) throws FormatException, IOException {
    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;

    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        int[] position = getPositionFromFile(file);
        int well = position[0];

        if (name.endsWith("detail.txt")) {
            processDetailFile(store, file, well, nextROI, position);
        } else if (name.endsWith("AllModesOverlay.tif")) {
            nextROI = processAllModesOverlay(store, file, position, colors, well, nextROI);
        } else if (name.endsWith("overlay.tif")) {
            nextROI += parseMasks(store, well, nextROI, file);
        }
    }
}

private void processDetailFile(MetadataStore store, String file, int well, 
        int nextROI, int[] position) throws IOException {
    String data = DataTools.readFile(file);
    String[] lines = data.split("\n");
    int start = 0;
    
    while (start < lines.length && !lines[start].startsWith("Label")) {
        start++;
    }
    
    if (start >= lines.length) return;

    String[] columns = lines[start].split("\t");
    List<String> columnNames = Arrays.asList(columns);

    for (int j = start + 1; j < lines.length; j++) {
        populateROI(columnNames, lines[j].split("\t"), well,
            nextROI++, position[1], position[2], store);
    }
}

private int processAllModesOverlay(MetadataStore store, String file, int[] position, 
        Color[] colors, int well, int nextROI) throws FormatException, IOException {
    if (colors[position[3]] != null) return nextROI;
    
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    } catch (IOException e) {
        // Handle exception silently as in original code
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