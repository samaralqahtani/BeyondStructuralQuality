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

    analysisFiles = new ArrayList<>();
    LOGGER.info("Building list of TIFF files");

    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = determinePlateDirectory(baseFile);

    int plateNumber = extractPlateNumber(plate);
    Location experiment = plate.getParentFile();

    processBatchResults(experiment, plateNumber);
    List<String> wellDirectories = findWellDirectories(plate);

    initializeWellData(wellDirectories);
    populateCoreMetadata();
    populateMetadataStore(experiment, plate, wellDirectories.size());
}

private void handleTxtFile(String id) throws FormatException, IOException {
    Location tiffFile = locateRelevantTiffFile(id);
    if (tiffFile == null) {
        throw new FormatException("Could not locate an appropriate TIFF file.");
    }
    initFile(tiffFile.getAbsolutePath());
}

private Location locateRelevantTiffFile(String id) throws IOException {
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

private Location determinePlateDirectory(Location base) {
    Location plate = base.getParentFile();
    if (plate.getName().equals("results")) {
        plate = plate.getParentFile();
    }
    return plate;
}

private int extractPlateNumber(Location plate) {
    String plateName = plate.getName();
    if (!(plateName.length() == 3 || (plateName.length() > 3 && plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        plateName = plate.getName();
    }
    return Integer.parseInt(plateName.substring(0, 3));
}

private void processBatchResults(Location experiment, int plateNumber) throws IOException {
    String[] directories = experiment.list(true);
    Arrays.sort(directories);
    for (String dir : directories) {
        if (dir.equals("Batchresults")) {
            processBatchResultsDirectory(new Location(experiment, dir), plateNumber);
        }
    }
}

private void processBatchResultsDirectory(Location batchResults, int plateNumber) throws IOException {
    String[] results = batchResults.list(true);
    Arrays.sort(results);
    for (String result : results) {
        Location file = new Location(batchResults, result);
        if (result.startsWith("NEO_Results")) {
            addAnalysisFile(file.getAbsolutePath(), 0, -1);
        } else if (result.startsWith("NEO_PlateOutput_")) {
            int plateIndex = Integer.parseInt(result.substring(16, 19));
            if (plateIndex == plateNumber) {
                addAnalysisFile(file.getAbsolutePath(), 0, -1);
            }
        }
    }
}

private void addAnalysisFile(String filename, int plate, int well) {
    AnalysisFile af = new AnalysisFile();
    af.filename = filename;
    af.plate = plate;
    af.well = well;
    analysisFiles.add(af);
}

private List<String> findWellDirectories(Location plate) throws IOException {
    String[] list = plate.list(true);
    Arrays.sort(list);
    List<String> wellDirectories = new ArrayList<>();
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

private boolean isValidWellDirectory(Location dir) throws IOException {
    if (dir.getName().startsWith("Well") || dir.getName().length() == 4) {
        String[] wellList = dir.list(true);
        if (wellList != null) {
            Arrays.sort(wellList);
            return Arrays.stream(wellList).anyMatch(file -> file.toLowerCase().endsWith(".tif") || new Location(dir, file).isDirectory());
        }
    }
    return false;
}

private void processResultsDirectory(Location resultsDir) throws IOException {
    String[] resultsList = resultsDir.list(true);
    Arrays.sort(resultsList);
    for (String result : resultsList) {
        if (!result.endsWith(".sav") && !result.endsWith(".dsv") && !result.endsWith(".dat")) {
            addAnalysisFile(new Location(resultsDir, result).getAbsolutePath(), 0, parseWellNumber(result));
        }
    }
}

private int parseWellNumber(String result) {
    if (result.toLowerCase().startsWith("well")) {
        return Integer.parseInt(result.substring(4, 8)) - 1;
    }
    return -1;
}

private void initializeWellData(List<String> wellDirectories) throws FormatException, IOException {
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

    if (readers.length == 0) {
        throw new FormatException("No wells were found.");
    }

    initializeTileDimensions();
}

private void initializeWellReaders(List<String> wellDirectories, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException, IOException {
    String[] wells = wellDirectories.toArray(new String[0]);
    Arrays.sort(wells);

    for (int j = 0; j < wells.length; j++) {
        Location well = new Location(wells[j]);
        wellNumber[j] = parseWellNumber(well.getName().replaceAll("Well", ""));

        List<String> tiffFiles = findTiffFilesInWell(well);
        if (tiffFiles.isEmpty()) {
            throw new FormatException("Empty dataset - No tiff files were found.");
        }

        initializeFilePattern(tiffFiles, zCount, cCount, tCount, order, j);
        initializeReadersForWell(tiffFiles, j);
    }
}

private List<String> findTiffFilesInWell(Location well) throws IOException {
    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);
    List<String> tmpFiles = new ArrayList<>();
    for (String tiff : tiffFiles) {
        if (tiff.toLowerCase().endsWith(".tif") || tiff.toLowerCase().endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }
    return tmpFiles;
}

private void initializeFilePattern(List<String> tiffFiles, int[] zCount, int[] cCount, int[] tCount, String[] order, int index) throws FormatException {
    Location firstTiff = new Location(tiffFiles.get(0));
    FilePattern fp = new FilePattern(FilePattern.findPattern(firstTiff.getName(), null, tiffFiles.toArray(new String[0])));
    String[] blocks = fp.getPrefixes();
    int[] count = fp.getCount();

    order[index] = "XY";
    for (int block = blocks.length - 1; block >= 0; block--) {
        processFilePatternBlock(blocks, count, block, zCount, cCount, tCount, order, index);
    }
}

private void processFilePatternBlock(String[] blocks, int[] count, int block, int[] zCount, int[] cCount, int[] tCount, String[] order, int index) throws FormatException {
    blocks[block] = blocks[block].toLowerCase();
    blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

    switch (blocks[block]) {
        case "z":
            zCount[index] = count[block];
            order[index] += 'Z';
            break;
        case "t":
            tCount[index] = count[block];
            order[index] += 'T';
            break;
        case "mode":
            cCount[index] = count[block];
            order[index] += 'C';
            break;
        case "im":
            tileRows = count[block];
            break;
        case "":
            tileCols = count[block];
            break;
        default:
            throw new FormatException("Unsupported block '" + blocks[block] + "'");
    }
}

private void initializeReadersForWell(List<String> tiffFiles, int index) {
    tiffs[index] = tiffFiles.toArray(new String[0]);
    readers[index] = new MinimalTiffReader[tiffFiles.size()];
    for (int k = 0; k < tiffFiles.size(); k++) {
        readers[index][k] = new MinimalTiffReader();
    }
}

private void initializeTileDimensions() throws FormatException, IOException {
    readers[0][0].setId(tiffs[0][0]);
    tileWidth = readers[0][0].getSizeX();
    tileHeight = readers[0][0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;
}

private void populateCoreMetadata() {
    LOGGER.info("Populating core metadata");

    int nSeries = tiffs.length;
    bpp = new int[nSeries];
    core.clear();

    for (int i = 0; i < nSeries; i++) {
        CoreMetadata ms = new CoreMetadata();
        core.add(ms);

        ms.sizeZ = Math.max(1, readers[i][0].getSizeZ());
        ms.sizeC = Math.max(1, readers[i][0].getSizeC());
        ms.sizeT = Math.max(1, readers[i][0].getSizeT());

        ms.sizeX = tileWidth * tileCols;
        ms.sizeY = tileHeight * tileRows;
        ms.pixelType = readers[0][0].getPixelType();
        ms.rgb = readers[0][0].isRGB();
        ms.littleEndian = readers[0][0].isLittleEndian();
        ms.interleaved = readers[0][0].isInterleaved();
        ms.indexed = readers[0][0].isIndexed();
        ms.falseColor = readers[0][0].isFalseColor();
        ms.dimensionOrder = "XYZCT";

        ms.imageCount = ms.sizeZ * ms.sizeT * ms.sizeC;
        bpp[i] = FormatTools.getBytesPerPixel(ms.pixelType);
    }
}

private void populateMetadataStore(Location experiment, Location plate, int nWells) throws FormatException, IOException {
    LOGGER.info("Populating MetadataStore");

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    int wellColumns = determineWellColumns(nWells);
    store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);
    store.setPlateRows(new PositiveInteger(nWells / wellColumns), 0);
    store.setPlateColumns(new PositiveInteger(wellColumns), 0);

    populateWells(store, nWells, wellColumns);
    populateExperimentMetadata(store, experiment, plate);
}

private int determineWellColumns(int nWells) {
    if (nWells == 96) return 12;
    if (nWells == 384) return 24;
    LOGGER.warn("Could not determine the plate dimensions.");
    return 24;
}

private void populateWells(MetadataStore store, int nWells, int wellColumns) {
    for (int well = 0; well < nWells; well++) {
        int wellIndex = wellNumber[well];
        int row = wellIndex / wellColumns;
        int col = wellIndex % wellColumns;

        store.setWellID(MetadataTools.createLSID("Well", 0, well), 0, well);
        store.setWellRow(new NonNegativeInteger(row), 0, well);
        store.setWellColumn(new NonNegativeInteger(col), 0, well);

        String imageID = MetadataTools.createLSID("Image", well);
        String wellSampleID = MetadataTools.createLSID("WellSample", 0, well, 0);
        store.setWellSampleID(wellSampleID, 0, well, 0);
        store.setWellSampleIndex(new NonNegativeInteger(well), 0, well, 0);

        store.setImageID(imageID, well);
        store.setImageName("Well " + FormatTools.getWellRowName(row) + (col + 1), well);
        store.setWellSampleImageRef(imageID, 0, well, 0);
    }
}

private void populateExperimentMetadata(MetadataStore store, Location experiment, Location plate) throws IOException {
    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level == MetadataLevel.MINIMUM) return;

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

    for (int well = 0; well < wellNumber.length; well++) {
        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }
}