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

    // Process experiment directory structure
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = getPlateLocation(baseFile);
    int plateNumber = getPlateNumber(plate);

    Location experiment = plate.getParentFile();
    
    // Find analysis result files
    findAnalysisFiles(experiment, plateNumber);
    
    // Process well directories
    List<String> wellDirectories = findWellDirectories(plate);
    int nWells = wellDirectories.size();

    // Initialize arrays for well data
    initializeWellArrays(nWells);

    // Process each well
    processWells(wellDirectories, nWells);

    // Populate core metadata
    populateCoreMetadata(nWells);

    // Handle metadata population
    populateMetadata(resultFile, experiment, plate);

    // Populate MetadataStore
    populateMetadataStore(nWells, experiment, plate);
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

private Location findPlateLocation(Location base) throws IOException {
    Location plate;
    if (base.getParentFile().getName().equals("Batchresults")) {
        Location experiment = base.getParentFile().getParentFile();
        String[] plates = experiment.list(true);
        Arrays.sort(plates);
        plate = new Location(experiment, plates[0]);
    } else {
        plate = base.getParentFile();
        if (plate.getName().equals("results")) plate = plate.getParentFile();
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

private Location getPlateLocation(Location baseFile) {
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

private void findAnalysisFiles(Location experiment, int plateNumber) throws IOException {
    String[] directories = experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        if (dir.equals("Batchresults")) {
            Location f = new Location(experiment, dir);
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

private List<String> findWellDirectories(Location plate) throws IOException {
    List<String> wellDirectories = new ArrayList<>();
    String[] list = plate.list(true);
    Arrays.sort(list);
    
    for (String dir : list) {
        Location f = new Location(plate, dir);
        if (f.getName().startsWith("Well") || f.getName().length() == 4) {
            // directory name is valid, but we need to make sure that the
            // directory contains a TIFF or a subdirectory
            String[] wellList = f.list(true);
            if (wellList != null) {
                Arrays.sort(wellList);
                boolean validWell = false;
                for (String potentialTIFF : wellList) {
                    if (potentialTIFF.toLowerCase().endsWith(".tif") ||
                        new Location(f, potentialTIFF).isDirectory()) {
                        validWell = true;
                        break;
                    }
                }
                if (validWell) wellDirectories.add(f.getAbsolutePath());
            }
        } else if (f.getName().equals("results")) {
            processResultsDirectory(f, wellDirectories);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFile = f.getAbsolutePath();
        }
    }
    
    return wellDirectories;
}

private void processResultsDirectory(Location resultsDir, List<String> wellDirectories) throws IOException {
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

private void initializeWellArrays(int nWells) {
    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    wellNumber = new int[nWells];
}

private void processWells(List<String> wellDirectories, int nWells) throws FormatException, IOException {
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];

    String[] wells = wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        Location well = new Location(wells[j]);
        String wellName = well.getName().replaceAll("Well", "");
        wellNumber[j] = Integer.parseInt(wellName) - 1;

        List<String> tmpFiles = findTiffFilesInWell(well);
        
        if (tmpFiles.size() == 0) {
            // Check for channel directories
            tmpFiles = findTiffFilesInChannelDirs(well, cCount, j);
        }

        String[] tiffFiles = tmpFiles.toArray(new String[0]);
        if (ArrayUtils.isEmpty(tiffFiles)) {
            throw new FormatException("Empty dataset - No tiff files were found.");
        }

        processFilePattern(tiffFiles, zCount, cCount, tCount, order, j);
        
        Arrays.sort(tiffFiles);
        tiffs[j] = tiffFiles;
        LOGGER.debug("Well {} has {} files.", j, tiffFiles.length);
        readers[j] = new MinimalTiffReader[tiffFiles.length];
        for (int k = 0; k < tiffFiles.length; k++) {
            readers[j][k] = new MinimalTiffReader();
        }
    }
}

private List<String> findTiffFilesInWell(Location well) throws IOException {
    String[] tiffFiles = well.list(true);
    Arrays.sort(tiffFiles);
    final List<String> tmpFiles = new ArrayList<>();
    
    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }
    
    return tmpFiles;
}

private List<String> findTiffFilesInChannelDirs(Location well, int[] cCount, int wellIndex) throws IOException {
    List<String> tmpFiles = new ArrayList<>();
    String[] dirs = well.list(true);
    
    for (String dir : dirs) {
        Location file = new Location(well, dir);
        if (dir.length() == 1 && file.isDirectory()) {
            cCount[wellIndex]++;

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

private void processFilePattern(String[] tiffFiles, int[] zCount, int[] cCount, int[] tCount, String[] order, int wellIndex) throws FormatException {
    Location firstTiff = new Location(tiffFiles[0]);

    List<String> names = new ArrayList<>();
    Location parentFile = firstTiff.getParentFile();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }

    FilePattern fp = new FilePattern(FilePattern.findPattern(
        firstTiff.getName(), null, names.toArray(new String[names.size()])));
    String[] blocks = fp.getPrefixes();

    order[wellIndex] = "XY";

    int[] count = fp.getCount();

    for (int block = blocks.length - 1; block >= 0; block--) {
        blocks[block] = blocks[block].toLowerCase();
        blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

        if (blocks[block].equals("z")) {
            zCount[wellIndex] = count[block];
            order[wellIndex] += 'Z';
        } else if (blocks[block].equals("t")) {
            tCount[wellIndex] = count[block];
            order[wellIndex] += 'T';
        } else if (blocks[block].equals("mode")) {
            cCount[wellIndex] = count[block];
            order[wellIndex] += 'C';
        } else if (blocks[block].equals("im")) {
            tileRows = count[block];
        } else if (blocks[block].equals("")) {
            tileCols = count[block];
        } else if (blocks[block].replaceAll("\\d", "").length() == 0) {
            if (block == 3) tileRows = count[block];
            else if (block == 2) tileCols = count[block];
            else if (block == 0) {
                zCount[wellIndex] = count[block];
                order[wellIndex] += 'Z';
            } else if (block == 1) {
                tCount[wellIndex] = count[block];
                order[wellIndex] += 'T';
            }
        } else {
            throw new FormatException("Unsupported block '" + blocks[block]);
        }
    }
}

private void populateCoreMetadata(int nWells) throws FormatException, IOException {
    int nSeries = tiffs.length;
    bpp = new int[nSeries];

    if (readers.length == 0) {
        throw new FormatException("No wells were found.");
    }

    // assume that all wells have the same width, height, and pixel type
    readers[0][0].setId(tiffs[0][0]);
    tileWidth = readers[0][0].getSizeX();
    tileHeight = readers[0][0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];
    
    // Recalculate counts for metadata
    for (int i = 0; i < nWells; i++) {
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

private void populateMetadata(String resultFile, Location experiment, Location plate) throws IOException {
    if (resultFile != null &&
        getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMetadataFromResultFile(resultFile);
    }
}

private void populateMetadataFromResultFile(String resultFile) throws IOException {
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
            addGlobalMeta("Plate " + d[0] + ", Well " + d[2] + " " + cols[col],
                d[col]);

            if (cols[col].equals("AreaCode")) {
                String wellID = d[col].replaceAll("\\D", "");
                wellColumns = Integer.parseInt(wellID);
            }
        }
    }
}

private void populateMetadataStore(int nWells, Location experiment, Location plate) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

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

    populatePlateMetadata(store, nWells);
    
    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, experiment, plate, level);
    }
}

private void populatePlateMetadata(MetadataStore store, int nWells) {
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

private void populateExtendedMetadata(MetadataStore store, Location experiment, Location plate, MetadataLevel level) throws FormatException {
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

    int nWells = wellNumber.length;
    for (int well = 0; well < nWells; well++) {
        // populate Image/Pixels metadata
        store.setImageExperimentRef(experimentID, well);

        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    if (level != MetadataLevel.NO_OVERLAYS) {
        populateOverlayMetadata(store, level);
    }
}

private void populateOverlayMetadata(MetadataStore store, MetadataLevel level) throws FormatException {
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

    // populate image-level ROIs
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
            processAllModesOverlay(store, file, colors, position, well);
        } else if (name.endsWith("overlay.tif")) {
            nextROI += parseMasks(store, well, nextROI, file);
        }
    }
}

private void processDetailFile(MetadataStore store, String file, int well, int nextROI, int[] position) throws IOException {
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

private void processAllModesOverlay(MetadataStore store, String file, Color[] colors, int[] position, int well) throws FormatException {
    // original color for each channel is stored in
    // results/Well<nnnn>_mode<n>_z<nnn>_t<nnn>_AllModesOverlay.tif
    if (colors[position[3]] != null) return;
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    } catch (IOException e) {
    }
    if (colors[position[3]] == null) return;

    for (int s = 0; s < getSeriesCount(); s++) {
        store.setChannelColor(colors[position[3]], s, position[3]);
    }
    if (position[3] == 0) {
        parseMasks(store, well, 0, file);
    }
}