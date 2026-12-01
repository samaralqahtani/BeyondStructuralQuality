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
    
    LOGGER.info("Building list of TIFF files");
    
    LocationFileInfo fileInfo = extractLocationInfo(id);
    Location experiment = fileInfo.experiment;
    Location plate = fileInfo.plate;
    int plateNumber = fileInfo.plateNumber;
    
    processBatchResults(experiment, plateNumber);
    WellProcessingResult wellProcessing = processWellDirectories(plate);
    
    int nWells = wellProcessing.wellDirectories.size();
    LOGGER.debug("Found {} wells.", nWells);
    
    WellData[] wellDataArray = new WellData[nWells];
    String[] wells = wellProcessing.wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);
    
    for (int j=0; j<nWells; j++) {
        wellDataArray[j] = processWellData(wells[j], j);
    }
    
    populateCoreMetadata(wellDataArray, nWells);
    
    if (resultFile != null && 
        getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMetadataFromResults();
    }
    
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    populatePlateDimensions(nWells);
    populatePlateMetadata(store, nWells);
    populateExperimentMetadata(store, experiment, plate);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateROIMetadata(store, nWells);
    }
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
                if (isThisType(path) && checkSuffix(path, new String[] {"tif", "tiff"})) {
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
    tiffs = new String[][] {{id}};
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

private static class LocationFileInfo {
    Location experiment;
    Location plate;
    int plateNumber;
    
    LocationFileInfo(Location experiment, Location plate, int plateNumber) {
        this.experiment = experiment;
        this.plate = plate;
        this.plateNumber = plateNumber;
    }
}

private LocationFileInfo extractLocationInfo(String id) throws FormatException {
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
    
    return new LocationFileInfo(experiment, plate, plateNumber);
}

private void processBatchResults(Location experiment, int plateNumber) throws IOException {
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

private static class WellProcessingResult {
    List<String> wellDirectories;
    String templateFile;
    
    WellProcessingResult(List<String> wellDirectories, String templateFile) {
        this.wellDirectories = wellDirectories;
        this.templateFile = templateFile;
    }
}

private WellProcessingResult processWellDirectories(Location plate) throws IOException {
    String[] list = plate.list(true);
    Arrays.sort(list);
    final List<String> wellDirectories = new ArrayList<String>();
    String templateFileLocal = null;
    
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
            processResultsDirectory(f, analysisFiles);
        } else if (f.getName().equals("Nugenesistemplate.txt")) {
            templateFileLocal = f.getAbsolutePath();
        }
    }
    
    this.templateFile = templateFileLocal;
    return new WellProcessingResult(wellDirectories, templateFileLocal);
}

private void processResultsDirectory(Location resultsDir, List<AnalysisFile> analysisFiles) throws IOException {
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

private static class WellData {
    int wellNumber;
    String[] tiffFiles;
    int zCount;
    int cCount;
    int tCount;
    String order;
    MinimalTiffReader[] readers;
    
    WellData(int wellNumber, String[] tiffFiles, int zCount, int cCount, 
             int tCount, String order, MinimalTiffReader[] readers) {
        this.wellNumber = wellNumber;
        this.tiffFiles = tiffFiles;
        this.zCount = zCount;
        this.cCount = cCount;
        this.tCount = tCount;
        this.order = order;
        this.readers = readers;
    }
}

private WellData processWellData(String wellPath, int index) throws FormatException, IOException {
    Location well = new Location(wellPath);
    String wellName = well.getName().replaceAll("Well", "");
    int wellNum = Integer.parseInt(wellName) - 1;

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
        tmpFiles.addAll(findTiffsInChannelDirectories(well, tiffFiles));
    }

    String[] tiffFilesArray = tmpFiles.toArray(new String[0]);
    if (ArrayUtils.isEmpty(tiffFilesArray)) {
        throw new FormatException("Empty dataset - No tiff files were found.");
    }

    WellProcessingInfo processingInfo = extractWellProcessingInfo(tiffFilesArray);
    
    Arrays.sort(tiffFilesArray);
    LOGGER.debug("Well {} has {} files.", index, tiffFilesArray.length);
    
    MinimalTiffReader[] readers = new MinimalTiffReader[tiffFilesArray.length];
    for (int k=0; k<tiffFilesArray.length; k++) {
        readers[k] = new MinimalTiffReader();
    }
    
    return new WellData(wellNum, tiffFilesArray, processingInfo.zCount, 
                       processingInfo.cCount, processingInfo.tCount, 
                       processingInfo.order, readers);
}

