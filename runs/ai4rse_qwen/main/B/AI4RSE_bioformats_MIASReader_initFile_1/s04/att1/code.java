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
    analysisFiles = new ArrayList<AnalysisFile>();

    // Parse directory structure and metadata
    Location baseFile = new Location(id).getAbsoluteFile();
    Location plate = getPlateLocation(baseFile);
    int plateNumber = parsePlateNumber(plate.getName());

    // Process experiment directory
    processExperimentDirectory(plate.getParentFile(), plateNumber);

    // Process plate contents
    List<String> wellDirectories = processPlateContents(plate);

    // Process wells and build file structure
    WellProcessingResult result = processWells(wellDirectories);

    // Populate core metadata
    populateCoreMetadata(result);

    // Handle metadata population
    populateMetadata(result.nWells, plate.getParentFile(), plate.getName());

    // Populate MetadataStore
    populateMetadataStore(result.nWells, result.zCount, result.cCount, result.tCount, result.order);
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

private Location findPlateLocation(Location base) {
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

private Location getPlateLocation(Location baseFile) {
  Location plate = baseFile.getParentFile().getParentFile();
  String plateName = plate.getName();
  
  if (!(plateName.length() == 3 || (plateName.length() > 3 &&
      plateName.replaceAll("\\d", "").startsWith("-")))) {
    plate = plate.getParentFile();
  }
  
  return plate;
}

private int parsePlateNumber(String plateName) {
  String processedName = plateName;
  if (processedName.length() > 3 && 
      processedName.replaceAll("\\d", "").startsWith("-")) {
    processedName = processedName.substring(0, 3);
  }
  return Integer.parseInt(processedName);
}

private void processExperimentDirectory(Location experiment, int plateNumber) {
  String[] directories = experiment.list(true);
  Arrays.sort(directories);
  
  for (String dir : directories) {
    Location f = new Location(experiment, dir);
    if (dir.equals("Batchresults")) {
      processBatchResults(f, plateNumber);
    }
  }
}

private void processBatchResults(Location batchDir, int plateNumber) {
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

private List<String> processPlateContents(Location plate) {
  List<String> wellDirectories = new ArrayList<String>();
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
  int nWells;
  int[] zCount;
  int[] cCount;
  int[] tCount;
  String[] order;
  String[] wells;
  
  WellProcessingResult(int nWells) {
    this.nWells = nWells;
    this.zCount = new int[nWells];
    this.cCount = new int[nWells];
    this.tCount = new int[nWells];
    this.order = new String[nWells];
    this.wells = new String[nWells];
  }
}

private WellProcessingResult processWells(List<String> wellDirectories) throws FormatException, IOException {
  int nWells = wellDirectories.size();
  WellProcessingResult result = new WellProcessingResult(nWells);
  
  readers = new MinimalTiffReader[nWells][];
  tiffs = new String[nWells][];
  wellNumber = new int[nWells];

  String[] wells = wellDirectories.toArray(new String[nWells]);
  Arrays.sort(wells);
  result.wells = wells;

  for (int j = 0; j < nWells; j++) {
    Location well = new Location(wells[j]);
    String wellName = well.getName().replaceAll("Well", "");
    wellNumber[j] = Integer.parseInt(wellName) - 1;

    List<String> tmpFiles = collectTiffFiles(well);
    
    if (tmpFiles.size() == 0) {
      cCount[j] = processChannelDirectories(well, tmpFiles);
    }

    String[] tiffFiles = tmpFiles.toArray(new String[0]);
    if (ArrayUtils.isEmpty(tiffFiles)) {
      throw new FormatException("Empty dataset - No tiff files were found.");
    }

    processFilePattern(well, tiffFiles, j, result);
    
    tiffs[j] = tiffFiles;
    LOGGER.debug("Well {} has {} files.", j, tiffFiles.length);
    readers[j] = new MinimalTiffReader[tiffFiles.length];
    for (int k = 0; k < tiffFiles.length; k++) {
      readers[j][k] = new MinimalTiffReader();
    }
  }
  
  return result;
}

private List<String> collectTiffFiles(Location well) {
  String[] tiffFiles = well.list(true);
  Arrays.sort(tiffFiles);
  final List<String> tmpFiles = new ArrayList<String>();
  
  for (String tiff : tiffFiles) {
    String name = tiff.toLowerCase();
    if (name.endsWith(".tif") || name.endsWith(".tiff")) {
      tmpFiles.add(new Location(well, tiff).getAbsolutePath());
    }
  }
  
  return tmpFiles;
}

private int processChannelDirectories(Location well, List<String> tmpFiles) throws IOException {
  int channelCount = 0;
  String[] tiffFiles = well.list(true);
  Arrays.sort(tiffFiles);
  
  for (String dir : tiffFiles) {
    Location file = new Location(well, dir);
    if (dir.length() == 1 && file.isDirectory()) {
      channelCount++;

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
  
  return channelCount;
}

private void processFilePattern(Location well, String[] tiffFiles, int wellIndex, WellProcessingResult result) 
    throws FormatException {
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

  result.order[wellIndex] = "XY";

  int[] count = fp.getCount();

  for (int block = blocks.length - 1; block >= 0; block--) {
    blocks[block] = blocks[block].toLowerCase();
    blocks[block] = blocks[block].substring(blocks[block].lastIndexOf("_") + 1);

    if (blocks[block].equals("z")) {
      result.zCount[wellIndex] = count[block];
      result.order[wellIndex] += 'Z';
    } else if (blocks[block].equals("t")) {
      result.tCount[wellIndex] = count[block];
      result.order[wellIndex] += 'T';
    } else if (blocks[block].equals("mode")) {
      result.cCount[wellIndex] = count[block];
      result.order[wellIndex] += 'C';
    } else if (blocks[block].equals("im")) {
      tileRows = count[block];
    } else if (blocks[block].equals("")) {
      tileCols = count[block];
    } else if (blocks[block].replaceAll("\\d", "").length() == 0) {
      processNumericBlock(block, count[block], result, wellIndex);
    } else {
      throw new FormatException("Unsupported block '" + blocks[block]);
    }
  }
}

private void processNumericBlock(int block, int count, WellProcessingResult result, int wellIndex) {
  if (block == 3) {
    tileRows = count;
  } else if (block == 2) {
    tileCols = count;
  } else if (block == 0) {
    result.zCount[wellIndex] = count;
    result.order[wellIndex] += 'Z';
  } else if (block == 1) {
    result.tCount[wellIndex] = count;
    result.order[wellIndex] += 'T';
  }
}

private void populateCoreMetadata(WellProcessingResult result) throws FormatException, IOException {
  LOGGER.info("Populating core metadata");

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
  for (int i = 0; i < nSeries; i++) {
    CoreMetadata ms = new CoreMetadata();
    core.add(ms);

    ms.sizeZ = result.zCount[i];
    ms.sizeC = result.cCount[i];
    ms.sizeT = result.tCount[i];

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
    ms.dimensionOrder = result.order[i];

    if (ms.dimensionOrder.indexOf('Z') == -1) {
      ms.dimensionOrder += 'Z';
    }
    if (ms.dimensionOrder.indexOf('C') == -1) {
      ms.dimensionOrder += 'C';
    }
    if (ms.dimensionOrder.indexOf('T') == -1) {
      ms.dimensionOrder += 'T';
    }

    ms.imageCount = ms.sizeZ * ms.sizeT * result.cCount[i];
    if (ms.imageCount == 0) {
      ms.imageCount = 1;
    }
    bpp[i] = FormatTools.getBytesPerPixel(ms.pixelType);
  }
}

private void populateMetadata(int nWells, Location experiment, String plateName) throws IOException {
  LOGGER.info("Populating metadata hashtable");

  if (resultFile != null &&
      getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
    populateMetadataFromResultFile(nWells);
  }
}

private void populateMetadataFromResultFile(int nWells) throws IOException {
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
      addGlobalMeta("Plate " + d[0] + ", Well " + d[2] + " " + cols[col],
          d[col]);

      if (cols[col].equals("AreaCode")) {
        String wellID = d[col].replaceAll("\\D", "");
        wellColumns = Integer.parseInt(wellID);
      }
    }
  }
}

private void populateMetadataStore(int nWells, int[] zCount, int[] cCount, int[] tCount, String[] order) 
    throws FormatException, IOException {
  LOGGER.info("Populating MetadataStore");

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
    populateExtendedMetadata(store, level, nWells);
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

private void populateExtendedMetadata(MetadataStore store, MetadataLevel level, int nWells) 
    throws FormatException, IOException {
  String experimentID = MetadataTools.createLSID("Experiment", 0);
  store.setExperimentID(experimentID, 0);
  store.setExperimentType(MetadataTools.getExperimentType("Other"), 0);
  // store.setExperimentDescription(experiment.getName(), 0); // This would need to be passed in

  // populate SPW metadata
  store.setPlateColumnNamingConvention(MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(MetadataTools.getNamingConvention("Letter"), 0);

  // parseTemplateFile(store); // This would need to be passed in

  // String plateName = plateName.substring(plateName.indexOf('-') + 1);
  // store.setPlateName(plateName, 0);
  // store.setPlateExternalIdentifier(plateName, 0);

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

private void populateROIMetadata(MetadataStore store, MetadataLevel level) throws FormatException, IOException {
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
      nextROI = processDetailFile(file, well, nextROI, position, store);
    } else if (name.endsWith("AllModesOverlay.tif")) {
      nextROI = processAllModesOverlay(file, position, colors, nextROI, well, store);
    } else if (name.endsWith("overlay.tif")) {
      nextROI += parseMasks(store, well, nextROI, file);
    }
  }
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

private int processAllModesOverlay(String file, int[] position, Color[] colors, int nextROI, int well, MetadataStore store) 
    throws FormatException, IOException {
  // original color for each channel is stored in
  // results/Well<nnnn>_mode<n>_z<nnn>_t<nnn>_AllModesOverlay.tif
  if (colors[position[3]] != null) return nextROI;
  
  try {
    colors[position[3]] = getChannelColorFromFile(file);
  } catch (IOException e) {
    // Ignore and continue
  }
  
  if (colors[position[3]] == null) return nextROI;

  for (int s = 0; s < getSeriesCount(); s++) {
    store.setChannelColor(colors[position[3]], s, position[3]);
  }
  
  if (position[3] == 0) {
    return nextROI + parseMasks(store, well, nextROI, file);
  }
  
  return nextROI;
}