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

    // Initialize analysis files list
    analysisFiles = new ArrayList<>();

    // Process main initialization logic
    processMainInitialization(id);
}

private void handleTxtFileInitialization(String id) throws FormatException, IOException {
    Location base = new Location(id).getAbsoluteFile();
    Location plate = getPlateLocation(base);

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

private Location getPlateLocation(Location base) throws IOException {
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

private void processMainInitialization(String id) throws FormatException, IOException {
    Location baseFile = new Location(id).getAbsoluteFile();
    LocationInfo locationInfo = extractLocationInfo(baseFile);
    
    findAnalysisFiles(locationInfo.experiment, locationInfo.plateNumber);
    
    List<String> wellDirectories = findWellDirectories(locationInfo.plate);
    
    int nWells = wellDirectories.size();
    initializeReadersAndTiffs(nWells, wellDirectories);
    
    populateCoreMetadata(nWells);
    
    populateMetadataHashtable();
    
    populateMetadataStore(nWells, locationInfo);
}

private static class LocationInfo {
    final Location plate;
    final int plateNumber;
    final Location experiment;
    
    LocationInfo(Location plate, int plateNumber, Location experiment) {
        this.plate = plate;
        this.plateNumber = plateNumber;
        this.experiment = experiment;
    }
}

private LocationInfo extractLocationInfo(Location baseFile) throws IOException {
    Location plate = baseFile.getParentFile().getParentFile();
    String plateName = plate.getName();
    
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
        plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        plateName = plate.getName();
    }
    
    int plateNumber = Integer.parseInt(plateName.substring(0, 3));
    Location experiment = plate.getParentFile();
    
    return new LocationInfo(plate, plateNumber, experiment);
}

private void findAnalysisFiles(Location experiment, int plateNumber) throws IOException {
    String[] directories = experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        Location f = new Location(experiment, dir);
        if (dir.equals("Batchresults")) {
            processBatchResults(f, plateNumber);
        }
    }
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

private List<String> findWellDirectories(Location plate) throws IOException {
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
            processResultsDirectory(f);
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

private void processResultsDirectory(Location resultsDir) throws IOException {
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

private void initializeReadersAndTiffs(int nWells, List<String> wellDirectories) 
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

        processFilePattern(tiffFiles, j, zCount, cCount, tCount, order);
    }
}

private String[] processWellTiffFiles(Location well) throws IOException {
    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);
    final List<String> tmpFiles = new ArrayList<>();
    
    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }

    if (tmpFiles.size() == 0) {
        LOGGER.debug("No TIFFs in well directory {}", well.getAbsolutePath());
        // Check for channel directories
        tiffFiles = well.list(true);
        Arrays.sort(tiffFiles);
        
        for (String dir : tiffFiles) {
            Location file = new Location(well, dir);
            if (dir.length() == 1 && file.isDirectory()) {
                String[] channelTiffs = file.list(true);
                Arrays.sort(channelTiffs);
                
                for (String tiff : channelTiffs) {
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

private void processFilePattern(String[] tiffFiles, int wellIndex, 
                               int[] zCount, int[] cCount, int[] tCount, String[] order) 
        throws FormatException, IOException {
    Location firstTiff = new Location(tiffFiles[0]);
    List<String> names = getFileNames(firstTiff.getParentFile());

    FilePattern fp = new FilePattern(FilePattern.findPattern(
        firstTiff.getName(), null, names.toArray(new String[names.size()])));
    String[] blocks = fp.getPrefixes();

    order[wellIndex] = "XY";
    int[] count = fp.getCount();

    for (int block = blocks.length - 1; block >= 0; block--) {
        processBlock(blocks[block], count[block], block, wellIndex, zCount, cCount, tCount, order);
    }

    Arrays.sort(tiffFiles);
    tiffs[wellIndex] = tiffFiles;
    LOGGER.debug("Well {} has {} files.", wellIndex, tiffFiles.length);
    
    readers[wellIndex] = new MinimalTiffReader[tiffFiles.length];
    for (int k = 0; k < tiffFiles.length; k++) {
        readers[wellIndex][k] = new MinimalTiffReader();
    }
}

private List<String> getFileNames(Location parentFile) throws IOException {
    List<String> names = new ArrayList<>();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }
    return names;
}

private void processBlock(String block, int count, int blockIndex, int wellIndex,
                         int[] zCount, int[] cCount, int[] tCount, String[] order) 
        throws FormatException {
    block = block.toLowerCase();
    block = block.substring(block.lastIndexOf("_") + 1);

    switch (block) {
        case "z":
            zCount[wellIndex] = count;
            order[wellIndex] += 'Z';
            break;
        case "t":
            tCount[wellIndex] = count;
            order[wellIndex] += 'T';
            break;
        case "mode":
            cCount[wellIndex] = count;
            order[wellIndex] += 'C';
            break;
        case "im":
            tileRows = count;
            break;
        case "":
            tileCols = count;
            break;
        default:
            if (block.replaceAll("\\d", "").length() == 0) {
                processNumericBlock(block, count, blockIndex, wellIndex, zCount, tCount, order);
            } else {
                throw new FormatException("Unsupported block '" + block);
            }
            break;
    }
}

private void processNumericBlock(String block, int count, int blockIndex, int wellIndex,
                                int[] zCount, int[] tCount, String[] order) {
    if (blockIndex == 3) {
        tileRows = count;
    } else if (blockIndex == 2) {
        tileCols = count;
    } else if (blockIndex == 0) {
        zCount[wellIndex] = count;
        order[wellIndex] += 'Z';
    } else if (blockIndex == 1) {
        tCount[wellIndex] = count;
        order[wellIndex] += 'T';
    }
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
    
    // First pass: collect dimension information
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];
    
    // Extract dimension counts from file patterns
    for (int j = 0; j < nWells; j++) {
        Location well = new Location(tiffs[j][0]).getParentFile();
        String[] tiffFiles = well.list(true);
        Arrays.sort(tiffFiles);
        
        List<String> names = new ArrayList<>();
        for (String f : tiffFiles) {
            names.add(new Location(well, f).getName());
        }
        
        FilePattern fp = new FilePattern(FilePattern.findPattern(
            new Location(tiffs[j][0]).getName(), null, names.toArray(new String[names.size()])));
        String[] blocks = fp.getPrefixes();
        int[] count = fp.getCount();
        
        order[j] = "XY";
        zCount[j] = 1;
        cCount[j] = 1;
        tCount[j] = 1;
        
        for (int block = blocks.length - 1; block >= 0; block--) {
            String blockName = blocks[block].toLowerCase();
            blockName = blockName.substring(blockName.lastIndexOf("_") + 1);
            
            if (blockName.equals("z")) {
                zCount[j] = count[block];
                order[j] += 'Z';
            } else if (blockName.equals("t")) {
                tCount[j] = count[block];
                order[j] += 'T';
            } else if (blockName.equals("mode")) {
                cCount[j] = count[block];
                order[j] += 'C';
            }
        }
    }
    
    // Second pass: populate core metadata
    for (int i = 0; i < nSeries; i++) {
        CoreMetadata ms = new CoreMetadata();
        core.add(ms);

        ms.sizeZ = zCount[i];
        ms.sizeC = cCount[i];
        ms.sizeT = tCount[i];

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
        ms.dimensionOrder = order[i];

        if (ms.dimensionOrder.indexOf('Z') == -1) {
            ms.dimensionOrder += 'Z';
        }
        if (ms.dimensionOrder.indexOf('C') == -1) {
            ms.dimensionOrder += 'C';
        }
        if (ms.dimensionOrder.indexOf('T') == -1) {
            ms.dimensionOrder += 'T';
        }

        ms.imageCount = ms.sizeZ * ms.sizeT * cCount[i];
        if (ms.imageCount == 0) {
            ms.imageCount = 1;
        }
        bpp[i] = FormatTools.getBytesPerPixel(ms.pixelType);
    }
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

    processDataRowMetadata(rows, cols);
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

private void processDataRowMetadata(List<String> rows, String[] cols) {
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

private void populateMetadataStore(int nWells, LocationInfo locationInfo) throws FormatException {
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
        populateExtendedMetadata(store, locationInfo, nWells, level);
    }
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

private void populateWells(MetadataStore store, int nWells) throws FormatException {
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
                                     int nWells, MetadataLevel level) throws FormatException {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    store.setExperimentDescription(locationInfo.experiment.getName(), 0);

    // populate SPW metadata
    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    parseTemplateFile(store);

    String plateName = locationInfo.plate.getName();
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

    if (level != MetadataLevel.NO_OVERLAYS) {
        populateROIMetadata(store, level);
    }
}

private void populateROIMetadata(MetadataStore store, MetadataLevel level) throws FormatException {
    roiFiles = new ArrayList<>();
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
        // populate image-level ROIs
        Color[] colors = new Color[getSizeC()];
        int nextROI = 0;
        
        for (AnalysisFile af : analysisFiles) {
            processAnalysisFileForROI(af, colors, nextROI, store);
        }
    }
}

private void processAnalysisFileForROI(AnalysisFile af, Color[] colors, int nextROI, 
                                      MetadataStore store) throws FormatException {
    String file = af.filename;
    String name = new Location(file).getName();
    if (!name.startsWith("Well")) return;

    int[] position = getPositionFromFile(file);
    int well = position[0];

    try {
        if (name.endsWith("detail.txt")) {
            processDetailFile(file, well, nextROI, position, store);
        } else if (name.endsWith("AllModesOverlay.tif")) {
            processAllModesOverlay(file, colors, position, well, store);
        } else if (name.endsWith("overlay.tif")) {
            parseMasks(store, well, nextROI, file);
        }
    } catch (IOException e) {
        LOGGER.warn("Could not process ROI file: " + file, e);
    }
}

private void processDetailFile(String file, int well, int nextROI, int[] position, 
                              MetadataStore store) throws IOException {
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

private void processAllModesOverlay(String file, Color[] colors, int[] position, 
                                   int well, MetadataStore store) throws FormatException, IOException {
    // original color for each channel is stored in
    // results/Well<nnnn>_mode<n>_z<nnn>_t<nnn>_AllModesOverlay.tif
    if (colors[position[3]] != null) return;
    
    colors[position[3]] = getChannelColorFromFile(file);
    if (colors[position[3]] == null) return;

    for (int s = 0; s < getSeriesCount(); s++) {
        store.setChannelColor(colors[position[3]], s, position[3]);
    }
    
    if (position[3] == 0) {
        parseMasks(store, well, 0, file);
    }
}