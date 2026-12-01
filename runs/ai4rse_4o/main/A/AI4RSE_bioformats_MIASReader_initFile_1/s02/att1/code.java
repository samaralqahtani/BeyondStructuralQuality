protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);

    if (checkSuffix(id, "txt")) {
        handleTxtFile(id);
        return;
    }

    if (!isGroupFiles()) {
        initializeSingleFile(id);
        return;
    }

    LOGGER.info("Building list of TIFF files");
    processExperimentHierarchy(id);
    populateCoreMetadata();
    populateMetadataStore();
}

private void handleTxtFile(String id) throws FormatException, IOException {
    Location tiffFile = findRelevantTiffFile(id);
    if (tiffFile != null) {
        initFile(tiffFile.getAbsolutePath());
    } else {
        throw new FormatException("Could not locate an appropriate TIFF file.");
    }
}

private Location findRelevantTiffFile(String id) throws IOException {
    Location base = new Location(id).getAbsoluteFile();
    Location plate = determinePlateDirectory(base);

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
                    return new Location(path);
                }
            }
        }
    }
    return null;
}

private Location determinePlateDirectory(Location base) throws IOException {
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

private void initializeSingleFile(String id) throws IOException, FormatException {
    tiffs = new String[][]{{id}};
    readers = new MinimalTiffReader[1][1];
    readers[0][0] = new MinimalTiffReader();

    TiffReader r = new TiffReader();
    r.setMetadataStore(getMetadataStore());
    r.setId(tiffs[0][0]);
    core = new ArrayList<>(r.getCoreMetadataList());
    metadataStore = r.getMetadataStore();

    populateGlobalMetadata(r.getGlobalMetadata());
    r.close();

    tileRows = 1;
    tileCols = 1;
}

private void populateGlobalMetadata(Map<String, Object> globalMetadata) {
    for (Map.Entry<String, Object> entry : globalMetadata.entrySet()) {
        addGlobalMeta(entry.getKey(), entry.getValue());
    }
}

private void processExperimentHierarchy(String id) throws IOException, FormatException {
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = determinePlateFromBase(baseFile);

    analysisFiles = new ArrayList<>();
    processBatchResults(plate, baseFile);
    processWellDirectories(plate);
}

private Location determinePlateFromBase(Location baseFile) {
    Location plate = baseFile.getParentFile().getParentFile();
    String plateName = plate.getName();
    if (!(plateName.length() == 3 || (plateName.length() > 3 && plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
    }
    return plate;
}

private void processBatchResults(Location plate, Location baseFile) throws IOException {
    Location experiment = plate.getParentFile();
    String[] directories = experiment.list(true);
    Arrays.sort(directories);

    for (String dir : directories) {
        if (dir.equals("Batchresults")) {
            processResultsDirectory(new Location(experiment, dir), plate.getName());
        }
    }
}

private void processResultsDirectory(Location resultsDir, String plateName) throws IOException {
    String[] results = resultsDir.list(true);
    Arrays.sort(results);

    for (String result : results) {
        Location file = new Location(resultsDir, result);
        if (result.startsWith("NEO_Results")) {
            addAnalysisFile(file.getAbsolutePath());
        } else if (result.startsWith("NEO_PlateOutput_")) {
            int plateIndex = Integer.parseInt(result.substring(16, 19));
            if (plateIndex == Integer.parseInt(plateName.substring(0, 3))) {
                addAnalysisFile(file.getAbsolutePath(), 0);
            }
        }
    }
}

private void addAnalysisFile(String filename) {
    AnalysisFile af = new AnalysisFile();
    af.filename = filename;
    analysisFiles.add(af);
}

private void addAnalysisFile(String filename, int plate) {
    AnalysisFile af = new AnalysisFile();
    af.filename = filename;
    af.plate = plate;
    analysisFiles.add(af);
}

private void processWellDirectories(Location plate) throws IOException {
    String[] list = plate.list(true);
    Arrays.sort(list);

    List<String> wellDirectories = new ArrayList<>();
    for (String dir : list) {
        Location f = new Location(plate, dir);
        if (isValidWellDirectory(f)) {
            wellDirectories.add(f.getAbsolutePath());
        } else if (f.getName().equals("results")) {
            processResultsFiles(f);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFile = f.getAbsolutePath();
        }
    }

    initializeWellData(wellDirectories);
}

private boolean isValidWellDirectory(Location dir) throws IOException {
    if (dir.getName().startsWith("Well") || dir.getName().length() == 4) {
        String[] wellList = dir.list(true);
        if (wellList != null) {
            Arrays.sort(wellList);
            for (String potentialTIFF : wellList) {
                if (potentialTIFF.toLowerCase().endsWith(".tif") || new Location(dir, potentialTIFF).isDirectory()) {
                    return true;
                }
            }
        }
    }
    return false;
}

private void processResultsFiles(Location resultsDir) throws IOException {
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

private void initializeWellData(List<String> wellDirectories) throws FormatException {
    int nWells = wellDirectories.size();
    LOGGER.debug("Found {} wells.", nWells);

    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];
    wellNumber = new int[nWells];

    initializeWellReaders(wellDirectories, zCount, cCount, tCount, order);
}

private void initializeWellReaders(List<String> wellDirectories, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    String[] wells = wellDirectories.toArray(new String[0]);
    Arrays.sort(wells);

    for (int j = 0; j < wells.length; j++) {
        processWell(new Location(wells[j]), j, zCount, cCount, tCount, order);
    }
}

private void processWell(Location well, int wellIndex, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    String wellName = well.getName().replaceAll("Well", "");
    wellNumber[wellIndex] = Integer.parseInt(wellName) - 1;

    String[] tiffFiles = getTiffFiles(well);
    if (tiffFiles.length == 0) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    tiffs[wellIndex] = tiffFiles;
    readers[wellIndex] = initializeReadersForWell(tiffFiles);
    parseFilePattern(tiffFiles[0], wellIndex, zCount, cCount, tCount, order);
}

private String[] getTiffFiles(Location well) throws IOException {
    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);

    List<String> tmpFiles = new ArrayList<>();
    for (String tiff : tiffFiles) {
        if (tiff.toLowerCase().endsWith(".tif") || tiff.toLowerCase().endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }
    return tmpFiles.toArray(new String[0]);
}

private MinimalTiffReader[] initializeReadersForWell(String[] tiffFiles) {
    MinimalTiffReader[] wellReaders = new MinimalTiffReader[tiffFiles.length];
    for (int k = 0; k < tiffFiles.length; k++) {
        wellReaders[k] = new MinimalTiffReader();
    }
    return wellReaders;
}

private void parseFilePattern(String firstTiff, int wellIndex, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    FilePattern fp = new FilePattern(FilePattern.findPattern(new Location(firstTiff).getName(), null, getAllFileNames(firstTiff)));
    String[] blocks = fp.getPrefixes();
    int[] count = fp.getCount();

    order[wellIndex] = "XY";
    parseBlocks(blocks, count, wellIndex, zCount, cCount, tCount, order);
}

private String[] getAllFileNames(String firstTiff) throws IOException {
    Location parentFile = new Location(firstTiff).getParentFile();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    return allFiles;
}

private void parseBlocks(String[] blocks, int[] count, int wellIndex, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    for (int block = blocks.length - 1; block >= 0; block--) {
        blocks[block] = blocks[block].toLowerCase();
        blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

        switch (blocks[block]) {
            case "z":
                zCount[wellIndex] = count[block];
                order[wellIndex] += 'Z';
                break;
            case "t":
                tCount[wellIndex] = count[block];
                order[wellIndex] += 'T';
                break;
            case "mode":
                cCount[wellIndex] = count[block];
                order[wellIndex] += 'C';
                break;
            case "im":
                tileRows = count[block];
                break;
            case "":
                tileCols = count[block];
                break;
            default:
                if (blocks[block].replaceAll("\\d", "").length() == 0) {
                    handleNumericBlock(block, count, wellIndex, zCount, tCount, order);
                } else {
                    throw new FormatException("Unsupported block '" + blocks[block]);
                }
        }
    }
}

private void handleNumericBlock(int block, int[] count, int wellIndex, int[] zCount, int[] tCount, String[] order) {
    if (block == 3) {
        tileRows = count[block];
    } else if (block == 2) {
        tileCols = count[block];
    } else if (block == 0) {
        zCount[wellIndex] = count[block];
        order[wellIndex] += 'Z';
    } else if (block == 1) {
        tCount[wellIndex] = count[block];
        order[wellIndex] += 'T';
    }
}

private void populateCoreMetadata() throws FormatException {
    LOGGER.info("Populating core metadata");

    if (readers.length == 0) {
        throw new FormatException("No wells were found.");
    }

    initializeCoreMetadata();
}

private void initializeCoreMetadata() throws FormatException {
    readers[0][0].setId(tiffs[0][0]);
    tileWidth = readers[0][0].getSizeX();
    tileHeight = readers[0][0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    for (int i = 0; i < tiffs.length; i++) {
        CoreMetadata ms = createCoreMetadata(i);
        core.add(ms);
    }
}

private CoreMetadata createCoreMetadata(int index) {
    CoreMetadata ms = new CoreMetadata();

    ms.sizeZ = Math.max(1, zCount[index]);
    ms.sizeC = Math.max(1, cCount[index]);
    ms.sizeT = Math.max(1, tCount[index]);

    ms.sizeX = tileWidth * tileCols;
    ms.sizeY = tileHeight * tileRows;
    ms.pixelType = readers[0][0].getPixelType();
    ms.sizeC *= readers[0][0].getSizeC();
    ms.rgb = readers[0][0].isRGB();
    ms.littleEndian = readers[0][0].isLittleEndian();
    ms.interleaved = readers[0][0].isInterleaved();
    ms.indexed = readers[0][0].isIndexed();
    ms.falseColor = readers[0][0].isFalseColor();
    ms.dimensionOrder = order[index];

    ensureDimensionOrder(ms);
    ms.imageCount = Math.max(1, ms.sizeZ * ms.sizeT * cCount[index]);
    bpp[index] = FormatTools.getBytesPerPixel(ms.pixelType);

    return ms;
}

private void ensureDimensionOrder(CoreMetadata ms) {
    if (!ms.dimensionOrder.contains("Z")) ms.dimensionOrder += 'Z';
    if (!ms.dimensionOrder.contains("C")) ms.dimensionOrder += 'C';
    if (!ms.dimensionOrder.contains("T")) ms.dimensionOrder += 'T';
}

private void populateMetadataStore() throws FormatException {
    LOGGER.info("Populating MetadataStore");

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    determinePlateDimensions();
    populatePlateMetadata(store);
    populateWellMetadata(store);
    populateImageMetadata(store);
}

private void determinePlateDimensions() {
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

private void populatePlateMetadata(MetadataStore store) {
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

private void populateWellMetadata(MetadataStore store) {
    for (int well = 0; well < nWells; well++) {
        int wellIndex = wellNumber[well];
        int row = wellIndex / wellColumns;
        int wellCol = (wellIndex % wellColumns) + 1;

        store.setWellID(MetadataTools.createLSID("Well", 0, well), 0, well);
        store.setWellRow(new NonNegativeInteger(row), 0, well);
        store.setWellColumn(new NonNegativeInteger(wellCol - 1), 0, well);

        String imageID = MetadataTools.createLSID("Image", well);
        String wellSampleID = MetadataTools.createLSID("WellSample", 0, well, 0);
        store.setWellSampleID(wellSampleID, 0, well, 0);
        store.setWellSampleIndex(new NonNegativeInteger(well), 0, well, 0);

        store.setImageID(imageID, well);
        store.setImageName("Well " + FormatTools.getWellRowName(row) + wellCol, well);
        store.setWellSampleImageRef(imageID, 0, well, 0);

        store.setPlateAcquisitionWellSampleRef(wellSampleID, 0, 0, well);
    }
}

private void populateImageMetadata(MetadataStore store) throws FormatException {
    MetadataLevel level = getMetadataOptions().getMetadataLevel();

    if (level != MetadataLevel.MINIMUM) {
        populateExperimentMetadata(store);
        populateSPWMetadata(store);
        parseTemplateFile(store);
        populateROI(store, level);
    }
}

private void populateExperimentMetadata(MetadataStore store) {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    store.setExperimentDescription(experiment.getName(), 0);
}

private void populateSPWMetadata(MetadataStore store) {
    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    String plateName = plate.getName().substring(plate.getName().indexOf('-') + 1);
    store.setPlateName(plateName, 0);
    store.setPlateExternalIdentifier(plateName, 0);
}

private void populateROI(MetadataStore store, MetadataLevel level) throws FormatException {
    if (level != MetadataLevel.NO_OVERLAYS) {
        Color[] colors = new Color[getSizeC()];
        int nextROI = 0;

        for (AnalysisFile af : analysisFiles) {
            String file = af.filename;
            String name = new Location(file).getName();

            if (name.startsWith("Well")) {
                nextROI = processROIFile(store, file, name, colors, nextROI);
            }
        }
    }
}

private int processROIFile(MetadataStore store, String file, String name, Color[] colors, int nextROI) throws FormatException {
    int[] position = getPositionFromFile(file);
    int well = position[0];

    if (name.endsWith("detail.txt")) {
        nextROI = parseDetailFile(store, file, well, nextROI, position);
    } else if (name.endsWith("AllModesOverlay.tif")) {
        nextROI = parseOverlayFile(store, file, colors, position, nextROI);
    } else if (name.endsWith("overlay.tif")) {
        nextROI += parseMasks(store, well, nextROI, file);
    }

    return nextROI;
}

private int parseDetailFile(MetadataStore store, String file, int well, int nextROI, int[] position) throws FormatException {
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

private int parseOverlayFile(MetadataStore store, String file, Color[] colors, int[] position, int nextROI) throws IOException {
    if (colors[position[3]] != null) return nextROI;

    colors[position[3]] = getChannelColorFromFile(file);
    if (colors[position[3]] == null) return nextROI;

    for (int s = 0; s < getSeriesCount(); s++) {
        store.setChannelColor(colors[position[3]], s, position[3]);
    }

    if (position[3] == 0) {
        nextROI += parseMasks(store, position[0], nextROI, file);
    }

    return nextROI;
}