private List<String> findTiffsInChannelDirectories(Location well, String[] tiffFiles) throws IOException {
    final List<String> tmpFiles = new ArrayList<String>();
    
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
    
    return tmpFiles;
}

private static class WellProcessingInfo {
    int zCount;
    int cCount;
    int tCount;
    String order;
    
    WellProcessingInfo(int zCount, int cCount, int tCount, String order) {
        this.zCount = zCount;
        this.cCount = cCount;
        this.tCount = tCount;
        this.order = order;
    }
}

private WellProcessingInfo extractWellProcessingInfo(String[] tiffFiles) throws FormatException {
    Location firstTiff = new Location(tiffFiles[0]);

    List<String> names = new ArrayList<String>();
    Location parentFile = firstTiff.getParentFile();
    String[] allFiles = parentFile.list();
    Arrays.sort(allFiles);
    for (String f : allFiles) {
        names.add(new Location(parentFile, f).getName());
    }

    FilePattern fp = new FilePattern(FilePattern.findPattern(
        firstTiff.getName(), null, names.toArray(new String[names.size()])));
    String[] blocks = fp.getPrefixes();

    String order = "XY";
    int zCount = 0;
    int cCount = 0;
    int tCount = 0;
    int[] count = fp.getCount();

    for (int block=blocks.length - 1; block>=0; block--) {
        blocks[block] = blocks[block].toLowerCase();
        blocks[block] =
            blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

        if (blocks[block].equals("z")) {
            zCount = count[block];
            order += 'Z';
        }
        else if (blocks[block].equals("t")) {
            tCount = count[block];
            order += 'T';
        }
        else if (blocks[block].equals("mode")) {
            cCount = count[block];
            order += 'C';
        }
        else if (blocks[block].equals("im")) tileRows = count[block];
        else if (blocks[block].equals("")) tileCols = count[block];
        else if (blocks[block].replaceAll("\\d", "").length() == 0) {
            if (block == 3) tileRows = count[block];
            else if (block == 2) tileCols = count[block];
            else if (block == 0) {
                zCount = count[block];
                order += 'Z';
            }
            else if (block == 1) {
                tCount = count[block];
                order += 'T';
            }
        }
        else {
            throw new FormatException("Unsupported block '" + blocks[block]);
        }
    }
    
    return new WellProcessingInfo(zCount, cCount, tCount, order);
}

