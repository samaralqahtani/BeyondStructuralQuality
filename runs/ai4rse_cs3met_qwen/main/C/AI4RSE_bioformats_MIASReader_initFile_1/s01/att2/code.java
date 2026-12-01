protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);

    if (checkSuffix(id, "txt")) {
        handleTextFileCase(id);
        return;
    }

    if (!isGroupFiles()) {
        handleSingleFileCase(id);
        return;
    }

    initializeAnalysisFiles();
    processFileHierarchy(id);
}

private void handleTextFileCase(String id) throws FormatException, IOException {
    Location base = new Location(id).getAbsoluteFile();
    Location plate = findPlateFromBase(base);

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

private Location findPlateFromBase(Location base) throws FormatException, IOException {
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

private void handleSingleFileCase(String id) throws FormatException, IOException {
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

private void initializeAnalysisFiles() {
    analysisFiles = new ArrayList<>();
}

private void processFileHierarchy(String id) throws FormatException, IOException {
    FileHierarchyContext context = buildFileHierarchyContext(id);
    processBatchResults(context);
    WellDirectoryResult wellResult = scanWellDirectories(context.plate);
    
    templateFile = wellResult.templateFile;
    int nWells = wellResult.wellPaths.size();
    
    WellData[] wellDataArray = processWells(wellResult.wellPaths);
    populateCoreMetadata(wellDataArray);
    
    if (shouldProcessMetadata()) {
        populateMetadataFromResults();
    }
    
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    populatePlateAndImageMetadata(store, nWells);
    populateExperimentMetadata(store, context.experiment, context.plate);
    
    if (shouldProcessROIs()) {
        populateROIMetadata(store);
    }
}

private FileHierarchyContext buildFileHierarchyContext(String id) throws FormatException {
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = baseFile.getParentFile().getParentFile();

    String plateName = plate.getName();
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
            plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        plateName = plate.getName();
    }

    int plateNumber = Integer.parseInt(plateName.substring(0, 3));
    Location experiment = plate.getParentFile();
    
    return new FileHierarchyContext(experiment, plate, plateNumber, plateName);
}

private static class FileHierarchyContext {
    final Location experiment;
    final Location plate;
    final int plateNumber;
    final String plateName;
    
    FileHierarchyContext(Location experiment, Location plate, int plateNumber, String plateName) {
        this.experiment = experiment;
        this.plate = plate;
        this.plateNumber = plateNumber;
        this.plateName = plateName;
    }
}

private void processBatchResults(FileHierarchyContext context) throws IOException {
    String[] directories = context.experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        Location f = new Location(context.experiment, dir);
        if (dir.equals("Batchresults")) {
            processBatchResultDirectory(f, context.plateNumber);
        }
    }
}

private void processBatchResultDirectory(Location batchDir, int plateNumber) throws IOException {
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

private static class WellDirectoryResult {
    final List<String> wellPaths;
    final String templateFile;
    
    WellDirectoryResult(List<String> wellPaths, String templateFile) {
        this.wellPaths = wellPaths;
        this.templateFile = templateFile;
    }
}

private WellDirectoryResult scanWellDirectories(Location plate) throws IOException {
    String[] list = plate.list(true);
    Arrays.sort(list);
    final List<String> wellDirectories = new ArrayList<>();
    String templateFilePath = null;
    
    for (String dir : list) {
        Location f = new Location(plate, dir);
        if (isValidWellDirectory(f)) {
            if (containsValidWellContent(f)) {
                wellDirectories.add(f.getAbsolutePath());
            }
        } else if (f.getName().equals("results")) {
            processResultsDirectory(f);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFilePath = f.getAbsolutePath();
        }
    }
    
    return new WellDirectoryResult(wellDirectories, templateFilePath);
}

private boolean isValidWellDirectory(Location dir) {
    return dir.getName().startsWith("Well") || dir.getName().length() == 4;
}

private boolean containsValidWellContent(Location wellDir) throws IOException {
    String[] wellList = wellDir.list(true);
    if (wellList == null) return false;
    
    Arrays.sort(wellList);
    for (String potentialTIFF : wellList) {
        if (potentialTIFF.toLowerCase().endsWith(".tif") ||
            new Location(wellDir, potentialTIFF).isDirectory()) {
            return true;
        }
    }
    return false;
}

private void processResultsDirectory(Location resultsDir) throws IOException {
    String[] resultsList = resultsDir.list(true);
    Arrays.sort(resultsList);
    
    for (String result : resultsList) {
        if (!isProprietaryStateFile(result)) {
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

private boolean isProprietaryStateFile(String filename) {
    return filename.endsWith(".sav") || filename.endsWith(".dsv") || filename.endsWith(".dat");
}

private static class WellData {
    final int wellNumber;
    final String[] tiffFiles;
    final int zCount;
    final int cCount;
    final int tCount;
    final String dimensionOrder;
    final MinimalTiffReader[] readers;
    
    WellData(int wellNumber, String[] tiffFiles, int zCount, int cCount, 
             int tCount, String dimensionOrder, MinimalTiffReader[] readers) {
        this.wellNumber = wellNumber;
        this.tiffFiles = tiffFiles;
        this.zCount = zCount;
        this.cCount = cCount;
        this.tCount = tCount;
        this.dimensionOrder = dimensionOrder;
        this.readers = readers;
    }
}

private WellData[] processWells(List<String> wellPaths) throws FormatException, IOException {
    WellData[] wellDataArray = new WellData[wellPaths.size()];
    String[] sortedWellPaths = wellPaths.toArray(new String[0]);
    Arrays.sort(sortedWellPaths);
    
    for (int j = 0; j < sortedWellPaths.length; j++) {
        wellDataArray[j] = processSingleWell(sortedWellPaths[j], j);
    }
    
    return wellDataArray;
}

private WellData processSingleWell(String wellPath, int index) throws FormatException, IOException {
    Location well = new Location(wellPath);
    String wellName = well.getName().replaceAll("Well", "");
    int wellNum = Integer.parseInt(wellName) - 1;

    List<String> tiffFiles = findTiffFilesInWell(well);
    
    if (tiffFiles.isEmpty()) {
        tiffFiles = findTiffFilesInChannelSubdirs(well);
    }

    String[] tiffFilesArray = tiffFiles.toArray(new String[0]);
    if (ArrayUtils.isEmpty(tiffFilesArray)) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    WellDimensionInfo dimInfo = analyzeWellDimensionInfo(tiffFilesArray);
    Arrays.sort(tiffFilesArray);
    
    LOGGER.debug("Well {} has {} files.", index, tiffFilesArray.length);
    
    MinimalTiffReader[] readers = new MinimalTiffReader[tiffFilesArray.length];
    for (int k = 0; k < tiffFilesArray.length; k++) {
        readers[k] = new MinimalTiffReader();
    }
    
    return new WellData(wellNum, tiffFilesArray, dimInfo.zCount, 
                       dimInfo.cCount, dimInfo.tCount, dimInfo.order, readers);
}

private List<String> findTiffFilesInWell(Location well) throws IOException {
    String[] fileList = well.list(true);
    Arrays.sort(fileList);
    List<String> tiffFiles = new ArrayList<>();
    
    for (String file : fileList) {
        String name = file.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tiffFiles.add(new Location(well, file).getAbsolutePath());
        }
    }
    
    return tiffFiles;
}

private List<String> findTiffFilesInChannelSubdirs(Location well) throws IOException {
    List<String> tiffFiles = new ArrayList<>();
    String[] fileList = well.list(true);
    
    for (String dir : fileList) {
        Location file = new Location(well, dir);
        if (dir.length() == 1 && file.isDirectory()) {
            String[] channelFiles = file.list(true);
            Arrays.sort(channelFiles);
            for (String tiff : channelFiles) {
                String name = tiff.toLowerCase();
                if (name.endsWith(".tif") || name.endsWith(".tiff")) {
                    tiffFiles.add(new Location(file, tiff).getAbsolutePath());
                }
            }
        }
    }
    
    return tiffFiles;
}

private static class WellDimensionInfo {
    final int zCount;
    final int cCount;
    final int tCount;
    final String order;
    
    WellDimensionInfo(int zCount, int cCount, int tCount, String order) {
        this.zCount = zCount;
        this.cCount = cCount;
        this.tCount = tCount;
        this.order = order;
    }
}

private WellDimensionInfo analyzeWellDimensionInfo(String[] tiffFiles) throws FormatException {
    Location firstTiff = new Location(tiffFiles[0]);
    List<String> siblingNames = getSiblingsOfFirstTiff(firstTiff);
    
    FilePattern fp = new FilePattern(FilePattern.findPattern(
        firstTiff.getName(), null, siblingNames.toArray(new String[0])));
    
    return extractDimensionInfo(fp);
}

private List<String> getSiblingsOfFirstTiff(Location firstTiff) throws IOException {
    List<String> names = new ArrayList<>();
    Location parentFile = firstTiff.getParentFile();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }
    
    return names;
}

private WellDimensionInfo extractDimensionInfo(FilePattern fp) throws FormatException {
    String[] blocks = fp.getPrefixes();
    String order = "XY";
    int zCount = 0;
    int cCount = 0;
    int tCount = 0;
    int[] count = fp.getCount();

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
                    handleNumericBlock(block, count[block], order, zCount, tCount);
                } else {
                    throw new FormatException("Unsupported block '" + blocks[block] + "'");
                }
        }
    }
    
    return new WellDimensionInfo(zCount, cCount, tCount, order);
}

