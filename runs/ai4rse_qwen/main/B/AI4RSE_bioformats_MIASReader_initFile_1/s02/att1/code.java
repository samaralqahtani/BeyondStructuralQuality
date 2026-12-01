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

    analysisFiles = new ArrayList<AnalysisFile>();
    
    // Parse file structure and build list of TIFF files
    FileStructureInfo structureInfo = parseFileStructure(id);
    
    // Process wells and build file lists
    WellProcessingResult wellResult = processWells(structureInfo);
    
    // Populate core metadata
    populateCoreMetadata(wellResult);
    
    // Populate metadata hashtable
    populateMetadataHashtable();
    
    // Populate MetadataStore
    populateMetadataStore(structureInfo, wellResult);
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

private FileStructureInfo parseFileStructure(String id) throws FormatException, IOException {
    FileStructureInfo info = new FileStructureInfo();
    
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = baseFile.getParentFile().getParentFile();

    String plateName = plate.getName();
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
            plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        plateName = plate.getName();
    }

    info.plateNumber = Integer.parseInt(plateName.substring(0, 3));
    info.experiment = plate.getParentFile();
    
    // Process directories
    String[] directories = info.experiment.list(true);
    Arrays.sort(directories);
    for (String dir : directories) {
        Location f = new Location(info.experiment, dir);
        if (dir.equals("Batchresults")) {
            processBatchResults(f, info.plateNumber);
        }
    }
    
    return info;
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

private WellProcessingResult processWells(FileStructureInfo structureInfo) throws FormatException, IOException {
    String[] list = structureInfo.plate.list(true);
    Arrays.sort(list);
    final List<String> wellDirectories = new ArrayList<String>();
    
    for (String dir : list) {
        Location f = new Location(structureInfo.plate, dir);
        if (f.getName().startsWith("Well") || f.getName().length() == 4) {
            processWellDirectory(f, wellDirectories);
        } else if (f.getName().equals("results")) {
            processResultsDirectory(f);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFile = f.getAbsolutePath();
        }
    }

    return buildWellData(wellDirectories);
}