private void populateCoreMetadata(WellData[] wellDataArray, int nWells) throws FormatException, IOException {
    LOGGER.info("Populating core metadata");

    int nSeries = wellDataArray.length;
    bpp = new int[nSeries];
    readers = new MinimalTiffReader[nWells][];
    tiffs = new String[nWells][];
    wellNumber = new int[nWells];

    if (wellDataArray.length == 0) {
        throw new FormatException("No wells were found.");
    }

    // assume that all wells have the same width, height, and pixel type
    wellDataArray[0].readers[0].setId(wellDataArray[0].tiffFiles[0]);
    tileWidth = wellDataArray[0].readers[0].getSizeX();
    tileHeight = wellDataArray[0].readers[0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    for (int i=0; i<nSeries; i++) {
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
        ms.dimensionOrder = wellDataArray[i].order;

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

private void populateMetadataFromResults() throws IOException {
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
        }
        else {
            if (cols == null) cols = line.split("\t");
            else rows.add(line);
        }
        if (nStarLines == 2) doKeyValue = false;
    }

    for (String row : rows) {
        String[] d = row.split("\t");
        for (int col=3; col<cols.length; col++) {
            addGlobalMeta("Plate " + d[0] + ", Well " + d[2] + " " + cols[col],
                d[col]);

            if (cols[col].equals("AreaCode")) {
                String wellID = d[col].replaceAll("\\D", "");
                wellColumns = Integer.parseInt(wellID);
            }
        }
    }
}

private void populatePlateDimensions(int nWells) {
    // HACK: if we don't have the analysis file, we don't how many
    // rows/columns are in the plate
    //
    // assume that a 96 well plate is 8x12, and a 384 well plate is 16x24
    if (wellColumns == 0) {
        if (nWells == 96) {
            wellColumns = 12;
        }
        else if (nWells == 384) {
            wellColumns = 24;
        }
        else {
            LOGGER.warn("Could not determine the plate dimensions.");
            wellColumns = 24;
        }
    }
}

private void populatePlateMetadata(MetadataStore store, int nWells) {
    store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

    String plateAcqId = MetadataTools.createLSID("PlateAcquisition", 0, 0);
    store.setPlateAcquisitionID(plateAcqId, 0, 0);
    store.setPlateAcquisitionMaximumFieldCount(new PositiveInteger(1), 0, 0);
    if (nWells >= wellColumns) {
        store.setPlateRows(new PositiveInteger(nWells / wellColumns), 0);
    }
    else {
        store.setPlateRows(new PositiveInteger(1), 0);
    }
    store.setPlateColumns(new PositiveInteger(wellColumns), 0);

    for (int well=0; well<nWells; well++) {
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

private void populateExperimentMetadata(MetadataStore store, Location experiment, Location plate) throws FormatException {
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

        for (int well=0; well<getSeriesCount(); well++) {
            // populate Image/Pixels metadata
            store.setImageExperimentRef(experimentID, well);

            String instrumentID = MetadataTools.createLSID("Instrument", 0);
            store.setInstrumentID(instrumentID, 0);
            store.setImageInstrumentRef(instrumentID, well);
        }
    }
}

private void populateROIMetadata(MetadataStore store, int nWells) throws FormatException, IOException {
    roiFiles = new ArrayList<AnalysisFile>();
    for (AnalysisFile af : analysisFiles) {
        String file = af.filename;
        String name = new Location(file).getName();
        if (!name.startsWith("Well")) continue;

        if (name.endsWith("AllModesOverlay.tif")) {
            roiFiles.add(af);
        }
        else if (name.endsWith("overlay.tif")) {
            roiFiles.add(af);
        }
    }

    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.NO_OVERLAYS) {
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
                nextROI += countROIsInDetailFile(file);
            }
            else if (name.endsWith("AllModesOverlay.tif")) {
                processAllModesOverlay(store, file, colors, position, well);
                if (position[3] == 0) {
                    nextROI += parseMasks(store, well, nextROI, file);
                }
            }
            else if (name.endsWith("overlay.tif")) {
                nextROI += parseMasks(store, well, nextROI, file);
            }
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

    for (int j=start+1; j<lines.length; j++) {
        populateROI(columnNames, lines[j].split("\t"), well,
            nextROI++, position[1], position[2], store);
    }
}

private int countROIsInDetailFile(String file) throws IOException {
    String data = DataTools.readFile(file);
    String[] lines = data.split("\n");
    int start = 0;
    while (start < lines.length && !lines[start].startsWith("Label")) {
        start++;
    }
    if (start >= lines.length) return 0;
    
    return lines.length - start - 1;
}

private void processAllModesOverlay(MetadataStore store, String file, 
                                    Color[] colors, int[] position, int well) throws IOException {
    // original color for each channel is stored in
    // results/Well<nnnn>_mode<n>_z<nnn>_t<nnn>_AllModesOverlay.tif
    if (colors[position[3]] != null) return;
    try {
        colors[position[3]] = getChannelColorFromFile(file);
    }
    catch (IOException e) { }
    if (colors[position[3]] == null) return;

    for (int s=0; s<getSeriesCount(); s++) {
        store.setChannelColor(colors[position[3]], s, position[3]);
    }
}