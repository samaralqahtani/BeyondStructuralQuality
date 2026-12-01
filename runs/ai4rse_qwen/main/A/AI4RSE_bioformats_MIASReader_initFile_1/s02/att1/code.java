protected void initFile(String id) throws FormatException, IOException {
    super.initFile(id);

    if (checkSuffix(id, "txt")) {
        handleTextFile(id);
        return;
    }

    if (!isGroupFiles()) {
        handleSingleFile(id);
        return;
    }

    analysisFiles = new ArrayList<AnalysisFile>();
    
    LOGGER.info("Building list of TIFF files");
    
    Location baseFile = new Location(id).getAbsoluteFile();
    LocationInfo locationInfo = getLocationInfo(baseFile);
    
    processBatchResults(locationInfo.experiment, locationInfo.plateNumber);
    List<String> wellDirectories = processPlateDirectories(locationInfo.plate);
    
    int nWells = wellDirectories.size();
    LOGGER.debug("Found {} wells.", nWells);
    
    WellProcessingResult wellResult = processWells(wellDirectories);
    
    populateCoreMetadata(wellResult, nWells);
    
    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateMetadataHashtable();
    }
    
    populateMetadataStore(wellResult, nWells);
}

private void handleTextFile(String id) throws FormatException, IOException {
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

private Location getPlateLocation(Location base) {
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

private void handleSingleFile(String id) throws FormatException, IOException {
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

private LocationInfo getLocationInfo(Location baseFile) throws FormatException {
    Location plate = baseFile.getParentFile().getParentFile();
    String plateName = plate.getName();
    
    if (!(plateName.length() == 3 || (plateName.length() > 3 &&
        plateName.replaceAll("\\d", "").startsWith("-")))) {
        plate = plate.getParentFile();
        plateName = plate.getName();
    }

    int plateNumber = Integer.parseInt(plateName.substring(0, 3));
    Location experiment = plate.getParentFile();
    
    return new LocationInfo(plate, experiment, plateNumber);
}

private static class LocationInfo {
    final Location plate;
    final Location experiment;
    final int plateNumber;
    
    LocationInfo(Location plate, Location experiment, int plateNumber) {
        this.plate = plate;
        this.experiment = experiment;
        this.plateNumber = plateNumber;
    }
}

private void processBatchResults(Location experiment, int plateNumber) {
    String[] directories = experiment.list(true);
    Arrays.sort(directories);
    
    for (String dir : directories) {
        Location f = new Location(experiment, dir);
        if (dir.equals("Batchresults")) {
            processBatchResultFiles(f, plateNumber);
        }
    }
}

private void processBatchResultFiles(Location batchDir, int plateNumber) {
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

private List<String> processPlateDirectories(Location plate) {
    String[] list = plate.list(true);
    Arrays.sort(list);
    final List<String> wellDirectories = new ArrayList<String>();
    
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

private boolean isValidWellDirectory(Location wellDir) {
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

private void processResultsDirectory(Location resultsDir) {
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

private static class WellProcessingResult {
    final String[] wells;
    final int[] zCount;
    final int[] cCount;
    final int[] tCount;
    final String[] order;
    final int[] wellNumber;
    final String[][] tiffs;
    final MinimalTiffReader[][] readers;
    
    WellProcessingResult(String[] wells, int[] zCount, int[] cCount, int[] tCount, 
                         String[] order, int[] wellNumber, String[][] tiffs, 
                         MinimalTiffReader[][] readers) {
        this.wells = wells;
        this.zCount = zCount;
        this.cCount = cCount;
        this.tCount = tCount;
        this.order = order;
        this.wellNumber = wellNumber;
        this.tiffs = tiffs;
        this.readers = readers;
    }
}

private WellProcessingResult processWells(List<String> wellDirectories) throws FormatException {
    int nWells = wellDirectories.size();
    MinimalTiffReader[][] readers = new MinimalTiffReader[nWells][];
    String[][] tiffs = new String[nWells][];
    int[] zCount = new int[nWells];
    int[] cCount = new int[nWells];
    int[] tCount = new int[nWells];
    String[] order = new String[nWells];
    int[] wellNumber = new int[nWells];

    String[] wells = wellDirectories.toArray(new String[nWells]);
    Arrays.sort(wells);

    for (int j = 0; j < nWells; j++) {
        Location well = new Location(wells[j]);
        String wellName = well.getName().replaceAll("Well", "");
        wellNumber[j] = Integer.parseInt(wellName) - 1;

        String[] tiffFiles = well.list(true);
        Arrays.sort(tiffFiles);
        
        List<String> tmpFiles = getTiffFilesFromWell(well, tiffFiles);
        tiffFiles = tmpFiles.toArray(new String[0]);
        
        if (ArrayUtils.isEmpty(tiffFiles)) {
            throw new FormatException("Empty dataset - No tiff files were found.");
        }

        Location firstTiff = new Location(tiffFiles[0]);
        List<String> names = getFileNames(firstTiff.getParentFile());

        FilePattern fp = new FilePattern(FilePattern.findPattern(
            firstTiff.getName(), null, names.toArray(new String[names.size()])));
        String[] blocks = fp.getPrefixes();

        order[j] = "XY";
        int[] count = fp.getCount();

        processFilePatternBlocks(blocks, count, j, zCount, tCount, cCount, order);
        
        Arrays.sort(tiffFiles);
        tiffs[j] = tiffFiles;
        LOGGER.debug("Well {} has {} files.", j, tiffFiles.length);
        
        readers[j] = new MinimalTiffReader[tiffFiles.length];
        for (int k = 0; k < tiffFiles.length; k++) {
            readers[j][k] = new MinimalTiffReader();
        }
    }
    
    return new WellProcessingResult(wells, zCount, cCount, tCount, order, wellNumber, tiffs, readers);
}

private List<String> getTiffFilesFromWell(Location well, String[] tiffFiles) {
    final List<String> tmpFiles = new ArrayList<String>();
    
    for (String tiff : tiffFiles) {
        String name = tiff.toLowerCase();
        if (name.endsWith(".tif") || name.endsWith(".tiff")) {
            tmpFiles.add(new Location(well, tiff).getAbsolutePath());
        }
    }
    
    if (tmpFiles.size() == 0) {
        LOGGER.debug("No TIFFs in well directory {}", well.getAbsolutePath());
        // Check for channel directories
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
    
    return tmpFiles;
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

private void processFilePatternBlocks(String[] blocks, int[] count, int j, 
                                     int[] zCount, int[] tCount, int[] cCount, String[] order) 
                                     throws FormatException {
    for (int block = blocks.length - 1; block >= 0; block--) {
        blocks[block] = blocks[block].toLowerCase();
        blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

        if (blocks[block].equals("z")) {
            zCount[j] = count[block];
            order[j] += 'Z';
        } else if (blocks[block].equals("t")) {
            tCount[j] = count[block];
            order[j] += 'T';
        } else if (blocks[block].equals("mode")) {
            cCount[j] = count[block];
            order[j] += 'C';
        } else if (blocks[block].equals("im")) {
            tileRows = count[block];
        } else if (blocks[block].equals("")) {
            tileCols = count[block];
        } else if (blocks[block].replaceAll("\\d", "").length() == 0) {
            processNumericBlock(block, count[block], zCount, tCount, order, j);
        } else {
            throw new FormatException("Unsupported block '" + blocks[block]);
        }
    }
}

private void processNumericBlock(int block, int value, int[] zCount, int[] tCount, 
                                String[] order, int j) {
    if (block == 3) {
        tileRows = value;
    } else if (block == 2) {
        tileCols = value;
    } else if (block == 0) {
        zCount[j] = value;
        order[j] += 'Z';
    } else if (block == 1) {
        tCount[j] = value;
        order[j] += 'T';
    }
}

private void populateCoreMetadata(WellProcessingResult wellResult, int nWells) 
                                 throws FormatException, IOException {
    LOGGER.info("Populating core metadata");

    int nSeries = wellResult.tiffs.length;
    bpp = new int[nSeries];

    if (wellResult.readers.length == 0) {
        throw new FormatException("No wells were found.");
    }

    wellResult.readers[0][0].setId(wellResult.tiffs[0][0]);
    tileWidth = wellResult.readers[0][0].getSizeX();
    tileHeight = wellResult.readers[0][0].getSizeY();

    if (tileCols == 0) tileCols = 1;
    if (tileRows == 0) tileRows = 1;

    core.clear();
    for (int i = 0; i < nSeries; i++) {
        CoreMetadata ms = new CoreMetadata();
        core.add(ms);

        ms.sizeZ = wellResult.zCount[i];
        ms.sizeC = wellResult.cCount[i];
        ms.sizeT = wellResult.tCount[i];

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
        ms.dimensionOrder = wellResult.order[i];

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

private void populateMetadataHashtable() throws IOException {
    if (resultFile != null) {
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
}

private void populateMetadataStore(WellProcessingResult wellResult, int nWells) {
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

    populateWellMetadata(store, wellResult, nWells);
    
    MetadataLevel level = getMetadataOptions().getMetadataLevel();
    if (level != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, wellResult, nWells, level);
    }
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

private void populateWellMetadata(MetadataStore store, WellProcessingResult wellResult, int nWells) {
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

private void populateExtendedMetadata(MetadataStore store, WellProcessingResult wellResult, 
                                     int nWells, MetadataLevel level) {
    String experimentID = MetadataTools.createLSID("Experiment", 0);
    store.setExperimentID(experimentID, 0);
    store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
    // Note: This assumes experiment name is available in context
    // store.setExperimentDescription(experiment.getName(), 0);

    store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
    store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

    // parseTemplateFile(store); // Assuming this method exists

    // plateName = plateName.substring(plateName.indexOf('-') + 1);
    // store.setPlateName(plateName, 0);
    // store.setPlateExternalIdentifier(plateName, 0);

    for (int well = 0; well < nWells; well++) {
        store.setImageExperimentRef(experimentID, well);
        String instrumentID = MetadataTools.createLSID("Instrument", 0);
        store.setInstrumentID(instrumentID, 0);
        store.setImageInstrumentRef(instrumentID, well);
    }

    if (level != MetadataLevel.NO_OVERLAYS) {
        populateROIMetadata(store);
    }
}

private void populateROIMetadata(MetadataStore store) {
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

    Color[] colors = new Color[getSizeC()];
    int nextROI = 0;
    
    for (AnalysisFile af : analysisFiles) {
        // Process ROI files - implementation would depend on specific requirements
    }
}