private void processWellDirectory(Location wellDir, List<String> wellDirectories) throws IOException {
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

private void processResultsDirectory(Location resultsDir) throws IOException {
    String[] resultsList = resultsDir.list(true);
    Arrays.sort(resultsList);
    for (String result : resultsList) {
        // exclude proprietary program state files
        if (!result.endsWith(".sav") && !result.endsWith(".dsv") &&
                !result.endsWith(".dat")) {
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

private WellProcessingResult buildWellData(List<String> wellDirectories) throws FormatException, IOException {
    int nWells = wellDirectories.size();
    LOGGER.debug("Found {} wells.", nWells);

    WellProcessingResult result = new WellProcessingResult();
    result.readers = new MinimalTiffReader[nWells][];
    result.tiffs = new String[nWells][];
    result.zCount = new int[nWells];
    result.cCount = new int[nWells];
    result.tCount = new int[nWells];
    result.order = new String[nWells];
    result.wellNumber = new int[nWells];

    String[] wells = wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        processWell(j, wells[j], result);
    }
    
    return result;
}

private void processWell(int index, String wellPath, WellProcessingResult result) throws FormatException, IOException {
    Location well = new Location(wellPath);
    String wellName = well.getName().replaceAll("Well", "");
    result.wellNumber[index] = Integer.parseInt(wellName) - 1;

    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);
    List<String> tmpFiles = getValidTiffFiles(well, tiffFiles);

    if (tmpFiles.size() == 0) {
        // Check for channel directories
        processChannelDirectories(well, tiffFiles, tmpFiles, result, index);
    }

    String[] finalTiffFiles = tmpFiles.toArray(new String[0]);
    if (ArrayUtils.isEmpty(finalTiffFiles)) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    result.tiffs[index] = finalTiffFiles;
    LOGGER.debug("Well {} has {} files.", index, finalTiffFiles.length);
    
    result.readers[index] = new MinimalTiffReader[finalTiffFiles.length];
    for (int k = 0; k < finalTiffFiles.length; k++) {
        result.readers[index][k] = new MinimalTiffReader();
    }
    
    parseFilePattern(index, finalTiffFiles[0], result);
}

private List<String> getValidTiffFiles(Location well, String[] tiffFiles) {
    final List<String> tmpFiles = new ArrayList<String>();
    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }
    return tmpFiles;
}

private void processChannelDirectories(Location well, String[] tiffFiles, List<String> tmpFiles, 
                                     WellProcessingResult result, int wellIndex) throws IOException {
    for (String dir : tiffFiles) {
        Location file = new Location(well, dir);
        if (dir.length() == 1 && file.isDirectory()) {
            result.cCount[wellIndex]++;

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

private void parseFilePattern(int wellIndex, String firstTiffPath, WellProcessingResult result) 
        throws FormatException, IOException {
    Location firstTiff = new Location(firstTiffPath);
    List<String> names = getFileNamesInDirectory(firstTiff);

    FilePattern fp = new FilePattern(FilePattern.findPattern(
            firstTiff.getName(), null, names.toArray(new String[names.size()])));
    String[] blocks = fp.getPrefixes();

    result.order[wellIndex] = "XY";
    int[] count = fp.getCount();

    for (int block = blocks.length - 1; block >= 0; block--) {
        processBlock(block, blocks[block], count[block], result, wellIndex);
    }
}

private List<String> getFileNamesInDirectory(Location file) throws IOException {
    List<String> names = new ArrayList<String>();
    Location parentFile = file.getParentFile();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }
    return names;
}

private void processBlock(int blockIndex, String block, int count, 
                         WellProcessingResult result, int wellIndex) throws FormatException {
    block = block.toLowerCase();
    block = block.substring(block.lastIndexOf("_") + 1);

    if (block.equals("z")) {
        result.zCount[wellIndex] = count;
        result.order[wellIndex] += 'Z';
    } else if (block.equals("t")) {
        result.tCount[wellIndex] = count;
        result.order[wellIndex] += 'T';
    } else if (block.equals("mode")) {
        result.cCount[wellIndex] = count;
        result.order[wellIndex] += 'C';
    } else if (block.equals("im")) {
        tileRows = count;
    } else if (block.equals("")) {
        tileCols = count;
    } else if (block.replaceAll("\\d", "").length() == 0) {
        processNumericBlock(blockIndex, count, result, wellIndex);
    } else {
        throw new FormatException("Unsupported block '" + block);
    }
}

private void processNumericBlock(int blockIndex, int count, 
                                 WellProcessingResult result, int wellIndex) {
    if (blockIndex == 3) {
        tileRows = count;
    } else if (blockIndex == 2) {
        tileCols = count;
    } else if (blockIndex == 0) {
        result.zCount[wellIndex] = count;
        result.order[wellIndex] += 'Z';
    } else if (blockIndex == 1) {
        result.tCount[wellIndex] = count;
        result.order[wellIndex] += 'T';
    }
}

private void populateCoreMetadata(WellProcessingResult wellResult) throws FormatException, IOException {
    LOGGER.info("Populating core metadata");

    int nSeries = wellResult.tiffs.length;
    bpp = new int[nSeries];

    if (wellResult.readers.length == 0) {
        throw new FormatException("No wells were found.");
    }

    // assume that all wells have the same width, height, and pixel type
    wellResult.readers[0][0].setId(wellResult.tiffs[0][0]);
    tileWidth = wellResult.readers[0][0].getSizeX();
    tileHeight = wellResult.readers[0][0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    for (int i = 0; i < nSeries; i++) {
        CoreMetadata ms = new CoreMetadata();
        core.add(ms);

        populateCoreMetadataForSeries(ms, wellResult, i);
        
        if (ms.dimensionOrder.indexOf('Z') == -1) {
            ms.dimensionOrder += 'Z';
        }
        if (ms.dimensionOrder.indexOf('C') == -1) {
            ms.dimensionOrder += 'C';
        }
        if (ms.dimensionOrder.indexOf('T') == -1) {
            ms.dimensionOrder += 'T';
        }

        ms.imageCount = ms.sizeZ * ms.sizeT * wellResult.cCount[i];
        if (ms.imageCount == 0) {
            ms.imageCount = 1;
        }
        bpp[i] = FormatTools.getBytesPerPixel(ms.pixelType);
    }
}

private void populateCoreMetadataForSeries(CoreMetadata ms, WellProcessingResult wellResult, int seriesIndex) 
        throws FormatException, IOException {
    ms.sizeZ = wellResult.zCount[seriesIndex];
    ms.sizeC = wellResult.cCount[seriesIndex];
    ms.sizeT = wellResult.tCount[seriesIndex];

    if (ms.sizeZ == 0) ms.sizeZ = 1;
    if (ms.sizeC == 0) ms.sizeC = 1;
    if (ms.sizeT == 0) ms.sizeT = 1;

    ms.sizeX = tileWidth * tileCols;
    ms.sizeY = tileHeight * tileRows;
    ms.pixelType = wellResult.readers[0][0].getPixelType();
    ms.sizeC *= wellResult.readers[0][0].getSizeC();
    ms.rgb = wellResult.readers[0][0].isRGB();
    ms.littleEndian = wellResult.readers[0][0].isLittleEndian();
    ms.interleaved = wellResult.readers[0][0].isInterleaved();
    ms.indexed = wellResult.readers[0][0].isIndexed();
    ms.falseColor = wellResult.readers[0][0].isFalseColor();
    ms.dimensionOrder = wellResult.order[seriesIndex];
}

private void populateMetadataHashtable() throws IOException {
    LOGGER.info("Populating metadata hashtable");

    if (resultFile != null &&
            getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMetadataFromResultFile();
    }
}

private void populateMetadataFromResultFile() throws IOException {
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

private void populateMetadataStore(FileStructureInfo structureInfo, WellProcessingResult wellResult) 
        throws FormatException, IOException {
    LOGGER.info("Populating MetadataStore");

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    int nWells = wellResult.tiffs.length;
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

    populatePlateMetadata(store, wellResult, nWells);
    
    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, structureInfo, wellResult);
    }
}

private void determinePlateDimensions(int nWells) {
    // HACK: if we don't have the analysis file, we don't how many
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

private void populatePlateMetadata(MetadataStore store, WellProcessingResult wellResult, int nWells) {
    for (int well = 0; well < nWells; well++) {
        int wellIndex = wellResult.wellNumber[well];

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

private void populateExtendedMetadata(MetadataStore store, FileStructureInfo structureInfo, 
                                    WellProcessingResult wellResult) throws FormatException, IOException {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    store.setExperimentDescription(structureInfo.experiment.getName(), 0);

    // populate SPW metadata
    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    parseTemplateFile(store);

    String plateName = structureInfo.plateName.substring(structureInfo.plateName.indexOf('-') + 1);
    store.setPlateName(plateName, 0);
    store.setPlateExternalIdentifier(plateName, 0);

    int nWells = wellResult.tiffs.length;
    for (int well = 0; well < nWells; well++) {
        // populate Image/Pixels metadata
        store.setImageExperimentRef(experimentID, well);

        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    populateROIMetadata(store, wellResult);
}

private void populateROIMetadata(MetadataStore store, WellProcessingResult wellResult) throws FormatException, IOException {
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
        // populate image-level ROIs
        Color[] colors = new Color[getSizeC()];
        int nextROI = 0;
        
        for (AnalysisFile af : analysisFiles) {
            nextROI = processAnalysisFileForROI(af, store, colors, wellResult, nextROI);
        }
    }
}

private int processAnalysisFileForROI(AnalysisFile af, MetadataStore store, Color[] colors, 
                                    WellProcessingResult wellResult, int nextROI) throws FormatException, IOException {
    String file = af.filename;
    String name = new Location(file).getName();
    if (!name.startsWith("Well")) return nextROI;

    int[] position = getPositionFromFile(file);
    int well = position[0];

    if (name.endsWith("detail.txt")) {
        return processDetailFile(file, well, nextROI, position, store);
    } else if (name.endsWith("AllModesOverlay.tif")) {
        return processAllModesOverlay(file, position, colors, store, well, nextROI);
    } else if (name.endsWith("overlay.tif")) {
        return parseMasks(store, well, nextROI, file);
    }
    
    return nextROI;
}

private int processDetailFile(String file, int well, int nextROI, int[] position, MetadataStore store) 
        throws IOException {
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

private int processAllModesOverlay(String file, int[] position, Color[] colors, 
                                  MetadataStore store, int well, int nextROI) throws FormatException, IOException {
    // original color for each channel is stored in
    // results/Well<nnnn>_mode<n>_z<nnn>_t<nnn>_AllModesOverlay.tif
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

// Helper classes to reduce method complexity
private static class FileStructureInfo {
    Location experiment;
    Location plate;
    String plateName;
    int plateNumber;
}

private static class WellProcessingResult {
    MinimalTiffReader[][] readers;
    String[][] tiffs;
    int[] zCount;
    int[] cCount;
    int[] tCount;
    String[] order;
    int[] wellNumber;
}