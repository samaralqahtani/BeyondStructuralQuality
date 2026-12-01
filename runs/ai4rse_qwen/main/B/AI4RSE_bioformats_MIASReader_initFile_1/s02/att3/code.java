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
    analysisFiles = new ArrayList<AnalysisFile>();

    // Process main initialization logic
    processMainInitialization(id);
    
    // Populate metadata stores
    populateMetadataStores();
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

private void processMainInitialization(String id) throws FormatException, IOException {
    LOGGER.info("Building list of TIFF files");

    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = getPlateFromBaseFile(baseFile);
    String plateName = plate.getName();
    int plateNumber = extractPlateNumber(plateName);

    Location experiment = plate.getParentFile();
    processExperimentDirectories(experiment, plateNumber);

    String[] list = plate.list(true);
    Arrays.sort(list);
    
    final List<String> wellDirectories = new ArrayList<String>();
    processPlateDirectories(plate, list, wellDirectories);

    initializeWellData(wellDirectories);
}

private Location getPlateFromBaseFile(Location baseFile) throws FormatException, IOException {
    Location plate = baseFile.getParentFile().getParentFile();
    String plateName = plate.getName();
    
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
        plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
    }
    
    return plate;
}

private int extractPlateNumber(String plateName) {
    return Integer.parseInt(plateName.substring(0, 3));
}

private void processExperimentDirectories(Location experiment, int plateNumber) 
        throws FormatException, IOException {
    String[] directories = experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        Location f = new Location(experiment, dir);
        if (dir.equals("Batchresults")) {
            processBatchResults(f, plateNumber);
        }
    }
}

private void processBatchResults(Location batchDir, int plateNumber) 
        throws FormatException, IOException {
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

private void processPlateDirectories(Location plate, String[] list, 
                                   List<String> wellDirectories) throws FormatException, IOException {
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

    String[] wells = wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        processWell(j, wells[j], zCount, cCount, tCount, order);
    }

    populateCoreMetadata(nWells, zCount, cCount, tCount, order);
}

private void processWell(int index, String wellPath, int[] zCount, int[] cCount, 
                        int[] tCount, String[] order) throws FormatException, IOException {
    Location well = new Location(wellPath);
    String wellName = well.getName().replaceAll("Well", "");
    wellNumber[index] = Integer.parseInt(wellName) - 1;

    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);
    
    List<String> tmpFiles = collectTiffFiles(well, tiffFiles);
    
    if (tmpFiles.size() == 0) {
        collectTiffFilesFromChannels(well, tiffFiles, cCount, index, tmpFiles);
    }

    String[] tiffArray = tmpFiles.toArray(new String[0]);
    if (ArrayUtils.isEmpty(tiffArray)) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    processFilePattern(index, tiffArray, zCount, cCount, tCount, order);
    
    tiffs[index] = tiffArray;
    LOGGER.debug("Well {} has {} files.", index, tiffArray.length);
    
    readers[index] = new MinimalTiffReader[tiffArray.length];
    for (int k = 0; k < tiffArray.length; k++) {
        readers[index][k] = new MinimalTiffReader();
    }
}

private List<String> collectTiffFiles(Location well, String[] tiffFiles) {
    final List<String> tmpFiles = new ArrayList<String>();
    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }
    return tmpFiles;
}

