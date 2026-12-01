protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);

    if (checkSuffix(id, "txt")) {
        initializeFromTxtFile(id);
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

    LOGGER.info("Populating core metadata");
    populateCoreMetadata();

    LOGGER.info("Populating metadata hashtable");
    populateMetadataHashtable();

    LOGGER.info("Populating MetadataStore");
    populateMetadataStore(experiment, plate, wellDirectories.size());
}

private void initializeFromTxtFile(String id) throws FormatException, IOException {
    Location base = new Location(id).getAbsoluteFile();
    Location plate = findRelevantPlate(base);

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

private List<String> findWellDirectories(Location plate) {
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

private boolean isValidWellDirectory(Location dir) {
    if (dir.getName().startsWith("Well") || dir.getName().length() == 4) {
        String[] wellList = dir.list(true);
        if (wellList != null) {
            Arrays.sort(wellList);
            return Arrays.stream(wellList).anyMatch(file -> file.toLowerCase().endsWith(".tif") || new Location(dir, file).isDirectory());
        }
    }
    return false;
}

private void processResultsDirectory(Location resultsDir) {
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

    for (int j = 0; j < nWells; j++) {
        initializeWell(wellDirectories.get(j), j, zCount, cCount, tCount, order);
    }
}

private void initializeWell(String wellPath, int index, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    Location well = new Location(wellPath);
    wellNumber[index] = Integer.parseInt(well.getName().replaceAll("Well", "")) - 1;

    List<String> tiffFiles = findTiffFiles(well);
    if (tiffFiles.isEmpty()) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    tiffs[index] = tiffFiles.toArray(new String[0]);
    readers[index] = new MinimalTiffReader[tiffFiles.size()];
    for (int k = 0; k < tiffFiles.size(); k++) {
        readers[index][k] = new MinimalTiffReader();
    }

    FilePattern fp = createFilePattern(tiffFiles.get(0));
    parseFilePattern(fp, index, zCount, cCount, tCount, order);
}

private List<String> findTiffFiles(Location well) {
    List<String> tiffFiles = new ArrayList<>();
    String[] files = well.list(true);
    Arrays.sort(files);
    for (String file : files) {
        if (file.toLowerCase().endsWith(".tif") || file.toLowerCase().endsWith(".tiff")) {
            tiffFiles.add(new Location(well, file).getAbsolutePath());
        }
    }
    return tiffFiles;
}

private FilePattern createFilePattern(String firstTiff) throws FormatException {
    Location firstTiffLocation = new Location(firstTiff);
    List<String> names = Arrays.asList(firstTiffLocation.getParentFile().list());
    return new FilePattern(FilePattern.findPattern(firstTiffLocation.getName(), null, names.toArray(new String[0])));
}

private void parseFilePattern(FilePattern fp, int index, int[] zCount, int[] cCount, int[] tCount, String[] order) throws FormatException {
    String[] blocks = fp.getPrefixes();
    int[] count = fp.getCount();
    order[index] = "XY";

    for (int block = blocks.length - 1; block >= 0; block--) {
        String blockName = blocks[block].toLowerCase();
        blockName = blockName.substring(blockName.lastIndexOf("_") + 1);

        switch (blockName) {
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
                throw new FormatException("Unsupported block '" + blockName + "'");
        }
    }
}

private void populateCoreMetadata() throws FormatException {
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

        ms.imageCount = ms.sizeZ * ms.sizeT * ms.sizeC;
        bpp[i] = FormatTools.getBytesPerPixel(ms.pixelType);
    }
}

private void populateMetadataHashtable() {
    if (resultFile != null && getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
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
            String[] d = row.split("\t");
            for (int col = 3; col < cols.length; col++) {
                addGlobalMeta("Plate " + d[0] + ", Well " + d[2] + " " + cols[col], d[col]);
                if (cols[col].equals("AreaCode")) {
                    wellColumns = Integer.parseInt(d[col].replaceAll("\\D", ""));
                }
            }
        }
    }
}

private void populateMetadataStore(Location experiment, Location plate, int nWells) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    if (wellColumns == 0) {
        wellColumns = (nWells == 96) ? 12 : (nWells == 384) ? 24 : 24;
    }

    store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);
    store.setPlateAcquisitionID(MetadataTools.createLSID("PlateAcquisition", 0, 0), 0, 0);
    store.setPlateAcquisitionMaximumFieldCount(new PositiveInteger(1), 0, 0);
    store.setPlateRows(new PositiveInteger(Math.max(1, nWells / wellColumns)), 0);
    store.setPlateColumns(new PositiveInteger(wellColumns), 0);

    for (int well = 0; well < nWells; well++) {
        populateWellMetadata(store, well, nWells);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateExperimentMetadata(store, experiment, plate);
    }
}

private void populateWellMetadata(MetadataStore store, int well, int nWells) {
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

private void populateExperimentMetadata(MetadataStore store, Location experiment, Location plate) throws FormatException {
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
        store.setImageExperimentRef(experimentID, well);

        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    populateROIMetadata(store);
}

private void populateROIMetadata(MetadataStore store) throws FormatException {
    roiFiles = new ArrayList<>();
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (name.startsWith("Well") && (name.endsWith("AllModesOverlay.tif") || name.endsWith("overlay.tif"))) {
            roiFiles.add(af);
        }
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
        Color[] colors = new Color[getSizeC()];
        int nextROI = 0;

        for (AnalysisFile af : analysisFiles) {
            String file = af.filename;
            String name = new Location(file).getName();
            if (!name.startsWith("Well")) continue;

            int[] position = getPositionFromFile(file);
            int well = position[0];

            if (name.endsWith("detail.txt")) {
                populateDetailROIs(store, file, well, nextROI, position);
            } else if (name.endsWith("AllModesOverlay.tif")) {
                populateOverlayROIs(store, file, colors, position, well, nextROI);
            } else if (name.endsWith("overlay.tif")) {
                nextROI += parseMasks(store, well, nextROI, file);
            }
        }
    }
}

private void populateDetailROIs(MetadataStore store, String file, int well, int nextROI, int[] position) throws FormatException {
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

private void populateOverlayROIs(MetadataStore store, String file, Color[] colors, int[] position, int well, int nextROI) throws FormatException {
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
        nextROI += parseMasks(store, well, nextROI, file);
    }
}