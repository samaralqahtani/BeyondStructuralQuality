protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);

    if (checkSuffix(id, "txt")) {
        processTextFile(id);
        return;
    }

    if (!isGroupFiles()) {
        initializeSingleFile(id);
        return;
    }

    LOGGER.info("Building list of TIFF files");
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = determinePlateDirectory(baseFile);
    int plateNumber = extractPlateNumber(plate);

    Location experiment = plate.getParentFile();
    processBatchResults(experiment, plateNumber);

    List<String> wellDirectories = findWellDirectories(plate);
    int nWells = wellDirectories.size();
    LOGGER.debug("Found {} wells.", nWells);

    initializeWellData(wellDirectories, nWells);
    populateCoreMetadata(nWells);
    populateMetadataHashtable();
    populateMetadataStore(experiment, plate, nWells);
}

private void processTextFile(String id) throws FormatException, IOException {
    Location base = new Location(id).getAbsoluteFile();
    Location plate = findRelevantPlate(base);

    String[] list = plate.list(true);
    Arrays.sort(list);
    for (String f : list) {
        if (f.startsWith("Well")) {
            if (initializeFromWellDirectory(new Location(plate, f))) {
                return;
            }
        }
    }
    throw new FormatException("Could not locate an appropriate TIFF file.");
}

private Location findRelevantPlate(Location base) {
    if (base.getParentFile().getName().equals("Batchresults")) {
        Location experiment = base.getParentFile().getParentFile();
        String[] plates = experiment.list(true);
        Arrays.sort(plates);
        return new Location(experiment, plates[0]);
    } else {
        Location plate = base.getParentFile();
        if (plate.getName().equals("results")) {
            return plate.getParentFile();
        }
        return plate;
    }
}

private boolean initializeFromWellDirectory(Location well) throws FormatException, IOException {
    String[] wellList = well.list(true);
    Arrays.sort(wellList);
    for (String file : wellList) {
        String path = new Location(well, file).getAbsolutePath();
        if (isThisType(path) && checkSuffix(path, new String[]{"tif", "tiff"})) {
            initFile(path);
            return true;
        }
    }
    return false;
}

private void initializeSingleFile(String id) throws FormatException, IOException {
    tiffs = new String[][]{{id}};
    readers = new MinimalTiffReader[1][1];
    readers[0][0] = new MinimalTiffReader();

    TiffReader r = new TiffReader();
    r.setMetadataStore(getMetadataStore());
    r.setId(tiffs[0][0]);
    core = new ArrayList<>(r.getCoreMetadataList());
    metadataStore = r.getMetadataStore();

    r.getGlobalMetadata().forEach(this::addGlobalMeta);
    r.close();

    tileRows = 1;
    tileCols = 1;
}