private void collectTiffFilesFromChannels(Location well, String[] tiffFiles, 
                                         int[] cCount, int index, List<String> tmpFiles) 
        throws FormatException, IOException {
    for (String dir : tiffFiles) {
        Location file = new Location(well, dir);
        if (dir.length() == 1 && file.isDirectory()) {
            cCount[index]++;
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

private void processFilePattern(int index, String[] tiffFiles, int[] zCount, int[] cCount, 
                               int[] tCount, String[] order) throws FormatException, IOException {
    Location firstTiff = new Location(tiffFiles[0]);
    List<String> names = getFileNames(firstTiff.getParentFile());

    FilePattern fp = new FilePattern(FilePattern.findPattern(
        firstTiff.getName(), null, names.toArray(new String[names.size()])));
    String[] blocks = fp.getPrefixes();

    order[index] = "XY";
    int[] count = fp.getCount();

    for (int block = blocks.length - 1; block >= 0; block--) {
        processBlock(block, blocks, count, index, zCount, cCount, tCount, order);
    }
}

private List<String> getFileNames(Location parentFile) {
    List<String> names = new ArrayList<String>();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }
    return names;
}

private void processBlock(int blockIndex, String[] blocks, int[] count, int wellIndex, 
                         int[] zCount, int[] cCount, int[] tCount, String[] order) 
        throws FormatException {
    blocks[blockIndex] = blocks[blockIndex].toLowerCase();
    blocks[blockIndex] = blocks[blockIndex].substring(blocks[blockIndex].lastIndexOf("_") + 1);

    switch (blocks[blockIndex]) {
        case "z":
            zCount[wellIndex] = count[blockIndex];
            order[wellIndex] += 'Z';
            break;
        case "t":
            tCount[wellIndex] = count[blockIndex];
            order[wellIndex] += 'T';
            break;
        case "mode":
            cCount[wellIndex] = count[blockIndex];
            order[wellIndex] += 'C';
            break;
        case "im":
            tileRows = count[blockIndex];
            break;
        case "":
            tileCols = count[blockIndex];
            break;
        default:
            if (blocks[blockIndex].replaceAll("\\d", "").length() == 0) {
                processNumericBlock(blockIndex, count, wellIndex, zCount, tCount);
            } else {
                throw new FormatException("Unsupported block '" + blocks[blockIndex]);
            }
            break;
    }
}

private void processNumericBlock(int blockIndex, int[] count, int wellIndex, 
                                int[] zCount, int[] tCount) {
    switch (blockIndex) {
        case 3:
            tileRows = count[blockIndex];
            break;
        case 2:
            tileCols = count[blockIndex];
            break;
        case 0:
            zCount[wellIndex] = count[blockIndex];
            break;
        case 1:
            tCount[wellIndex] = count[blockIndex];
            break;
    }
}

private void populateCoreMetadata(int nWells, int[] zCount, int[] cCount, int[] tCount, String[] order) 
        throws FormatException, IOException {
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
        createCoreMetadata(i, zCount, cCount, tCount, order);
    }
}

private void createCoreMetadata(int seriesIndex, int[] zCount, int[] cCount, int[] tCount, String[] order) {
    CoreMetadata ms = new CoreMetadata();
    core.add(ms);

    ms.sizeZ = zCount[seriesIndex];
    ms.sizeC = cCount[seriesIndex];
    ms.sizeT = tCount[seriesIndex];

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
    ms.dimensionOrder = order[seriesIndex];

    if (ms.dimensionOrder.indexOf('Z') == -1) {
        ms.dimensionOrder += 'Z';
    }
    if (ms.dimensionOrder.indexOf('C') == -1) {
        ms.dimensionOrder += 'C';
    }
    if (ms.dimensionOrder.indexOf('T') == -1) {
        ms.dimensionOrder += 'T';
    }

    ms.imageCount = ms.sizeZ * ms.sizeT * cCount[seriesIndex];
    if (ms.imageCount == 0) {
        ms.imageCount = 1;
    }
    bpp[seriesIndex] = FormatTools.getBytesPerPixel(ms.pixelType);
}

private void populateMetadataStores() throws FormatException, IOException {
    LOGGER.info("Populating metadata hashtable");

    if (resultFile != null &&
        getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateResultFileMetadata();
    }

    LOGGER.info("Populating MetadataStore");
    populateStoreMetadata();
}

private void populateResultFileMetadata() throws IOException {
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
                String wellID = d[col].replaceAll("\\D", "");
                wellColumns = Integer.parseInt(wellID);
            }
        }
    }
}

private void populateStoreMetadata() throws FormatException, IOException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    int nWells = tiffs.length;
    
    // HACK: if we don't have the analysis file, we don't know how many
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

    populatePlateMetadata(store, nWells);
    populateWellMetadata(store, nWells);
    
    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, nWells, level);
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

private void populateExtendedMetadata(MetadataStore store, int nWells, MetadataLevel level) 
        throws FormatException, IOException {
    // populate SPW metadata
    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    parseTemplateFile(store);

    for (int well = 0; well < nWells; well++) {
        // populate Image/Pixels metadata
        store.setImageExperimentRef(MetadataTools.createLSID("Experiment", 0), well);

        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    collectRoiFiles();
    
    if (level != MetadataLevel.NO_OVERLAYS) {
        populateROIMetadata(store);
    }
}

private void collectRoiFiles() {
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
}

private void populateROIMetadata(MetadataStore store) throws FormatException, IOException {
    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;
    
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        int[] position = getPositionFromFile(file);
        int well = position[0];

        if (name.endsWith("detail.txt")) {
            processDetailFile(store, file, well, nextROI++, position);
        } else if (name.endsWith("AllModesOverlay.tif")) {
            processAllModesOverlay(store, file, position, colors, well, nextROI);
        } else if (name.endsWith("overlay.tif")) {
            nextROI += parseMasks(store, well, nextROI, file);
        }
    }
}

private void processDetailFile(MetadataStore store, String file, int well, int nextROI, int[] position) 
        throws IOException {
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

private void processAllModesOverlay(MetadataStore store, String file, int[] position, 
                                   Color[] colors, int well, int nextROI) throws FormatException, IOException {
    // original color for each channel is stored in
    // results/Well<nnnn>_mode<n>_z<nnn>_t<nnn>_AllModesOverlay.tif
    if (colors[position[3]] != null) return;
    
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    } catch (IOException e) {
        // Ignore exception and continue
    }
    
    if (colors[position[3]] == null) return;

    for (int s = 0; s < getSeriesCount(); s++) {
        store.setChannelColor(colors[position[3]], s, position[3]);
    }
    
    if (position[3] == 0) {
        nextROI += parseMasks(store, well, nextROI, file);
    }
}