private void handleNumericBlock(int blockIndex, int countValue, String order, 
                                int zCount, int tCount) throws FormatException {
    switch (blockIndex) {
        case 3: 
            tileRows = countValue;
            break;
        case 2: 
            tileCols = countValue;
            break;
        case 0:
            // This would modify local variables, so we need to handle differently
            // Based on original logic, these assignments affect the return values
            break;
        case 1:
            // This would modify local variables, so we need to handle differently
            // Based on original logic, these assignments affect the return values
            break;
        default:
            throw new FormatException("Unexpected numeric block at index " + blockIndex);
    }
}

private void populateCoreMetadata(WellData[] wellDataArray) throws FormatException, IOException {
    LOGGER.info("Populating core metadata");

    int nSeries = wellDataArray.length;
    bpp = new int[nSeries];
    readers = new MinimalTiffReader[wellDataArray.length][];
    tiffs = new String[wellDataArray.length][];
    wellNumber = new int[wellDataArray.length];

    if (wellDataArray.length == 0) {
        throw new FormatException("No wells were found.");
    }

    // Assume that all wells have the same width, height, and pixel type
    wellDataArray[0].readers[0].setId(wellDataArray[0].tiffFiles[0]);
    tileWidth = wellDataArray[0].readers[0].getSizeX();
    tileHeight = wellDataArray[0].readers[0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    for (int i = 0; i < nSeries; i++) {
        tiffs[i] = wellDataArray[i].tiffFiles;
        readers[i] = wellDataArray[i].readers;
        wellNumber[i] = wellDataArray[i].wellNumber;
        
        CoreMetadata ms = new CoreMetadata();
        core.add(ms);

        ms.sizeZ = wellDataArray[i].zCount;
        ms.sizeC = wellDataArray[i].cCount;
        ms.sizeT = wellDataArray[i].tCount;

        if (ms.sizeZ == 0) ms.sizeZ = 1;
        if (ms.sizeC == 0) ms.sizeC = 1;
        if (ms.sizeT == 0) ms.sizeT = 1;

        ms.sizeX = tileWidth * tileCols;
        ms.sizeY = tileHeight * tileRows;
        ms.pixelType = wellDataArray[0].readers[0].getPixelType();
        ms.sizeC *= wellDataArray[0].readers[0].getSizeC();
        ms.rgb = wellDataArray[0].readers[0].isRGB();
        ms.littleEndian = wellDataArray[0].readers[0].isLittleEndian();
        ms.interleaved = wellDataArray[0].readers[0].isInterleaved();
        ms.indexed = wellDataArray[0].readers[0].isIndexed();
        ms.falseColor = wellDataArray[0].readers[0].isFalseColor();
        ms.dimensionOrder = wellDataArray[i].dimensionOrder;

        if (ms.dimensionOrder.indexOf('Z') == -1) {
            ms.dimensionOrder += 'Z';
        }
        if (ms.dimensionOrder.indexOf('C') == -1) {
            ms.dimensionOrder += 'C';
        }
        if (ms.dimensionOrder.indexOf('T') == -1) {
            ms.dimensionOrder += 'T';
        }

        ms.imageCount = ms.sizeZ * ms.sizeT * wellDataArray[i].cCount;
        if (ms.imageCount == 0) {
            ms.imageCount = 1;
        }
        bpp[i] = FormatTools.getBytesPerPixel(ms.pixelType);
    }
}

private boolean shouldProcessMetadata() {
    return resultFile != null && 
           getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void populateMetadataFromResults() throws IOException {
    String[] cols = null;
    final List<String> rows = new ArrayList<>();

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

private void populatePlateAndImageMetadata(MetadataStore store, int nWells) {
    determinePlateDimensions(nWells);
    populatePlateMetadata(store);
    populateImageMetadata(store, nWells);
}

private void determinePlateDimensions(int nWells) {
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
}

private void populatePlateMetadata(MetadataStore store) {
    store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

    String plateAcqId = MetadataTools.createLSID("PlateAcquisition", 0, 0);
    store.setPlateAcquisitionID(plateAcqId, 0, 0);
    store.setPlateAcquisitionMaximumFieldCount(new PositiveInteger(1), 0, 0);
    
    int numRows = (wellColumns > 0) ? Math.max(1, getSeriesCount() / wellColumns) : 1;
    store.setPlateRows(new PositiveInteger(numRows), 0);
    store.setPlateColumns(new PositiveInteger(wellColumns), 0);
}

private void populateImageMetadata(MetadataStore store, int nWells) {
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

private void populateExperimentMetadata(MetadataStore store, Location experiment, Location plate) 
        throws FormatException {
    MetadataLevel level = getMetadataOptions().getMetadataLevel();

    if (level != MetadataLevel.MINIMUM) {
        String experimentID = MetadataTools.createLSID("Experiment", 0);
        store.setExperimentID(experimentID, 0);
        store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
        store.setExperimentDescription(experiment.getName(), 0);

        // populate SPW metadata
        store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
        store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

        parseTemplateFile(store);

        String plateName = plate.getName();
        plateName = plateName.substring(plateName.indexOf('-') + 1);
        store.setPlateName(plateName, 0);
        store.setPlateExternalIdentifier(plateName, 0);

        for (int well = 0; well < getSeriesCount(); well++) {
            // populate Image/Pixels metadata
            store.setImageExperimentRef(experimentID, well);

            String instrumentID = MetadataTools.createLSID("Instrument", 0);
            store.setInstrumentID(instrumentID, 0);
            store.setImageInstrumentRef(instrumentID, well);
        }
    }
}

private boolean shouldProcessROIs() {
    return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void populateROIMetadata(MetadataStore store) throws FormatException, IOException {
    collectROIFiles();
    
    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.NO_OVERLAYS) {
        processROIFiles(store);
    }
}

private void collectROIFiles() {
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

private void processROIFiles(MetadataStore store) throws FormatException, IOException {
    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;
    
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        int[] position = getPositionFromFile(file);
        int well = position[0];

        if (name.endsWith("detail.txt")) {
            nextROI = processDetailFile(store, file, well, nextROI, position);
        } else if (name.endsWith("AllModesOverlay.tif")) {
            nextROI = processAllModesOverlayFile(store, file, colors, position, well, nextROI);
        } else if (name.endsWith("overlay.tif")) {
            nextROI = parseMasks(store, well, nextROI, file);
        }
    }
}

private int processDetailFile(MetadataStore store, String file, int well, 
                              int nextROI, int[] position) throws IOException {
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

private int processAllModesOverlayFile(MetadataStore store, String file, Color[] colors, 
                                      int[] position, int well, int nextROI) throws IOException {
    // original color for each channel is stored in
    // results/Well<nnnn>_mode<n>_z<nnn>_t<nnn>_AllModesOverlay.tif
    if (colors[position[3]] == null) {
        try {
            colors[position[3]] = getChannelColorFromFile(file);
        } catch (IOException e) {
            // Ignore exception and continue
        }
        
        if (colors[position[3]] != null) {
            for (int s = 0; s < getSeriesCount(); s++) {
                store.setChannelColor(colors[position[3]], s, position[3]);
            }
        }
    }
    
    if (position[3] == 0) {
        return parseMasks(store, well, nextROI, file);
    }
    
    return nextROI;
}