private Location determinePlateDirectory(Location baseFile) {
    Location plate = baseFile.getParentFile().getParentFile();
    String plateName = plate.getName();
    if (!(plateName.length() == 3 || (plateName.length() > 3 && plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
    }
    return plate;
}

private int extractPlateNumber(Location plate) {
    String plateName = plate.getName();
    return Integer.parseInt(plateName.substring(0, 3));
}

private void processBatchResults(Location experiment, int plateNumber) {
    String[] directories = experiment.list(true);
    Arrays.sort(directories);
    for (String dir : directories) {
        if (dir.equals("Batchresults")) {
            processBatchResultsDirectory(new Location(experiment, dir), plateNumber);
        }
    }
}

private void processBatchResultsDirectory(Location batchResults, int plateNumber) {
    String[] results = batchResults.list(true);
    Arrays.sort(results);
    for (String result : results) {
        processResultFile(new Location(batchResults, result), plateNumber);
    }
}

private void processResultFile(Location file, int plateNumber) {
    String result = file.getName();
    if (result.startsWith("NEO_Results")) {
        addAnalysisFile(file.getAbsolutePath(), 0);
    } else if (result.startsWith("NEO_PlateOutput_")) {
        int plateIndex = Integer.parseInt(result.substring(16, 19));
        if (plateIndex == plateNumber) {
            addAnalysisFile(file.getAbsolutePath(), 0);
        }
    }
}

private void addAnalysisFile(String filename, int plate) {
    AnalysisFile af = new AnalysisFile();
    af.filename = filename;
    af.plate = plate;
    analysisFiles.add(af);
}

private List<String> findWellDirectories(Location plate) {
    List<String> wellDirectories = new ArrayList<>();
    String[] list = plate.list(true);
    Arrays.sort(list);
    for (String dir : list) {
        Location f = new Location(plate, dir);
        if (isValidWellDirectory(f)) {
            wellDirectories.add(f.getAbsolutePath());
        } else if (f.getName().equals("results")) {
            processResultsDirectory(f);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFile = f.getAbsolutePath();
        }
    }
    return wellDirectories;
}

private boolean isValidWellDirectory(Location dir) {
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

private void processResultsDirectory(Location resultsDir) {
    String[] resultsList = resultsDir.list(true);
    Arrays.sort(resultsList);
    for (String result : resultsList) {
        if (!result.endsWith(".sav") && !result.endsWith(".dsv") && !result.endsWith(".dat")) {
            addAnalysisFile(new Location(resultsDir, result).getAbsolutePath(), 0);
        }
    }
}

private void initializeWellData(List<String> wellDirectories, int nWells) throws FormatException {
    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];
    wellNumber = new int[nWells];

    String[] wells = wellDirectories.toArray(new String[0]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        processWellDirectory(new Location(wells[j]), j, zCount, cCount, tCount, order);
    }
}

private void processWellDirectory(Location well, int index, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    String wellName = well.getName().replaceAll("Well", "");
    wellNumber[index] = Integer.parseInt(wellName) - 1;

    String[] tiffFiles = findTiffFiles(well);
    if (tiffFiles.length == 0) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    tiffs[index] = tiffFiles;
    readers[index] = new MinimalTiffReader[tiffFiles.length];
    for (int k = 0; k < tiffFiles.length; k++) {
        readers[index][k] = new MinimalTiffReader();
    }

    extractMetadataFromTiffFiles(tiffFiles, index, zCount, cCount, tCount, order);
}

private String[] findTiffFiles(Location well) {
    List<String> tmpFiles = new ArrayList<>();
    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);

    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }
    return tmpFiles.toArray(new String[0]);
}

private void extractMetadataFromTiffFiles(String[] tiffFiles, int index, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    Location firstTiff = new Location(tiffFiles[0]);
    FilePattern fp = new FilePattern(FilePattern.findPattern(firstTiff.getName(), null, Arrays.asList(tiffFiles)));
    String[] blocks = fp.getPrefixes();
    int[] count = fp.getCount();

    order[index] = "XY";
    for (int block = blocks.length - 1; block >= 0; block--) {
        processMetadataBlock(blocks[block], count[block], index, zCount, cCount, tCount, order);
    }
}

private void processMetadataBlock(String block, int count, int index, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    block = block.toLowerCase().substring(block.lastIndexOf("_") + 1);

    switch (block) {
        case "z":
            zCount[index] = count;
            order[index] += 'Z';
            break;
        case "t":
            tCount[index] = count;
            order[index] += 'T';
            break;
        case "mode":
            cCount[index] = count;
            order[index] += 'C';
            break;
        case "im":
            tileRows = count;
            break;
        case "":
            tileCols = count;
            break;
        default:
            if (block.replaceAll("\\d", "").isEmpty()) {
                handleNumericBlock(block, count, index, zCount, tCount);
            } else {
                throw new FormatException("Unsupported block '" + block + "'");
            }
    }
}

private void handleNumericBlock(String block, int count, int index, int[] zCount, int[] tCount) {
    switch (block.length()) {
        case 3:
            tileRows = count;
            break;
        case 2:
            tileCols = count;
            break;
        case 0:
            zCount[index] = count;
            break;
        case 1:
            tCount[index] = count;
            break;
    }
}

private void populateCoreMetadata(int nWells) throws FormatException {
    LOGGER.info("Populating core metadata");

    if (readers.length == 0) {
        throw new FormatException("No wells were found.");
    }

    readers[0][0].setId(tiffs[0][0]);
    tileWidth = readers[0][0].getSizeX();
    tileHeight = readers[0][0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    for (int i = 0; i < nWells; i++) {
        CoreMetadata ms = new CoreMetadata();
        core.add(ms);

        ms.sizeZ = Math.max(1, zCount[i]);
        ms.sizeC = Math.max(1, cCount[i]);
        ms.sizeT = Math.max(1, tCount[i]);

        ms.sizeX = tileWidth * tileCols;
        ms.sizeY = tileHeight * tileRows;
        ms.pixelType = readers[0][0].getPixelType();
        ms.sizeC *= readers[0][0].getSizeC();
        ms.rgb = readers[0][0].isRGB();
        ms.littleEndian = readers[0][0].isLittleEndian();
        ms.interleaved = readers[0][0].isInterleaved();
        ms.indexed = readers[0][0].isIndexed();
        ms.falseColor = readers[0][0].isFalseColor();
        ms.dimensionOrder = order[i];

        if (!ms.dimensionOrder.contains("Z")) ms.dimensionOrder += 'Z';
        if (!ms.dimensionOrder.contains("C")) ms.dimensionOrder += 'C';
        if (!ms.dimensionOrder.contains("T")) ms.dimensionOrder += 'T';

        ms.imageCount = ms.sizeZ * ms.sizeT * cCount[i];
        if (ms.imageCount == 0) {
            ms.imageCount = 1;
        }
        bpp[i] = FormatTools.getBytesPerPixel(ms.pixelType);
    }
}

private void populateMetadataHashtable() {
    LOGGER.info("Populating metadata hashtable");

    if (resultFile != null && getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        parseAnalysisResults();
    }
}

private void parseAnalysisResults() {
    String analysisResults = DataTools.readFile(resultFile);
    String[] lines = analysisResults.split("\n");

    boolean doKeyValue = true;
    int nStarLines = 0;
    String[] cols = null;
    List<String> rows = new ArrayList<>();

    for (String line : lines) {
        line = line.trim();
        if (line.isEmpty()) continue;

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

    processAnalysisRows(cols, rows);
}

private void processKeyValueLine(String line) {
    String[] n = line.split("\t");
    if (n[0].endsWith(":")) n[0] = n[0].substring(0, n[0].length() - 1);
    if (n.length >= 2) addGlobalMeta(n[0], n[1]);
}

private void processAnalysisRows(String[] cols, List<String> rows) {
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

private void populateMetadataStore(Location experiment, Location plate, int nWells) {
    LOGGER.info("Populating MetadataStore");

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    determinePlateDimensions(nWells);
    populatePlateMetadata(store, experiment, plate, nWells);
    populateWellMetadata(store, nWells);
    populateImageMetadata(store, experiment, nWells);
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

private void populatePlateMetadata(MetadataStore store, Location experiment, Location plate, int nWells) {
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

private void populateImageMetadata(MetadataStore store, Location experiment, int nWells) {
    MetadataLevel level = getMetadataOptions().getMetadataLevel();

    if (level != MetadataLevel.MINIMUM) {
        String experimentID = MetadataTools.createLSID("Experiment", 0);
        store.setExperimentID(experimentID, 0);
        store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
        store.setExperimentDescription(experiment.getName(), 0);

        store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
        store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

        parseTemplateFile(store);

        String plateName = plate.getName().substring(plate.getName().indexOf('-') + 1);
        store.setPlateName(plateName, 0);
        store.setPlateExternalIdentifier(plateName, 0);

        for (int well = 0; well < nWells; well++) {
            store.setImageExperimentRef(experimentID, well);

            String instrumentID = MetadataTools.createLSID("Instrument", 0);
            store.setInstrumentID(instrumentID, 0);
            store.setImageInstrumentRef(instrumentID, well);
        }

        populateROIs(store, level);
    }
}

private void populateROIs(MetadataStore store, MetadataLevel level) {
    roiFiles = new ArrayList<>();
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        if (name.endsWith("AllModesOverlay.tif") || name.endsWith("overlay.tif")) {
            roiFiles.add(af);
        }
    }

    if (level != MetadataLevel.NO_OVERLAYS) {
        populateImageLevelROIs(store);
    }
}

private void populateImageLevelROIs(MetadataStore store) {
    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;

    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        int[] position = getPositionFromFile(file);
        int well = position[0];

        if (name.endsWith("detail.txt")) {
            parseDetailFile(store, file, well, position, nextROI);
        } else if (name.endsWith("AllModesOverlay.tif")) {
            parseOverlayFile(store, file, position, colors, nextROI);
        } else if (name.endsWith("overlay.tif")) {
            nextROI += parseMasks(store, well, nextROI, file);
        }
    }
}

private void parseDetailFile(MetadataStore store, String file, int well, int[] position, int nextROI) {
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
        populateROI(columnNames, lines[j].split("\t"), well, nextROI++, position[1], position[2], store);
    }
}

private void parseOverlayFile(MetadataStore store, String file, int[] position, Color[] colors, int nextROI) {
    if (colors[position[3]] != null) return;
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    } catch (IOException e) {
        return;
    }
    if (colors[position[3]] == null) return;

    for (int s = 0; s < getSeriesCount(); s++) {
        store.setChannelColor(colors[position[3]], s, position[3]);
    }
    if (position[3] == 0) {
        nextROI += parseMasks(store, position[0], nextROI, file);
    }
}